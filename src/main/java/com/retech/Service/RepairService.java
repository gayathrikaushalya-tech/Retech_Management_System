package com.retech.Service;

import com.retech.DAO.RepairDAO;
import com.retech.Model.Repair;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class RepairService {

    private final RepairDAO repairDAO = new RepairDAO();

    // All permitted repair statuses
    private static final List<String> ALLOWED_STATUSES =
            Arrays.asList(
                    "Received",
                    "Diagnosing",
                    "In Progress",
                    "Ready for Collection",
                    "Collected",
                    "Cancelled"
            );

    // Normal repair status transitions
    private static final Map<String, List<String>> ALLOWED_TRANSITIONS =
            Map.of(
                    "Received",
                    List.of("Diagnosing", "Cancelled"),

                    "Diagnosing",
                    List.of("In Progress", "Cancelled"),

                    "In Progress",
                    List.of("Ready for Collection", "Cancelled"),

                    "Ready for Collection",
                    List.of("Collected", "Cancelled"),

                    "Collected",
                    List.of(),

                    "Cancelled",
                    List.of()
            );

    // 1. Register a new repair
    public boolean addRepair(Repair repair) throws SQLException {

        if (repair == null) {
            throw new IllegalArgumentException(
                    "Repair information is required."
            );
        }

        // Automatically set received date
        if (repair.getReceivedDate() == null) {
            repair.setReceivedDate(LocalDate.now());
        }

        // Every new repair starts with Received status
        repair.setStatus("Received");

        // Generate repair code if not provided
        if (repair.getRepairCode() == null ||
                repair.getRepairCode().isBlank()) {

            repair.setRepairCode(
                    "REP-" + System.currentTimeMillis()
            );
        }

        validateRepair(repair);

        return repairDAO.saveRepair(repair);
    }

    // 2. Update repair details without changing status
    public boolean updateRepair(Repair repair) throws SQLException {

        if (repair == null) {
            throw new IllegalArgumentException(
                    "Repair information is required."
            );
        }

        if (repair.getRepairId() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID."
            );
        }

        Repair existing =
                repairDAO.getRepairById(repair.getRepairId());

        if (existing == null) {
            throw new IllegalArgumentException(
                    "Repair not found."
            );
        }

        // Do not allow normal updates to change repair status
        repair.setStatus(existing.getStatus());

        // Preserve original received date
        repair.setReceivedDate(existing.getReceivedDate());

        validateRepair(repair);

        return repairDAO.updateRepair(repair);
    }

    // 3. Update repair status
    public boolean updateRepairStatus(
            int repairId, String status) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID."
            );
        }

        if (status == null ||
                !ALLOWED_STATUSES.contains(status)) {

            throw new IllegalArgumentException(
                    "Please select a valid repair status."
            );
        }

        // Cancellation must use a separate cancellation process
        if ("Cancelled".equals(status)) {

            throw new IllegalArgumentException(
                    "Please use the Cancel Repair function."
            );
        }

        Repair existing =
                repairDAO.getRepairById(repairId);

        if (existing == null) {
            throw new IllegalArgumentException(
                    "Repair not found."
            );
        }

        // Validate the requested status transition
        validateStatusTransition(
                existing.getStatus(),
                status
        );

        // Update through DAO
        return repairDAO.updateRepairStatus(
                repairId,
                status
        );
    }

    // 4. Delete repair
    public boolean deleteRepair(int repairId)
            throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID."
            );
        }

        Repair existing =
                repairDAO.getRepairById(repairId);

        if (existing == null) {
            throw new IllegalArgumentException(
                    "Repair not found."
            );
        }

        if ("Collected".equals(existing.getStatus())) {
            throw new IllegalArgumentException(
                    "Collected repairs cannot be deleted."
            );
        }

        if ("Cancelled".equals(existing.getStatus())) {
            throw new IllegalArgumentException(
                    "Cancelled repair records should be retained."
            );
        }

        return repairDAO.deleteRepair(repairId);
    }

    // 5. Get repair by ID
    public Repair getRepairById(int repairId)
            throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID."
            );
        }

        return repairDAO.getRepairById(repairId);
    }

    // 6. Get all repairs
    public List<Repair> getAllRepairs()
            throws SQLException {

        return repairDAO.getAllRepairs();
    }

    // 7. Get repairs by status
    public List<Repair> getRepairsByStatus(String status)
            throws SQLException {

        if (status == null ||
                !ALLOWED_STATUSES.contains(status)) {

            throw new IllegalArgumentException(
                    "Please select a valid repair status."
            );
        }

        return repairDAO.getRepairsByStatus(status);
    }

    // 8. Validate repair information
    private void validateRepair(Repair repair) {

        if (repair == null) {
            throw new IllegalArgumentException(
                    "Repair information is required."
            );
        }

        // Customer validation
        if (repair.getCustomerId() <= 0) {
            throw new IllegalArgumentException(
                    "Please select a valid customer."
            );
        }

        // Device type
        if (isEmpty(repair.getDeviceType())) {
            throw new IllegalArgumentException(
                    "Device type is required."
            );
        }

        // Brand
        if (isEmpty(repair.getBrand())) {
            throw new IllegalArgumentException(
                    "Device brand is required."
            );
        }

        // Model
        if (isEmpty(repair.getModel())) {
            throw new IllegalArgumentException(
                    "Device model is required."
            );
        }

        // Reported fault
        if (isEmpty(repair.getReportedFault())) {
            throw new IllegalArgumentException(
                    "Reported fault is required."
            );
        }

        // Service charge
        if (repair.getServiceCharge() == null ||
                repair.getServiceCharge().signum() < 0) {

            throw new IllegalArgumentException(
                    "Service charge must be zero or greater."
            );
        }

        // Received date
        if (repair.getReceivedDate() == null) {
            throw new IllegalArgumentException(
                    "Received date is required."
            );
        }

        // Estimated completion date
        if (repair.getEstimatedCompletionDate() == null) {
            throw new IllegalArgumentException(
                    "Please select an estimated completion date."
            );
        }

        // Date validation
        if (repair.getEstimatedCompletionDate()
                .isBefore(repair.getReceivedDate())) {

            throw new IllegalArgumentException(
                    "Estimated completion date cannot be before received date."
            );
        }

        // Status validation
        if (repair.getStatus() == null ||
                !ALLOWED_STATUSES.contains(repair.getStatus())) {

            throw new IllegalArgumentException(
                    "Please select a valid repair status."
            );
        }
    }

    // 9. Validate repair status transitions
    private void validateStatusTransition(
            String currentStatus,
            String newStatus) {

        if (currentStatus == null || newStatus == null) {
            throw new IllegalArgumentException(
                    "Repair status cannot be empty."
            );
        }

        // Allow keeping the same status
        if (currentStatus.equals(newStatus)) {
            return;
        }

        List<String> allowedTransitions =
                ALLOWED_TRANSITIONS.get(currentStatus);

        if (allowedTransitions == null ||
                !allowedTransitions.contains(newStatus)) {

            if (allowedTransitions == null ||
                    allowedTransitions.isEmpty()) {

                throw new IllegalArgumentException(
                        "A repair with status " + currentStatus +
                                " cannot be changed."
                );
            }

            throw new IllegalArgumentException(
                    "Invalid repair status transition.\n\n" +
                            "Current status: " + currentStatus +
                            "\nAllowed next statuses: " +
                            String.join(", ", allowedTransitions)
            );
        }
    }

    // 10. Check empty values
    private boolean isEmpty(String value) {

        return value == null ||
                value.trim().isEmpty();
    }
}
