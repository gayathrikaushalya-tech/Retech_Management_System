package com.retech.DAO;

import com.retech.Model.SparePart;
import com.retech.Util.DBConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SparePartDAO {

    // 1. Add a spare part
    public boolean saveSparePart(SparePart part) throws SQLException {

        validateSparePart(part);

        String sql =
                "INSERT INTO spare_parts " +
                        "(part_code, part_name, category, compatible_device, " +
                        "unit_price, stock_quantity, reorder_level) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, part.getPartCode().trim());
            statement.setString(2, part.getPartName().trim());
            statement.setString(3, part.getCategory().trim());
            statement.setString(
                    4, normalizeOptionalText(part.getCompatibleDevice()));
            statement.setBigDecimal(5, part.getUnitPrice());
            statement.setInt(6, part.getStockQuantity());
            statement.setInt(7, part.getReorderLevel());

            return statement.executeUpdate() == 1;
        }
    }

    // 2. Update a spare part
    public boolean updateSparePart(SparePart part) throws SQLException {

        validateSparePart(part);

        if (part.getPartId() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid spare part ID.");
        }

        String lockSQL =
                "SELECT part_id FROM spare_parts " +
                        "WHERE part_id=? FOR UPDATE";

        String updateSQL =
                "UPDATE spare_parts SET " +
                        "part_name=?, category=?, compatible_device=?, " +
                        "unit_price=?, stock_quantity=?, reorder_level=? " +
                        "WHERE part_id=?";

        try (Connection connection = DBConnection.getConnection()) {

            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            try {
                // Lock existing spare part record
                try (PreparedStatement statement =
                             connection.prepareStatement(lockSQL)) {

                    statement.setInt(1, part.getPartId());

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (!resultSet.next()) {
                            throw new SQLException(
                                    "Spare part not found.");
                        }
                    }
                }

                // Update spare part details
                try (PreparedStatement statement =
                             connection.prepareStatement(updateSQL)) {

                    statement.setString(1, part.getPartName().trim());
                    statement.setString(2, part.getCategory().trim());
                    statement.setString(
                            3, normalizeOptionalText(
                                    part.getCompatibleDevice()));
                    statement.setBigDecimal(4, part.getUnitPrice());
                    statement.setInt(5, part.getStockQuantity());
                    statement.setInt(6, part.getReorderLevel());
                    statement.setInt(7, part.getPartId());

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException(
                                "Unable to update spare part.");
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

    // 3. Delete a spare part
    // Do not delete parts that have allocation history.
    public boolean deleteSparePart(int partId) throws SQLException {

        if (partId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid spare part ID.");
        }

        String checkAllocationSQL =
                "SELECT allocation_id " +
                        "FROM repair_part_allocations " +
                        "WHERE part_id=? LIMIT 1";

        String deleteSQL =
                "DELETE FROM spare_parts WHERE part_id=?";

        try (Connection connection = DBConnection.getConnection()) {

            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            try {
                // Check allocation history
                try (PreparedStatement statement =
                             connection.prepareStatement(checkAllocationSQL)) {

                    statement.setInt(1, partId);

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (resultSet.next()) {
                            throw new SQLException(
                                    "Cannot delete this spare part " +
                                            "because it has repair allocation history.");
                        }
                    }
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(deleteSQL)) {

                    statement.setInt(1, partId);

                    int affectedRows = statement.executeUpdate();

                    if (affectedRows != 1) {
                        connection.rollback();
                        return false;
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

    // 4. Get spare part by ID
    public SparePart getSparePartById(int partId) throws SQLException {

        if (partId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid spare part ID.");
        }

        String sql =
                "SELECT part_id, part_code, part_name, category, " +
                        "compatible_device, unit_price, stock_quantity, " +
                        "reorder_level " +
                        "FROM spare_parts WHERE part_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, partId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return mapSparePart(resultSet);
                }
            }
        }

        return null;
    }

    // 5. Get all spare parts
    public List<SparePart> getAllSpareParts() throws SQLException {

        List<SparePart> parts = new ArrayList<>();

        String sql =
                "SELECT part_id, part_code, part_name, category, " +
                        "compatible_device, unit_price, stock_quantity, " +
                        "reorder_level " +
                        "FROM spare_parts ORDER BY part_id DESC";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                parts.add(mapSparePart(resultSet));
            }
        }

        return parts;
    }

    // 6. Get low-stock spare parts
    public List<SparePart> getLowStockParts() throws SQLException {

        List<SparePart> parts = new ArrayList<>();

        String sql =
                "SELECT part_id, part_code, part_name, category, " +
                        "compatible_device, unit_price, stock_quantity, " +
                        "reorder_level " +
                        "FROM spare_parts " +
                        "WHERE stock_quantity <= reorder_level " +
                        "ORDER BY stock_quantity ASC";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                parts.add(mapSparePart(resultSet));
            }
        }

        return parts;
    }
    // 7. Restock an existing spare part
    public boolean restockSparePart(int partId, int quantity)
            throws SQLException {

        if (partId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid spare part ID.");
        }

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Restock quantity must be greater than zero.");
        }

        String sql =
                "UPDATE spare_parts " +
                        "SET stock_quantity = stock_quantity + ? " +
                        "WHERE part_id = ? " +
                        "AND stock_quantity <= 2147483647 - ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, quantity);
            statement.setInt(2, partId);
            statement.setInt(3, quantity);

            int affectedRows = statement.executeUpdate();

            if (affectedRows == 0) {
                throw new SQLException(
                        "Spare part not found or stock quantity " +
                                "would exceed the maximum allowed value.");
            }

            return true;
        }
    }
    // 7. Validate spare part information
    private void validateSparePart(SparePart part) {

        if (part == null) {
            throw new IllegalArgumentException(
                    "Spare part information is required.");
        }

        if (part.getPartCode() == null ||
                part.getPartCode().trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Part code is required.");
        }

        if (part.getPartName() == null ||
                part.getPartName().trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Part name is required.");
        }

        if (part.getCategory() == null ||
                part.getCategory().trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Part category is required.");
        }

        BigDecimal unitPrice = part.getUnitPrice();

        if (unitPrice == null || unitPrice.signum() < 0) {
            throw new IllegalArgumentException(
                    "Unit price cannot be negative or empty.");
        }

        if (part.getStockQuantity() < 0) {
            throw new IllegalArgumentException(
                    "Stock quantity cannot be negative.");
        }

        if (part.getReorderLevel() < 0) {
            throw new IllegalArgumentException(
                    "Reorder level cannot be negative.");
        }
    }

    // 8. Normalize optional text
    private String normalizeOptionalText(String value) {

        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        return value.trim();
    }

    // 9. Convert database record into SparePart object
    private SparePart mapSparePart(ResultSet resultSet)
            throws SQLException {

        SparePart part = new SparePart();

        part.setPartId(resultSet.getInt("part_id"));
        part.setPartCode(resultSet.getString("part_code"));
        part.setPartName(resultSet.getString("part_name"));
        part.setCategory(resultSet.getString("category"));
        part.setCompatibleDevice(
                resultSet.getString("compatible_device"));
        part.setUnitPrice(resultSet.getBigDecimal("unit_price"));
        part.setStockQuantity(resultSet.getInt("stock_quantity"));
        part.setReorderLevel(resultSet.getInt("reorder_level"));

        return part;
    }
}
