package com.retech.Service;

import com.retech.DAO.InvoiceDAO;
import com.retech.Model.Invoice;

import java.sql.SQLException;
import java.util.List;

public class InvoiceService {

    private final InvoiceDAO invoiceDAO = new InvoiceDAO();

    // Generate an invoice for a repair
    public boolean generateInvoice(int repairId) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID."
            );
        }

        return invoiceDAO.generateInvoice(repairId);
    }

    // Get invoice by invoice ID
    public Invoice getInvoiceById(int invoiceId)
            throws SQLException {

        if (invoiceId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid invoice ID."
            );
        }

        return invoiceDAO.getInvoiceById(invoiceId);
    }

    // Get invoice by repair ID
    public Invoice getInvoiceByRepairId(int repairId)
            throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID."
            );
        }

        return invoiceDAO.getInvoiceByRepairId(repairId);
    }

    // Get all invoices
    public List<Invoice> getAllInvoices()
            throws SQLException {

        return invoiceDAO.getAllInvoices();
    }
}
