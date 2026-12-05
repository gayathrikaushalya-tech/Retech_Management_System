package com.retech.Controller;

import com.retech.Main;
import com.retech.Model.RepairPartAllocation;
import com.retech.Service.RepairPartAllocationService;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;

public class RepairPartAllocationController {

    @FXML private TextField repairIdField;
    @FXML private TextField partIdField;
    @FXML private TextField quantityField;

    @FXML private TableView<RepairPartAllocation> allocationTable;

    @FXML private TableColumn<RepairPartAllocation, String> allocationIdColumn;
    @FXML private TableColumn<RepairPartAllocation, String> repairIdColumn;
    @FXML private TableColumn<RepairPartAllocation, String> partIdColumn;
    @FXML private TableColumn<RepairPartAllocation, String> quantityColumn;
    @FXML private TableColumn<RepairPartAllocation, String> unitPriceColumn;
    @FXML private TableColumn<RepairPartAllocation, String> lineTotalColumn;

    @FXML private Label partsTotalLabel;

    private final RepairPartAllocationService allocationService =
            new RepairPartAllocationService();

    private final ObservableList<RepairPartAllocation> allocationList =
            FXCollections.observableArrayList();

    // 1. Initialize table
    @FXML
    public void initialize() {

        allocationIdColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(
                                data.getValue().getAllocationId()
                        )
                ));

        repairIdColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(
                                data.getValue().getRepairId()
                        )
                ));

        partIdColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(
                                data.getValue().getPartId()
                        )
                ));

        quantityColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(
                                data.getValue().getQuantity()
                        )
                ));

        unitPriceColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        formatAmount(
                                data.getValue().getRecordedUnitPrice()
                        )
                ));

        lineTotalColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        formatAmount(
                                data.getValue().getLineTotal()
                        )
                ));

        allocationTable.setItems(allocationList);

        partsTotalLabel.setText("Parts Total: 0.00");
    }

    // 2. Allocate a spare part
    @FXML
    private void handleAllocatePart() {

        try {

            int repairId = Integer.parseInt(
                    repairIdField.getText().trim()
            );

            int partId = Integer.parseInt(
                    partIdField.getText().trim()
            );

            int quantity = Integer.parseInt(
                    quantityField.getText().trim()
            );

            RepairPartAllocation allocation =
                    new RepairPartAllocation();

            allocation.setRepairId(repairId);
            allocation.setPartId(partId);
            allocation.setQuantity(quantity);

            boolean success =
                    allocationService.allocatePart(allocation);

            if (success) {

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Success",
                        "Spare part allocated successfully. " +
                                "Stock has been updated."
                );

                quantityField.clear();
                partIdField.clear();

                loadAllocations();

            } else {

                showAlert(
                        Alert.AlertType.ERROR,
                        "Allocation Failed",
                        "Unable to allocate the spare part."
                );
            }

        } catch (NumberFormatException e) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Invalid Input",
                    "Please enter valid numeric values for " +
                            "Repair ID, Part ID and Quantity."
            );

        } catch (IllegalArgumentException e) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Validation Error",
                    e.getMessage()
            );

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Database Error",
                    e.getMessage()
            );
        }
    }

    // 3. Load allocations
    @FXML
    private void handleLoadAllocations() {

        loadAllocations();
    }

    private void loadAllocations() {

        try {

            int repairId = Integer.parseInt(
                    repairIdField.getText().trim()
            );

            // Retrieve active allocations
            allocationList.setAll(
                    allocationService.getAllocationsByRepairId(repairId)
            );

            // Calculate active parts total
            BigDecimal total =
                    allocationService.getPartsTotal(repairId);

            partsTotalLabel.setText(
                    "Parts Total: " + formatAmount(total)
            );

        } catch (NumberFormatException e) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Invalid Repair ID",
                    "Please enter a valid Repair ID."
            );

        } catch (IllegalArgumentException e) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Validation Error",
                    e.getMessage()
            );

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Database Error",
                    e.getMessage()
            );
        }
    }

    // 4. Remove allocation and restore stock
    @FXML
    private void handleRemoveAllocation() {

        RepairPartAllocation selected =
                allocationTable.getSelectionModel().getSelectedItem();

        if (selected == null) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "No Selection",
                    "Please select an allocation from the table."
            );

            return;
        }

        try {

            boolean success =
                    allocationService.removeAllocation(
                            selected.getAllocationId()
                    );

            if (success) {

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Success",
                        "Allocation removed and stock restored successfully."
                );

                loadAllocations();

            } else {

                showAlert(
                        Alert.AlertType.WARNING,
                        "Operation Failed",
                        "The selected allocation could not be found."
                );
            }

        } catch (IllegalArgumentException e) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Validation Error",
                    e.getMessage()
            );

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Database Error",
                    e.getMessage()
            );
        }
    }

    // 5. Clear fields
    @FXML
    private void handleClearFields() {

        repairIdField.clear();
        partIdField.clear();
        quantityField.clear();

        allocationList.clear();

        partsTotalLabel.setText("Parts Total: 0.00");
    }

    // 6. Return to dashboard
    @FXML
    private void handleBackToDashboard() {

        try {

            Main.showDashboard();

        } catch (IOException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Navigation Error",
                    e.getMessage()
            );
        }
    }

    // 7. Format monetary values safely
    private String formatAmount(BigDecimal amount) {

        if (amount == null) {
            return "0.00";
        }

        return amount.setScale(
                2,
                java.math.RoundingMode.HALF_UP
        ).toPlainString();
    }

    // 8. Display alert
    private void showAlert(
            Alert.AlertType type,
            String title,
            String message
    ) {

        Alert alert = new Alert(type);

        alert.setTitle("ReTech - Repair Parts Allocation");
        alert.setHeaderText(title);
        alert.setContentText(message);

        alert.showAndWait();
    }
}
