package com.retech.DAO;

import com.retech.Model.User;
import com.retech.Util.DBConnection;

import java.sql.*;

public class UserDAO {

    // 1. Find user by username
    public User getUserByUsername(String username) throws SQLException {

        String sql = "SELECT * FROM users WHERE username=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    User user = new User();

                    user.setUserId(resultSet.getInt("user_id"));
                    user.setUsername(resultSet.getString("username"));
                    user.setPasswordHash(
                            resultSet.getString("password_hash"));

                    return user;
                }
            }
        }

        return null;
    }

    // 2. Register a new user
    public boolean saveUser(User user) throws SQLException {

        String sql = "INSERT INTO users (username, password_hash) " +
                "VALUES (?, ?)";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, user.getUsername());
            statement.setString(2, user.getPasswordHash());

            return statement.executeUpdate() > 0;
        }
    }

    // 3. Check whether username already exists
    public boolean usernameExists(String username) throws SQLException {

        String sql = "SELECT COUNT(*) FROM users WHERE username=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getInt(1) > 0;
                }
            }
        }

        return false;
    }
}
