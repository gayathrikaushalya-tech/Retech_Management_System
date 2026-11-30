package com.retech.Service;

import com.retech.DAO.RepairDAO;
import com.retech.Model.Repair;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

public class RepairService {

    private final RepairDAO repairDAO = new RepairDAO();

    private static final List<String> VALID_STATUSES =
            Arrays.asList(
                    "Received",
                    "Diagnosing",
                    "In Progress",
                    "Ready for Collection",
                    "Collected",
                    "Cancelled"
            );

    // 1. Register a new repair
    public boolean addRepair(Repair repair) throws SQLException {

        validateRepair(repair);

        if (repair.getRepairCode() == null ||
                repair.getRepairCode().trim().isEmpty()) {

            repair.setRepairCode(generateRepairCode());
        }

        repair.setRepairCode(repair.getRepairCode().trim());

        if (repair.getReceivedDate() == null) {
            repair.setReceivedDate(LocalDate.now());
        }

        if (repair.getStatus() == null ||
                repair.getStatus().trim().isEmpty()) {

            repair.setStatus("Received");
        }

        return repairDAO.saveRepair(repair);
    }

    // 2. Update repair information
    public boolean updateRepair(Repair repair) throws SQLException {

        if (repair == null || repair.getRepairId() <= 0) {
            throw new IllegalArgumentException("Invalid repair record.");
        }

        validateRepair(repair);

        return repairDAO.updateRepair(repair);
    }

    // 3. Change repair status
    public boolean updateRepairStatus(int repairId, String status)
            throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException("Invalid repair ID.");
        }

        if (status == null || !VALID_STATUSES.contains(status)) {
            throw new IllegalArgumentException("Invalid repair status.");
        }

        return repairDAO.updateRepairStatus(repairId, status);
    }

    // 4. Delete repair
    public boolean deleteRepair(int repairId) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException("Invalid repair ID.");
        }

        return repairDAO.deleteRepair(repairId);
    }

    // 5. Find repair by ID
    public Repair getRepairById(int repairId) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException("Invalid repair ID.");
        }

        return repairDAO.getRepairById(repairId);
    }

    // 6. Get all repairs
    public List<Repair> getAllRepairs() throws SQLException {

        return repairDAO.getAllRepairs();
    }

    // 7. Get repairs by status
    public List<Repair> getRepairsByStatus(String status)
            throws SQLException {

        if (status == null || !VALID_STATUSES.contains(status)) {
            throw new IllegalArgumentException("Invalid repair status.");
        }

        return repairDAO.getRepairsByStatus(status);
    }

    // 8. Validate repair information
    private void validateRepair(Repair repair) {

        if (repair == null) {
            throw new IllegalArgumentException(
                    "Repair information is required.");
        }

        if (repair.getCustomerId() <= 0) {
            throw new IllegalArgumentException(
                    "Please select a valid customer.");
        }

        if (repair.getDeviceType() == null ||
                repair.getDeviceType().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Device type is required.");
        }

        if (repair.getBrand() == null ||
                repair.getBrand().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Device brand is required.");
        }

        if (repair.getReportedFault() == null ||
                repair.getReportedFault().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Reported fault is required.");
        }

        if (repair.getServiceCharge() == null ||
                repair.getServiceCharge().compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Please enter a valid service charge.");
        }

        if (repair.getReceivedDate() != null &&
                repair.getReceivedDate().isAfter(LocalDate.now())) {

            throw new IllegalArgumentException(
                    "Received date cannot be in the future.");
        }

        if (repair.getEstimatedCompletionDate() != null &&
                repair.getReceivedDate() != null &&
                repair.getEstimatedCompletionDate()
                        .isBefore(repair.getReceivedDate())) {

            throw new IllegalArgumentException(
                    "Estimated completion date cannot be before received date.");
        }

        if (repair.getStatus() != null &&
                !repair.getStatus().trim().isEmpty() &&
                !VALID_STATUSES.contains(repair.getStatus())) {

            throw new IllegalArgumentException(
                    "Invalid repair status.");
        }
    }

    // 9. Generate repair code
    private String generateRepairCode() {

        return "REP-" + System.currentTimeMillis();
    }
}
