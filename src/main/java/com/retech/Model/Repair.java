package com.retech.Model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Repair {

    private int repairId;
    private String repairCode;
    private int customerId;

    private String deviceType;
    private String brand;
    private String model;
    private String serialNumber;

    private String reportedFault;
    private String diagnosis;

    private String technician;
    private String technicianNotes;

    private LocalDate receivedDate;
    private LocalDate estimatedCompletionDate;

    private BigDecimal serviceCharge;

    private String status;

    // Default constructor
    public Repair() {
    }

    // Parameterized constructor
    public Repair(int repairId, String repairCode,
                  int customerId, String deviceType,
                  String brand, String model,
                  String serialNumber, String reportedFault,
                  String diagnosis, String technician,
                  String technicianNotes,
                  LocalDate receivedDate,
                  LocalDate estimatedCompletionDate,
                  BigDecimal serviceCharge, String status) {

        this.repairId = repairId;
        this.repairCode = repairCode;
        this.customerId = customerId;
        this.deviceType = deviceType;
        this.brand = brand;
        this.model = model;
        this.serialNumber = serialNumber;
        this.reportedFault = reportedFault;
        this.diagnosis = diagnosis;
        this.technician = technician;
        this.technicianNotes = technicianNotes;
        this.receivedDate = receivedDate;
        this.estimatedCompletionDate = estimatedCompletionDate;
        this.serviceCharge = serviceCharge;
        this.status = status;
    }

    public int getRepairId() {
        return repairId;
    }

    public void setRepairId(int repairId) {
        this.repairId = repairId;
    }

    public String getRepairCode() {
        return repairCode;
    }

    public void setRepairCode(String repairCode) {
        this.repairCode = repairCode;
    }

    public int getCustomerId() {
        return customerId;
    }

    public void setCustomerId(int customerId) {
        this.customerId = customerId;
    }

    public String getDeviceType() {
        return deviceType;
    }

    public void setDeviceType(String deviceType) {
        this.deviceType = deviceType;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public void setSerialNumber(String serialNumber) {
        this.serialNumber = serialNumber;
    }

    public String getReportedFault() {
        return reportedFault;
    }

    public void setReportedFault(String reportedFault) {
        this.reportedFault = reportedFault;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public void setDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis;
    }

    public String getTechnician() {
        return technician;
    }

    public void setTechnician(String technician) {
        this.technician = technician;
    }

    public String getTechnicianNotes() {
        return technicianNotes;
    }

    public void setTechnicianNotes(String technicianNotes) {
        this.technicianNotes = technicianNotes;
    }

    public LocalDate getReceivedDate() {
        return receivedDate;
    }

    public void setReceivedDate(LocalDate receivedDate) {
        this.receivedDate = receivedDate;
    }

    public LocalDate getEstimatedCompletionDate() {
        return estimatedCompletionDate;
    }

    public void setEstimatedCompletionDate(
            LocalDate estimatedCompletionDate) {
        this.estimatedCompletionDate = estimatedCompletionDate;
    }

    public BigDecimal getServiceCharge() {
        return serviceCharge;
    }

    public void setServiceCharge(BigDecimal serviceCharge) {
        this.serviceCharge = serviceCharge;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
