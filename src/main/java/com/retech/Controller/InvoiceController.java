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

    @FXML
    public void initialize() {

        invoiceIdColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(data.getValue().getInvoiceId())
                ));

        invoiceCodeColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getInvoiceCode()
                ));

        repairIdColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(data.getValue().getRepairId())
                ));

        partsTotalColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getPartsTotal().toPlainString()
                ));

        serviceChargeColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getServiceCharge().toPlainString()
                ));

        grandTotalColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getGrandTotal().toPlainString()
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

    @FXML
    private void handleGenerateInvoice() {

        try {

            int repairId = Integer.parseInt(
                    repairIdField.getText().trim()
            );

            boolean success = invoiceService.generateInvoice(repairId);

            if (success) {

                Invoice invoice =
                        invoiceService.getInvoiceByRepairId(repairId);

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Invoice Generated",
                        "Invoice generated successfully.\nInvoice Code: "
                                + invoice.getInvoiceCode()
                );

                repairIdField.clear();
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
    private void handleLoadInvoiceByRepair() {

        try {

            int repairId = Integer.parseInt(
                    repairIdField.getText().trim()
            );

            Invoice invoice =
                    invoiceService.getInvoiceByRepairId(repairId);

            invoiceList.clear();

            if (invoice != null) {

                invoiceList.add(invoice);

                grandTotalLabel.setText(
                        "Grand Total: "
                                + invoice.getGrandTotal().toPlainString()
                );

            } else {

                grandTotalLabel.setText("Grand Total: 0.00");

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "No Invoice Found",
                        "No invoice exists for this Repair ID."
                );
            }

        } catch (NumberFormatException e) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Invalid Input",
                    "Please enter a valid Repair ID."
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
    private void handleSearch() {

        String keyword = searchField.getText()
                .trim()
                .toLowerCase();

        if (keyword.isEmpty()) {
            loadAllInvoices();
            return;
        }

        ObservableList<Invoice> filteredList =
                FXCollections.observableArrayList();

        for (Invoice invoice : invoiceList) {

            if (String.valueOf(invoice.getInvoiceId()).contains(keyword)
                    || invoice.getInvoiceCode().toLowerCase().contains(keyword)
                    || String.valueOf(invoice.getRepairId()).contains(keyword)) {

                filteredList.add(invoice);
            }
        }

        invoiceTable.setItems(filteredList);

        updateGrandTotal(filteredList);
    }

    @FXML
    private void handleRefresh() {

        searchField.clear();
        repairIdField.clear();

        loadAllInvoices();
    }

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

    private void updateGrandTotal(
            ObservableList<Invoice> invoices
    ) {

        java.math.BigDecimal total = java.math.BigDecimal.ZERO;

        for (Invoice invoice : invoices) {
            total = total.add(invoice.getGrandTotal());
        }

        grandTotalLabel.setText(
                "Grand Total: " + total.toPlainString()
        );
    }

    @FXML
    private void handleClear() {

        repairIdField.clear();
        searchField.clear();

        loadAllInvoices();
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

        alert.setTitle("ReTech - Invoice Management");
        alert.setHeaderText(title);
        alert.setContentText(message);

        alert.showAndWait();
    }
}