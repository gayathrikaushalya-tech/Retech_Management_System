package com.retech.Controller;

import com.retech.InvoicePdfExporter;
import com.retech.Main;
import com.retech.Model.Invoice;
import com.retech.Model.Payment;
import com.retech.Service.InvoiceService;
import com.retech.Service.PaymentService;

import com.lowagie.text.DocumentException;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class InvoicePaymentController {

    // Invoice fields
    @FXML private TextField repairIdField;
    @FXML private TextField searchField;

    @FXML private TableView<Invoice> invoiceTable;

    @FXML private TableColumn<Invoice, Integer> invoiceIdColumn;
    @FXML private TableColumn<Invoice, String> invoiceCodeColumn;
    @FXML private TableColumn<Invoice, Integer> repairIdColumn;
    @FXML private TableColumn<Invoice, String> partsTotalColumn;
    @FXML private TableColumn<Invoice, String> serviceChargeColumn;
    @FXML private TableColumn<Invoice, String> grandTotalColumn;
    @FXML private TableColumn<Invoice, String> invoiceDateColumn;

    @FXML private Label grandTotalLabel;

    // Payment fields
    @FXML private TextField invoiceIdField;
    @FXML private TextField amountPaidField;
    @FXML private ComboBox<String> paymentMethodComboBox;

    @FXML private TableView<Payment> paymentTable;

    @FXML private TableColumn<Payment, Integer> paymentIdColumn;
    @FXML private TableColumn<Payment, Integer> paymentInvoiceIdColumn;
    @FXML private TableColumn<Payment, String> amountPaidColumn;
    @FXML private TableColumn<Payment, String> paymentMethodColumn;
    @FXML private TableColumn<Payment, String> changeAmountColumn;
    @FXML private TableColumn<Payment, String> paymentDateColumn;

    @FXML private Label paymentStatusLabel;

    private final InvoiceService invoiceService =
            new InvoiceService();

    private final PaymentService paymentService =
            new PaymentService();

    private final InvoicePdfExporter pdfExporter =
            new InvoicePdfExporter();

    private final ObservableList<Invoice> invoiceList =
            FXCollections.observableArrayList();

    private final ObservableList<Payment> paymentList =
            FXCollections.observableArrayList();

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML
    public void initialize() {

        configureInvoiceTable();
        configurePaymentTable();

        if (paymentMethodComboBox != null) {
            paymentMethodComboBox.setItems(
                    FXCollections.observableArrayList(
                            "Cash",
                            "Card"
                    )
            );

            paymentMethodComboBox.setValue("Cash");
        }

        if (invoiceTable != null) {
            invoiceTable.getSelectionModel()
                    .selectedItemProperty()
                    .addListener((observable, oldValue, selected) -> {
                        if (selected != null) {
                            selectInvoice(selected);
                        }
                    });
        }

        loadAllInvoices();
    }

    // Configure invoice table
    private void configureInvoiceTable() {

        invoiceIdColumn.setCellValueFactory(
                new javafx.scene.control.cell.PropertyValueFactory<>(
                        "invoiceId"));

        invoiceCodeColumn.setCellValueFactory(
                new javafx.scene.control.cell.PropertyValueFactory<>(
                        "invoiceCode"));

        repairIdColumn.setCellValueFactory(
                new javafx.scene.control.cell.PropertyValueFactory<>(
                        "repairId"));

        partsTotalColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        formatAmount(cell.getValue().getPartsTotal())));

        serviceChargeColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        formatAmount(cell.getValue().getServiceCharge())));

        grandTotalColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        formatAmount(cell.getValue().getGrandTotal())));

        invoiceDateColumn.setCellValueFactory(cell -> {
            LocalDateTime date = cell.getValue().getInvoiceDate();

            return new SimpleStringProperty(
                    date == null ? "N/A" : date.format(DATE_FORMAT));
        });

        invoiceTable.setItems(invoiceList);
    }

    // Configure payment table
    private void configurePaymentTable() {

        paymentIdColumn.setCellValueFactory(
                new javafx.scene.control.cell.PropertyValueFactory<>(
                        "paymentId"));

        paymentInvoiceIdColumn.setCellValueFactory(
                new javafx.scene.control.cell.PropertyValueFactory<>(
                        "invoiceId"));

        amountPaidColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        formatAmount(cell.getValue().getAmountPaid())));

        paymentMethodColumn.setCellValueFactory(
                new javafx.scene.control.cell.PropertyValueFactory<>(
                        "paymentMethod"));

        changeAmountColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        formatAmount(cell.getValue().getChangeAmount())));

        paymentDateColumn.setCellValueFactory(cell -> {
            LocalDateTime date = cell.getValue().getPaymentDate();

            return new SimpleStringProperty(
                    date == null ? "N/A" : date.format(DATE_FORMAT));
        });

        paymentTable.setItems(paymentList);
    }

    // Generate invoice for a repair
    @FXML
    private void handleGenerateInvoice() {

        try {
            String repairIdText = repairIdField.getText().trim();

            if (repairIdText.isEmpty()) {
                showWarning("Please enter a repair ID.");
                return;
            }

            int repairId = Integer.parseInt(repairIdText);

            if (repairId <= 0) {
                showWarning("Repair ID must be greater than zero.");
                return;
            }

            invoiceService.generateInvoice(repairId);

            showInformation("Invoice generated successfully.");

            repairIdField.clear();

            loadAllInvoices();

        } catch (NumberFormatException e) {
            showWarning("Please enter a valid repair ID.");

        } catch (IllegalArgumentException e) {
            showWarning(e.getMessage());

        } catch (SQLException e) {
            showError("Unable to generate invoice:\n" + e.getMessage());
        }
    }

    // Load invoice using repair ID
    @FXML
    private void handleLoadInvoiceByRepair() {

        try {
            String repairIdText = repairIdField.getText().trim();

            if (repairIdText.isEmpty()) {
                showWarning("Please enter a repair ID.");
                return;
            }

            int repairId = Integer.parseInt(repairIdText);

            Invoice invoice =
                    invoiceService.getInvoiceByRepairId(repairId);

            if (invoice == null) {
                showWarning("No invoice was found for this repair.");
                return;
            }

            invoiceTable.getSelectionModel().select(invoice);
            invoiceTable.scrollTo(invoice);

            selectInvoice(invoice);

        } catch (NumberFormatException e) {
            showWarning("Please enter a valid repair ID.");

        } catch (SQLException e) {
            showError("Unable to load invoice:\n" + e.getMessage());
        }
    }

    // Search invoices
    @FXML
    private void handleSearch() {

        String keyword = searchField.getText()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (keyword.isEmpty()) {
            invoiceTable.setItems(invoiceList);
            return;
        }

        ObservableList<Invoice> filtered =
                FXCollections.observableArrayList();

        for (Invoice invoice : invoiceList) {

            if (String.valueOf(invoice.getInvoiceId())
                    .contains(keyword)
                    || String.valueOf(invoice.getRepairId())
                    .contains(keyword)
                    || (invoice.getInvoiceCode() != null
                    && invoice.getInvoiceCode()
                    .toLowerCase(Locale.ROOT)
                    .contains(keyword))) {

                filtered.add(invoice);
            }
        }

        invoiceTable.setItems(filtered);
    }

    // Load all invoices
    private void loadAllInvoices() {

        try {
            invoiceList.setAll(invoiceService.getAllInvoices());

            if (searchField != null) {
                searchField.clear();
            }

            invoiceTable.setItems(invoiceList);

            updateGrandTotal();

        } catch (SQLException e) {
            showError("Unable to load invoices:\n" + e.getMessage());
        }
    }

    // Select invoice and load its payment
    private void selectInvoice(Invoice invoice) {

        if (invoice == null) {
            return;
        }

        invoiceIdField.setText(
                String.valueOf(invoice.getInvoiceId()));

        grandTotalLabel.setText(
                "Grand Total: LKR " + formatAmount(invoice.getGrandTotal()));

        loadPaymentByInvoiceId(invoice.getInvoiceId());
    }

    // Load payment history for an invoice
    private void loadPaymentByInvoiceId(int invoiceId) {

        try {
            paymentList.clear();

            Payment payment =
                    paymentService.getPaymentByInvoiceId(invoiceId);

            if (payment != null) {
                paymentList.add(payment);

                paymentStatusLabel.setText(
                        "Payment recorded successfully.");
            } else {
                paymentStatusLabel.setText(
                        "No payment recorded for this invoice.");
            }

        } catch (SQLException e) {
            showError("Unable to load payment:\n" + e.getMessage());
        }
    }

    // Process payment
    @FXML
    private void handleProcessPayment() {

        try {
            String invoiceText = invoiceIdField.getText().trim();
            String amountText = amountPaidField.getText().trim();
            String method = paymentMethodComboBox.getValue();

            if (invoiceText.isEmpty()
                    || amountText.isEmpty()
                    || method == null) {

                showWarning("Please complete all payment fields.");
                return;
            }

            int invoiceId = Integer.parseInt(invoiceText);

            BigDecimal amountPaid =
                    new BigDecimal(amountText)
                            .setScale(2, RoundingMode.HALF_UP);

            if (invoiceId <= 0) {
                showWarning("Please select a valid invoice.");
                return;
            }

            if (amountPaid.compareTo(BigDecimal.ZERO) <= 0) {
                showWarning("Payment amount must be greater than zero.");
                return;
            }

            Payment payment = new Payment();

            payment.setInvoiceId(invoiceId);
            payment.setAmountPaid(amountPaid);
            payment.setPaymentMethod(method);

            paymentService.processPayment(payment);

            showInformation("Payment processed successfully.");

            amountPaidField.clear();

            loadPaymentByInvoiceId(invoiceId);

            loadAllInvoices();

        } catch (NumberFormatException e) {
            showWarning("Please enter valid numeric values.");

        } catch (IllegalArgumentException e) {
            showWarning(e.getMessage());

        } catch (SQLException e) {
            showError("Unable to process payment:\n" + e.getMessage());
        }
    }

    // Export selected invoice as PDF
    @FXML
    private void handleExportInvoicePdf() {

        Invoice selectedInvoice =
                invoiceTable.getSelectionModel().getSelectedItem();

        if (selectedInvoice == null) {
            showWarning("Please select an invoice first.");
            return;
        }

        try {
            Payment payment =
                    paymentService.getPaymentByInvoiceId(
                            selectedInvoice.getInvoiceId());

            FileChooser fileChooser = new FileChooser();

            fileChooser.setTitle("Save Invoice as PDF");

            fileChooser.setInitialFileName(
                    selectedInvoice.getInvoiceCode() + ".pdf");

            fileChooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter(
                            "PDF Files",
                            "*.pdf"
                    )
            );

            Stage stage = (Stage) invoiceTable.getScene().getWindow();

            File file = fileChooser.showSaveDialog(stage);

            if (file == null) {
                return;
            }

            if (!file.getName().toLowerCase(Locale.ROOT)
                    .endsWith(".pdf")) {
                file = new File(file.getAbsolutePath() + ".pdf");
            }

            pdfExporter.exportInvoice(
                    selectedInvoice,
                    payment,
                    file
            );

            showInformation(
                    "Invoice PDF exported successfully:\n"
                            + file.getAbsolutePath()
            );

        } catch (SQLException e) {
            showError("Unable to retrieve payment information:\n"
                    + e.getMessage());

        } catch (DocumentException | IOException e) {
            showError("Unable to create invoice PDF:\n"
                    + e.getMessage());
        }
    }

    // Refresh both tables
    @FXML
    private void handleRefresh() {

        paymentList.clear();
        invoiceTable.getSelectionModel().clearSelection();

        invoiceIdField.clear();
        amountPaidField.clear();
        paymentStatusLabel.setText("");

        loadAllInvoices();
    }

    // Clear invoice and payment inputs
    @FXML
    private void handleClear() {

        repairIdField.clear();
        searchField.clear();
        invoiceIdField.clear();
        amountPaidField.clear();

        invoiceTable.getSelectionModel().clearSelection();

        paymentList.clear();

        grandTotalLabel.setText("Grand Total: LKR 0.00");
        paymentStatusLabel.setText("");

        paymentMethodComboBox.setValue("Cash");

        invoiceTable.setItems(invoiceList);
    }

    // Update invoice total
    private void updateGrandTotal() {

        BigDecimal total = BigDecimal.ZERO;

        for (Invoice invoice : invoiceList) {
            if (invoice.getGrandTotal() != null) {
                total = total.add(invoice.getGrandTotal());
            }
        }

        grandTotalLabel.setText(
                "Total Invoices: LKR " + formatAmount(total));
    }

    // Return to dashboard
    @FXML
    private void handleBackToDashboard() {

        try {
            Main.showDashboard();

        } catch (IOException e) {
            showError("Unable to return to dashboard:\n"
                    + e.getMessage());
        }
    }

    // Currency formatting
    private String formatAmount(BigDecimal amount) {

        if (amount == null) {
            amount = BigDecimal.ZERO;
        }

        return String.format(
                Locale.US,
                "%,.2f",
                amount
        );
    }

    private void showInformation(String message) {
        showAlert(Alert.AlertType.INFORMATION, "Success", message);
    }

    private void showWarning(String message) {
        showAlert(Alert.AlertType.WARNING, "Check Details", message);
    }

    private void showError(String message) {
        showAlert(Alert.AlertType.ERROR, "Operation Failed", message);
    }

    private void showAlert(
            Alert.AlertType type,
            String title,
            String message
    ) {
        Alert alert = new Alert(type);
        alert.setTitle("ReTech - " + title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
