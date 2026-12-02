package com.retech.Controller;

import com.retech.Main;
import com.retech.Model.Repair;
import com.retech.Service.RepairService;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;

public class RepairHistoryController {

    @FXML private TextField searchField;

    @FXML private TableView<Repair> repairHistoryTable;

    @FXML private TableColumn<Repair, Integer> repairIdColumn;
    @FXML private TableColumn<Repair, String> repairCodeColumn;
    @FXML private TableColumn<Repair, Integer> customerIdColumn;
    @FXML private TableColumn<Repair, String> deviceTypeColumn;
    @FXML private TableColumn<Repair, String> brandColumn;
    @FXML private TableColumn<Repair, String> modelColumn;
    @FXML private TableColumn<Repair, String> technicianColumn;
    @FXML private TableColumn<Repair, String> statusColumn;
    @FXML private TableColumn<Repair, LocalDate> receivedDateColumn;

    @FXML private Label repairDetailsLabel;

    private final RepairService repairService =
            new RepairService();

    private final ObservableList<Repair> repairList =
            FXCollections.observableArrayList();

    private final ObservableList<Repair> filteredRepairList =
            FXCollections.observableArrayList();

    @FXML
    public void initialize() {

        repairIdColumn.setCellValueFactory(
                new PropertyValueFactory<>("repairId"));

        repairCodeColumn.setCellValueFactory(
                new PropertyValueFactory<>("repairCode"));

        customerIdColumn.setCellValueFactory(
                new PropertyValueFactory<>("customerId"));

        deviceTypeColumn.setCellValueFactory(
                new PropertyValueFactory<>("deviceType"));

        brandColumn.setCellValueFactory(
                new PropertyValueFactory<>("brand"));

        modelColumn.setCellValueFactory(
                new PropertyValueFactory<>("model"));

        technicianColumn.setCellValueFactory(
                new PropertyValueFactory<>("technician"));

        statusColumn.setCellValueFactory(
                new PropertyValueFactory<>("status"));

        receivedDateColumn.setCellValueFactory(
                new PropertyValueFactory<>("receivedDate"));

        repairHistoryTable.setItems(filteredRepairList);

        searchField.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        searchRepairs(newValue)
        );

        repairHistoryTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {

                    if (newValue != null) {
                        displayRepairDetails(newValue);
                    } else {
                        repairDetailsLabel.setText(
                                "Select a repair record to view details."
                        );
                    }
                });

        loadRepairHistory();
    }

    private void loadRepairHistory() {

        try {

            repairList.setAll(
                    repairService.getAllRepairs()
            );

            searchRepairs(searchField.getText());

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Unable to load repair history: " + e.getMessage()
            );
        }
    }

    private void searchRepairs(String keyword) {

        String search = keyword == null
                ? ""
                : keyword.trim().toLowerCase();

        if (search.isEmpty()) {

            filteredRepairList.setAll(repairList);

        } else {

            filteredRepairList.setAll(
                    repairList.stream()
                            .filter(repair ->

                                    String.valueOf(repair.getRepairId())
                                            .contains(search)

                                            || String.valueOf(repair.getCustomerId())
                                            .contains(search)

                                            || safeText(repair.getRepairCode())
                                            .toLowerCase().contains(search)

                                            || safeText(repair.getDeviceType())
                                            .toLowerCase().contains(search)

                                            || safeText(repair.getBrand())
                                            .toLowerCase().contains(search)

                                            || safeText(repair.getModel())
                                            .toLowerCase().contains(search)

                                            || safeText(repair.getTechnician())
                                            .toLowerCase().contains(search)

                                            || safeText(repair.getStatus())
                                            .toLowerCase().contains(search)

                            )
                            .toList()
            );
        }

        repairHistoryTable.getSelectionModel().clearSelection();

        repairDetailsLabel.setText(
                "Select a repair record to view details."
        );
    }

    private void displayRepairDetails(Repair repair) {

        String details =
                "Repair Code: " + safeText(repair.getRepairCode()) + "\n"
                        + "Customer ID: " + repair.getCustomerId() + "\n"
                        + "Device Type: " + safeText(repair.getDeviceType()) + "\n"
                        + "Brand: " + safeText(repair.getBrand()) + "\n"
                        + "Model: " + safeText(repair.getModel()) + "\n"
                        + "Serial Number: " + safeText(repair.getSerialNumber()) + "\n"
                        + "Reported Fault: " + safeText(repair.getReportedFault()) + "\n"
                        + "Diagnosis: " + safeText(repair.getDiagnosis()) + "\n"
                        + "Technician: " + safeText(repair.getTechnician()) + "\n"
                        + "Technician Notes: " + safeText(repair.getTechnicianNotes()) + "\n"
                        + "Service Charge: " + repair.getServiceCharge() + "\n"
                        + "Status: " + safeText(repair.getStatus()) + "\n"
                        + "Received Date: " + repair.getReceivedDate() + "\n"
                        + "Estimated Completion: " + repair.getEstimatedCompletionDate();

        repairDetailsLabel.setText(details);
    }

    @FXML
    private void handleRefresh() {

        searchField.clear();

        repairHistoryTable.getSelectionModel().clearSelection();

        repairDetailsLabel.setText(
                "Select a repair record to view details."
        );

        loadRepairHistory();
    }

    @FXML
    private void handleBackToDashboard() {

        try {

            Main.showDashboard();

        } catch (IOException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Unable to return to the dashboard: " + e.getMessage()
            );
        }
    }

    private String safeText(String value) {

        return value == null ? "" : value;
    }

    private void showAlert(
            Alert.AlertType type,
            String message) {

        Alert alert = new Alert(type);

        alert.setTitle("ReTech - Repair History");
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }
}
