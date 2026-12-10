package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SewingMaintenanceCalculatorTest {
    @Test
    fun nextDueUsesRecordedServiceHoursRatherThanCurrentMachineHours() {
        assertEquals(650.0, SewingMaintenanceCalculator.resolveNextDueHours(150.0, 500.0, 0.0), 0.0)
    }

    @Test
    fun validCustomThresholdIsPreserved() {
        assertEquals(700.0, SewingMaintenanceCalculator.resolveNextDueHours(150.0, 500.0, 700.0), 0.0)
    }

    @Test
    fun invalidOrPastCustomThresholdFallsBackToServiceHoursPlusInterval() {
        assertEquals(650.0, SewingMaintenanceCalculator.resolveNextDueHours(150.0, 500.0, 120.0), 0.0)
    }

    @Test
    fun invalidServiceHoursAndIntervalAreSanitized() {
        assertEquals(0.0, SewingMaintenanceCalculator.resolveNextDueHours(Double.NaN, -10.0, 0.0), 0.0)
        assertEquals(0.0, SewingMaintenanceCalculator.resolveNextDueHours(-5.0, Double.NaN, 0.0), 0.0)
    }
}
