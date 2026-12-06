package com.retech.Service;

import com.retech.DAO.SparePartDAO;
import com.retech.Model.SparePart;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class SparePartService {

    private final SparePartDAO sparePartDAO = new SparePartDAO();

    // 1. Add a spare part
    public boolean addSparePart(SparePart part) throws SQLException {

        validateSparePart(part);

        if (part.getPartCode() == null ||
                part.getPartCode().trim().isEmpty()) {

            part.setPartCode(generatePartCode());
        }

        part.setPartCode(part.getPartCode().trim());

        return sparePartDAO.saveSparePart(part);
    }

    // 2. Update spare part
    public boolean updateSparePart(SparePart part) throws SQLException {

        if (part == null || part.getPartId() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid spare part information.");
        }

        validateSparePart(part);

        return sparePartDAO.updateSparePart(part);
    }

    // 3. Delete spare part
    public boolean deleteSparePart(int partId) throws SQLException {

        if (partId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid spare part ID.");
        }

        SparePart existing = sparePartDAO.getSparePartById(partId);

        if (existing == null) {
            throw new IllegalArgumentException(
                    "Spare part not found.");
        }

        try {
            boolean deleted = sparePartDAO.deleteSparePart(partId);

            if (!deleted) {
                throw new SQLException(
                        "Spare part could not be deleted.");
            }

            return true;

        } catch (SQLException e) {

            if (isForeignKeyViolation(e)) {
                throw new IllegalArgumentException(
                        "This spare part cannot be deleted because " +
                                "it is linked to existing repair allocations. " +
                                "Keep the spare part record for repair history.", e);
            }

            throw e;
        }
    }

    // 4. Get spare part by ID
    public SparePart getSparePartById(int partId) throws SQLException {

        if (partId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid spare part ID.");
        }

        return sparePartDAO.getSparePartById(partId);
    }

    // 5. Get all spare parts
    public List<SparePart> getAllSpareParts() throws SQLException {

        return sparePartDAO.getAllSpareParts();
    }

    // 6. Get low-stock spare parts
    public List<SparePart> getLowStockParts() throws SQLException {

        return sparePartDAO.getLowStockParts();
    }
    // 7. Restock an existing spare part
    public boolean restockSparePart(int partId, int quantity)
            throws SQLException {

        if (partId <= 0) {
            throw new IllegalArgumentException(
                    "Please select a valid spare part.");
        }

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Restock quantity must be greater than zero.");
        }

        SparePart existing =
                sparePartDAO.getSparePartById(partId);

        if (existing == null) {
            throw new IllegalArgumentException(
                    "Spare part not found.");
        }

        return sparePartDAO.restockSparePart(partId, quantity);
    }
    // 7. Validate spare part information
    private void validateSparePart(SparePart part) {

        if (part == null) {
            throw new IllegalArgumentException(
                    "Spare part information is required.");
        }

        if (part.getPartName() == null ||
                part.getPartName().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Spare part name is required.");
        }

        if (part.getCategory() == null ||
                part.getCategory().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Spare part category is required.");
        }

        if (part.getUnitPrice() == null ||
                part.getUnitPrice().compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Please enter a valid unit price.");
        }

        if (part.getStockQuantity() < 0) {
            throw new IllegalArgumentException(
                    "Stock quantity cannot be negative.");
        }

        if (part.getReorderLevel() < 0) {
            throw new IllegalArgumentException(
                    "Reorder level cannot be negative.");
        }
    }

    // 8. Check whether an error is a foreign-key violation
    private boolean isForeignKeyViolation(SQLException e) {

        SQLException current = e;

        while (current != null) {

            if ("23000".equals(current.getSQLState()) &&
                    current.getErrorCode() == 1451) {
                return true;
            }

            current = current.getNextException();
        }

        return false;
    }

    // 9. Generate spare part code
    private String generatePartCode() {

        return "PRT-" + System.currentTimeMillis();
    }
}
