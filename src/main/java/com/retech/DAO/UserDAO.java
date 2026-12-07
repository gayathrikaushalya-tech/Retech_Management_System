package com.retech.DAO;

import com.retech.Model.User;
import com.retech.Util.DBConnection;

import java.sql.*;

public class UserDAO {

    // 1. Find user by username
    public User getUserByUsername(String username)
            throws SQLException {

        validateUsername(username);

        String sql =
                "SELECT user_id, username, password_hash " +
                        "FROM users WHERE username=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, username.trim());

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    User user = new User();

                    user.setUserId(resultSet.getInt("user_id"));
                    user.setUsername(
                            resultSet.getString("username"));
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

        if (user == null) {
            throw new IllegalArgumentException(
                    "User information is required.");
        }

        validateUsername(user.getUsername());

        String passwordHash = user.getPasswordHash();

        if (passwordHash == null ||
                passwordHash.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Password hash is required.");
        }

        String sql =
                "INSERT INTO users (username, password_hash) " +
                        "VALUES (?, ?)";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, user.getUsername().trim());
            statement.setString(2, passwordHash.trim());

            return statement.executeUpdate() == 1;
        }
    }

    // 3. Check whether username already exists
    public boolean usernameExists(String username)
            throws SQLException {

        validateUsername(username);

        String sql =
                "SELECT 1 FROM users WHERE username=? LIMIT 1";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, username.trim());

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    // 4. Validate username
    private void validateUsername(String username) {

        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Username is required.");
        }

        if (username.trim().length() > 50) {
            throw new IllegalArgumentException(
                    "Username cannot exceed 50 characters.");
        }
    }
}
