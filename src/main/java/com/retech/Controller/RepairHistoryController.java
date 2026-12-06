package com.retech.Controller;

import com.retech.Main;
import com.retech.Model.Repair;
import com.retech.Service.RepairService;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

public class RepairHistoryController {

    @FXML private TextField searchField;

    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;

    @FXML private ComboBox<String> statusFilterComboBox;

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

        statusFilterComboBox.setItems(
                FXCollections.observableArrayList("All Statuses")
        );

        statusFilterComboBox.setValue("All Statuses");

        searchField.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        applyFilters()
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

            loadStatusOptions();

            applyFilters();

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Unable to load repair history: " + e.getMessage()
            );
        }
    }

    private void loadStatusOptions() {

        String selectedStatus =
                statusFilterComboBox.getValue();

        Set<String> statuses = new LinkedHashSet<>();

        statuses.add("All Statuses");

        for (Repair repair : repairList) {

            String status = repair.getStatus();

            if (status != null && !status.isBlank()) {
                statuses.add(status);
            }
        }

        statusFilterComboBox.setItems(
                FXCollections.observableArrayList(statuses)
        );

        if (selectedStatus != null &&
                statuses.contains(selectedStatus)) {

            statusFilterComboBox.setValue(selectedStatus);

        } else {

            statusFilterComboBox.setValue("All Statuses");
        }
    }

    @FXML
    private void handleApplyFilters() {

        LocalDate startDate = startDatePicker.getValue();
        LocalDate endDate = endDatePicker.getValue();

        if (startDate != null &&
                endDate != null &&
                startDate.isAfter(endDate)) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Start date cannot be later than end date."
            );

            return;
        }

        applyFilters();
    }

    private void applyFilters() {

        LocalDate startDate = startDatePicker.getValue();
        LocalDate endDate = endDatePicker.getValue();

        String selectedStatus =
                statusFilterComboBox.getValue();

        String search = searchField.getText() == null
                ? ""
                : searchField.getText().trim().toLowerCase();

        filteredRepairList.setAll(
                repairList.stream()
                        .filter(repair -> {

                            // Search filter
                            boolean matchesSearch =
                                    search.isEmpty()
                                            || String.valueOf(repair.getRepairId())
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
                                            .toLowerCase().contains(search);

                            // Date filter
                            LocalDate receivedDate =
                                    repair.getReceivedDate();

                            boolean matchesStartDate =
                                    startDate == null
                                            || (receivedDate != null
                                            && !receivedDate.isBefore(startDate));

                            boolean matchesEndDate =
                                    endDate == null
                                            || (receivedDate != null
                                            && !receivedDate.isAfter(endDate));

                            // Status filter
                            boolean matchesStatus =
                                    selectedStatus == null
                                            || selectedStatus.equals("All Statuses")
                                            || selectedStatus.equals(repair.getStatus());

                            return matchesSearch
                                    && matchesStartDate
                                    && matchesEndDate
                                    && matchesStatus;
                        })
                        .toList()
        );

        repairHistoryTable.getSelectionModel().clearSelection();

        repairDetailsLabel.setText(
                "Select a repair record to view details."
        );
    }

    @FXML
    private void handleClearFilters() {

        startDatePicker.setValue(null);
        endDatePicker.setValue(null);

        statusFilterComboBox.setValue("All Statuses");

        searchField.clear();

        applyFilters();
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

        handleClearFilters();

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
