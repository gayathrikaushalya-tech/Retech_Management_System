package com.retech.Service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class InvoiceCalculationRulesTest {

    @Test
    void shouldCalculateGrandTotalCorrectly() {

        BigDecimal result =
                InvoiceCalculationRules.calculateGrandTotal(
                        new BigDecimal("5500.00"),
                        new BigDecimal("2000.00")
                );

        assertEquals(
                new BigDecimal("7500.00"),
                result
        );
    }

    @Test
    void shouldCalculateGrandTotalWithDecimalAmounts() {

        BigDecimal result =
                InvoiceCalculationRules.calculateGrandTotal(
                        new BigDecimal("1250.50"),
                        new BigDecimal("750.25")
                );

        assertEquals(
                new BigDecimal("2000.75"),
                result
        );
    }

    @Test
    void shouldAllowZeroAmounts() {

        BigDecimal result =
                InvoiceCalculationRules.calculateGrandTotal(
                        BigDecimal.ZERO,
                        BigDecimal.ZERO
                );

        assertEquals(
                BigDecimal.ZERO,
                result
        );
    }

    @Test
    void shouldRejectNegativePartsTotal() {

        assertThrows(
                IllegalArgumentException.class,
                () -> InvoiceCalculationRules.calculateGrandTotal(
                        new BigDecimal("-100.00"),
                        new BigDecimal("500.00")
                )
        );
    }

    @Test
    void shouldRejectNegativeServiceCharge() {

        assertThrows(
                IllegalArgumentException.class,
                () -> InvoiceCalculationRules.calculateGrandTotal(
                        new BigDecimal("500.00"),
                        new BigDecimal("-100.00")
                )
        );
    }

    @Test
    void shouldRejectNullAmounts() {

        assertThrows(
                IllegalArgumentException.class,
                () -> InvoiceCalculationRules.calculateGrandTotal(
                        null,
                        new BigDecimal("500.00")
                )
        );
    }
}
