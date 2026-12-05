package com.retech.Util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnection {

    private static final String CONFIG_FILE = "db.properties";

    public static Connection getConnection() throws SQLException {

        Properties properties = new Properties();

        try (InputStream input = DBConnection.class
                .getClassLoader()
                .getResourceAsStream(CONFIG_FILE)) {

            if (input == null) {
                throw new SQLException(
                        "Database configuration file not found: "
                                + CONFIG_FILE
                );
            }

            properties.load(input);

        } catch (IOException e) {
            throw new SQLException(
                    "Unable to load database configuration.",
                    e
            );
        }

        String url = properties.getProperty("db.url");
        String username = properties.getProperty("db.username");
        String password = properties.getProperty("db.password", "");

        if (url == null || url.isBlank()
                || username == null || username.isBlank()) {
            throw new SQLException(
                    "Database URL or username is missing in db.properties."
            );
        }

        return DriverManager.getConnection(
                url.trim(),
                username.trim(),
                password
        );
    }
}
