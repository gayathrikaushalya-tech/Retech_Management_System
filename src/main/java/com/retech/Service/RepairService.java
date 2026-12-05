package com.retech.Service;

import com.retech.DAO.RepairDAO;
import com.retech.DAO.InvoiceDAO;
import com.retech.DAO.PaymentDAO;
import com.retech.Model.Repair;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

public class RepairService {

    private final RepairDAO repairDAO = new RepairDAO();
    private final InvoiceDAO invoiceDAO = new InvoiceDAO();
    private final PaymentDAO paymentDAO = new PaymentDAO();

    private static final List<String> REPAIR_STATUSES =
            Arrays.asList(
                    "Received",
                    "Diagnosing",
                    "In Progress",
                    "Ready for Collection",
                    "Collected"
            );

    private static final String CANCELLED = "Cancelled";

    // 1. Register a new repair
    public boolean addRepair(Repair repair) throws SQLException {

        validateRepair(repair);

        if (repair.getReceivedDate() == null) {
            repair.setReceivedDate(LocalDate.now());
        }

        repair.setStatus("Received");

        if (repair.getRepairCode() == null ||
                repair.getRepairCode().isBlank()) {

            repair.setRepairCode(
                    "REP-" + System.currentTimeMillis()
            );
        }

        return repairDAO.saveRepair(repair);
    }

    // 2. Update repair details
    public boolean updateRepair(Repair repair) throws SQLException {

        validateRepair(repair);

        if (repair.getRepairId() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID."
            );
        }

        Repair existing =
                repairDAO.getRepairById(repair.getRepairId());

        if (existing == null) {
            throw new IllegalArgumentException(
                    "Repair record not found."
            );
        }

        // Status must only be changed through updateRepairStatus().
        repair.setStatus(existing.getStatus());

        return repairDAO.updateRepair(repair);
    }

    // 3. Enforce repair status sequence
    public boolean updateRepairStatus(
            int repairId, String newStatus)
            throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID."
            );
        }

        if (newStatus == null || newStatus.isBlank()) {
            throw new IllegalArgumentException(
                    "Please select a repair status."
            );
        }

        Repair repair = repairDAO.getRepairById(repairId);

        if (repair == null) {
            throw new IllegalArgumentException(
                    "Repair record not found."
            );
        }

        String currentStatus = repair.getStatus();

        if (currentStatus == null) {
            throw new IllegalArgumentException(
                    "Current repair status is invalid."
            );
        }

        // Cancelled repairs cannot be restarted.
        if (CANCELLED.equals(currentStatus)) {
            throw new IllegalArgumentException(
                    "Cancelled repairs cannot be reopened."
            );
        }

        // Collected repairs cannot be changed.
        if ("Collected".equals(currentStatus)) {
            throw new IllegalArgumentException(
                    "Collected repairs cannot be modified."
            );
        }

        // Handle cancellation separately.
        if (CANCELLED.equals(newStatus)) {
            throw new IllegalArgumentException(
                    "Use the cancellation process to cancel a repair."
            );
        }

        int currentIndex =
                REPAIR_STATUSES.indexOf(currentStatus);

        int newIndex =
                REPAIR_STATUSES.indexOf(newStatus);

        if (currentIndex == -1 || newIndex == -1) {
            throw new IllegalArgumentException(
                    "Invalid repair status."
            );
        }

        // Only allow moving to the next status.
        if (newIndex != currentIndex + 1) {
            throw new IllegalArgumentException(
                    "Invalid status transition. " +
                            "Repair status must follow this order: " +
                            "Received > Diagnosing > In Progress > " +
                            "Ready for Collection > Collected."
            );
        }

        // Collection requires a fully paid invoice.
        if ("Collected".equals(newStatus)) {

            var invoice =
                    invoiceDAO.getInvoiceByRepairId(repairId);

            if (invoice == null) {
                throw new IllegalArgumentException(
                        "An invoice must be generated before collection."
                );
            }

            if (!paymentDAO.isInvoicePaid(
                    invoice.getInvoiceId())) {

                throw new IllegalArgumentException(
                        "Full payment is required before collecting the device."
                );
            }
        }

        return repairDAO.updateRepairStatus(
                repairId, newStatus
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

        return repairDAO.deleteRepair(repairId);
    }

    // 5. Find repair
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
                (!REPAIR_STATUSES.contains(status)
                        && !CANCELLED.equals(status))) {

            throw new IllegalArgumentException(
                    "Please select a valid repair status."
            );
        }

        return repairDAO.getRepairsByStatus(status);
    }

    // 8. Validate repair details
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
    }

    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }
}
