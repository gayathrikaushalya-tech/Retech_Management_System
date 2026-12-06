package com.retech.DAO;

import com.retech.Model.Payment;
import com.retech.Util.DBConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class PaymentDAO {

    // 1. Save a payment
    public boolean savePayment(Payment payment)
            throws SQLException {

        if (payment == null) {
            throw new IllegalArgumentException(
                    "Payment information is required.");
        }

        if (payment.getInvoiceId() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid invoice ID.");
        }

        BigDecimal amountPaid = payment.getAmountPaid();

        if (amountPaid == null || amountPaid.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Payment amount must be greater than zero.");
        }

        String paymentMethod = payment.getPaymentMethod();

        if (paymentMethod == null) {
            throw new IllegalArgumentException(
                    "Payment method is required.");
        }

        paymentMethod = paymentMethod.trim();

        if ("Cash".equalsIgnoreCase(paymentMethod)) {
            paymentMethod = "Cash";
        } else if ("Card".equalsIgnoreCase(paymentMethod)) {
            paymentMethod = "Card";
        } else {
            throw new IllegalArgumentException(
                    "Payment method must be Cash or Card.");
        }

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

                // Lock invoice and get invoice total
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

                // Prevent duplicate payments
                try (PreparedStatement statement =
                             connection.prepareStatement(checkPaymentSQL)) {

                    statement.setInt(1, payment.getInvoiceId());

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (resultSet.next()) {
                            throw new SQLException(
                                    "Payment has already been recorded " +
                                            "for this invoice.");
                        }
                    }
                }

                // Validate payment amount
                if (amountPaid.compareTo(grandTotal) < 0) {
                    throw new SQLException(
                            "Insufficient payment amount. " +
                                    "Required amount: " + grandTotal);
                }

                BigDecimal changeAmount;

                if ("Cash".equals(paymentMethod)) {

                    changeAmount = amountPaid.subtract(grandTotal);

                } else {

                    if (amountPaid.compareTo(grandTotal) != 0) {
                        throw new SQLException(
                                "Card payment must equal the invoice total.");
                    }

                    changeAmount = BigDecimal.ZERO;
                }

                LocalDateTime paymentDate = LocalDateTime.now();

                // Insert payment
                try (PreparedStatement statement =
                             connection.prepareStatement(insertSQL)) {

                    statement.setInt(1, payment.getInvoiceId());
                    statement.setBigDecimal(2, amountPaid);
                    statement.setString(3, paymentMethod);
                    statement.setBigDecimal(4, changeAmount);
                    statement.setTimestamp(
                            5, Timestamp.valueOf(paymentDate));

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException(
                                "Unable to save payment.");
                    }
                }

                connection.commit();

                // Update payment model after successful commit
                payment.setPaymentMethod(paymentMethod);
                payment.setChangeAmount(changeAmount);
                payment.setPaymentDate(paymentDate);

                return true;

            } catch (SQLException | RuntimeException e) {

                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    e.addSuppressed(rollbackException);
                }

                throw e;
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
                "SELECT payment_id, invoice_id, amount_paid, " +
                        "payment_method, change_amount, payment_date " +
                        "FROM payments WHERE invoice_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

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

    // 3. Check whether an invoice is fully paid
    public boolean isInvoicePaid(int invoiceId)
            throws SQLException {

        if (invoiceId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid invoice ID.");
        }

        String sql =
                "SELECT i.grand_total, p.amount_paid, p.change_amount " +
                        "FROM invoices i " +
                        "INNER JOIN payments p " +
                        "ON i.invoice_id = p.invoice_id " +
                        "WHERE i.invoice_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, invoiceId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (!resultSet.next()) {
                    return false;
                }

                BigDecimal grandTotal =
                        resultSet.getBigDecimal("grand_total");

                BigDecimal amountPaid =
                        resultSet.getBigDecimal("amount_paid");

                BigDecimal changeAmount =
                        resultSet.getBigDecimal("change_amount");

                if (grandTotal == null ||
                        amountPaid == null ||
                        changeAmount == null) {
                    return false;
                }

                if (grandTotal.signum() < 0 ||
                        amountPaid.signum() <= 0 ||
                        changeAmount.signum() < 0 ||
                        changeAmount.compareTo(amountPaid) > 0) {
                    return false;
                }

                BigDecimal actualPaid =
                        amountPaid.subtract(changeAmount);

                return actualPaid.compareTo(grandTotal) >= 0;
            }
        }
    }

    // 4. Calculate revenue within a date range
    public BigDecimal getRevenueBetweenDates(
            LocalDate startDate,
            LocalDate endDate) throws SQLException {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date are required.");
        }

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date cannot be later than end date.");
        }

        String sql =
                "SELECT COALESCE(SUM(amount_paid - change_amount), 0) " +
                        "AS total_revenue " +
                        "FROM payments " +
                        "WHERE payment_date >= ? " +
                        "AND payment_date < ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setTimestamp(
                    1, Timestamp.valueOf(startDate.atStartOfDay()));

            statement.setTimestamp(
                    2, Timestamp.valueOf(
                            endDate.plusDays(1).atStartOfDay()));

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    BigDecimal revenue =
                            resultSet.getBigDecimal("total_revenue");

                    return revenue != null
                            ? revenue
                            : BigDecimal.ZERO;
                }
            }
        }

        return BigDecimal.ZERO;
    }

    // 5. Calculate today's actual revenue
    public BigDecimal getDailyRevenue() throws SQLException {

        String sql =
                "SELECT COALESCE(SUM(amount_paid - change_amount), 0) " +
                        "AS daily_revenue " +
                        "FROM payments " +
                        "WHERE DATE(payment_date) = CURDATE()";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {

                BigDecimal revenue =
                        resultSet.getBigDecimal("daily_revenue");

                return revenue != null
                        ? revenue
                        : BigDecimal.ZERO;
            }
        }

        return BigDecimal.ZERO;
    }
}