package com.retech.Service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class PaymentCalculationRulesTest {

    // 1. Cash payment with change
    @Test
    void shouldCalculateCashChange() {

        BigDecimal change =
                PaymentCalculationRules.calculateChange(
                        new BigDecimal("10000.00"),
                        new BigDecimal("7500.00"),
                        "Cash"
                );

        assertEquals(
                0,
                new BigDecimal("2500.00").compareTo(change)
        );
    }

    // 2. Cash payment with exact amount
    @Test
    void shouldAcceptExactCashPayment() {

        BigDecimal change =
                PaymentCalculationRules.calculateChange(
                        new BigDecimal("7500.00"),
                        new BigDecimal("7500.00"),
                        "Cash"
                );

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(change)
        );
    }

    // 3. Card payment with exact amount
    @Test
    void shouldAcceptExactCardPayment() {

        BigDecimal change =
                PaymentCalculationRules.calculateChange(
                        new BigDecimal("7500.00"),
                        new BigDecimal("7500.00"),
                        "Card"
                );

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(change)
        );
    }

    // 4. Reject insufficient cash payment
    @Test
    void shouldRejectInsufficientCashPayment() {

        assertThrows(
                IllegalArgumentException.class,
                () -> PaymentCalculationRules.calculateChange(
                        new BigDecimal("5000.00"),
                        new BigDecimal("7500.00"),
                        "Cash"
                )
        );
    }

    // 5. Reject card payment above invoice total
    @Test
    void shouldRejectCardPaymentAboveInvoiceTotal() {

        assertThrows(
                IllegalArgumentException.class,
                () -> PaymentCalculationRules.calculateChange(
                        new BigDecimal("8000.00"),
                        new BigDecimal("7500.00"),
                        "Card"
                )
        );
    }

    // 6. Reject card payment below invoice total
    @Test
    void shouldRejectCardPaymentBelowInvoiceTotal() {

        assertThrows(
                IllegalArgumentException.class,
                () -> PaymentCalculationRules.calculateChange(
                        new BigDecimal("7000.00"),
                        new BigDecimal("7500.00"),
                        "Card"
                )
        );
    }

    // 7. Reject invalid payment method
    @Test
    void shouldRejectInvalidPaymentMethod() {

        assertThrows(
                IllegalArgumentException.class,
                () -> PaymentCalculationRules.calculateChange(
                        new BigDecimal("7500.00"),
                        new BigDecimal("7500.00"),
                        "Cheque"
                )
        );
    }

    // 8. Reject null payment amount
    @Test
    void shouldRejectNullPaymentAmount() {

        assertThrows(
                IllegalArgumentException.class,
                () -> PaymentCalculationRules.calculateChange(
                        null,
                        new BigDecimal("7500.00"),
                        "Cash"
                )
        );
    }

    // 9. Calculate actual paid amount after change
    @Test
    void shouldCalculateActualPaidAmount() {

        BigDecimal actualPaid =
                PaymentCalculationRules.calculateActualPaid(
                        new BigDecimal("10000.00"),
                        new BigDecimal("2500.00")
                );

        assertEquals(
                0,
                new BigDecimal("7500.00").compareTo(actualPaid)
        );
    }

    // 10. Recognise a fully paid invoice
    @Test
    void shouldRecogniseFullyPaidInvoice() {

        boolean result =
                PaymentCalculationRules.isFullyPaid(
                        new BigDecimal("7500.00"),
                        new BigDecimal("10000.00"),
                        new BigDecimal("2500.00")
                );

        assertTrue(result);
    }

    // 11. Reject an underpaid invoice
    @Test
    void shouldRejectUnderpaidInvoice() {

        boolean result =
                PaymentCalculationRules.isFullyPaid(
                        new BigDecimal("7500.00"),
                        new BigDecimal("7000.00"),
                        BigDecimal.ZERO
                );

        assertFalse(result);
    }

    // 12. Reject invalid change amount
    @Test
    void shouldRejectChangeGreaterThanAmountPaid() {

        assertThrows(
                IllegalArgumentException.class,
                () -> PaymentCalculationRules.calculateActualPaid(
                        new BigDecimal("5000.00"),
                        new BigDecimal("6000.00")
                )
        );
    }

    // 13. Reject negative invoice total
    @Test
    void shouldRejectNegativeInvoiceTotal() {

        assertThrows(
                IllegalArgumentException.class,
                () -> PaymentCalculationRules.calculateChange(
                        new BigDecimal("5000.00"),
                        new BigDecimal("-100.00"),
                        "Cash"
                )
        );
    }

    // 14. Accept payment method regardless of letter case
    @Test
    void shouldAcceptCashMethodRegardlessOfCase() {

        BigDecimal change =
                PaymentCalculationRules.calculateChange(
                        new BigDecimal("8000.00"),
                        new BigDecimal("7500.00"),
                        "cash"
                );

        assertEquals(
                0,
                new BigDecimal("500.00").compareTo(change)
        );
    }
}
