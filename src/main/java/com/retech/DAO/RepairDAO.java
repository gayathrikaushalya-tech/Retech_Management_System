package com.retech.DAO;

import com.retech.Model.Repair;
import com.retech.Util.DBConnection;
import com.retech.Model.Invoice;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RepairDAO {

    private static final List<String> ALLOWED_STATUSES =
            Arrays.asList(
                    "Received",
                    "Diagnosing",
                    "In Progress",
                    "Ready for Collection",
                    "Collected",
                    "Cancelled"
            );

    private static final Map<String, List<String>> ALLOWED_TRANSITIONS =
            new HashMap<>();

    static {
        ALLOWED_TRANSITIONS.put(
                "Received",
                Arrays.asList("Diagnosing", "Cancelled"));

        ALLOWED_TRANSITIONS.put(
                "Diagnosing",
                Arrays.asList("In Progress", "Cancelled"));

        ALLOWED_TRANSITIONS.put(
                "In Progress",
                Arrays.asList("Ready for Collection", "Cancelled"));

        ALLOWED_TRANSITIONS.put(
                "Ready for Collection",
                Arrays.asList("Collected"));

        ALLOWED_TRANSITIONS.put(
                "Collected",
                new ArrayList<>());

        ALLOWED_TRANSITIONS.put(
                "Cancelled",
                new ArrayList<>());
    }

    // 1. Register a new repair
    public boolean saveRepair(Repair repair) throws SQLException {

        validateRepair(repair);

        String sql =
                "INSERT INTO repairs " +
                        "(repair_code, customer_id, device_type, brand, model, " +
                        "serial_number, reported_fault, diagnosis, technician, " +
                        "technician_notes, received_date, " +
                        "estimated_completion_date, service_charge, status) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, repair.getRepairCode().trim());
            statement.setInt(2, repair.getCustomerId());
            statement.setString(3, repair.getDeviceType().trim());
            statement.setString(4, repair.getBrand().trim());
            statement.setString(5, repair.getModel().trim());

            statement.setString(
                    6, normalizeOptionalText(repair.getSerialNumber()));

            statement.setString(7, repair.getReportedFault().trim());

            statement.setString(
                    8, normalizeOptionalText(repair.getDiagnosis()));

            statement.setString(
                    9, normalizeOptionalText(repair.getTechnician()));

            statement.setString(
                    10, normalizeOptionalText(repair.getTechnicianNotes()));

            statement.setDate(
                    11, Date.valueOf(repair.getReceivedDate()));

            if (repair.getEstimatedCompletionDate() == null) {
                statement.setNull(12, Types.DATE);
            } else {
                statement.setDate(
                        12, Date.valueOf(
                                repair.getEstimatedCompletionDate()));
            }

            statement.setBigDecimal(13, repair.getServiceCharge());
            statement.setString(14, repair.getStatus());

            return statement.executeUpdate() == 1;
        }
    }

    // 2. Update repair details
    public boolean updateRepair(Repair repair) throws SQLException {

        validateRepair(repair);

        if (repair.getRepairId() <= 0) {
            throw new IllegalArgumentException("Invalid repair ID.");
        }

        String lockSQL =
                "SELECT status FROM repairs " +
                        "WHERE repair_id=? FOR UPDATE";

        String updateSQL =
                "UPDATE repairs SET " +
                        "repair_code=?, customer_id=?, device_type=?, brand=?, " +
                        "model=?, serial_number=?, reported_fault=?, diagnosis=?, " +
                        "technician=?, technician_notes=?, received_date=?, " +
                        "estimated_completion_date=?, service_charge=?, status=? " +
                        "WHERE repair_id=?";

        return executeTransaction(connection -> {

            String currentStatus;

            try (PreparedStatement statement =
                         connection.prepareStatement(lockSQL)) {

                statement.setInt(1, repair.getRepairId());

                try (ResultSet resultSet = statement.executeQuery()) {

                    if (!resultSet.next()) {
                        throw new SQLException("Repair not found.");
                    }

                    currentStatus = resultSet.getString("status");
                }
            }

            if ("Collected".equals(currentStatus)
                    || "Cancelled".equals(currentStatus)) {

                throw new SQLException(
                        "Collected or cancelled repairs cannot be edited.");
            }

            String newStatus = repair.getStatus();

            if (!currentStatus.equals(newStatus)) {

                validateStatusTransition(currentStatus, newStatus);

                if ("Cancelled".equals(newStatus)) {
                    throw new SQLException(
                            "Use cancelRepair() to cancel a repair.");
                }

                if ("Collected".equals(newStatus)) {

                    InvoiceDAO invoiceDAO = new InvoiceDAO();

                    Invoice invoice =
                            invoiceDAO.getInvoiceByRepairId(
                                    repair.getRepairId());

                    if (invoice == null ||
                            !verifyFullPayment(
                                    connection, invoice.getInvoiceId())) {

                        throw new SQLException(
                                "The repair cannot be collected " +
                                        "until its invoice is fully paid.");
                    }
                }
            }

            try (PreparedStatement statement =
                         connection.prepareStatement(updateSQL)) {

                statement.setString(1, repair.getRepairCode().trim());
                statement.setInt(2, repair.getCustomerId());
                statement.setString(3, repair.getDeviceType().trim());
                statement.setString(4, repair.getBrand().trim());
                statement.setString(5, repair.getModel().trim());

                statement.setString(
                        6, normalizeOptionalText(repair.getSerialNumber()));

                statement.setString(7, repair.getReportedFault().trim());

                statement.setString(
                        8, normalizeOptionalText(repair.getDiagnosis()));

                statement.setString(
                        9, normalizeOptionalText(repair.getTechnician()));

                statement.setString(
                        10, normalizeOptionalText(repair.getTechnicianNotes()));

                statement.setDate(
                        11, Date.valueOf(repair.getReceivedDate()));

                if (repair.getEstimatedCompletionDate() == null) {
                    statement.setNull(12, Types.DATE);
                } else {
                    statement.setDate(
                            12, Date.valueOf(
                                    repair.getEstimatedCompletionDate()));
                }

                statement.setBigDecimal(13, repair.getServiceCharge());
                statement.setString(14, newStatus);
                statement.setInt(15, repair.getRepairId());

                return statement.executeUpdate() == 1;
            }
        });
    }

    // 3. Update repair status
    public boolean updateRepairStatus(
            int repairId, String newStatus) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException("Invalid repair ID.");
        }

        if (newStatus == null ||
                !ALLOWED_STATUSES.contains(newStatus)) {

            throw new IllegalArgumentException(
                    "Invalid repair status.");
        }

        if ("Cancelled".equals(newStatus)) {
            return cancelRepair(repairId);
        }

        String updateSQL =
                "UPDATE repairs SET status=? WHERE repair_id=?";

        return executeTransaction(connection -> {

            String currentStatus =
                    getCurrentStatusForUpdate(connection, repairId);

            validateStatusTransition(currentStatus, newStatus);

            if ("Collected".equals(newStatus)) {

                String invoiceSQL =
                        "SELECT invoice_id FROM invoices " +
                                "WHERE repair_id=?";

                int invoiceId;

                try (PreparedStatement statement =
                             connection.prepareStatement(invoiceSQL)) {

                    statement.setInt(1, repairId);

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (!resultSet.next()) {
                            throw new SQLException(
                                    "Cannot collect a repair without an invoice.");
                        }

                        invoiceId = resultSet.getInt("invoice_id");
                    }
                }

                if (!verifyFullPayment(connection, invoiceId)) {
                    throw new SQLException(
                            "The invoice must be fully paid " +
                                    "before collecting the repair.");
                }
            }

            try (PreparedStatement statement =
                         connection.prepareStatement(updateSQL)) {

                statement.setString(1, newStatus);
                statement.setInt(2, repairId);

                if (statement.executeUpdate() != 1) {
                    throw new SQLException(
                            "Unable to update repair status.");
                }

                return true;
            }
        });
    }

    // 4. Cancel a repair and restore allocated stock
    public boolean cancelRepair(int repairId) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException("Invalid repair ID.");
        }

        String checkInvoiceSQL =
                "SELECT invoice_id FROM invoices WHERE repair_id=?";

        String updateStatusSQL =
                "UPDATE repairs SET status='Cancelled' " +
                        "WHERE repair_id=?";

        return executeTransaction(connection -> {

            String currentStatus =
                    getCurrentStatusForUpdate(connection, repairId);

            if ("Cancelled".equals(currentStatus)) {
                throw new SQLException(
                        "This repair is already cancelled.");
            }

            if ("Collected".equals(currentStatus)) {
                throw new SQLException(
                        "A collected repair cannot be cancelled.");
            }

            validateStatusTransition(currentStatus, "Cancelled");

            try (PreparedStatement statement =
                         connection.prepareStatement(checkInvoiceSQL)) {

                statement.setInt(1, repairId);

                try (ResultSet resultSet = statement.executeQuery()) {

                    if (resultSet.next()) {
                        throw new SQLException(
                                "A repair with an invoice cannot be cancelled.");
                    }
                }
            }

            restoreAllocatedStock(connection, repairId);

            try (PreparedStatement statement =
                         connection.prepareStatement(updateStatusSQL)) {

                statement.setInt(1, repairId);

                if (statement.executeUpdate() != 1) {
                    throw new SQLException(
                            "Unable to cancel repair.");
                }
            }

            return true;
        });
    }

    // 5. Delete a repair
    public boolean deleteRepair(int repairId) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException("Invalid repair ID.");
        }

        String invoiceSQL =
                "SELECT invoice_id FROM invoices " +
                        "WHERE repair_id=? LIMIT 1";

        String allocationSQL =
                "SELECT allocation_id FROM repair_part_allocations " +
                        "WHERE repair_id=? LIMIT 1";

        String deleteSQL =
                "DELETE FROM repairs WHERE repair_id=?";

        return executeTransaction(connection -> {

            String status =
                    getCurrentStatusForUpdate(connection, repairId);

            if ("Collected".equals(status)) {
                throw new SQLException(
                        "Collected repairs cannot be deleted.");
            }

            if ("Cancelled".equals(status)) {
                throw new SQLException(
                        "Cancelled repairs cannot be deleted.");
            }

            try (PreparedStatement statement =
                         connection.prepareStatement(invoiceSQL)) {

                statement.setInt(1, repairId);

                try (ResultSet resultSet = statement.executeQuery()) {

                    if (resultSet.next()) {
                        throw new SQLException(
                                "Cannot delete a repair with invoice history.");
                    }
                }
            }

            try (PreparedStatement statement =
                         connection.prepareStatement(allocationSQL)) {

                statement.setInt(1, repairId);

                try (ResultSet resultSet = statement.executeQuery()) {

                    if (resultSet.next()) {
                        throw new SQLException(
                                "Cannot delete a repair with spare part " +
                                        "allocation history.");
                    }
                }
            }

            try (PreparedStatement statement =
                         connection.prepareStatement(deleteSQL)) {

                statement.setInt(1, repairId);

                if (statement.executeUpdate() != 1) {
                    return false;
                }
            }

            return true;
        });
    }

    // 6. Get repair by ID
    public Repair getRepairById(int repairId) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException("Invalid repair ID.");
        }

        String sql =
                "SELECT repair_id, repair_code, customer_id, device_type, " +
                        "brand, model, serial_number, reported_fault, diagnosis, " +
                        "technician, technician_notes, received_date, " +
                        "estimated_completion_date, service_charge, status " +
                        "FROM repairs WHERE repair_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, repairId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return mapRepair(resultSet);
                }
            }
        }

        return null;
    }

    // 7. Get all repairs
    public List<Repair> getAllRepairs() throws SQLException {

        List<Repair> repairs = new ArrayList<>();

        String sql =
                "SELECT repair_id, repair_code, customer_id, device_type, " +
                        "brand, model, serial_number, reported_fault, diagnosis, " +
                        "technician, technician_notes, received_date, " +
                        "estimated_completion_date, service_charge, status " +
                        "FROM repairs ORDER BY repair_id DESC";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                repairs.add(mapRepair(resultSet));
            }
        }

        return repairs;
    }

    // 8. Get repairs by status
    public List<Repair> getRepairsByStatus(String status)
            throws SQLException {

        if (status == null ||
                !ALLOWED_STATUSES.contains(status)) {

            throw new IllegalArgumentException(
                    "Invalid repair status.");
        }

        List<Repair> repairs = new ArrayList<>();

        String sql =
                "SELECT repair_id, repair_code, customer_id, device_type, " +
                        "brand, model, serial_number, reported_fault, diagnosis, " +
                        "technician, technician_notes, received_date, " +
                        "estimated_completion_date, service_charge, status " +
                        "FROM repairs WHERE status=? ORDER BY repair_id DESC";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, status);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    repairs.add(mapRepair(resultSet));
                }
            }
        }

        return repairs;
    }

    // 9. Get the number of repairs ready for collection
    public int getReadyForCollectionCount() throws SQLException {

        String sql =
                "SELECT COUNT(*) AS ready_count " +
                        "FROM repairs " +
                        "WHERE status = 'Ready for Collection'";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {
                return resultSet.getInt("ready_count");
            }
        }

        return 0;
    }

    // 10. Get the five most recent repairs
    public List<Repair> getRecentRepairs() throws SQLException {

        List<Repair> repairs = new ArrayList<>();

        String sql =
                "SELECT repair_id, repair_code, customer_id, device_type, " +
                        "brand, model, serial_number, reported_fault, diagnosis, " +
                        "technician, technician_notes, received_date, " +
                        "estimated_completion_date, service_charge, status " +
                        "FROM repairs " +
                        "ORDER BY repair_id DESC " +
                        "LIMIT 5";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                repairs.add(mapRepair(resultSet));
            }
        }

        return repairs;
    }

    // 11. Count repairs received between two dates (inclusive)
    public int getRepairsReceivedBetweenDates(
            LocalDate startDate,
            LocalDate endDate) throws SQLException {

        validateDateRange(startDate, endDate);

        String sql =
                "SELECT COUNT(*) AS repair_count " +
                        "FROM repairs " +
                        "WHERE received_date >= ? " +
                        "AND received_date < ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setDate(1, Date.valueOf(startDate));
            statement.setDate(2, Date.valueOf(endDate.plusDays(1)));

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getInt("repair_count");
                }
            }
        }

        return 0;
    }

    // 12. Count repairs received during the period
    // that currently have Collected status.
    public int getCollectedRepairsBetweenDates(
            LocalDate startDate,
            LocalDate endDate) throws SQLException {

        validateDateRange(startDate, endDate);

        String sql =
                "SELECT COUNT(*) AS collected_count " +
                        "FROM repairs " +
                        "WHERE status = 'Collected' " +
                        "AND received_date >= ? " +
                        "AND received_date < ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setDate(1, Date.valueOf(startDate));
            statement.setDate(2, Date.valueOf(endDate.plusDays(1)));

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getInt("collected_count");
                }
            }
        }

        return 0;
    }

    // 13. Validate a reporting date range
    private void validateDateRange(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date are required.");
        }

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date cannot be later than end date.");
        }
    }

    // 14. Restore stock for active allocations during cancellation
    private void restoreAllocatedStock(
            Connection connection, int repairId) throws SQLException {

        String allocationSQL =
                "SELECT allocation_id, part_id, quantity " +
                        "FROM repair_part_allocations " +
                        "WHERE repair_id=? AND stock_restored=FALSE " +
                        "ORDER BY allocation_id FOR UPDATE";

        String restoreStockSQL =
                "UPDATE spare_parts " +
                        "SET stock_quantity = stock_quantity + ? " +
                        "WHERE part_id=? " +
                        "AND stock_quantity <= 2147483647 - ?";

        String markRestoredSQL =
                "UPDATE repair_part_allocations " +
                        "SET stock_restored=TRUE " +
                        "WHERE allocation_id=? AND stock_restored=FALSE";

        try (PreparedStatement statement =
                     connection.prepareStatement(allocationSQL)) {

            statement.setInt(1, repairId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {

                    int allocationId =
                            resultSet.getInt("allocation_id");

                    int partId =
                            resultSet.getInt("part_id");

                    int quantity =
                            resultSet.getInt("quantity");

                    if (quantity <= 0) {
                        throw new SQLException(
                                "Invalid allocation quantity.");
                    }

                    try (PreparedStatement restoreStatement =
                                 connection.prepareStatement(restoreStockSQL)) {

                        restoreStatement.setInt(1, quantity);
                        restoreStatement.setInt(2, partId);
                        restoreStatement.setInt(3, quantity);

                        if (restoreStatement.executeUpdate() != 1) {
                            throw new SQLException(
                                    "Unable to restore spare part stock.");
                        }
                    }

                    try (PreparedStatement updateStatement =
                                 connection.prepareStatement(markRestoredSQL)) {

                        updateStatement.setInt(1, allocationId);

                        if (updateStatement.executeUpdate() != 1) {
                            throw new SQLException(
                                    "Unable to update allocation history.");
                        }
                    }
                }
            }
        }
    }

    // 15. Get current repair status and lock the repair row
    private String getCurrentStatusForUpdate(
            Connection connection, int repairId) throws SQLException {

        String sql =
                "SELECT status FROM repairs " +
                        "WHERE repair_id=? FOR UPDATE";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, repairId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getString("status");
                }
            }
        }

        throw new SQLException("Repair not found.");
    }

    // 16. Verify that an invoice is fully paid
    private boolean verifyFullPayment(
            Connection connection, int invoiceId) throws SQLException {

        String invoiceSQL =
                "SELECT grand_total FROM invoices " +
                        "WHERE invoice_id=? FOR UPDATE";

        String paymentSQL =
                "SELECT amount_paid, change_amount FROM payments " +
                        "WHERE invoice_id=? FOR UPDATE";

        BigDecimal grandTotal;

        try (PreparedStatement statement =
                     connection.prepareStatement(invoiceSQL)) {

            statement.setInt(1, invoiceId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (!resultSet.next()) {
                    return false;
                }

                grandTotal = resultSet.getBigDecimal("grand_total");
            }
        }

        if (grandTotal == null || grandTotal.signum() < 0) {
            return false;
        }

        try (PreparedStatement statement =
                     connection.prepareStatement(paymentSQL)) {

            statement.setInt(1, invoiceId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (!resultSet.next()) {
                    return false;
                }

                BigDecimal amountPaid =
                        resultSet.getBigDecimal("amount_paid");

                BigDecimal changeAmount =
                        resultSet.getBigDecimal("change_amount");

                if (amountPaid == null || changeAmount == null) {
                    return false;
                }

                if (amountPaid.signum() < 0 ||
                        changeAmount.signum() < 0 ||
                        changeAmount.compareTo(amountPaid) > 0) {
                    return false;
                }

                BigDecimal actualPaid =
                        amountPaid.subtract(changeAmount);

                return actualPaid.compareTo(grandTotal) >= 0;
            }
        }
    }

    // 17. Validate repair status transition
    private void validateStatusTransition(
            String currentStatus, String newStatus)
            throws SQLException {

        if (currentStatus == null ||
                !ALLOWED_TRANSITIONS.containsKey(currentStatus)) {

            throw new SQLException(
                    "Current repair status is invalid.");
        }

        if (newStatus == null ||
                !ALLOWED_STATUSES.contains(newStatus)) {

            throw new SQLException(
                    "New repair status is invalid.");
        }

        List<String> allowed =
                ALLOWED_TRANSITIONS.get(currentStatus);

        if (!allowed.contains(newStatus)) {
            throw new SQLException(
                    "Invalid status transition from " +
                            currentStatus + " to " + newStatus + ".");
        }
    }

    // 18. Validate repair information
    private void validateRepair(Repair repair) {

        if (repair == null) {
            throw new IllegalArgumentException(
                    "Repair information is required.");
        }

        if (repair.getRepairCode() == null ||
                repair.getRepairCode().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Repair code is required.");
        }

        if (repair.getCustomerId() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid customer ID.");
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

        if (repair.getModel() == null ||
                repair.getModel().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Device model is required.");
        }

        if (repair.getReportedFault() == null ||
                repair.getReportedFault().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Reported fault is required.");
        }

        if (repair.getReceivedDate() == null) {
            throw new IllegalArgumentException(
                    "Received date is required.");
        }

        if (repair.getEstimatedCompletionDate() != null &&
                repair.getEstimatedCompletionDate()
                        .isBefore(repair.getReceivedDate())) {

            throw new IllegalArgumentException(
                    "Estimated completion date cannot be before " +
                            "the received date.");
        }

        if (repair.getServiceCharge() == null ||
                repair.getServiceCharge().signum() < 0) {

            throw new IllegalArgumentException(
                    "Service charge cannot be negative or empty.");
        }

        if (repair.getStatus() == null ||
                !ALLOWED_STATUSES.contains(repair.getStatus())) {

            throw new IllegalArgumentException(
                    "Invalid repair status.");
        }
    }

    // 19. Normalize optional text fields
    private String normalizeOptionalText(String value) {

        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        return value.trim();
    }

    // 20. Convert database record into Repair object
    private Repair mapRepair(ResultSet resultSet)
            throws SQLException {

        Repair repair = new Repair();

        repair.setRepairId(resultSet.getInt("repair_id"));
        repair.setRepairCode(resultSet.getString("repair_code"));
        repair.setCustomerId(resultSet.getInt("customer_id"));
        repair.setDeviceType(resultSet.getString("device_type"));
        repair.setBrand(resultSet.getString("brand"));
        repair.setModel(resultSet.getString("model"));
        repair.setSerialNumber(resultSet.getString("serial_number"));
        repair.setReportedFault(resultSet.getString("reported_fault"));
        repair.setDiagnosis(resultSet.getString("diagnosis"));
        repair.setTechnician(resultSet.getString("technician"));
        repair.setTechnicianNotes(
                resultSet.getString("technician_notes"));

        Date receivedDate = resultSet.getDate("received_date");

        if (receivedDate != null) {
            repair.setReceivedDate(receivedDate.toLocalDate());
        }

        Date estimatedDate =
                resultSet.getDate("estimated_completion_date");

        if (estimatedDate != null) {
            repair.setEstimatedCompletionDate(
                    estimatedDate.toLocalDate());
        }

        repair.setServiceCharge(
                resultSet.getBigDecimal("service_charge"));

        repair.setStatus(resultSet.getString("status"));

        return repair;
    }

    // 21. Execute database transaction safely
    private <T> T executeTransaction(SqlWork<T> work)
            throws SQLException {

        try (Connection connection = DBConnection.getConnection()) {

            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            try {
                T result = work.execute(connection);

                connection.commit();

                return result;

            } catch (SQLException | RuntimeException e) {

                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    e.addSuppressed(rollbackException);
                }

                throw e;

            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        }
    }

    // 22. Transaction work interface
    @FunctionalInterface
    private interface SqlWork<T> {
        T execute(Connection connection) throws SQLException;
    }
}