package com.retech.Service;

import java.math.BigDecimal;

public final class PaymentCalculationRules {

    private PaymentCalculationRules() {
        // Prevent object creation.
    }

    public static BigDecimal calculateChange(
            BigDecimal amountPaid,
            BigDecimal invoiceTotal,
            String paymentMethod) {

        if (amountPaid == null || invoiceTotal == null) {
            throw new IllegalArgumentException(
                    "Payment amounts cannot be empty.");
        }

        if (amountPaid.signum() <= 0 ||
                invoiceTotal.signum() < 0) {
            throw new IllegalArgumentException(
                    "Invalid payment amounts.");
        }

        if (paymentMethod == null) {
            throw new IllegalArgumentException(
                    "Payment method is required.");
        }

        paymentMethod = paymentMethod.trim();

        if ("Cash".equalsIgnoreCase(paymentMethod)) {

            if (amountPaid.compareTo(invoiceTotal) < 0) {
                throw new IllegalArgumentException(
                        "Insufficient cash payment.");
            }

            return amountPaid.subtract(invoiceTotal);

        } else if ("Card".equalsIgnoreCase(paymentMethod)) {

            if (amountPaid.compareTo(invoiceTotal) != 0) {
                throw new IllegalArgumentException(
                        "Card payment must equal the invoice total.");
            }

            return BigDecimal.ZERO;

        } else {
            throw new IllegalArgumentException(
                    "Payment method must be Cash or Card.");
        }
    }

    public static BigDecimal calculateActualPaid(
            BigDecimal amountPaid,
            BigDecimal changeAmount) {

        if (amountPaid == null || changeAmount == null) {
            throw new IllegalArgumentException(
                    "Payment amounts cannot be empty.");
        }

        if (amountPaid.signum() <= 0 ||
                changeAmount.signum() < 0 ||
                changeAmount.compareTo(amountPaid) > 0) {
            throw new IllegalArgumentException(
                    "Invalid payment or change amount.");
        }

        return amountPaid.subtract(changeAmount);
    }

    public static boolean isFullyPaid(
            BigDecimal grandTotal,
            BigDecimal amountPaid,
            BigDecimal changeAmount) {

        if (grandTotal == null) {
            return false;
        }

        if (grandTotal.signum() < 0) {
            return false;
        }

        try {
            BigDecimal actualPaid =
                    calculateActualPaid(amountPaid, changeAmount);

            return actualPaid.compareTo(grandTotal) >= 0;

        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
