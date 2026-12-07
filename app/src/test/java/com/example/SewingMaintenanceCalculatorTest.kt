package com.example

import com.example.domain.SewingMaintenanceCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class SewingMaintenanceCalculatorTest {
    @Test
    fun nextDueUsesRecordedServiceHoursRatherThanCurrentMachineHours() {
        assertEquals(
            650.0,
            SewingMaintenanceCalculator.resolveNextDueHours(
                operatingHoursAtService = 150.0,
                maintenanceIntervalHours = 500.0,
                requestedNextDueHours = 0.0
            ),
            0.0
        )
    }

    @Test
    fun validCustomThresholdIsPreserved() {
        assertEquals(
            700.0,
            SewingMaintenanceCalculator.resolveNextDueHours(150.0, 500.0, 700.0),
            0.0
        )
    }

    @Test
    fun invalidOrPastCustomThresholdFallsBackToServiceHoursPlusInterval() {
        assertEquals(
            650.0,
            SewingMaintenanceCalculator.resolveNextDueHours(150.0, 500.0, 120.0),
            0.0
        )
    }
}
