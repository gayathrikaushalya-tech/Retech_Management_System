package com.retech.DAO;

import com.retech.Model.Repair;
import com.retech.Util.DBConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class RepairDAO {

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
    public boolean saveRepair(Repair repair) throws SQLException {

        String sql = "INSERT INTO repairs " +
                "(repair_code, customer_id, device_type, brand, model, " +
                "serial_number, reported_fault, diagnosis, technician, " +
                "technician_notes, received_date, estimated_completion_date, " +
                "service_charge, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, repair.getRepairCode());
            statement.setInt(2, repair.getCustomerId());
            statement.setString(3, repair.getDeviceType());
            statement.setString(4, repair.getBrand());
            statement.setString(5, repair.getModel());
            statement.setString(6, repair.getSerialNumber());
            statement.setString(7, repair.getReportedFault());
            statement.setString(8, repair.getDiagnosis());
            statement.setString(9, repair.getTechnician());
            statement.setString(10, repair.getTechnicianNotes());

            statement.setDate(11,
                    Date.valueOf(repair.getReceivedDate()));

            statement.setDate(12,
                    Date.valueOf(repair.getEstimatedCompletionDate()));

            statement.setBigDecimal(13, repair.getServiceCharge());
            statement.setString(14, "Received");

            return statement.executeUpdate() > 0;
        }
    }

    // 2. Update repair details without changing its status
    public boolean updateRepair(Repair repair) throws SQLException {

        String sql = "UPDATE repairs SET customer_id=?, device_type=?, " +
                "brand=?, model=?, serial_number=?, reported_fault=?, " +
                "diagnosis=?, technician=?, technician_notes=?, " +
                "estimated_completion_date=?, service_charge=? " +
                "WHERE repair_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, repair.getCustomerId());
            statement.setString(2, repair.getDeviceType());
            statement.setString(3, repair.getBrand());
            statement.setString(4, repair.getModel());
            statement.setString(5, repair.getSerialNumber());
            statement.setString(6, repair.getReportedFault());
            statement.setString(7, repair.getDiagnosis());
            statement.setString(8, repair.getTechnician());
            statement.setString(9, repair.getTechnicianNotes());

            statement.setDate(10,
                    Date.valueOf(repair.getEstimatedCompletionDate()));

            statement.setBigDecimal(11, repair.getServiceCharge());
            statement.setInt(12, repair.getRepairId());

            return statement.executeUpdate() > 0;
        }
    }

    // 3. Update status in the required sequence
    public boolean updateRepairStatus(int repairId, String newStatus)
            throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException("Invalid repair ID.");
        }

        if (newStatus == null ||
                !ALLOWED_TRANSITIONS.containsKey(newStatus)) {

            throw new IllegalArgumentException("Invalid repair status.");
        }

        if ("Cancelled".equals(newStatus)) {
            throw new IllegalArgumentException(
                    "Please use the cancellation operation to cancel a repair.");
        }

        return executeTransaction(connection -> {

            String currentStatus =
                    getCurrentStatusForUpdate(connection, repairId);

            if (currentStatus == null) {
                throw new SQLException("Repair not found.");
            }

            List<String> allowed =
                    ALLOWED_TRANSITIONS.getOrDefault(
                            currentStatus, List.of());

            if (!allowed.contains(newStatus)) {
                throw new SQLException(
                        "Invalid status transition. A repair that is " +
                                currentStatus + " cannot move to " + newStatus + ".");
            }

            // Verify full payment before allowing collection.
            if ("Collected".equals(newStatus)) {
                verifyFullPayment(connection, repairId);
            }

            String sql =
                    "UPDATE repairs SET status=? WHERE repair_id=?";

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, newStatus);
                statement.setInt(2, repairId);

                return statement.executeUpdate() > 0;
            }
        });
    }

    // 4. Cancel a repair and restore allocated stock
    public boolean cancelRepair(int repairId) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException("Invalid repair ID.");
        }

        return executeTransaction(connection -> {

            String currentStatus =
                    getCurrentStatusForUpdate(connection, repairId);

            if (currentStatus == null) {
                throw new SQLException("Repair not found.");
            }

            if ("Cancelled".equals(currentStatus)) {
                throw new SQLException("This repair is already cancelled.");
            }

            if ("Collected".equals(currentStatus)) {
                throw new SQLException(
                        "A collected repair cannot be cancelled.");
            }

            // A repair with an invoice cannot be cancelled.
            String invoiceSql =
                    "SELECT invoice_id FROM invoices " +
                            "WHERE repair_id=? LIMIT 1 FOR UPDATE";

            try (PreparedStatement statement =
                         connection.prepareStatement(invoiceSql)) {

                statement.setInt(1, repairId);

                try (ResultSet resultSet = statement.executeQuery()) {

                    if (resultSet.next()) {
                        throw new SQLException(
                                "This repair has already been invoiced " +
                                        "and cannot be cancelled.");
                    }
                }
            }

            restoreAllocatedStock(connection, repairId);

            String updateSql =
                    "UPDATE repairs SET status='Cancelled' " +
                            "WHERE repair_id=?";

            try (PreparedStatement statement =
                         connection.prepareStatement(updateSql)) {

                statement.setInt(1, repairId);

                return statement.executeUpdate() > 0;
            }
        });
    }

    // 5. Restore stock for allocations that have not been restored
    private void restoreAllocatedStock(
            Connection connection, int repairId) throws SQLException {

        String selectSql =
                "SELECT allocation_id, part_id, quantity " +
                        "FROM repair_part_allocations " +
                        "WHERE repair_id=? AND stock_restored=FALSE FOR UPDATE";

        String restoreSql =
                "UPDATE spare_parts " +
                        "SET stock_quantity = stock_quantity + ? " +
                        "WHERE part_id=?";

        String markRestoredSql =
                "UPDATE repair_part_allocations " +
                        "SET stock_restored=TRUE " +
                        "WHERE allocation_id=? AND stock_restored=FALSE";

        try (PreparedStatement select =
                     connection.prepareStatement(selectSql);
             PreparedStatement restore =
                     connection.prepareStatement(restoreSql);
             PreparedStatement markRestored =
                     connection.prepareStatement(markRestoredSql)) {

            select.setInt(1, repairId);

            try (ResultSet resultSet = select.executeQuery()) {

                while (resultSet.next()) {

                    int allocationId =
                            resultSet.getInt("allocation_id");

                    int partId =
                            resultSet.getInt("part_id");

                    int quantity =
                            resultSet.getInt("quantity");

                    if (quantity <= 0) {
                        throw new SQLException(
                                "Invalid allocation quantity found.");
                    }

                    restore.setInt(1, quantity);
                    restore.setInt(2, partId);

                    if (restore.executeUpdate() != 1) {
                        throw new SQLException(
                                "Unable to restore stock for spare part ID "
                                        + partId + ".");
                    }

                    markRestored.setInt(1, allocationId);

                    if (markRestored.executeUpdate() != 1) {
                        throw new SQLException(
                                "Unable to update allocation stock history.");
                    }
                }
            }
        }
    }

    // 6. Get current status while locking the repair row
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

        return null;
    }

    // 7. Verify that the invoice has been fully paid
    private void verifyFullPayment(
            Connection connection, int repairId) throws SQLException {

        String invoiceSql =
                "SELECT invoice_id, grand_total " +
                        "FROM invoices WHERE repair_id=? FOR UPDATE";

        int invoiceId;
        BigDecimal grandTotal;

        try (PreparedStatement statement =
                     connection.prepareStatement(invoiceSql)) {

            statement.setInt(1, repairId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (!resultSet.next()) {
                    throw new SQLException(
                            "Cannot collect this repair. " +
                                    "An invoice has not been generated.");
                }

                invoiceId = resultSet.getInt("invoice_id");
                grandTotal = resultSet.getBigDecimal("grand_total");
            }
        }

        if (grandTotal == null || grandTotal.signum() < 0) {
            throw new SQLException("Invalid invoice total.");
        }

        String paymentSql =
                "SELECT amount_paid, change_amount " +
                        "FROM payments WHERE invoice_id=? FOR UPDATE";

        try (PreparedStatement statement =
                     connection.prepareStatement(paymentSql)) {

            statement.setInt(1, invoiceId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (!resultSet.next()) {
                    throw new SQLException(
                            "Cannot collect this repair. " +
                                    "Full payment has not been received.");
                }

                BigDecimal amountPaid =
                        resultSet.getBigDecimal("amount_paid");

                BigDecimal changeAmount =
                        resultSet.getBigDecimal("change_amount");

                if (amountPaid == null || amountPaid.signum() < 0) {
                    throw new SQLException("Invalid payment amount.");
                }

                if (changeAmount == null) {
                    changeAmount = BigDecimal.ZERO;
                }

                if (changeAmount.signum() < 0 ||
                        changeAmount.compareTo(amountPaid) > 0) {

                    throw new SQLException(
                            "Invalid payment change amount.");
                }

                BigDecimal actualPaid =
                        amountPaid.subtract(changeAmount);

                if (actualPaid.compareTo(grandTotal) < 0) {
                    throw new SQLException(
                            "Cannot collect this repair. " +
                                    "The invoice is not fully paid.");
                }
            }
        }
    }

    // 8. Delete a repair only when it has no financial/allocation history
    public boolean deleteRepair(int repairId) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException("Invalid repair ID.");
        }

        return executeTransaction(connection -> {

            String status =
                    getCurrentStatusForUpdate(connection, repairId);

            if (status == null) {
                return false;
            }

            String invoiceSql =
                    "SELECT invoice_id FROM invoices " +
                            "WHERE repair_id=? LIMIT 1";

            try (PreparedStatement statement =
                         connection.prepareStatement(invoiceSql)) {

                statement.setInt(1, repairId);

                try (ResultSet resultSet = statement.executeQuery()) {

                    if (resultSet.next()) {
                        throw new SQLException(
                                "This repair cannot be deleted because " +
                                        "it has invoice history.");
                    }
                }
            }

            String allocationSql =
                    "SELECT allocation_id FROM repair_part_allocations " +
                            "WHERE repair_id=? LIMIT 1";

            try (PreparedStatement statement =
                         connection.prepareStatement(allocationSql)) {

                statement.setInt(1, repairId);

                try (ResultSet resultSet = statement.executeQuery()) {

                    if (resultSet.next()) {
                        throw new SQLException(
                                "This repair cannot be deleted because " +
                                        "it has spare-part allocation history.");
                    }
                }
            }

            String deleteSql =
                    "DELETE FROM repairs WHERE repair_id=?";

            try (PreparedStatement statement =
                         connection.prepareStatement(deleteSql)) {

                statement.setInt(1, repairId);

                return statement.executeUpdate() > 0;
            }
        });
    }

    // 9. Find repair by ID
    public Repair getRepairById(int repairId) throws SQLException {

        String sql =
                "SELECT * FROM repairs WHERE repair_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, repairId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return mapRepair(resultSet);
                }
            }
        }

        return null;
    }

    // 10. Get all repairs
    public List<Repair> getAllRepairs() throws SQLException {

        List<Repair> repairs = new ArrayList<>();

        String sql =
                "SELECT * FROM repairs ORDER BY repair_id DESC";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                repairs.add(mapRepair(resultSet));
            }
        }

        return repairs;
    }

    // 11. Get repairs by status
    public List<Repair> getRepairsByStatus(String status)
            throws SQLException {

        List<Repair> repairs = new ArrayList<>();

        String sql =
                "SELECT * FROM repairs WHERE status=? " +
                        "ORDER BY repair_id DESC";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, status);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    repairs.add(mapRepair(resultSet));
                }
            }
        }

        return repairs;
    }

    // 12. Map database record to Repair object
    private Repair mapRepair(ResultSet resultSet) throws SQLException {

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

    // 13. Transaction helper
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

                connection.rollback();
                throw e;

            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        }
    }

    @FunctionalInterface
    private interface SqlWork<T> {
        T execute(Connection connection) throws SQLException;
    }
}
