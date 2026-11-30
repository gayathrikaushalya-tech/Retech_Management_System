package com.retech.Model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Invoice {

    private int invoiceId;
    private String invoiceCode;
    private int repairId;

    private BigDecimal partsTotal;
    private BigDecimal serviceCharge;
    private BigDecimal grandTotal;

    private LocalDateTime invoiceDate;

    public Invoice() {
    }

    public Invoice(int invoiceId, String invoiceCode, int repairId,
                   BigDecimal partsTotal, BigDecimal serviceCharge,
                   BigDecimal grandTotal, LocalDateTime invoiceDate) {

        this.invoiceId = invoiceId;
        this.invoiceCode = invoiceCode;
        this.repairId = repairId;
        this.partsTotal = partsTotal;
        this.serviceCharge = serviceCharge;
        this.grandTotal = grandTotal;
        this.invoiceDate = invoiceDate;
    }

    public int getInvoiceId() {
        return invoiceId;
    }

    public void setInvoiceId(int invoiceId) {
        this.invoiceId = invoiceId;
    }

    public String getInvoiceCode() {
        return invoiceCode;
    }

    public void setInvoiceCode(String invoiceCode) {
        this.invoiceCode = invoiceCode;
    }

    public int getRepairId() {
        return repairId;
    }

    public void setRepairId(int repairId) {
        this.repairId = repairId;
    }

    public BigDecimal getPartsTotal() {
        return partsTotal;
    }

    public void setPartsTotal(BigDecimal partsTotal) {
        this.partsTotal = partsTotal;
    }

    public BigDecimal getServiceCharge() {
        return serviceCharge;
    }

    public void setServiceCharge(BigDecimal serviceCharge) {
        this.serviceCharge = serviceCharge;
    }

    public BigDecimal getGrandTotal() {
        return grandTotal;
    }

    public void setGrandTotal(BigDecimal grandTotal) {
        this.grandTotal = grandTotal;
    }

    public LocalDateTime getInvoiceDate() {
        return invoiceDate;
    }

    public void setInvoiceDate(LocalDateTime invoiceDate) {
        this.invoiceDate = invoiceDate;
    }
}
