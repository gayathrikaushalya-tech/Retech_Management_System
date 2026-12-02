package com.retech.Service;

import com.retech.DAO.RepairDAO;
import com.retech.Model.Repair;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

public class RepairService {

    private final RepairDAO repairDAO = new RepairDAO();

    private static final List<String> ALLOWED_STATUSES = Arrays.asList(
            "Received",
            "Diagnosing",
            "In Progress",
            "Ready for Collection",
            "Collected",
            "Cancelled"
    );

    public boolean addRepair(Repair repair) throws SQLException {

        validateRepair(repair);

        if (repair.getReceivedDate() == null) {
            repair.setReceivedDate(LocalDate.now());
        }

        if (repair.getStatus() == null || repair.getStatus().isBlank()) {
            repair.setStatus("Received");
        }

        if (repair.getRepairCode() == null ||
                repair.getRepairCode().isBlank()) {
            repair.setRepairCode(
                    "REP-" + System.currentTimeMillis()
            );
        }

        return repairDAO.saveRepair(repair);
    }

    public boolean updateRepair(Repair repair) throws SQLException {

        validateRepair(repair);

        if (repair.getRepairId() <= 0) {
            throw new IllegalArgumentException("Invalid repair ID.");
        }

        return repairDAO.updateRepair(repair);
    }

    public boolean updateRepairStatus(int repairId, String status)
            throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException("Invalid repair ID.");
        }

        if (status == null || !ALLOWED_STATUSES.contains(status)) {
            throw new IllegalArgumentException(
                    "Please select a valid repair status."
            );
        }

        return repairDAO.updateRepairStatus(repairId, status);
    }

    public boolean deleteRepair(int repairId) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException("Invalid repair ID.");
        }

        return repairDAO.deleteRepair(repairId);
    }

    public Repair getRepairById(int repairId) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException("Invalid repair ID.");
        }

        return repairDAO.getRepairById(repairId);
    }

    public List<Repair> getAllRepairs() throws SQLException {
        return repairDAO.getAllRepairs();
    }

    public List<Repair> getRepairsByStatus(String status)
            throws SQLException {

        if (status == null || !ALLOWED_STATUSES.contains(status)) {
            throw new IllegalArgumentException(
                    "Please select a valid repair status."
            );
        }

        return repairDAO.getRepairsByStatus(status);
    }

    private void validateRepair(Repair repair) {

        if (repair == null) {
            throw new IllegalArgumentException(
                    "Repair information is required."
            );
        }

        if (repair.getCustomerId() <= 0) {
            throw new IllegalArgumentException(
                    "Please select a valid customer."
            );
        }

        if (isEmpty(repair.getDeviceType())) {
            throw new IllegalArgumentException(
                    "Device type is required."
            );
        }

        if (isEmpty(repair.getBrand())) {
            throw new IllegalArgumentException(
                    "Device brand is required."
            );
        }

        if (isEmpty(repair.getModel())) {
            throw new IllegalArgumentException(
                    "Device model is required."
            );
        }

        if (isEmpty(repair.getReportedFault())) {
            throw new IllegalArgumentException(
                    "Reported fault is required."
            );
        }

        if (repair.getServiceCharge() == null ||
                repair.getServiceCharge().signum() < 0) {
            throw new IllegalArgumentException(
                    "Service charge must be zero or greater."
            );
        }

        if (repair.getEstimatedCompletionDate() == null) {
            throw new IllegalArgumentException(
                    "Please select an estimated completion date."
            );
        }

        if (repair.getReceivedDate() != null &&
                repair.getEstimatedCompletionDate()
                        .isBefore(repair.getReceivedDate())) {
            throw new IllegalArgumentException(
                    "Estimated completion date cannot be before received date."
            );
        }

        if (repair.getStatus() != null &&
                !repair.getStatus().isBlank() &&
                !ALLOWED_STATUSES.contains(repair.getStatus())) {
            throw new IllegalArgumentException(
                    "Please select a valid repair status."
            );
        }
    }

    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }
}
