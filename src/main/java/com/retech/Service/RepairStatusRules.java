package com.retech.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class RepairStatusRules {

    private RepairStatusRules() {
        // Prevent object creation
    }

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
            Map.of(
                    "Received", List.of("Diagnosing"),
                    "Diagnosing", List.of("In Progress"),
                    "In Progress", List.of("Ready for Collection"),
                    "Ready for Collection", List.of("Collected"),
                    "Collected", List.of(),
                    "Cancelled", List.of()
            );

    public static boolean isAllowedStatus(String status) {
        return status != null && ALLOWED_STATUSES.contains(status);
    }

    public static void validateTransition(
            String currentStatus,
            String newStatus) {

        if (currentStatus == null ||
                !ALLOWED_TRANSITIONS.containsKey(currentStatus)) {

            throw new IllegalArgumentException(
                    "Current repair status is invalid.");
        }

        if (!isAllowedStatus(newStatus)) {
            throw new IllegalArgumentException(
                    "Please select a valid repair status.");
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
}
