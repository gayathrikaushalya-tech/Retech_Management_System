package com.retech.Model;

import java.math.BigDecimal;

public class SparePart {

    private int partId;
    private String partCode;
    private String partName;
    private String category;
    private String compatibleDevice;
    private BigDecimal unitPrice;
    private int stockQuantity;
    private int reorderLevel;

    // Default constructor
    public SparePart() {
    }

    // Parameterized constructor
    public SparePart(int partId, String partCode,
                     String partName, String category,
                     String compatibleDevice,
                     BigDecimal unitPrice,
                     int stockQuantity, int reorderLevel) {

        this.partId = partId;
        this.partCode = partCode;
        this.partName = partName;
        this.category = category;
        this.compatibleDevice = compatibleDevice;
        this.unitPrice = unitPrice;
        this.stockQuantity = stockQuantity;
        this.reorderLevel = reorderLevel;
    }

    public int getPartId() {
        return partId;
    }

    public void setPartId(int partId) {
        this.partId = partId;
    }

    public String getPartCode() {
        return partCode;
    }

    public void setPartCode(String partCode) {
        this.partCode = partCode;
    }

    public String getPartName() {
        return partName;
    }

    public void setPartName(String partName) {
        this.partName = partName;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getCompatibleDevice() {
        return compatibleDevice;
    }

    public void setCompatibleDevice(String compatibleDevice) {
        this.compatibleDevice = compatibleDevice;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(int stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(int reorderLevel) {
        this.reorderLevel = reorderLevel;
    }

    // Check whether stock is low
    public boolean isLowStock() {
        return stockQuantity <= reorderLevel;
    }
}
