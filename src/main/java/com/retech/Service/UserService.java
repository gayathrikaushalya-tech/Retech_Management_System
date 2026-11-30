package com.retech.Service;

import com.retech.DAO.UserDAO;
import com.retech.Model.User;

import org.mindrot.jbcrypt.BCrypt;

import java.sql.SQLException;

public class UserService {

    private final UserDAO userDAO = new UserDAO();

    // 1. User login
    public User login(String username, String password)
            throws SQLException {

        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Username is required.");
        }

        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException(
                    "Password is required.");
        }

        User user = userDAO.getUserByUsername(username.trim());

        if (user == null) {
            return null;
        }

        boolean passwordMatches = BCrypt.checkpw(
                password,
                user.getPasswordHash()
        );

        return passwordMatches ? user : null;
    }

    // 2. Register a new user
    public boolean registerUser(String username, String password)
            throws SQLException {

        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Username is required.");
        }

        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters.");
        }

        String cleanUsername = username.trim();

        if (userDAO.usernameExists(cleanUsername)) {
            throw new IllegalArgumentException(
                    "Username already exists.");
        }

        String hashedPassword = BCrypt.hashpw(
                password,
                BCrypt.gensalt(12)
        );

        User user = new User();

        user.setUsername(cleanUsername);
        user.setPasswordHash(hashedPassword);

        return userDAO.saveUser(user);
    }
}
