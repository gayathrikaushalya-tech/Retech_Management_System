package com.retech.Service;

import java.math.BigDecimal;

public class InvoiceCalculationRules {

    private InvoiceCalculationRules() {
        // Prevent object creation.
    }

    public static BigDecimal calculateGrandTotal(
            BigDecimal partsTotal,
            BigDecimal serviceCharge) {

        if (partsTotal == null || serviceCharge == null) {
            throw new IllegalArgumentException(
                    "Invoice amounts cannot be empty.");
        }

        if (partsTotal.signum() < 0 ||
                serviceCharge.signum() < 0) {

            throw new IllegalArgumentException(
                    "Invoice amounts cannot be negative.");
        }

        return partsTotal.add(serviceCharge);
    }
}
