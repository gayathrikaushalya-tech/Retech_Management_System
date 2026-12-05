package com.retech.Controller;

import com.retech.Main;
import com.retech.Model.Customer;
import com.retech.Model.Repair;
import com.retech.Service.CustomerService;
import com.retech.Service.RepairService;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextArea;
import javafx.scene.control.cell.PropertyValueFactory;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class RepairController {

    @FXML private ComboBox<Customer> customerComboBox;

    @FXML private TextField deviceTypeField;
    @FXML private TextField brandField;
    @FXML private TextField modelField;
    @FXML private TextField serialNumberField;
    @FXML private TextField reportedFaultField;
    @FXML private TextField diagnosisField;
    @FXML private TextField technicianField;
    @FXML private TextArea technicianNotesField;
    @FXML private TextField serviceChargeField;
    @FXML private TextField repairCodeField;
    @FXML private TextField searchField;

    @FXML private DatePicker estimatedCompletionDatePicker;
    @FXML private ComboBox<String> statusComboBox;

    @FXML private TableView<Repair> repairTable;

    @FXML private TableColumn<Repair, Integer> idColumn;
    @FXML private TableColumn<Repair, String> codeColumn;
    @FXML private TableColumn<Repair, String> deviceColumn;
    @FXML private TableColumn<Repair, String> brandColumn;
    @FXML private TableColumn<Repair, String> modelColumn;
    @FXML private TableColumn<Repair, String> statusColumn;
    @FXML private TableColumn<Repair, LocalDate> receivedDateColumn;

    private final CustomerService customerService =
            new CustomerService();

    private final RepairService repairService =
            new RepairService();

    private final ObservableList<Repair> repairList =
            FXCollections.observableArrayList();

    private final ObservableList<Customer> customerList =
            FXCollections.observableArrayList();

    @FXML
    public void initialize() {

        configureTable();

        configureCustomerComboBox();

        statusComboBox.setItems(
                FXCollections.observableArrayList(
                        "Received",
                        "Diagnosing",
                        "In Progress",
                        "Ready for Collection",
                        "Collected",
                        "Cancelled"
                )
        );

        loadCustomers();
        loadRepairs();

        repairTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {

                    if (newValue != null) {
                        displayRepairDetails(newValue);
                    }
                });

        searchField.textProperty()
                .addListener((observable, oldValue, newValue) ->
                        searchRepairs());
    }

    // 1. Configure customer dropdown
    private void configureCustomerComboBox() {

        customerComboBox.setItems(customerList);

        customerComboBox.setPromptText("Select a customer");

        customerComboBox.setCellFactory(listView ->
                new ListCell<Customer>() {

                    @Override
                    protected void updateItem(
                            Customer customer, boolean empty) {

                        super.updateItem(customer, empty);

                        if (empty || customer == null) {
                            setText(null);
                        } else {
                            setText(formatCustomer(customer));
                        }
                    }
                }
        );

        customerComboBox.setButtonCell(
                new ListCell<Customer>() {

                    @Override
                    protected void updateItem(
                            Customer customer, boolean empty) {

                        super.updateItem(customer, empty);

                        if (empty || customer == null) {
                            setText(null);
                        } else {
                            setText(formatCustomer(customer));
                        }
                    }
                }
        );
    }

    // 2. Format customer dropdown display
    private String formatCustomer(Customer customer) {

        return customer.getCustomerCode()
                + " - "
                + customer.getFullName()
                + " ("
                + customer.getPhone()
                + ")";
    }

    // 3. Load registered customers
    private void loadCustomers() {

        try {

            List<Customer> customers =
                    customerService.getAllCustomers();

            customerList.setAll(customers);

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Customer Loading Error",
                    "Unable to load registered customers.\n"
                            + e.getMessage()
            );
        }
    }

    // 4. Configure repair table
    private void configureTable() {

        idColumn.setCellValueFactory(
                new PropertyValueFactory<>("repairId")
        );

        codeColumn.setCellValueFactory(
                new PropertyValueFactory<>("repairCode")
        );

        deviceColumn.setCellValueFactory(
                new PropertyValueFactory<>("deviceType")
        );

        brandColumn.setCellValueFactory(
                new PropertyValueFactory<>("brand")
        );

        modelColumn.setCellValueFactory(
                new PropertyValueFactory<>("model")
        );

        statusColumn.setCellValueFactory(
                new PropertyValueFactory<>("status")
        );

        receivedDateColumn.setCellValueFactory(
                new PropertyValueFactory<>("receivedDate")
        );
    }

    // 5. Add repair
    @FXML
    private void handleAddRepair() {

        try {

            Repair repair = readRepairForm();

            repair.setReceivedDate(LocalDate.now());
            repair.setStatus("Received");

            boolean success = repairService.addRepair(repair);

            if (success) {

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Success",
                        "Repair registered successfully."
                );

                clearFields();
                loadRepairs();

            } else {

                showAlert(
                        Alert.AlertType.ERROR,
                        "Failed",
                        "Unable to register repair."
                );
            }

        } catch (IllegalArgumentException | SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Repair Error",
                    e.getMessage()
            );
        }
    }

    // 6. Update repair
    @FXML
    private void handleUpdateRepair() {

        Repair selectedRepair =
                repairTable.getSelectionModel().getSelectedItem();

        if (selectedRepair == null) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "No Selection",
                    "Please select a repair to update."
            );

            return;
        }

        try {

            Repair updatedRepair = readRepairForm();

            updatedRepair.setRepairId(
                    selectedRepair.getRepairId()
            );

            updatedRepair.setRepairCode(
                    selectedRepair.getRepairCode()
            );

            updatedRepair.setReceivedDate(
                    selectedRepair.getReceivedDate()
            );

            boolean success =
                    repairService.updateRepair(updatedRepair);

            if (success) {

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Success",
                        "Repair updated successfully."
                );

                clearFields();
                loadRepairs();

            } else {

                showAlert(
                        Alert.AlertType.ERROR,
                        "Failed",
                        "Unable to update repair."
                );
            }

        } catch (IllegalArgumentException | SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Update Error",
                    e.getMessage()
            );
        }
    }

    // 7. Read repair form
    private Repair readRepairForm() {

        Repair repair = new Repair();

        Customer selectedCustomer =
                customerComboBox.getValue();

        if (selectedCustomer == null) {
            throw new IllegalArgumentException(
                    "Please select a customer."
            );
        }

        repair.setCustomerId(
                selectedCustomer.getCustomerId()
        );

        repair.setDeviceType(deviceTypeField.getText().trim());
        repair.setBrand(brandField.getText().trim());
        repair.setModel(modelField.getText().trim());
        repair.setSerialNumber(serialNumberField.getText().trim());
        repair.setReportedFault(reportedFaultField.getText().trim());
        repair.setDiagnosis(diagnosisField.getText().trim());
        repair.setTechnician(technicianField.getText().trim());

        repair.setTechnicianNotes(
                technicianNotesField.getText().trim()
        );

        String charge = serviceChargeField.getText().trim();

        repair.setServiceCharge(
                charge.isEmpty()
                        ? BigDecimal.ZERO
                        : new BigDecimal(charge)
        );

        repair.setEstimatedCompletionDate(
                estimatedCompletionDatePicker.getValue()
        );

        String selectedStatus = statusComboBox.getValue();

        if (selectedStatus != null) {
            repair.setStatus(selectedStatus);
        }

        return repair;
    }

    // 8. Clear fields
    @FXML
    private void handleClearFields() {
        clearFields();
    }

    private void clearFields() {

        customerComboBox.setValue(null);

        deviceTypeField.clear();
        brandField.clear();
        modelField.clear();
        serialNumberField.clear();
        reportedFaultField.clear();
        diagnosisField.clear();
        technicianField.clear();
        technicianNotesField.clear();
        serviceChargeField.clear();
        repairCodeField.clear();

        estimatedCompletionDatePicker.setValue(null);
        statusComboBox.setValue(null);

        repairTable.getSelectionModel().clearSelection();
    }

    // 9. Load repairs
    private void loadRepairs() {

        try {

            List<Repair> repairs =
                    repairService.getAllRepairs();

            repairList.setAll(repairs);
            repairTable.setItems(repairList);

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Loading Error",
                    e.getMessage()
            );
        }
    }

    // 10. Search repairs
    private void searchRepairs() {

        String keyword = searchField.getText();

        if (keyword == null || keyword.trim().isEmpty()) {

            repairTable.setItems(repairList);
            return;
        }

        String searchText = keyword.trim().toLowerCase();

        ObservableList<Repair> filteredList =
                FXCollections.observableArrayList();

        for (Repair repair : repairList) {

            if (contains(repair.getRepairCode(), searchText)
                    || contains(repair.getDeviceType(), searchText)
                    || contains(repair.getBrand(), searchText)
                    || contains(repair.getModel(), searchText)
                    || contains(repair.getStatus(), searchText)
                    || String.valueOf(repair.getRepairId())
                    .contains(searchText)) {

                filteredList.add(repair);
            }
        }

        repairTable.setItems(filteredList);
    }

    private boolean contains(String value, String keyword) {

        return value != null &&
                value.toLowerCase().contains(keyword);
    }

    // 11. Display selected repair details
    private void displayRepairDetails(Repair repair) {

        Customer selectedCustomer = customerList.stream()
                .filter(customer ->
                        customer.getCustomerId() == repair.getCustomerId())
                .findFirst()
                .orElse(null);

        customerComboBox.setValue(selectedCustomer);

        repairCodeField.setText(
                safeText(repair.getRepairCode())
        );

        deviceTypeField.setText(
                safeText(repair.getDeviceType())
        );

        brandField.setText(
                safeText(repair.getBrand())
        );

        modelField.setText(
                safeText(repair.getModel())
        );

        serialNumberField.setText(
                safeText(repair.getSerialNumber())
        );

        reportedFaultField.setText(
                safeText(repair.getReportedFault())
        );

        diagnosisField.setText(
                safeText(repair.getDiagnosis())
        );

        technicianField.setText(
                safeText(repair.getTechnician())
        );

        technicianNotesField.setText(
                safeText(repair.getTechnicianNotes())
        );

        serviceChargeField.setText(
                repair.getServiceCharge() == null
                        ? ""
                        : repair.getServiceCharge().toPlainString()
        );

        estimatedCompletionDatePicker.setValue(
                repair.getEstimatedCompletionDate()
        );

        statusComboBox.setValue(repair.getStatus());
    }

    private String safeText(String value) {
        return value == null ? "" : value;
    }

    // 12. Back to dashboard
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

    // 13. Display alert
    private void showAlert(
            Alert.AlertType type,
            String title,
            String message) {

        Alert alert = new Alert(type);

        alert.setTitle("ReTech - " + title);
        alert.setHeaderText(title);
        alert.setContentText(message);

        alert.showAndWait();
    }
}