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

    @FXML
    public void initialize() {

        allocationIdColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(data.getValue().getAllocationId())
                ));

        repairIdColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(data.getValue().getRepairId())
                ));

        partIdColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(data.getValue().getPartId())
                ));

        quantityColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(data.getValue().getQuantity())
                ));

        unitPriceColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getRecordedUnitPrice().toString()
                ));

        lineTotalColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getLineTotal().toString()
                ));

        allocationTable.setItems(allocationList);
    }

    @FXML
    private void handleAllocatePart() {

        try {

            int repairId = Integer.parseInt(repairIdField.getText().trim());
            int partId = Integer.parseInt(partIdField.getText().trim());
            int quantity = Integer.parseInt(quantityField.getText().trim());

            RepairPartAllocation allocation = new RepairPartAllocation();

            allocation.setRepairId(repairId);
            allocation.setPartId(partId);
            allocation.setQuantity(quantity);

            boolean success = allocationService.allocatePart(allocation);

            if (success) {

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Success",
                        "Spare part allocated successfully. Stock has been updated."
                );

                loadAllocations();

                quantityField.clear();
                partIdField.clear();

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
                    "Please enter valid numeric values for Repair ID, Part ID and Quantity."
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

    @FXML
    private void handleLoadAllocations() {

        loadAllocations();
    }

    private void loadAllocations() {

        try {

            int repairId = Integer.parseInt(repairIdField.getText().trim());

            allocationList.setAll(
                    allocationService.getAllocationsByRepairId(repairId)
            );

            BigDecimal total =
                    allocationService.getPartsTotal(repairId);

            partsTotalLabel.setText("Parts Total: " + total.toPlainString());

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
                        Alert.AlertType.ERROR,
                        "Operation Failed",
                        "Unable to remove the selected allocation."
                );
            }

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Database Error",
                    e.getMessage()
            );
        }
    }

    @FXML
    private void handleClearFields() {

        repairIdField.clear();
        partIdField.clear();
        quantityField.clear();

        allocationList.clear();

        partsTotalLabel.setText("Parts Total: 0.00");
    }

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
