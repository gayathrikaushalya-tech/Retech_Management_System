package com.retech.DAO;

import com.retech.Model.RepairPartAllocation;
import com.retech.Util.DBConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RepairPartAllocationDAO {

    // 1. Allocate a spare part to a repair
    public boolean allocatePart(RepairPartAllocation allocation)
            throws SQLException {

        if (allocation == null) {
            throw new IllegalArgumentException(
                    "Allocation information is required.");
        }

        if (allocation.getRepairId() <= 0) {
            throw new IllegalArgumentException("Invalid repair ID.");
        }

        if (allocation.getPartId() <= 0) {
            throw new IllegalArgumentException("Invalid spare part ID.");
        }

        if (allocation.getQuantity() <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero.");
        }

        String repairSQL =
                "SELECT status FROM repairs WHERE repair_id=? FOR UPDATE";

        String stockSQL =
                "SELECT stock_quantity, unit_price FROM spare_parts " +
                        "WHERE part_id=? FOR UPDATE";

        String insertSQL =
                "INSERT INTO repair_part_allocations " +
                        "(repair_id, part_id, quantity, recorded_unit_price, " +
                        "line_total, stock_restored) " +
                        "VALUES (?, ?, ?, ?, ?, FALSE)";

        String updateStockSQL =
                "UPDATE spare_parts SET stock_quantity = " +
                        "stock_quantity - ? " +
                        "WHERE part_id=? AND stock_quantity >= ?";

        try (Connection connection = DBConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                // Check repair status
                try (PreparedStatement statement =
                             connection.prepareStatement(repairSQL)) {

                    statement.setInt(1, allocation.getRepairId());

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (!resultSet.next()) {
                            throw new SQLException("Repair not found.");
                        }

                        String status = resultSet.getString("status");

                        if (!"Received".equals(status) &&
                                !"Diagnosing".equals(status) &&
                                !"In Progress".equals(status)) {

                            throw new SQLException(
                                    "Spare parts can only be allocated " +
                                            "to repairs that are being processed.");
                        }
                    }
                }

                // Check available stock and lock spare part
                int availableStock;
                BigDecimal unitPrice;

                try (PreparedStatement statement =
                             connection.prepareStatement(stockSQL)) {

                    statement.setInt(1, allocation.getPartId());

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (!resultSet.next()) {
                            throw new SQLException(
                                    "Spare part not found.");
                        }

                        availableStock =
                                resultSet.getInt("stock_quantity");

                        unitPrice =
                                resultSet.getBigDecimal("unit_price");
                    }
                }

                if (unitPrice == null || unitPrice.signum() < 0) {
                    throw new SQLException(
                            "Invalid spare part unit price.");
                }

                if (availableStock < allocation.getQuantity()) {
                    throw new SQLException(
                            "Insufficient spare part stock. " +
                                    "Available quantity: " + availableStock);
                }

                BigDecimal lineTotal =
                        unitPrice.multiply(
                                BigDecimal.valueOf(
                                        allocation.getQuantity()));

                // Insert allocation
                try (PreparedStatement statement =
                             connection.prepareStatement(insertSQL)) {

                    statement.setInt(1, allocation.getRepairId());
                    statement.setInt(2, allocation.getPartId());
                    statement.setInt(3, allocation.getQuantity());
                    statement.setBigDecimal(4, unitPrice);
                    statement.setBigDecimal(5, lineTotal);

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException(
                                "Unable to save spare part allocation.");
                    }
                }

                // Deduct stock
                try (PreparedStatement statement =
                             connection.prepareStatement(updateStockSQL)) {

                    statement.setInt(1, allocation.getQuantity());
                    statement.setInt(2, allocation.getPartId());
                    statement.setInt(3, allocation.getQuantity());

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException(
                                "Unable to update spare part stock.");
                    }
                }

                connection.commit();
                return true;

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;

            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    // 2. Get active parts allocated to a repair
    public List<RepairPartAllocation> getAllocationsByRepairId(
            int repairId) throws SQLException {

        List<RepairPartAllocation> allocations = new ArrayList<>();

        String sql =
                "SELECT * FROM repair_part_allocations " +
                        "WHERE repair_id=? AND stock_restored=FALSE " +
                        "ORDER BY allocation_id DESC";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, repairId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {

                    allocations.add(mapAllocation(resultSet));
                }
            }
        }

        return allocations;
    }

    // 3. Calculate active spare part cost for a repair
    public BigDecimal getPartsTotal(int repairId)
            throws SQLException {

        String sql =
                "SELECT COALESCE(SUM(line_total), 0) AS parts_total " +
                        "FROM repair_part_allocations " +
                        "WHERE repair_id=? AND stock_restored=FALSE";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, repairId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getBigDecimal("parts_total");
                }
            }
        }

        return BigDecimal.ZERO;
    }

    // 4. Remove an allocation and restore stock
    // The allocation record is retained for history.
    public boolean removeAllocation(int allocationId)
            throws SQLException {

        if (allocationId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid allocation ID.");
        }

        String findSQL =
                "SELECT part_id, quantity, stock_restored " +
                        "FROM repair_part_allocations " +
                        "WHERE allocation_id=? FOR UPDATE";

        String restoreStockSQL =
                "UPDATE spare_parts SET stock_quantity = " +
                        "stock_quantity + ? WHERE part_id=?";

        String markRestoredSQL =
                "UPDATE repair_part_allocations " +
                        "SET stock_restored=TRUE " +
                        "WHERE allocation_id=? AND stock_restored=FALSE";

        try (Connection connection = DBConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                int partId;
                int quantity;
                boolean alreadyRestored;

                // Lock and retrieve allocation
                try (PreparedStatement statement =
                             connection.prepareStatement(findSQL)) {

                    statement.setInt(1, allocationId);

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (!resultSet.next()) {
                            connection.rollback();
                            return false;
                        }

                        partId = resultSet.getInt("part_id");
                        quantity = resultSet.getInt("quantity");

                        alreadyRestored =
                                resultSet.getBoolean("stock_restored");
                    }
                }

                if (alreadyRestored) {
                    throw new SQLException(
                            "Stock has already been restored for this allocation.");
                }

                if (quantity <= 0) {
                    throw new SQLException(
                            "Invalid allocation quantity.");
                }

                // Restore spare part stock
                try (PreparedStatement statement =
                             connection.prepareStatement(restoreStockSQL)) {

                    statement.setInt(1, quantity);
                    statement.setInt(2, partId);

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException(
                                "Unable to restore spare part stock.");
                    }
                }

                // Mark allocation as restored instead of deleting it
                try (PreparedStatement statement =
                             connection.prepareStatement(markRestoredSQL)) {

                    statement.setInt(1, allocationId);

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException(
                                "Unable to update allocation history.");
                    }
                }

                connection.commit();
                return true;

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;

            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    // 5. Convert database record into model object
    private RepairPartAllocation mapAllocation(ResultSet resultSet)
            throws SQLException {

        RepairPartAllocation allocation =
                new RepairPartAllocation();

        allocation.setAllocationId(
                resultSet.getInt("allocation_id"));

        allocation.setRepairId(
                resultSet.getInt("repair_id"));

        allocation.setPartId(
                resultSet.getInt("part_id"));

        allocation.setQuantity(
                resultSet.getInt("quantity"));

        allocation.setRecordedUnitPrice(
                resultSet.getBigDecimal("recorded_unit_price"));

        allocation.setLineTotal(
                resultSet.getBigDecimal("line_total"));

        return allocation;
    }
}
