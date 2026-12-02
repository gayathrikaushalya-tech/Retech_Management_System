package com.retech.Controller;

import com.retech.Main;
import com.retech.Service.CustomerService;
import com.retech.Service.RepairService;
import com.retech.Service.SparePartService;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;

import java.io.IOException;
import java.sql.SQLException;

public class DashboardController {

    @FXML
    private Label totalCustomersLabel;

    @FXML
    private Label totalRepairsLabel;

    @FXML
    private Label pendingRepairsLabel;

    @FXML
    private Label lowStockLabel;

    private final CustomerService customerService =
            new CustomerService();

    private final RepairService repairService =
            new RepairService();

    private final SparePartService sparePartService =
            new SparePartService();

    @FXML
    public void initialize() {
        loadDashboardStatistics();
    }

    private void loadDashboardStatistics() {

        try {

            int totalCustomers =
                    customerService.getAllCustomers().size();

            int totalRepairs =
                    repairService.getAllRepairs().size();

            int pendingRepairs = (int) repairService
                    .getAllRepairs()
                    .stream()
                    .filter(repair ->
                            !"Collected".equalsIgnoreCase(repair.getStatus())
                                    && !"Cancelled".equalsIgnoreCase(repair.getStatus()))
                    .count();

            int lowStockParts =
                    sparePartService.getLowStockParts().size();

            if (totalCustomersLabel != null) {
                totalCustomersLabel.setText(
                        String.valueOf(totalCustomers)
                );
            }

            if (totalRepairsLabel != null) {
                totalRepairsLabel.setText(
                        String.valueOf(totalRepairs)
                );
            }

            if (pendingRepairsLabel != null) {
                pendingRepairsLabel.setText(
                        String.valueOf(pendingRepairs)
                );
            }

            if (lowStockLabel != null) {
                lowStockLabel.setText(
                        String.valueOf(lowStockParts)
                );
            }

        } catch (SQLException e) {

            showError(
                    "Unable to load dashboard statistics.\n" +
                            e.getMessage()
            );
        }
    }

    @FXML
    private void openCustomerManagement() {
        navigate(Main::showCustomerManagement);
    }

    @FXML
    private void openRepairManagement() {
        navigate(Main::showRepairManagement);
    }

    @FXML
    private void openSparePartManagement() {
        navigate(Main::showSparePartManagement);
    }

    @FXML
    private void openRepairPartsAllocation() {
        navigate(Main::showRepairPartsAllocation);
    }

    @FXML
    private void openInvoiceManagement() {
        navigate(Main::showInvoiceManagement);
    }

    @FXML
    private void openPaymentManagement() {
        navigate(Main::showPaymentManagement);
    }

    @FXML
    private void openRepairHistory() {
        navigate(Main::showRepairHistory);
    }

    @FXML
    private void openReports() {
        navigate(Main::showReports);
    }

    private void navigate(PageAction action) {

        try {
            action.execute();

        } catch (IOException e) {

            showError(
                    "Unable to open the selected page.\n" +
                            e.getMessage()
            );
        }
    }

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
