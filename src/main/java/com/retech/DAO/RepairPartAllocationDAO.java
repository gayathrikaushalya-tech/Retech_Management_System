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
                "SELECT status FROM repairs " +
                        "WHERE repair_id=? FOR UPDATE";

        String stockSQL =
                "SELECT stock_quantity, unit_price FROM spare_parts " +
                        "WHERE part_id=? FOR UPDATE";

        String insertSQL =
                "INSERT INTO repair_part_allocations " +
                        "(repair_id, part_id, quantity, recorded_unit_price, " +
                        "line_total, stock_restored) " +
                        "VALUES (?, ?, ?, ?, ?, FALSE)";

        String updateStockSQL =
                "UPDATE spare_parts " +
                        "SET stock_quantity = stock_quantity - ? " +
                        "WHERE part_id=? AND stock_quantity >= ?";

        try (Connection connection = DBConnection.getConnection()) {

            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            try {
                // Lock and validate repair
                try (PreparedStatement statement =
                             connection.prepareStatement(repairSQL)) {

                    statement.setInt(1, allocation.getRepairId());

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (!resultSet.next()) {
                            throw new SQLException("Repair not found.");
                        }

                        String status = resultSet.getString("status");

                        if (!"Received".equals(status)
                                && !"Diagnosing".equals(status)
                                && !"In Progress".equals(status)) {

                            throw new SQLException(
                                    "Spare parts can only be allocated " +
                                            "to repairs that are being processed.");
                        }
                    }
                }

                int availableStock;
                BigDecimal unitPrice;

                // Lock spare part and retrieve stock and price
                try (PreparedStatement statement =
                             connection.prepareStatement(stockSQL)) {

                    statement.setInt(1, allocation.getPartId());

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (!resultSet.next()) {
                            throw new SQLException("Spare part not found.");
                        }

                        availableStock =
                                resultSet.getInt("stock_quantity");

                        unitPrice =
                                resultSet.getBigDecimal("unit_price");
                    }
                }

                if (availableStock < 0) {
                    throw new SQLException(
                            "Invalid spare part stock quantity.");
                }

                if (unitPrice == null || unitPrice.signum() < 0) {
                    throw new SQLException(
                            "Invalid spare part unit price.");
                }

                if (availableStock < allocation.getQuantity()) {
                    throw new SQLException(
                            "Insufficient spare part stock. Available: "
                                    + availableStock);
                }

                BigDecimal lineTotal =
                        unitPrice.multiply(
                                BigDecimal.valueOf(
                                        allocation.getQuantity()));

                // Insert allocation history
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

                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    e.addSuppressed(rollbackException);
                }

                throw e;

            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        }
    }

    // 2. Get active allocations for a repair
    public List<RepairPartAllocation> getAllocationsByRepairId(
            int repairId) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException("Invalid repair ID.");
        }

        List<RepairPartAllocation> allocations = new ArrayList<>();

        String sql =
                "SELECT allocation_id, repair_id, part_id, quantity, " +
                        "recorded_unit_price, line_total " +
                        "FROM repair_part_allocations " +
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

    // 3. Calculate active spare part cost
    public BigDecimal getPartsTotal(int repairId)
            throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException("Invalid repair ID.");
        }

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
                    BigDecimal total =
                            resultSet.getBigDecimal("parts_total");

                    return total == null ? BigDecimal.ZERO : total;
                }
            }
        }

        return BigDecimal.ZERO;
    }

    // 4. Remove allocation and restore stock
    // Allocation history is retained.
    public boolean removeAllocation(int allocationId)
            throws SQLException {

        if (allocationId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid allocation ID.");
        }

        String findRepairSQL =
                "SELECT repair_id FROM repair_part_allocations " +
                        "WHERE allocation_id=?";

        String lockRepairSQL =
                "SELECT status FROM repairs " +
                        "WHERE repair_id=? FOR UPDATE";

        String checkInvoiceSQL =
                "SELECT invoice_id FROM invoices WHERE repair_id=?";

        String findAllocationSQL =
                "SELECT repair_id, part_id, quantity, stock_restored " +
                        "FROM repair_part_allocations " +
                        "WHERE allocation_id=? FOR UPDATE";

        String restoreStockSQL =
                "UPDATE spare_parts " +
                        "SET stock_quantity = stock_quantity + ? " +
                        "WHERE part_id=? " +
                        "AND stock_quantity <= 2147483647 - ?";

        String markRestoredSQL =
                "UPDATE repair_part_allocations " +
                        "SET stock_restored=TRUE " +
                        "WHERE allocation_id=? AND stock_restored=FALSE";

        try (Connection connection = DBConnection.getConnection()) {

            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            try {
                int repairId;

                // Find associated repair
                try (PreparedStatement statement =
                             connection.prepareStatement(findRepairSQL)) {

                    statement.setInt(1, allocationId);

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (!resultSet.next()) {
                            return false;
                        }

                        repairId = resultSet.getInt("repair_id");
                    }
                }

                // Lock repair row first
                try (PreparedStatement statement =
                             connection.prepareStatement(lockRepairSQL)) {

                    statement.setInt(1, repairId);

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (!resultSet.next()) {
                            throw new SQLException("Repair not found.");
                        }

                        String status = resultSet.getString("status");

                        if (!"Received".equals(status)
                                && !"Diagnosing".equals(status)
                                && !"In Progress".equals(status)) {

                            throw new SQLException(
                                    "Allocations can only be removed " +
                                            "while the repair is being processed.");
                        }
                    }
                }

                // Prevent changes after invoice generation
                try (PreparedStatement statement =
                             connection.prepareStatement(checkInvoiceSQL)) {

                    statement.setInt(1, repairId);

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (resultSet.next()) {
                            throw new SQLException(
                                    "Cannot remove an allocation after " +
                                            "an invoice has been generated.");
                        }
                    }
                }

                int partId;
                int quantity;
                boolean alreadyRestored;

                // Lock allocation record
                try (PreparedStatement statement =
                             connection.prepareStatement(findAllocationSQL)) {

                    statement.setInt(1, allocationId);

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (!resultSet.next()) {
                            throw new SQLException(
                                    "Allocation not found.");
                        }

                        if (resultSet.getInt("repair_id") != repairId) {
                            throw new SQLException(
                                    "Allocation repair information changed.");
                        }

                        partId = resultSet.getInt("part_id");
                        quantity = resultSet.getInt("quantity");

                        alreadyRestored =
                                resultSet.getBoolean("stock_restored");
                    }
                }

                if (alreadyRestored) {
                    throw new SQLException(
                            "Stock has already been restored.");
                }

                if (quantity <= 0) {
                    throw new SQLException(
                            "Invalid allocation quantity.");
                }

                // Restore stock without allowing INT overflow
                try (PreparedStatement statement =
                             connection.prepareStatement(restoreStockSQL)) {

                    statement.setInt(1, quantity);
                    statement.setInt(2, partId);
                    statement.setInt(3, quantity);

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException(
                                "Unable to restore stock. " +
                                        "Check the spare part record and stock limit.");
                    }
                }

                // Mark allocation as restored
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

                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    e.addSuppressed(rollbackException);
                }

                throw e;

            } finally {
                connection.setAutoCommit(originalAutoCommit);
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
