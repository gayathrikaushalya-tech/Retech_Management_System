package com.retech.Util;

import java.sql.Connection;
import java.sql.SQLException;

public class DBConnectionTest {

    public static void main(String[] args) {

        try (Connection connection =
                     DBConnection.getConnection()) {

            if (connection != null) {
                System.out.println(
                        "Database Connected Successfully!"
                );
            }

        } catch (SQLException e) {

            System.out.println(
                    "Database Connection Failed!"
            );

            e.printStackTrace();
        }
    }
}