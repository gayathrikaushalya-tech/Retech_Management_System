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
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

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

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // 1. Initialize payment screen
    @FXML
    public void initialize() {

        paymentMethodComboBox.setItems(
                FXCollections.observableArrayList("Cash", "Card")
        );

        paymentIdColumn.setCellValueFactory(
                new PropertyValueFactory<>("paymentId")
        );

        invoiceIdColumn.setCellValueFactory(
                new PropertyValueFactory<>("invoiceId")
        );

        amountPaidColumn.setCellValueFactory(
                new PropertyValueFactory<>("amountPaid")
        );

        paymentMethodColumn.setCellValueFactory(
                new PropertyValueFactory<>("paymentMethod")
        );

        changeAmountColumn.setCellValueFactory(
                new PropertyValueFactory<>("changeAmount")
        );

        paymentDateColumn.setCellValueFactory(
                new PropertyValueFactory<>("paymentDate")
        );

        // Format monetary values
        amountPaidColumn.setCellFactory(column ->
                new TableCell<Payment, BigDecimal>() {
                    @Override
                    protected void updateItem(
                            BigDecimal amount,
                            boolean empty) {

                        super.updateItem(amount, empty);

                        setText(empty ? null : formatAmount(amount));
                    }
                }
        );

        changeAmountColumn.setCellFactory(column ->
                new TableCell<Payment, BigDecimal>() {
                    @Override
                    protected void updateItem(
                            BigDecimal amount,
                            boolean empty) {

                        super.updateItem(amount, empty);

                        setText(empty ? null : formatAmount(amount));
                    }
                }
        );

        // Format payment date
        paymentDateColumn.setCellFactory(column ->
                new TableCell<Payment, LocalDateTime>() {
                    @Override
                    protected void updateItem(
                            LocalDateTime date,
                            boolean empty) {

                        super.updateItem(date, empty);

                        setText(
                                empty || date == null
                                        ? ""
                                        : date.format(DATE_FORMAT)
                        );
                    }
                }
        );

        paymentTable.setItems(paymentList);

        paymentStatusLabel.setText("No payment selected");

        paymentTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {

                    if (newValue != null) {
                        paymentStatusLabel.setText(
                                "Payment record selected"
                        );
                    } else if (paymentList.isEmpty()) {
                        paymentStatusLabel.setText(
                                "No payment found"
                        );
                    }
                });
    }

    // 2. Process customer payment
    @FXML
    private void handleProcessPayment() {

        try {

            if (invoiceIdField.getText() == null
                    || invoiceIdField.getText().trim().isEmpty()) {

                throw new IllegalArgumentException(
                        "Please enter an invoice ID."
                );
            }

            if (amountPaidField.getText() == null
                    || amountPaidField.getText().trim().isEmpty()) {

                throw new IllegalArgumentException(
                        "Please enter the payment amount."
                );
            }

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
                        "Invoice ID must be greater than zero."
                );
            }

            if (amountPaid.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException(
                        "Payment amount must be greater than zero."
                );
            }

            if (paymentMethod == null
                    || (!paymentMethod.equals("Cash")
                    && !paymentMethod.equals("Card"))) {

                throw new IllegalArgumentException(
                        "Please select Cash or Card as the payment method."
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
                    "Please enter a valid numeric invoice ID and payment amount."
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

    // 3. Load payment record using invoice ID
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

    // 4. Refresh payment record
    @FXML
    private void handleRefresh() {

        try {

            if (invoiceIdField.getText() == null
                    || invoiceIdField.getText().trim().isEmpty()) {

                throw new NumberFormatException();
            }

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

    // 5. Clear payment fields and table
    @FXML
    private void handleClearFields() {

        clearPaymentFields();

        paymentList.clear();

        paymentTable.getSelectionModel().clearSelection();

        paymentStatusLabel.setText("No payment selected");
    }

    // 6. Clear input fields
    private void clearPaymentFields() {

        invoiceIdField.clear();
        amountPaidField.clear();

        paymentMethodComboBox.getSelectionModel()
                .clearSelection();
    }

    // 7. Return to dashboard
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

    // 8. Format monetary values
    private String formatAmount(BigDecimal amount) {

        if (amount == null) {
            amount = BigDecimal.ZERO;
        }

        return amount.setScale(2, RoundingMode.HALF_UP)
                .toPlainString();
    }

    // 9. Display alerts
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