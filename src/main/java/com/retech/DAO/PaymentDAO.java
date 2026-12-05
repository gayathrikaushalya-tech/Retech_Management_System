package com.retech.DAO;

import com.retech.Model.Payment;
import com.retech.Util.DBConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;

public class PaymentDAO {

    // 1. Record a payment
    public boolean savePayment(Payment payment) throws SQLException {

        // Validate payment information.
        if (payment == null) {
            throw new IllegalArgumentException(
                    "Payment information is required.");
        }

        if (payment.getInvoiceId() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid invoice ID.");
        }

        if (payment.getAmountPaid() == null ||
                payment.getAmountPaid().signum() <= 0) {

            throw new IllegalArgumentException(
                    "Payment amount must be greater than zero.");
        }

        String method = payment.getPaymentMethod();

        if (!"Cash".equals(method) && !"Card".equals(method)) {
            throw new IllegalArgumentException(
                    "Payment method must be Cash or Card.");
        }

        String invoiceSQL =
                "SELECT grand_total FROM invoices " +
                        "WHERE invoice_id=? FOR UPDATE";

        String checkPaymentSQL =
                "SELECT payment_id FROM payments " +
                        "WHERE invoice_id=?";

        String insertSQL =
                "INSERT INTO payments " +
                        "(invoice_id, amount_paid, payment_method, " +
                        "change_amount, payment_date) " +
                        "VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = DBConnection.getConnection()) {

            boolean originalAutoCommit = connection.getAutoCommit();

            connection.setAutoCommit(false);

            try {

                BigDecimal grandTotal;

                // Get and lock invoice row.
                try (PreparedStatement statement =
                             connection.prepareStatement(invoiceSQL)) {

                    statement.setInt(1, payment.getInvoiceId());

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (!resultSet.next()) {
                            throw new SQLException("Invoice not found.");
                        }

                        grandTotal =
                                resultSet.getBigDecimal("grand_total");
                    }
                }

                if (grandTotal == null || grandTotal.signum() < 0) {
                    throw new SQLException(
                            "Invalid invoice total.");
                }

                // Check whether payment already exists.
                try (PreparedStatement statement =
                             connection.prepareStatement(checkPaymentSQL)) {

                    statement.setInt(1, payment.getInvoiceId());

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (resultSet.next()) {
                            throw new SQLException(
                                    "Payment already recorded for this invoice.");
                        }
                    }
                }

                BigDecimal amountPaid = payment.getAmountPaid();

                if (amountPaid.compareTo(grandTotal) < 0) {
                    throw new SQLException(
                            "Payment amount is less than invoice total.");
                }

                BigDecimal changeAmount = BigDecimal.ZERO;

                if ("Cash".equals(method)) {

                    changeAmount =
                            amountPaid.subtract(grandTotal);

                } else if (amountPaid.compareTo(grandTotal) != 0) {

                    throw new SQLException(
                            "Card payment must equal the invoice total.");
                }

                // Insert payment.
                try (PreparedStatement statement =
                             connection.prepareStatement(insertSQL)) {

                    statement.setInt(1, payment.getInvoiceId());
                    statement.setBigDecimal(2, amountPaid);
                    statement.setString(3, method);
                    statement.setBigDecimal(4, changeAmount);

                    statement.setTimestamp(
                            5,
                            Timestamp.valueOf(LocalDateTime.now()));

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException(
                                "Unable to save payment.");
                    }
                }

                connection.commit();

                // Update the Payment model.
                payment.setChangeAmount(changeAmount);
                payment.setPaymentDate(LocalDateTime.now());

                return true;

            } catch (SQLException | RuntimeException e) {

                connection.rollback();
                throw e;

            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        }
    }

    // 2. Get payment by invoice ID
    public Payment getPaymentByInvoiceId(int invoiceId)
            throws SQLException {

        if (invoiceId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid invoice ID.");
        }

        String sql =
                "SELECT * FROM payments WHERE invoice_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, invoiceId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    Payment payment = new Payment();

                    payment.setPaymentId(
                            resultSet.getInt("payment_id"));

                    payment.setInvoiceId(
                            resultSet.getInt("invoice_id"));

                    payment.setAmountPaid(
                            resultSet.getBigDecimal("amount_paid"));

                    payment.setPaymentMethod(
                            resultSet.getString("payment_method"));

                    payment.setChangeAmount(
                            resultSet.getBigDecimal("change_amount"));

                    Timestamp timestamp =
                            resultSet.getTimestamp("payment_date");

                    if (timestamp != null) {
                        payment.setPaymentDate(
                                timestamp.toLocalDateTime());
                    }

                    return payment;
                }
            }
        }

        return null;
    }

    // 3. Check whether an invoice has been fully paid
    public boolean isInvoicePaid(int invoiceId) throws SQLException {

        if (invoiceId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid invoice ID.");
        }

        String sql =
                "SELECT i.grand_total, " +
                        "p.amount_paid, p.change_amount " +
                        "FROM invoices i " +
                        "INNER JOIN payments p " +
                        "ON i.invoice_id = p.invoice_id " +
                        "WHERE i.invoice_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, invoiceId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    BigDecimal grandTotal =
                            resultSet.getBigDecimal("grand_total");

                    BigDecimal amountPaid =
                            resultSet.getBigDecimal("amount_paid");

                    BigDecimal changeAmount =
                            resultSet.getBigDecimal("change_amount");

                    if (grandTotal == null || amountPaid == null) {
                        return false;
                    }

                    if (changeAmount == null) {
                        changeAmount = BigDecimal.ZERO;
                    }

                    if (changeAmount.signum() < 0 ||
                            changeAmount.compareTo(amountPaid) > 0) {
                        return false;
                    }

                    BigDecimal actualPaid =
                            amountPaid.subtract(changeAmount);

                    return actualPaid.compareTo(grandTotal) >= 0;
                }
            }
        }

        return false;
    }
}
