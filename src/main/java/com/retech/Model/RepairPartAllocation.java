package com.retech.Model;

import java.math.BigDecimal;

public class RepairPartAllocation {

    private int allocationId;
    private int repairId;
    private int partId;
    private int quantity;

    private BigDecimal recordedUnitPrice;
    private BigDecimal lineTotal;

    public RepairPartAllocation() {
    }

    public RepairPartAllocation(int allocationId, int repairId,
                                int partId, int quantity,
                                BigDecimal recordedUnitPrice,
                                BigDecimal lineTotal) {
        this.allocationId = allocationId;
        this.repairId = repairId;
        this.partId = partId;
        this.quantity = quantity;
        this.recordedUnitPrice = recordedUnitPrice;
        this.lineTotal = lineTotal;
    }

    public int getAllocationId() {
        return allocationId;
    }

    public void setAllocationId(int allocationId) {
        this.allocationId = allocationId;
    }

    public int getRepairId() {
        return repairId;
    }

    public void setRepairId(int repairId) {
        this.repairId = repairId;
    }

    public int getPartId() {
        return partId;
    }

    public void setPartId(int partId) {
        this.partId = partId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getRecordedUnitPrice() {
        return recordedUnitPrice;
    }

    public void setRecordedUnitPrice(BigDecimal recordedUnitPrice) {
        this.recordedUnitPrice = recordedUnitPrice;
    }

    public BigDecimal getLineTotal() {
        return lineTotal;
    }

    public void setLineTotal(BigDecimal lineTotal) {
        this.lineTotal = lineTotal;
    }
}
