package com.retech.DAO;

import com.retech.Model.SparePart;
import com.retech.Util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SparePartDAO {

    // 1. Add a spare part
    public boolean saveSparePart(SparePart part) throws SQLException {

        String sql = "INSERT INTO spare_parts " +
                "(part_code, part_name, category, compatible_device, " +
                "unit_price, stock_quantity, reorder_level) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, part.getPartCode());
            statement.setString(2, part.getPartName());
            statement.setString(3, part.getCategory());
            statement.setString(4, part.getCompatibleDevice());
            statement.setBigDecimal(5, part.getUnitPrice());
            statement.setInt(6, part.getStockQuantity());
            statement.setInt(7, part.getReorderLevel());

            return statement.executeUpdate() > 0;
        }
    }

    // 2. Update a spare part
    public boolean updateSparePart(SparePart part) throws SQLException {

        String sql = "UPDATE spare_parts SET part_name=?, category=?, " +
                "compatible_device=?, unit_price=?, stock_quantity=?, " +
                "reorder_level=? WHERE part_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, part.getPartName());
            statement.setString(2, part.getCategory());
            statement.setString(3, part.getCompatibleDevice());
            statement.setBigDecimal(4, part.getUnitPrice());
            statement.setInt(5, part.getStockQuantity());
            statement.setInt(6, part.getReorderLevel());
            statement.setInt(7, part.getPartId());

            return statement.executeUpdate() > 0;
        }
    }

    // 3. Delete a spare part
    public boolean deleteSparePart(int partId) throws SQLException {

        String sql = "DELETE FROM spare_parts WHERE part_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, partId);

            return statement.executeUpdate() > 0;
        }
    }

    // 4. Get a spare part by ID
    public SparePart getSparePartById(int partId) throws SQLException {

        String sql = "SELECT * FROM spare_parts WHERE part_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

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

        String sql = "SELECT * FROM spare_parts ORDER BY part_id DESC";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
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

        String sql = "SELECT * FROM spare_parts " +
                "WHERE stock_quantity <= reorder_level";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                parts.add(mapSparePart(resultSet));
            }
        }

        return parts;
    }

    // 7. Convert database record into SparePart object
    private SparePart mapSparePart(ResultSet resultSet) throws SQLException {

        SparePart part = new SparePart();

        part.setPartId(resultSet.getInt("part_id"));
        part.setPartCode(resultSet.getString("part_code"));
        part.setPartName(resultSet.getString("part_name"));
        part.setCategory(resultSet.getString("category"));
        part.setCompatibleDevice(resultSet.getString("compatible_device"));
        part.setUnitPrice(resultSet.getBigDecimal("unit_price"));
        part.setStockQuantity(resultSet.getInt("stock_quantity"));
        part.setReorderLevel(resultSet.getInt("reorder_level"));

        return part;
    }
}
