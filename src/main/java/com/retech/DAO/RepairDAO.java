package com.retech.DAO;

import com.retech.Model.Repair;
import com.retech.Util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RepairDAO {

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

            statement.setDate(11, Date.valueOf(repair.getReceivedDate()));
            statement.setDate(12,
                    Date.valueOf(repair.getEstimatedCompletionDate()));

            statement.setBigDecimal(13, repair.getServiceCharge());
            statement.setString(14, repair.getStatus());

            return statement.executeUpdate() > 0;
        }
    }

    // 2. Update repair details
    public boolean updateRepair(Repair repair) throws SQLException {

        String sql = "UPDATE repairs SET customer_id=?, device_type=?, " +
                "brand=?, model=?, serial_number=?, reported_fault=?, " +
                "diagnosis=?, technician=?, technician_notes=?, " +
                "estimated_completion_date=?, service_charge=?, status=? " +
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
            statement.setString(12, repair.getStatus());
            statement.setInt(13, repair.getRepairId());

            return statement.executeUpdate() > 0;
        }
    }

    // 3. Update repair status
    public boolean updateRepairStatus(int repairId, String status)
            throws SQLException {

        String sql = "UPDATE repairs SET status=? WHERE repair_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, status);
            statement.setInt(2, repairId);

            return statement.executeUpdate() > 0;
        }
    }

    // 4. Delete a repair
    public boolean deleteRepair(int repairId) throws SQLException {

        String sql = "DELETE FROM repairs WHERE repair_id=?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, repairId);

            return statement.executeUpdate() > 0;
        }
    }

    // 5. Find repair by ID
    public Repair getRepairById(int repairId) throws SQLException {

        String sql = "SELECT * FROM repairs WHERE repair_id=?";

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

    // 6. Get all repairs
    public List<Repair> getAllRepairs() throws SQLException {

        List<Repair> repairs = new ArrayList<>();

        String sql = "SELECT * FROM repairs ORDER BY repair_id DESC";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                repairs.add(mapRepair(resultSet));
            }
        }

        return repairs;
    }

    // 7. Get repairs by status
    public List<Repair> getRepairsByStatus(String status)
            throws SQLException {

        List<Repair> repairs = new ArrayList<>();

        String sql = "SELECT * FROM repairs WHERE status=? " +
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

    // 8. Convert database record into Repair object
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
}
