package com.retech.Controller;

import com.retech.Main;
import com.retech.Model.Invoice;
import com.retech.Service.InvoiceService;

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
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;

public class InvoiceController {

    @FXML private TextField repairIdField;
    @FXML private TextField searchField;

    @FXML private TableView<Invoice> invoiceTable;

    @FXML private TableColumn<Invoice, String> invoiceIdColumn;
    @FXML private TableColumn<Invoice, String> invoiceCodeColumn;
    @FXML private TableColumn<Invoice, String> repairIdColumn;
    @FXML private TableColumn<Invoice, String> partsTotalColumn;
    @FXML private TableColumn<Invoice, String> serviceChargeColumn;
    @FXML private TableColumn<Invoice, String> grandTotalColumn;
    @FXML private TableColumn<Invoice, String> invoiceDateColumn;

    @FXML private Label grandTotalLabel;

    private final InvoiceService invoiceService = new InvoiceService();

    private final ObservableList<Invoice> invoiceList =
            FXCollections.observableArrayList();

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // 1. Initialize invoice table
    @FXML
    public void initialize() {

        invoiceIdColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(data.getValue().getInvoiceId())
                ));

        invoiceCodeColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        safeText(data.getValue().getInvoiceCode())
                ));

        repairIdColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(data.getValue().getRepairId())
                ));

        partsTotalColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        formatAmount(data.getValue().getPartsTotal())
                ));

        serviceChargeColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        formatAmount(data.getValue().getServiceCharge())
                ));

        grandTotalColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        formatAmount(data.getValue().getGrandTotal())
                ));

        invoiceDateColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getInvoiceDate() == null
                                ? ""
                                : data.getValue().getInvoiceDate().format(DATE_FORMAT)
                ));

        invoiceTable.setItems(invoiceList);

        loadAllInvoices();
    }

    // 2. Generate a new invoice
    @FXML
    private void handleGenerateInvoice() {

        try {

            if (repairIdField.getText() == null
                    || repairIdField.getText().trim().isEmpty()) {

                throw new IllegalArgumentException(
                        "Please enter a Repair ID."
                );
            }

            int repairId = Integer.parseInt(
                    repairIdField.getText().trim()
            );

            if (repairId <= 0) {
                throw new IllegalArgumentException(
                        "Repair ID must be greater than zero."
                );
            }

            boolean success = invoiceService.generateInvoice(repairId);

            if (success) {

                Invoice invoice =
                        invoiceService.getInvoiceByRepairId(repairId);

                if (invoice == null) {

                    showAlert(
                            Alert.AlertType.WARNING,
                            "Invoice Generated",
                            "The invoice was generated, but its details "
                                    + "could not be retrieved."
                    );

                } else {

                    showAlert(
                            Alert.AlertType.INFORMATION,
                            "Invoice Generated",
                            "Invoice generated successfully.\n"
                                    + "Invoice Code: "
                                    + safeText(invoice.getInvoiceCode())
                    );
                }

                repairIdField.clear();
                searchField.clear();

                loadAllInvoices();

            } else {

                showAlert(
                        Alert.AlertType.ERROR,
                        "Generation Failed",
                        "Unable to generate the invoice."
                );
            }

        } catch (NumberFormatException e) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Invalid Input",
                    "Please enter a valid numeric Repair ID."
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

    // 3. Load invoice using Repair ID
    @FXML
    private void handleLoadInvoiceByRepair() {

        try {

            if (repairIdField.getText() == null
                    || repairIdField.getText().trim().isEmpty()) {

                throw new IllegalArgumentException(
                        "Please enter a Repair ID."
                );
            }

            int repairId = Integer.parseInt(
                    repairIdField.getText().trim()
            );

            if (repairId <= 0) {
                throw new IllegalArgumentException(
                        "Repair ID must be greater than zero."
                );
            }

            Invoice invoice =
                    invoiceService.getInvoiceByRepairId(repairId);

            invoiceList.clear();

            if (invoice != null) {

                invoiceList.add(invoice);

                grandTotalLabel.setText(
                        "Grand Total: "
                                + formatAmount(invoice.getGrandTotal())
                );

            } else {

                grandTotalLabel.setText("Grand Total: 0.00");

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "No Invoice Found",
                        "No invoice exists for this Repair ID."
                );
            }

            invoiceTable.setItems(invoiceList);

        } catch (NumberFormatException e) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Invalid Input",
                    "Please enter a valid numeric Repair ID."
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

    // 4. Search invoices
    @FXML
    private void handleSearch() {

        String keyword = searchField.getText() == null
                ? ""
                : searchField.getText().trim().toLowerCase();

        if (keyword.isEmpty()) {

            invoiceTable.setItems(invoiceList);
            updateGrandTotal(invoiceList);

            return;
        }

        ObservableList<Invoice> filteredList =
                FXCollections.observableArrayList();

        for (Invoice invoice : invoiceList) {

            if (String.valueOf(invoice.getInvoiceId()).contains(keyword)
                    || safeText(invoice.getInvoiceCode())
                    .toLowerCase().contains(keyword)
                    || String.valueOf(invoice.getRepairId())
                    .contains(keyword)) {

                filteredList.add(invoice);
            }
        }

        invoiceTable.setItems(filteredList);

        updateGrandTotal(filteredList);
    }

    // 5. Refresh invoice table
    @FXML
    private void handleRefresh() {

        repairIdField.clear();
        searchField.clear();

        loadAllInvoices();
    }

    // 6. Load all invoices
    private void loadAllInvoices() {

        try {

            invoiceList.setAll(invoiceService.getAllInvoices());

            invoiceTable.setItems(invoiceList);

            updateGrandTotal(invoiceList);

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Database Error",
                    e.getMessage()
            );
        }
    }

    // 7. Calculate total invoice value
    private void updateGrandTotal(
            ObservableList<Invoice> invoices
    ) {

        BigDecimal total = BigDecimal.ZERO;

        for (Invoice invoice : invoices) {

            if (invoice.getGrandTotal() != null) {

                total = total.add(invoice.getGrandTotal());
            }
        }

        grandTotalLabel.setText(
                "Grand Total: " + formatAmount(total)
        );
    }

    // 8. Clear fields and reload invoices
    @FXML
    private void handleClear() {

        repairIdField.clear();
        searchField.clear();

        loadAllInvoices();
    }

    // 9. Return to dashboard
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

    // 10. Format monetary values safely
    private String formatAmount(BigDecimal amount) {

        if (amount == null) {
            amount = BigDecimal.ZERO;
        }

        return amount.setScale(2, RoundingMode.HALF_UP)
                .toPlainString();
    }

    // 11. Handle null text values
    private String safeText(String value) {

        return value == null ? "" : value;
    }

    // 12. Display alerts
    private void showAlert(
            Alert.AlertType type,
            String title,
            String message
    ) {

        Alert alert = new Alert(type);

        alert.setTitle("ReTech - Invoice Management");
        alert.setHeaderText(title);
        alert.setContentText(message);

        alert.showAndWait();
    }
}