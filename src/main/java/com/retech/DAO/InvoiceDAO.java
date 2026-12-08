package com.retech.DAO;

import com.retech.Model.Invoice;
import com.retech.Service.InvoiceCalculationRules;
import com.retech.Util.DBConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class InvoiceDAO {

    // 1. Generate an invoice for a repair
    public boolean generateInvoice(int repairId) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID.");
        }

        String repairSQL =
                "SELECT status, service_charge FROM repairs " +
                        "WHERE repair_id=? FOR UPDATE";

        String checkInvoiceSQL =
                "SELECT invoice_id FROM invoices WHERE repair_id=?";

        String partsSQL =
                "SELECT COALESCE(SUM(line_total), 0) AS parts_total " +
                        "FROM repair_part_allocations " +
                        "WHERE repair_id=? AND stock_restored=FALSE";

        String insertSQL =
                "INSERT INTO invoices " +
                        "(invoice_code, repair_id, parts_total, service_charge, " +
                        "grand_total, invoice_date) " +
                        "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection connection = DBConnection.getConnection()) {

            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            try {
                BigDecimal serviceCharge;

                // Lock repair and verify its status
                try (PreparedStatement statement =
                             connection.prepareStatement(repairSQL)) {

                    statement.setInt(1, repairId);

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (!resultSet.next()) {
                            throw new SQLException(
                                    "Repair not found.");
                        }

                        String status =
                                resultSet.getString("status");

                        if (!"Ready for Collection".equals(status)) {
                            throw new SQLException(
                                    "An invoice can only be generated " +
                                            "when the repair is Ready for Collection.");
                        }

                        serviceCharge =
                                resultSet.getBigDecimal("service_charge");
                    }
                }

                if (serviceCharge == null ||
                        serviceCharge.signum() < 0) {

                    throw new SQLException(
                            "Invalid repair service charge.");
                }

                // Prevent duplicate invoices
                try (PreparedStatement statement =
                             connection.prepareStatement(checkInvoiceSQL)) {

                    statement.setInt(1, repairId);

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (resultSet.next()) {
                            throw new SQLException(
                                    "An invoice already exists for this repair.");
                        }
                    }
                }

                BigDecimal partsTotal;

                // Calculate active allocated spare-parts total
                try (PreparedStatement statement =
                             connection.prepareStatement(partsSQL)) {

                    statement.setInt(1, repairId);

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (!resultSet.next()) {
                            partsTotal = BigDecimal.ZERO;
                        } else {
                            partsTotal =
                                    resultSet.getBigDecimal("parts_total");
                        }
                    }
                }

                if (partsTotal == null ||
                        partsTotal.signum() < 0) {

                    throw new SQLException(
                            "Invalid spare parts total.");
                }

                // Calculate grand total using calculation rules
                BigDecimal grandTotal;

                try {
                    grandTotal =
                            InvoiceCalculationRules.calculateGrandTotal(
                                    partsTotal,
                                    serviceCharge
                            );

                } catch (IllegalArgumentException e) {

                    throw new SQLException(
                            "Unable to calculate invoice total: " +
                                    e.getMessage(), e);
                }

                // Generate unique invoice code
                String invoiceCode =
                        "INV-" + UUID.randomUUID()
                                .toString()
                                .replace("-", "")
                                .substring(0, 12)
                                .toUpperCase();

                LocalDateTime invoiceDate =
                        LocalDateTime.now();

                // Save invoice
                try (PreparedStatement statement =
                             connection.prepareStatement(insertSQL)) {

                    statement.setString(1, invoiceCode);
                    statement.setInt(2, repairId);
                    statement.setBigDecimal(3, partsTotal);
                    statement.setBigDecimal(4, serviceCharge);
                    statement.setBigDecimal(5, grandTotal);

                    statement.setTimestamp(
                            6,
                            Timestamp.valueOf(invoiceDate)
                    );

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException(
                                "Unable to generate invoice.");
                    }
                }

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException e) {

                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    e.addSuppressed(rollbackException);
                }

                throw e;

            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        }
    }

    // 2. Get invoice by invoice ID
    public Invoice getInvoiceById(int invoiceId)
            throws SQLException {

        if (invoiceId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid invoice ID.");
        }

        String sql =
                "SELECT invoice_id, invoice_code, repair_id, parts_total, " +
                        "service_charge, grand_total, invoice_date " +
                        "FROM invoices WHERE invoice_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, invoiceId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return mapInvoice(resultSet);
                }
            }
        }

        return null;
    }

    // 3. Get invoice by repair ID
    public Invoice getInvoiceByRepairId(int repairId)
            throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID.");
        }

        String sql =
                "SELECT invoice_id, invoice_code, repair_id, parts_total, " +
                        "service_charge, grand_total, invoice_date " +
                        "FROM invoices WHERE repair_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, repairId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return mapInvoice(resultSet);
                }
            }
        }

        return null;
    }

    // 4. Get all invoices
    public List<Invoice> getAllInvoices() throws SQLException {

        List<Invoice> invoices = new ArrayList<>();

        String sql =
                "SELECT invoice_id, invoice_code, repair_id, parts_total, " +
                        "service_charge, grand_total, invoice_date " +
                        "FROM invoices ORDER BY invoice_id DESC";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                invoices.add(mapInvoice(resultSet));
            }
        }

        return invoices;
    }

    // 5. Convert database record into Invoice object
    private Invoice mapInvoice(ResultSet resultSet)
            throws SQLException {

        Invoice invoice = new Invoice();

        invoice.setInvoiceId(
                resultSet.getInt("invoice_id"));

        invoice.setInvoiceCode(
                resultSet.getString("invoice_code"));

        invoice.setRepairId(
                resultSet.getInt("repair_id"));

        invoice.setPartsTotal(
                resultSet.getBigDecimal("parts_total"));

        invoice.setServiceCharge(
                resultSet.getBigDecimal("service_charge"));

        invoice.setGrandTotal(
                resultSet.getBigDecimal("grand_total"));

        Timestamp timestamp =
                resultSet.getTimestamp("invoice_date");

        if (timestamp != null) {
            invoice.setInvoiceDate(
                    timestamp.toLocalDateTime());
        }

        return invoice;
    }
}