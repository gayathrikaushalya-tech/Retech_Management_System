package com.retech;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class Main extends Application {

    private static Stage primaryStage;

    private static final String CSS_PATH = "/View/app.css";

    @Override
    public void start(Stage stage) throws IOException {

        primaryStage = stage;

        primaryStage.setTitle(
                "ReTech - Repair & Service Center Management System"
        );

        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(600);

        showLoginPage();

        primaryStage.show();
    }

    public static void showLoginPage() throws IOException {
        loadPage("/View/login_page.fxml", "ReTech - Login");
    }

    public static void showDashboard() throws IOException {
        loadPage("/View/dashboard.fxml", "ReTech - Dashboard");
    }

    public static void showCustomerManagement() throws IOException {
        loadPage("/View/customer.fxml", "Customer Management");
    }

    public static void showRepairManagement() throws IOException {
        loadPage("/View/repair.fxml", "Repair Management");
    }

    public static void showSparePartManagement() throws IOException {
        loadPage("/View/spare_part.fxml", "Spare Parts Management");
    }

    public static void showRepairPartsAllocation() throws IOException {
        loadPage(
                "/View/repair_part_allocation.fxml",
                "Repair Parts Allocation"
        );
    }

    // Combined Invoice and Payment Management
    public static void showInvoiceManagement() throws IOException {
        loadPage(
                "/View/invoice_payment.fxml",
                "Invoice & Payment Management"
        );
    }

    // Keep the old navigation method for compatibility
    public static void showPaymentManagement() throws IOException {
        showInvoiceManagement();
    }

    public static void showRepairHistory() throws IOException {
        loadPage("/View/repair_history.fxml", "Repair History");
    }

    public static void showReports() throws IOException {
        loadPage("/View/reports.fxml", "Reports & Analytics");
    }

    private static void loadPage(String fxmlPath, String title)
            throws IOException {

        if (primaryStage == null) {
            throw new IllegalStateException(
                    "Application window has not been initialized."
            );
        }

        URL resource = Main.class.getResource(fxmlPath);

        if (resource == null) {
            throw new IOException(
                    "FXML file not found: " + fxmlPath
            );
        }

        FXMLLoader loader = new FXMLLoader(resource);
        Parent root = loader.load();

        Scene scene = new Scene(root);

        // Load the common application stylesheet
        URL cssResource = Main.class.getResource(CSS_PATH);

        if (cssResource == null) {
            throw new IOException(
                    "CSS stylesheet not found: " + CSS_PATH
            );
        }

        scene.getStylesheets().add(
                cssResource.toExternalForm()
        );

        primaryStage.setScene(scene);
        primaryStage.setTitle(title);
        primaryStage.centerOnScreen();
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}