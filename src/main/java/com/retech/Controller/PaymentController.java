package com.retech.Controller;

import com.retech.Main;
import com.retech.Model.Payment;
import com.retech.Service.PaymentService;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;

public class PaymentController {

    @FXML private TextField invoiceIdField;
    @FXML private TextField amountPaidField;

    @FXML private ComboBox<String> paymentMethodComboBox;

    @FXML private TableView<Payment> paymentTable;

    @FXML private TableColumn<Payment, Integer> paymentIdColumn;
    @FXML private TableColumn<Payment, Integer> invoiceIdColumn;
    @FXML private TableColumn<Payment, BigDecimal> amountPaidColumn;
    @FXML private TableColumn<Payment, String> paymentMethodColumn;
    @FXML private TableColumn<Payment, BigDecimal> changeAmountColumn;
    @FXML private TableColumn<Payment, LocalDateTime> paymentDateColumn;

    @FXML private Label paymentStatusLabel;

    private final PaymentService paymentService =
            new PaymentService();

    private final ObservableList<Payment> paymentList =
            FXCollections.observableArrayList();

    @FXML
    public void initialize() {

        paymentMethodComboBox.setItems(
                FXCollections.observableArrayList("Cash", "Card")
        );

        paymentIdColumn.setCellValueFactory(
                new PropertyValueFactory<>("paymentId"));

        invoiceIdColumn.setCellValueFactory(
                new PropertyValueFactory<>("invoiceId"));

        amountPaidColumn.setCellValueFactory(
                new PropertyValueFactory<>("amountPaid"));

        paymentMethodColumn.setCellValueFactory(
                new PropertyValueFactory<>("paymentMethod"));

        changeAmountColumn.setCellValueFactory(
                new PropertyValueFactory<>("changeAmount"));

        paymentDateColumn.setCellValueFactory(
                new PropertyValueFactory<>("paymentDate"));

        paymentTable.setItems(paymentList);

        paymentStatusLabel.setText("No payment selected");

        paymentTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {

                    if (newValue != null) {
                        paymentStatusLabel.setText(
                                "Payment completed"
                        );
                    }
                });
    }

    @FXML
    private void handleProcessPayment() {

        try {

            int invoiceId = Integer.parseInt(
                    invoiceIdField.getText().trim()
            );

            BigDecimal amountPaid = new BigDecimal(
                    amountPaidField.getText().trim()
            );

            String paymentMethod =
                    paymentMethodComboBox.getValue();

            if (invoiceId <= 0) {
                throw new IllegalArgumentException(
                        "Please enter a valid invoice ID."
                );
            }

            if (amountPaid.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException(
                        "Payment amount must be greater than zero."
                );
            }

            if (paymentMethod == null) {
                throw new IllegalArgumentException(
                        "Please select a payment method."
                );
            }

            Payment payment = new Payment();

            payment.setInvoiceId(invoiceId);
            payment.setAmountPaid(amountPaid);
            payment.setPaymentMethod(paymentMethod);
            payment.setChangeAmount(BigDecimal.ZERO);
            payment.setPaymentDate(LocalDateTime.now());

            boolean success =
                    paymentService.processPayment(payment);

            if (success) {

                paymentStatusLabel.setText("Payment completed");

                loadPaymentByInvoiceId(invoiceId);

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Payment processed successfully."
                );

                clearPaymentFields();

            } else {

                showAlert(
                        Alert.AlertType.ERROR,
                        "Payment could not be processed."
                );
            }

        } catch (NumberFormatException e) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Please enter a valid invoice ID and payment amount."
            );

        } catch (IllegalArgumentException e) {

            showAlert(
                    Alert.AlertType.WARNING,
                    e.getMessage()
            );

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Database error: " + e.getMessage()
            );
        }
    }

    private void loadPaymentByInvoiceId(int invoiceId) {

        try {

            paymentList.clear();

            Payment payment =
                    paymentService.getPaymentByInvoiceId(invoiceId);

            if (payment != null) {

                paymentList.add(payment);

                paymentStatusLabel.setText("Payment completed");

            } else {

                paymentStatusLabel.setText("No payment found");
            }

        } catch (SQLException e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Unable to load payment record: " + e.getMessage()
            );
        }
    }

    @FXML
    private void handleRefresh() {

        try {

            int invoiceId = Integer.parseInt(
                    invoiceIdField.getText().trim()
            );

            if (invoiceId <= 0) {
                throw new NumberFormatException();
            }

            loadPaymentByInvoiceId(invoiceId);

        } catch (NumberFormatException e) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Enter a valid invoice ID to refresh its payment record."
            );
        }
    }

    @FXML
    private void handleClearFields() {

        clearPaymentFields();

        paymentList.clear();

        paymentStatusLabel.setText("No payment selected");
    }

    private void clearPaymentFields() {

        invoiceIdField.clear();
        amountPaidField.clear();

        paymentMethodComboBox.getSelectionModel().clearSelection();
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

    private void showAlert(
            Alert.AlertType type,
            String message) {

        Alert alert = new Alert(type);

        alert.setTitle("ReTech - Payment Management");
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }
}
