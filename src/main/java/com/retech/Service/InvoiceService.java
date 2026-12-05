package com.retech.Service;

import com.retech.DAO.InvoiceDAO;
import com.retech.DAO.RepairDAO;
import com.retech.Model.Invoice;
import com.retech.Model.Repair;

import java.sql.SQLException;
import java.util.List;

public class InvoiceService {

    private final InvoiceDAO invoiceDAO = new InvoiceDAO();
    private final RepairDAO repairDAO = new RepairDAO();

    // 1. Generate an invoice only for a Ready for Collection repair
    public boolean generateInvoice(int repairId) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID.");
        }

        // Check whether the repair exists
        Repair repair = repairDAO.getRepairById(repairId);

        if (repair == null) {
            throw new IllegalArgumentException(
                    "Repair not found.");
        }

        // Validate repair status
        if (!"Ready for Collection".equals(repair.getStatus())) {
            throw new IllegalArgumentException(
                    "An invoice can only be generated when the repair " +
                            "status is Ready for Collection.");
        }

        // Prevent duplicate invoices
        Invoice existingInvoice =
                invoiceDAO.getInvoiceByRepairId(repairId);

        if (existingInvoice != null) {
            throw new IllegalArgumentException(
                    "An invoice has already been generated for this repair.");
        }

        // Generate invoice through DAO
        boolean generated = invoiceDAO.generateInvoice(repairId);

        if (!generated) {
            throw new SQLException(
                    "Unable to generate the invoice.");
        }

        return true;
    }

    // 2. Get invoice by invoice ID
    public Invoice getInvoiceById(int invoiceId)
            throws SQLException {

        if (invoiceId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid invoice ID.");
        }

        Invoice invoice = invoiceDAO.getInvoiceById(invoiceId);

        if (invoice == null) {
            throw new IllegalArgumentException(
                    "Invoice not found.");
        }

        return invoice;
    }

    // 3. Get invoice by repair ID
    public Invoice getInvoiceByRepairId(int repairId)
            throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID.");
        }

        return invoiceDAO.getInvoiceByRepairId(repairId);
    }

    // 4. Get all invoices
    public List<Invoice> getAllInvoices()
            throws SQLException {

        return invoiceDAO.getAllInvoices();
    }
}
