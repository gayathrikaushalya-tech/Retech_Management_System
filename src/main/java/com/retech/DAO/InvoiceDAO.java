package com.retech.DAO;

import com.retech.Model.Invoice;
import com.retech.Util.DBConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class InvoiceDAO {

    // 1. Generate an invoice for a repair
    public boolean generateInvoice(int repairId) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID.");
        }

        String repairSQL =
                "SELECT status, service_charge " +
                        "FROM repairs WHERE repair_id=? FOR UPDATE";

        String checkSQL =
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
                String repairStatus;

                // Check and lock the repair record
                try (PreparedStatement statement =
                             connection.prepareStatement(repairSQL)) {

                    statement.setInt(1, repairId);

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (!resultSet.next()) {
                            throw new SQLException(
                                    "Repair not found.");
                        }

                        repairStatus =
                                resultSet.getString("status");

                        serviceCharge =
                                resultSet.getBigDecimal("service_charge");
                    }
                }

                // Only Ready for Collection repairs can be invoiced
                if (!"Ready for Collection".equals(repairStatus)) {

                    throw new SQLException(
                            "An invoice can only be generated when the " +
                                    "repair status is Ready for Collection.");
                }

                // Validate service charge
                if (serviceCharge == null) {
                    serviceCharge = BigDecimal.ZERO;
                }

                if (serviceCharge.signum() < 0) {
                    throw new SQLException(
                            "Service charge cannot be negative.");
                }

                // Check for an existing invoice
                try (PreparedStatement statement =
                             connection.prepareStatement(checkSQL)) {

                    statement.setInt(1, repairId);

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (resultSet.next()) {
                            throw new SQLException(
                                    "An invoice already exists for this repair.");
                        }
                    }
                }

                // Calculate active spare part costs
                BigDecimal partsTotal;

                try (PreparedStatement statement =
                             connection.prepareStatement(partsSQL)) {

                    statement.setInt(1, repairId);

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (resultSet.next()) {

                            partsTotal =
                                    resultSet.getBigDecimal("parts_total");

                        } else {

                            partsTotal = BigDecimal.ZERO;
                        }
                    }
                }

                if (partsTotal == null) {
                    partsTotal = BigDecimal.ZERO;
                }

                if (partsTotal.signum() < 0) {
                    throw new SQLException(
                            "Parts total cannot be negative.");
                }

                // Calculate grand total
                BigDecimal grandTotal =
                        partsTotal.add(serviceCharge);

                // Generate invoice code
                String invoiceCode =
                        "INV-" + System.currentTimeMillis();

                LocalDateTime invoiceDate =
                        LocalDateTime.now();

                // Insert invoice into database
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

                    int rows = statement.executeUpdate();

                    if (rows != 1) {
                        throw new SQLException(
                                "Invoice could not be generated.");
                    }
                }

                // Commit transaction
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

        String sql =
                "SELECT * FROM invoices WHERE invoice_id=?";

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

        String sql =
                "SELECT * FROM invoices WHERE repair_id=?";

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
    public List<Invoice> getAllInvoices()
            throws SQLException {

        List<Invoice> invoices = new ArrayList<>();

        String sql =
                "SELECT * FROM invoices ORDER BY invoice_id DESC";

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
