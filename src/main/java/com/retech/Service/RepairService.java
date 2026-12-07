package com.retech.Service;

import com.retech.DAO.RepairDAO;
import com.retech.DAO.InvoiceDAO;
import com.retech.DAO.PaymentDAO;
import com.retech.Model.Repair;
import com.retech.Model.Invoice;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class RepairService {

    private final RepairDAO repairDAO = new RepairDAO();
    private final InvoiceDAO invoiceDAO = new InvoiceDAO();
    private final PaymentDAO paymentDAO = new PaymentDAO();

    private static final List<String> ALLOWED_STATUSES = Arrays.asList(
            "Received",
            "Diagnosing",
            "In Progress",
            "Ready for Collection",
            "Collected",
            "Cancelled"
    );

    private static final Map<String, List<String>> ALLOWED_TRANSITIONS =
            Map.of(
                    "Received", List.of("Diagnosing"),
                    "Diagnosing", List.of("In Progress"),
                    "In Progress", List.of("Ready for Collection"),
                    "Ready for Collection", List.of("Collected"),
                    "Collected", List.of(),
                    "Cancelled", List.of()
            );

    // 1. Register a new repair
    public boolean addRepair(Repair repair) throws SQLException {

        if (repair == null) {
            throw new IllegalArgumentException(
                    "Repair information is required.");
        }

        if (repair.getReceivedDate() == null) {
            repair.setReceivedDate(LocalDate.now());
        }

        repair.setStatus("Received");

        if (isEmpty(repair.getRepairCode())) {
            repair.setRepairCode(
                    "REP-" + System.currentTimeMillis());
        }

        validateRepair(repair);

        return repairDAO.saveRepair(repair);
    }

    // 2. Update repair details AND selected status
    public boolean updateRepair(Repair repair) throws SQLException {

        if (repair == null) {
            throw new IllegalArgumentException(
                    "Repair information is required.");
        }

        if (repair.getRepairId() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID.");
        }

        Repair existing =
                repairDAO.getRepairById(repair.getRepairId());

        if (existing == null) {
            throw new IllegalArgumentException(
                    "Repair not found.");
        }

        if ("Collected".equals(existing.getStatus())) {
            throw new IllegalArgumentException(
                    "Collected repair details cannot be modified.");
        }

        if ("Cancelled".equals(existing.getStatus())) {
            throw new IllegalArgumentException(
                    "Cancelled repair details cannot be modified.");
        }

        // Preserve the original repair date.
        repair.setReceivedDate(existing.getReceivedDate());

        // Keep the existing status only if no new status was selected.
        String newStatus = repair.getStatus();

        if (isEmpty(newStatus)) {
            newStatus = existing.getStatus();
        }

        if (!ALLOWED_STATUSES.contains(newStatus)) {
            throw new IllegalArgumentException(
                    "Please select a valid repair status.");
        }

        // Cancellation must use the separate cancellation operation.
        if ("Cancelled".equals(newStatus)) {
            throw new IllegalArgumentException(
                    "Please use the cancel repair operation to cancel this repair.");
        }

        // Validate the selected status transition.
        if (!existing.getStatus().equals(newStatus)) {
            validateStatusTransition(
                    existing.getStatus(), newStatus);
        }

        // IMPORTANT: Pass the newly selected status to the DAO.
        repair.setStatus(newStatus);

        validateRepair(repair);

        if (repair.getEstimatedCompletionDate() != null &&
                repair.getReceivedDate() != null &&
                repair.getEstimatedCompletionDate()
                        .isBefore(repair.getReceivedDate())) {

            throw new IllegalArgumentException(
                    "Estimated completion date cannot be before received date.");
        }

        // RepairDAO saves the new status together with the other details.
        return repairDAO.updateRepair(repair);
    }

    // 3. Update repair status separately
    public boolean updateRepairStatus(
            int repairId, String newStatus) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID.");
        }

        if (isEmpty(newStatus) ||
                !ALLOWED_STATUSES.contains(newStatus)) {

            throw new IllegalArgumentException(
                    "Please select a valid repair status.");
        }

        if ("Cancelled".equals(newStatus)) {
            throw new IllegalArgumentException(
                    "Please use the cancel repair operation to cancel this repair.");
        }

        Repair existing = repairDAO.getRepairById(repairId);

        if (existing == null) {
            throw new IllegalArgumentException(
                    "Repair not found.");
        }

        validateStatusTransition(
                existing.getStatus(), newStatus);

        if ("Collected".equals(newStatus)) {

            Invoice invoice =
                    invoiceDAO.getInvoiceByRepairId(repairId);

            if (invoice == null) {
                throw new IllegalArgumentException(
                        "An invoice must be generated before collecting this repair.");
            }

            boolean fullyPaid =
                    paymentDAO.isInvoicePaid(invoice.getInvoiceId());

            if (!fullyPaid) {
                throw new IllegalArgumentException(
                        "This repair cannot be collected until the full invoice amount is paid.");
            }
        }

        return repairDAO.updateRepairStatus(
                repairId, newStatus);
    }

    // 4. Cancel repair
    public boolean cancelRepair(int repairId) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID.");
        }

        Repair existing = repairDAO.getRepairById(repairId);

        if (existing == null) {
            throw new IllegalArgumentException(
                    "Repair not found.");
        }

        if ("Cancelled".equals(existing.getStatus())) {
            throw new IllegalArgumentException(
                    "This repair is already cancelled.");
        }

        if ("Collected".equals(existing.getStatus())) {
            throw new IllegalArgumentException(
                    "A collected repair cannot be cancelled.");
        }

        return repairDAO.cancelRepair(repairId);
    }

    // 5. Delete repair
    public boolean deleteRepair(int repairId) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID.");
        }

        Repair existing = repairDAO.getRepairById(repairId);

        if (existing == null) {
            throw new IllegalArgumentException(
                    "Repair not found.");
        }

        if ("Collected".equals(existing.getStatus())) {
            throw new IllegalArgumentException(
                    "Collected repairs cannot be deleted.");
        }

        if ("Cancelled".equals(existing.getStatus())) {
            throw new IllegalArgumentException(
                    "Cancelled repair records should be retained for history.");
        }

        return repairDAO.deleteRepair(repairId);
    }

    // 6. Get repair by ID
    public Repair getRepairById(int repairId) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID.");
        }

        return repairDAO.getRepairById(repairId);
    }

    // 7. Get all repairs
    public List<Repair> getAllRepairs() throws SQLException {
        return repairDAO.getAllRepairs();
    }

    // 8. Get repairs by status
    public List<Repair> getRepairsByStatus(
            String status) throws SQLException {

        if (isEmpty(status) ||
                !ALLOWED_STATUSES.contains(status)) {

            throw new IllegalArgumentException(
                    "Please select a valid repair status.");
        }

        return repairDAO.getRepairsByStatus(status);
    }

    // 9. Get the number of repairs ready for collection
    public int getReadyForCollectionCount() throws SQLException {
        return repairDAO.getReadyForCollectionCount();
    }

    // 10. Get the five most recent repairs
    public List<Repair> getRecentRepairs() throws SQLException {
        return repairDAO.getRecentRepairs();
    }

    // 11. Validate repair details
    private void validateRepair(Repair repair) {

        if (repair == null) {
            throw new IllegalArgumentException(
                    "Repair information is required.");
        }

        if (repair.getCustomerId() <= 0) {
            throw new IllegalArgumentException(
                    "Please select a valid customer.");
        }

        if (isEmpty(repair.getDeviceType())) {
            throw new IllegalArgumentException(
                    "Device type is required.");
        }

        if (isEmpty(repair.getBrand())) {
            throw new IllegalArgumentException(
                    "Device brand is required.");
        }

        if (isEmpty(repair.getModel())) {
            throw new IllegalArgumentException(
                    "Device model is required.");
        }

        if (isEmpty(repair.getReportedFault())) {
            throw new IllegalArgumentException(
                    "Reported fault is required.");
        }

        if (repair.getServiceCharge() == null ||
                repair.getServiceCharge().signum() < 0) {

            throw new IllegalArgumentException(
                    "Service charge must be zero or greater.");
        }

        if (repair.getReceivedDate() == null) {
            throw new IllegalArgumentException(
                    "Received date is required.");
        }

        if (repair.getEstimatedCompletionDate() == null) {
            throw new IllegalArgumentException(
                    "Please select an estimated completion date.");
        }

        if (repair.getEstimatedCompletionDate()
                .isBefore(repair.getReceivedDate())) {

            throw new IllegalArgumentException(
                    "Estimated completion date cannot be before received date.");
        }

        if (repair.getStatus() == null ||
                !ALLOWED_STATUSES.contains(repair.getStatus())) {

            throw new IllegalArgumentException(
                    "Please select a valid repair status.");
        }
    }

    // 12. Validate status transition
    private void validateStatusTransition(
            String currentStatus, String newStatus) {

        if (currentStatus == null ||
                !ALLOWED_TRANSITIONS.containsKey(currentStatus)) {

            throw new IllegalArgumentException(
                    "Current repair status is invalid.");
        }

        if (currentStatus.equals(newStatus)) {
            throw new IllegalArgumentException(
                    "The repair is already in " +
                            currentStatus + " status.");
        }

        List<String> allowedStatuses =
                ALLOWED_TRANSITIONS.get(currentStatus);

        if (!allowedStatuses.contains(newStatus)) {

            throw new IllegalArgumentException(
                    "A repair that is " + currentStatus +
                            " cannot move to " + newStatus +
                            ". Please follow the required repair status sequence.");
        }
    }

    // 13. Check empty strings
    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }
}