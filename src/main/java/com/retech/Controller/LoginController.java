package com.retech.Controller;

import com.retech.Main;
import com.retech.Model.User;
import com.retech.Service.UserService;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    private final UserService userService = new UserService();

    // 1. Handle login
    @FXML
    private void handleLogin() {

        if (usernameField == null || passwordField == null) {
            showAlert(
                    Alert.AlertType.ERROR,
                    "Login Error",
                    "Login form could not be loaded correctly."
            );
            return;
        }

        String username = usernameField.getText() == null
                ? ""
                : usernameField.getText().trim();

        String password = passwordField.getText() == null
                ? ""
                : passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Login",
                    "Please enter your username and password."
            );

            return;
        }

        try {

            User user = userService.login(username, password);

            if (user != null) {

                Main.showDashboard();

            } else {

                showAlert(
                        Alert.AlertType.ERROR,
                        "Login Failed",
                        "Incorrect username or password."
                );
            }

        } catch (Exception e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Login Error",
                    "Unable to log in. Please check your database connection."
            );

            e.printStackTrace();
        }
    }

    // 2. Clear login fields
    @FXML
    private void handleClear() {

        if (usernameField != null) {
            usernameField.clear();
        }

        if (passwordField != null) {
            passwordField.clear();
        }

        if (usernameField != null) {
            usernameField.requestFocus();
        }
    }

    // 3. Display alert
    private void showAlert(
            Alert.AlertType type,
            String title,
            String message) {

        Alert alert = new Alert(type);

        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }
}