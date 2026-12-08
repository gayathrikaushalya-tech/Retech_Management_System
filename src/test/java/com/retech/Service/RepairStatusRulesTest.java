package com.retech.Service;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class RepairStatusRulesTest {

    // Test 1: Received -> Diagnosing
    @Test
    void shouldAllowReceivedToDiagnosing() {

        Assertions.assertDoesNotThrow(() ->
                RepairStatusRules.validateTransition(
                        "Received", "Diagnosing"));
    }

    // Test 2: Diagnosing -> In Progress
    @Test
    void shouldAllowDiagnosingToInProgress() {

        Assertions.assertDoesNotThrow(() ->
                RepairStatusRules.validateTransition(
                        "Diagnosing", "In Progress"));
    }

    // Test 3: In Progress -> Ready for Collection
    @Test
    void shouldAllowInProgressToReadyForCollection() {

        Assertions.assertDoesNotThrow(() ->
                RepairStatusRules.validateTransition(
                        "In Progress", "Ready for Collection"));
    }

    // Test 4: Ready for Collection -> Collected
    @Test
    void shouldAllowReadyForCollectionToCollected() {

        Assertions.assertDoesNotThrow(() ->
                RepairStatusRules.validateTransition(
                        "Ready for Collection", "Collected"));
    }

    // Test 5: Reject skipping a status
    @Test
    void shouldRejectSkippingRepairStatus() {

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                RepairStatusRules.validateTransition(
                        "Received", "In Progress"));
    }

    // Test 6: Reject moving backwards
    @Test
    void shouldRejectMovingBackwards() {

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                RepairStatusRules.validateTransition(
                        "In Progress", "Diagnosing"));
    }

    // Test 7: Reject changing a collected repair
    @Test
    void shouldRejectChangingCollectedRepair() {

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                RepairStatusRules.validateTransition(
                        "Collected", "Diagnosing"));
    }

    // Test 8: Reject changing a cancelled repair
    @Test
    void shouldRejectChangingCancelledRepair() {

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                RepairStatusRules.validateTransition(
                        "Cancelled", "Received"));
    }

    // Test 9: Reject the same status
    @Test
    void shouldRejectSameStatus() {

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                RepairStatusRules.validateTransition(
                        "Received", "Received"));
    }

    // Test 10: Reject invalid status
    @Test
    void shouldRejectInvalidStatus() {

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                RepairStatusRules.validateTransition(
                        "Received", "Waiting"));
    }

    // Test 11: Reject null status
    @Test
    void shouldRejectNullStatus() {

        Assertions.assertThrows(IllegalArgumentException.class, () ->
                RepairStatusRules.validateTransition(
                        "Received", null));
    }

    // Test 12: Check allowed statuses
    @Test
    void shouldRecognizeValidStatuses() {

        Assertions.assertTrue(RepairStatusRules.isAllowedStatus("Received"));
        Assertions.assertTrue(RepairStatusRules.isAllowedStatus("Diagnosing"));
        Assertions.assertTrue(RepairStatusRules.isAllowedStatus("In Progress"));
        Assertions.assertTrue(RepairStatusRules.isAllowedStatus("Ready for Collection"));
        Assertions.assertTrue(RepairStatusRules.isAllowedStatus("Collected"));
        Assertions.assertTrue(RepairStatusRules.isAllowedStatus("Cancelled"));

        Assertions.assertFalse(RepairStatusRules.isAllowedStatus("Waiting"));
        Assertions.assertFalse(RepairStatusRules.isAllowedStatus(null));
    }
}