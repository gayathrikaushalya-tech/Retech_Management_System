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

    // 2. Get active allocations for a repair
    public List<RepairPartAllocation> getAllocationsByRepairId(int repairId)
            throws SQLException {

        validateRepairId(repairId);

        return allocationDAO.getAllocationsByRepairId(repairId);
    }

    // 3. Calculate the total cost of allocated parts
    public BigDecimal getPartsTotal(int repairId)
            throws SQLException {

        validateRepairId(repairId);

        BigDecimal total = allocationDAO.getPartsTotal(repairId);

        return total != null ? total : BigDecimal.ZERO;
    }

    // 4. Remove a spare part allocation
    public boolean removeAllocation(int allocationId)
            throws SQLException {

        if (allocationId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid allocation ID."
            );
        }

        return allocationDAO.removeAllocation(allocationId);
    }

    // 5. Validate allocation information
    private void validateAllocation(RepairPartAllocation allocation) {

        if (allocation == null) {
            throw new IllegalArgumentException(
                    "Allocation information is required."
            );
        }

        validateRepairId(allocation.getRepairId());

        if (allocation.getPartId() <= 0) {
            throw new IllegalArgumentException(
                    "Please select a valid spare part."
            );
        }

        if (allocation.getQuantity() <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero."
            );
        }
    }

    // 6. Validate repair ID
    private void validateRepairId(int repairId) {

        if (repairId <= 0) {
            throw new IllegalArgumentException(
                    "Please select a valid repair."
            );
        }
    }
}