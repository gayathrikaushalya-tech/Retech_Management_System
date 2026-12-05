package com.retech.Service;

import java.math.BigDecimal;
import com.retech.DAO.PaymentDAO;
import com.retech.Model.Payment;

import java.sql.SQLException;

public class PaymentService {

    private final PaymentDAO paymentDAO = new PaymentDAO();

    // Process a payment
    public boolean processPayment(Payment payment)
            throws SQLException {

        if (payment == null) {
            throw new IllegalArgumentException(
                    "Payment details cannot be empty."
            );
        }

        if (payment.getInvoiceId() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid invoice ID."
            );
        }

        if (payment.getAmountPaid() == null ||
                payment.getAmountPaid().signum() <= 0) {

            throw new IllegalArgumentException(
                    "Payment amount must be greater than zero."
            );
        }

        if (payment.getPaymentMethod() == null ||
                (!payment.getPaymentMethod().equals("Cash") &&
                        !payment.getPaymentMethod().equals("Card"))) {

            throw new IllegalArgumentException(
                    "Payment method must be Cash or Card."
            );
        }

        return paymentDAO.savePayment(payment);
    }

    // Get payment by invoice ID
    public Payment getPaymentByInvoiceId(int invoiceId)
            throws SQLException {

        if (invoiceId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid invoice ID."
            );
        }

        return paymentDAO.getPaymentByInvoiceId(invoiceId);
    }

    // Check whether an invoice has been paid
    public boolean isInvoicePaid(int invoiceId)
            throws SQLException {

        if (invoiceId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid invoice ID."
            );
        }

        return paymentDAO.isInvoicePaid(invoiceId);
    }
    // Get today's actual payment revenue
    public BigDecimal getDailyRevenue() throws SQLException {
        return paymentDAO.getDailyRevenue();
    }
}
