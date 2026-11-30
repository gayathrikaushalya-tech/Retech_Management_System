package com.retech.DAO;

import com.retech.Model.RepairPartAllocation;
import com.retech.Util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RepairPartAllocationDAO {

    // 1. Allocate a spare part to a repair
    public boolean allocatePart(RepairPartAllocation allocation)
            throws SQLException {

        String checkStockSQL =
                "SELECT stock_quantity, unit_price FROM spare_parts " +
                        "WHERE part_id=? FOR UPDATE";

        String insertSQL =
                "INSERT INTO repair_part_allocations " +
                        "(repair_id, part_id, quantity, recorded_unit_price, line_total) " +
                        "VALUES (?, ?, ?, ?, ?)";

        String updateStockSQL =
                "UPDATE spare_parts SET stock_quantity = " +
                        "stock_quantity - ? WHERE part_id=?";

        try (Connection connection = DBConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                int availableStock;
                java.math.BigDecimal unitPrice;

                // Check available stock and lock the row
                try (PreparedStatement checkStatement =
                             connection.prepareStatement(checkStockSQL)) {

                    checkStatement.setInt(1, allocation.getPartId());

                    try (ResultSet resultSet =
                                 checkStatement.executeQuery()) {

                        if (!resultSet.next()) {
                            throw new SQLException("Spare part not found.");
                        }

                        availableStock =
                                resultSet.getInt("stock_quantity");

                        unitPrice =
                                resultSet.getBigDecimal("unit_price");
                    }
                }

                if (allocation.getQuantity() <= 0) {
                    throw new SQLException("Quantity must be greater than zero.");
                }

                if (availableStock < allocation.getQuantity()) {
                    throw new SQLException("Insufficient spare part stock.");
                }

                java.math.BigDecimal lineTotal =
                        unitPrice.multiply(
                                java.math.BigDecimal.valueOf(
                                        allocation.getQuantity()));

                // Insert allocation
                try (PreparedStatement insertStatement =
                             connection.prepareStatement(insertSQL)) {

                    insertStatement.setInt(1, allocation.getRepairId());
                    insertStatement.setInt(2, allocation.getPartId());
                    insertStatement.setInt(3, allocation.getQuantity());
                    insertStatement.setBigDecimal(4, unitPrice);
                    insertStatement.setBigDecimal(5, lineTotal);

                    insertStatement.executeUpdate();
                }

                // Deduct stock
                try (PreparedStatement updateStatement =
                             connection.prepareStatement(updateStockSQL)) {

                    updateStatement.setInt(1, allocation.getQuantity());
                    updateStatement.setInt(2, allocation.getPartId());

                    updateStatement.executeUpdate();
                }

                connection.commit();

                return true;

            } catch (SQLException e) {
                connection.rollback();
                throw e;

            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    // 2. Get all parts allocated to a repair
    public List<RepairPartAllocation> getAllocationsByRepairId(int repairId)
            throws SQLException {

        List<RepairPartAllocation> allocations = new ArrayList<>();

        String sql = "SELECT * FROM repair_part_allocations " +
                "WHERE repair_id=? ORDER BY allocation_id DESC";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, repairId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {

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

                    allocations.add(allocation);
                }
            }
        }

        return allocations;
    }

    // 3. Calculate total spare part cost for a repair
    public java.math.BigDecimal getPartsTotal(int repairId)
            throws SQLException {

        String sql = "SELECT COALESCE(SUM(line_total), 0) AS parts_total " +
                "FROM repair_part_allocations WHERE repair_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, repairId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getBigDecimal("parts_total");
                }
            }
        }

        return java.math.BigDecimal.ZERO;
    }

    // 4. Remove an allocation and restore stock
    public boolean removeAllocation(int allocationId)
            throws SQLException {

        String findSQL =
                "SELECT part_id, quantity FROM repair_part_allocations " +
                        "WHERE allocation_id=?";

        String deleteSQL =
                "DELETE FROM repair_part_allocations WHERE allocation_id=?";

        String restoreStockSQL =
                "UPDATE spare_parts SET stock_quantity = " +
                        "stock_quantity + ? WHERE part_id=?";

        try (Connection connection = DBConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                int partId;
                int quantity;

                try (PreparedStatement findStatement =
                             connection.prepareStatement(findSQL)) {

                    findStatement.setInt(1, allocationId);

                    try (ResultSet resultSet =
                                 findStatement.executeQuery()) {

                        if (!resultSet.next()) {
                            connection.rollback();
                            return false;
                        }

                        partId = resultSet.getInt("part_id");
                        quantity = resultSet.getInt("quantity");
                    }
                }

                try (PreparedStatement deleteStatement =
                             connection.prepareStatement(deleteSQL)) {

                    deleteStatement.setInt(1, allocationId);
                    deleteStatement.executeUpdate();
                }

                try (PreparedStatement restoreStatement =
                             connection.prepareStatement(restoreStockSQL)) {

                    restoreStatement.setInt(1, quantity);
                    restoreStatement.setInt(2, partId);
                    restoreStatement.executeUpdate();
                }

                connection.commit();
                return true;

            } catch (SQLException e) {
                connection.rollback();
                throw e;

            } finally {
                connection.setAutoCommit(true);
            }
        }
    }
}
