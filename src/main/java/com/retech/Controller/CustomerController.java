package com.retech.Controller;

import com.retech.Main;
import com.retech.Model.Customer;
import com.retech.Service.CustomerService;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class CustomerController {

    @FXML
    private TextField customerCodeField;

    @FXML
    private TextField fullNameField;

    @FXML
    private TextField emailField;

    @FXML
    private TextField phoneField;

    @FXML
    private TextField addressField;

    @FXML
    private TextField searchField;

    @FXML
    private TableView<Customer> customerTable;

    @FXML
    private TableColumn<Customer, Integer> idColumn;

    @FXML
    private TableColumn<Customer, String> codeColumn;

    @FXML
    private TableColumn<Customer, String> nameColumn;

    @FXML
    private TableColumn<Customer, String> emailColumn;

    @FXML
    private TableColumn<Customer, String> phoneColumn;

    @FXML
    private TableColumn<Customer, String> addressColumn;

    private final CustomerService customerService =
            new CustomerService();

    // Stores the complete customer list
    private final ObservableList<Customer> customerList =
            FXCollections.observableArrayList();

    @FXML
    public void initialize() {

        configureTable();

        customerTable.setItems(customerList);

        loadCustomers();

        customerTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {

                    if (newValue != null) {
                        displayCustomerDetails(newValue);
                    }
                });

        searchField.textProperty()
                .addListener((observable, oldValue, newValue) ->
                        searchCustomers());
    }

    // Configure table columns
    private void configureTable() {

        idColumn.setCellValueFactory(
                new PropertyValueFactory<>("customerId")
        );

        codeColumn.setCellValueFactory(
                new PropertyValueFactory<>("customerCode")
        );

        nameColumn.setCellValueFactory(
                new PropertyValueFactory<>("fullName")
        );

        emailColumn.setCellValueFactory(
                new PropertyValueFactory<>("email")
        );

        phoneColumn.setCellValueFactory(
                new PropertyValueFactory<>("phone")
        );

        addressColumn.setCellValueFactory(
                new PropertyValueFactory<>("address")
        );
    }

    // Add customer
    @FXML
    private void handleAddCustomer() {

        try {

            Customer customer = new Customer();

            customer.setFullName(fullNameField.getText().trim());
            customer.setEmail(emailField.getText().trim());
            customer.setPhone(phoneField.getText().trim());
            customer.setAddress(addressField.getText().trim());

            boolean success =
                    customerService.addCustomer(customer);

            if (success) {

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Success",
                        "Customer added successfully."
                );

                clearFields();
                loadCustomers();

            } else {

                showAlert(
                        Alert.AlertType.ERROR,
                        "Failed",
                        "Unable to add customer."
                );
            }

        } catch (IllegalArgumentException | SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Customer Error",
                    e.getMessage()
            );
        }
    }

    // Update customer
    @FXML
    private void handleUpdateCustomer() {

        Customer selectedCustomer =
                customerTable.getSelectionModel().getSelectedItem();

        if (selectedCustomer == null) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "No Selection",
                    "Please select a customer to update."
            );

            return;
        }

        try {

            selectedCustomer.setFullName(fullNameField.getText().trim());
            selectedCustomer.setEmail(emailField.getText().trim());
            selectedCustomer.setPhone(phoneField.getText().trim());
            selectedCustomer.setAddress(addressField.getText().trim());

            boolean success =
                    customerService.updateCustomer(selectedCustomer);

            if (success) {

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Success",
                        "Customer updated successfully."
                );

                clearFields();
                loadCustomers();

            } else {

                showAlert(
                        Alert.AlertType.ERROR,
                        "Failed",
                        "Unable to update customer."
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

    // Delete customer
    @FXML
    private void handleDeleteCustomer() {

        Customer selectedCustomer =
                customerTable.getSelectionModel().getSelectedItem();

        if (selectedCustomer == null) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "No Selection",
                    "Please select a customer to delete."
            );

            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);

        confirmation.setTitle("Confirm Delete");
        confirmation.setHeaderText("Delete Customer");

        confirmation.setContentText(
                "Are you sure you want to delete " +
                        selectedCustomer.getFullName() + "?"
        );

        Optional<ButtonType> result = confirmation.showAndWait();

        if (result.isEmpty() ||
                result.get() != ButtonType.OK) {
            return;
        }

        try {

            boolean success =
                    customerService.deleteCustomer(
                            selectedCustomer.getCustomerId()
                    );

            if (success) {

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Success",
                        "Customer deleted successfully."
                );

                clearFields();
                loadCustomers();

            } else {

                showAlert(
                        Alert.AlertType.ERROR,
                        "Failed",
                        "Unable to delete customer."
                );
            }

        } catch (IllegalArgumentException e) {

            // Friendly validation or linked-record error
            showAlert(
                    Alert.AlertType.WARNING,
                    "Cannot Delete Customer",
                    e.getMessage()
            );

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Database Error",
                    "Unable to delete customer due to a database error.\n" +
                            e.getMessage()
            );
        }
    }

    // Clear fields
    @FXML
    private void handleClearFields() {
        clearFields();
    }

    private void clearFields() {

        customerCodeField.clear();
        fullNameField.clear();
        emailField.clear();
        phoneField.clear();
        addressField.clear();

        customerTable.getSelectionModel().clearSelection();
    }

    // Load all customers
    private void loadCustomers() {

        try {

            List<Customer> customers =
                    customerService.getAllCustomers();

            customerList.setAll(customers);

            searchCustomers();

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Loading Error",
                    "Unable to load customers.\n" + e.getMessage()
            );
        }
    }

    // Search customers
    private void searchCustomers() {

        String keyword = searchField.getText();

        if (keyword == null || keyword.trim().isEmpty()) {

            customerTable.setItems(customerList);
            return;
        }

        String searchText = keyword.trim().toLowerCase();

        ObservableList<Customer> filteredList =
                FXCollections.observableArrayList();

        for (Customer customer : customerList) {

            if (contains(customer.getCustomerCode(), searchText)
                    || contains(customer.getFullName(), searchText)
                    || contains(customer.getEmail(), searchText)
                    || contains(customer.getPhone(), searchText)
                    || contains(customer.getAddress(), searchText)
                    || String.valueOf(customer.getCustomerId())
                    .contains(searchText)) {

                filteredList.add(customer);
            }
        }

        customerTable.setItems(filteredList);
    }

    // Null-safe text search
    private boolean contains(String value, String searchText) {

        return value != null &&
                value.toLowerCase().contains(searchText);
    }

    // Display selected customer
    private void displayCustomerDetails(Customer customer) {

        customerCodeField.setText(
                safeText(customer.getCustomerCode())
        );

        fullNameField.setText(
                safeText(customer.getFullName())
        );

        emailField.setText(
                safeText(customer.getEmail())
        );

        phoneField.setText(
                safeText(customer.getPhone())
        );

        addressField.setText(
                safeText(customer.getAddress())
        );
    }

    private String safeText(String value) {
        return value == null ? "" : value;
    }

    // Return to dashboard
    @FXML
    private void handleBackToDashboard() {

        try {

            Main.showDashboard();

        } catch (IOException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Navigation Error",
                    "Unable to return to dashboard.\n" +
                            e.getMessage()
            );
        }
    }

    // Display alerts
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