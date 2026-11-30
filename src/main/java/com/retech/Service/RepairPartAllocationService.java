package com.retech.Service;

import com.retech.DAO.RepairPartAllocationDAO;
import com.retech.Model.RepairPartAllocation;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class RepairPartAllocationService {

    private final RepairPartAllocationDAO allocationDAO =
            new RepairPartAllocationDAO();

    // 1. Allocate a spare part to a repair
    public boolean allocatePart(RepairPartAllocation allocation)
            throws SQLException {

        validateAllocation(allocation);

        return allocationDAO.allocatePart(allocation);
    }

    // 2. Get allocations for a repair
    public List<RepairPartAllocation> getAllocationsByRepairId(
            int repairId) throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID.");
        }

        return allocationDAO.getAllocationsByRepairId(repairId);
    }

    // 3. Calculate total parts cost
    public BigDecimal getPartsTotal(int repairId)
            throws SQLException {

        if (repairId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid repair ID.");
        }

        return allocationDAO.getPartsTotal(repairId);
    }

    // 4. Remove allocation and restore stock
    public boolean removeAllocation(int allocationId)
            throws SQLException {

        if (allocationId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid allocation ID.");
        }

        return allocationDAO.removeAllocation(allocationId);
    }

    // 5. Validate allocation information
    private void validateAllocation(
            RepairPartAllocation allocation) {

        if (allocation == null) {
            throw new IllegalArgumentException(
                    "Allocation information is required.");
        }

        if (allocation.getRepairId() <= 0) {
            throw new IllegalArgumentException(
                    "Please select a valid repair.");
        }

        if (allocation.getPartId() <= 0) {
            throw new IllegalArgumentException(
                    "Please select a valid spare part.");
        }

        if (allocation.getQuantity() <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero.");
        }
    }
}
