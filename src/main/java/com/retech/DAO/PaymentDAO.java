package com.retech.DAO;

import com.retech.Model.Payment;
import com.retech.Util.DBConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;

public class PaymentDAO {

    // Record a payment
    public boolean savePayment(Payment payment) throws SQLException {

        String invoiceSQL =
                "SELECT grand_total FROM invoices " +
                        "WHERE invoice_id=? FOR UPDATE";

        String checkPaymentSQL =
                "SELECT payment_id FROM payments WHERE invoice_id=?";

        String insertSQL =
                "INSERT INTO payments " +
                        "(invoice_id, amount_paid, payment_method, " +
                        "change_amount, payment_date) " +
                        "VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = DBConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                BigDecimal grandTotal;

                // Get invoice amount and lock invoice row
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

                // Check whether payment already exists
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

                if (amountPaid == null ||
                        amountPaid.compareTo(grandTotal) < 0) {

                    throw new SQLException(
                            "Payment amount is less than invoice total.");
                }

                String method = payment.getPaymentMethod();

                if (!"Cash".equals(method) && !"Card".equals(method)) {
                    throw new SQLException(
                            "Payment method must be Cash or Card.");
                }

                BigDecimal changeAmount = BigDecimal.ZERO;

                if ("Cash".equals(method)) {
                    changeAmount = amountPaid.subtract(grandTotal);
                } else if (amountPaid.compareTo(grandTotal) != 0) {
                    throw new SQLException(
                            "Card payment must equal the invoice total.");
                }

                // Insert payment
                try (PreparedStatement statement =
                             connection.prepareStatement(insertSQL)) {

                    statement.setInt(1, payment.getInvoiceId());
                    statement.setBigDecimal(2, amountPaid);
                    statement.setString(3, method);
                    statement.setBigDecimal(4, changeAmount);
                    statement.setTimestamp(
                            5, Timestamp.valueOf(LocalDateTime.now()));

                    statement.executeUpdate();
                }

                connection.commit();
                return true;

            } catch (SQLException e) {
                connection.rollback();
                throw e;

            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    // Get payment by invoice ID
    public Payment getPaymentByInvoiceId(int invoiceId)
            throws SQLException {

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

    // Check whether an invoice has been paid
    public boolean isInvoicePaid(int invoiceId) throws SQLException {

        String sql =
                "SELECT COUNT(*) FROM payments WHERE invoice_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, invoiceId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getInt(1) > 0;
                }
            }
        }

        return false;
    }
}
