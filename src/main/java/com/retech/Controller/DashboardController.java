package com.retech.Controller;

import com.retech.Main;
import com.retech.Model.Repair;
import com.retech.Service.CustomerService;
import com.retech.Service.RepairService;
import com.retech.Service.SparePartService;
import com.retech.Service.PaymentService;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

public class DashboardController {

    @FXML
    private Label totalCustomersLabel;

    @FXML
    private Label totalRepairsLabel;

    @FXML
    private Label pendingRepairsLabel;

    @FXML
    private Label lowStockLabel;

    @FXML
    private Label readyRepairsLabel;

    @FXML
    private Label dailyRevenueLabel;

    @FXML
    private ListView<String> recentRepairsListView;

    private final CustomerService customerService =
            new CustomerService();

    private final RepairService repairService =
            new RepairService();

    private final SparePartService sparePartService =
            new SparePartService();

    private final PaymentService paymentService =
            new PaymentService();

    @FXML
    public void initialize() {
        loadDashboardStatistics();
    }

    // 1. Load dashboard statistics
    private void loadDashboardStatistics() {

        try {

            int totalCustomers =
                    customerService.getAllCustomers().size();

            List<Repair> repairs =
                    repairService.getAllRepairs();

            int totalRepairs = repairs.size();

            int pendingRepairs = (int) repairs.stream()
                    .filter(repair ->
                            !"Collected".equalsIgnoreCase(repair.getStatus())
                                    && !"Cancelled".equalsIgnoreCase(repair.getStatus()))
                    .count();

            int lowStockParts =
                    sparePartService.getLowStockParts().size();

            int readyRepairs =
                    repairService.getReadyForCollectionCount();

            BigDecimal dailyRevenue =
                    paymentService.getDailyRevenue();

            List<Repair> recentRepairs =
                    repairService.getRecentRepairs();

            if (totalCustomersLabel != null) {
                totalCustomersLabel.setText(
                        String.valueOf(totalCustomers));
            }

            if (totalRepairsLabel != null) {
                totalRepairsLabel.setText(
                        String.valueOf(totalRepairs));
            }

            if (pendingRepairsLabel != null) {
                pendingRepairsLabel.setText(
                        String.valueOf(pendingRepairs));
            }

            if (lowStockLabel != null) {
                lowStockLabel.setText(
                        String.valueOf(lowStockParts));
            }

            if (readyRepairsLabel != null) {
                readyRepairsLabel.setText(
                        String.valueOf(readyRepairs));
            }

            if (dailyRevenueLabel != null) {
                if (dailyRevenue == null) {
                    dailyRevenue = BigDecimal.ZERO;
                }

                dailyRevenueLabel.setText(
                        String.format(
                                Locale.US,
                                "LKR %,.2f",
                                dailyRevenue
                        )
                );
            }

            if (recentRepairsListView != null) {

                var recentRepairItems =
                        FXCollections.<String>observableArrayList();

                for (Repair repair : recentRepairs) {

                    String repairDetails =
                            repair.getRepairCode()
                                    + " | "
                                    + repair.getDeviceType()
                                    + " "
                                    + repair.getBrand()
                                    + " "
                                    + repair.getModel()
                                    + " | "
                                    + repair.getStatus();

                    recentRepairItems.add(repairDetails);
                }

                recentRepairsListView.setItems(recentRepairItems);
            }

        } catch (SQLException e) {

            showError(
                    "Unable to load dashboard statistics.\n" +
                            e.getMessage());
        }
    }

    // 2. Open customer management
    @FXML
    private void openCustomerManagement() {
        navigate(Main::showCustomerManagement);
    }

    // 3. Open repair management
    @FXML
    private void openRepairManagement() {
        navigate(Main::showRepairManagement);
    }

    // 4. Open spare part management
    @FXML
    private void openSparePartManagement() {
        navigate(Main::showSparePartManagement);
    }

    // 5. Open repair parts allocation
    @FXML
    private void openRepairPartsAllocation() {
        navigate(Main::showRepairPartsAllocation);
    }

    // 6. Open invoice management
    @FXML
    private void openInvoiceManagement() {
        navigate(Main::showInvoiceManagement);
    }

    // 7. Open payment management
    @FXML
    private void openPaymentManagement() {
        navigate(Main::showPaymentManagement);
    }

    // 8. Open repair history
    @FXML
    private void openRepairHistory() {
        navigate(Main::showRepairHistory);
    }

    // 9. Open reports
    @FXML
    private void openReports() {
        navigate(Main::showReports);
    }

    // 10. Logout
    @FXML
    private void handleLogout() {

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("ReTech - Logout");
        alert.setHeaderText("Confirm Logout");
        alert.setContentText("Are you sure you want to log out?");

        var result = alert.showAndWait();

        if (result.isPresent()
                && result.get() == javafx.scene.control.ButtonType.OK) {

            try {
                Main.showLoginPage();

            } catch (IOException e) {
                Alert errorAlert = new Alert(Alert.AlertType.ERROR);
                errorAlert.setTitle("Logout Error");
                errorAlert.setHeaderText("Unable to Logout");
                errorAlert.setContentText(
                        "Unable to return to the login page: " + e.getMessage()
                );
                errorAlert.showAndWait();
            }
        }
    }

    // 11. Navigation helper
    private void navigate(PageAction action) {

        try {
            action.execute();

        } catch (IOException e) {

            e.printStackTrace();

            showError(
                    "Unable to open the selected page.\n" +
                            e.getMessage());
        }
    }

    // 12. Display error
    private void showError(String message) {

        Alert alert = new Alert(Alert.AlertType.ERROR);

        alert.setTitle("ReTech - Error");
        alert.setHeaderText("Operation Failed");
        alert.setContentText(message);

        alert.showAndWait();
    }

    @FunctionalInterface
    private interface PageAction {
        void execute() throws IOException;
    }
}