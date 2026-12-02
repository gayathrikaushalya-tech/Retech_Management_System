package com.retech.Util;

import com.retech.Service.UserService;

public class AdminSetup {

    public static void main(String[] args) {

        UserService userService = new UserService();

        try {
            userService.registerUser("admin", "Admin@123");

            System.out.println("Admin account created successfully!");
            System.out.println("Username: admin");
            System.out.println("Password: Admin@123");

        } catch (Exception e) {
            System.out.println("Unable to create admin account.");
            e.printStackTrace();
        }
    }
}
