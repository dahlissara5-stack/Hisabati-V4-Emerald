package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SewingMachineRuntimeCalculatorTest {
    @Test
    fun elapsedHoursConvertsMillisecondsToHours() {
        assertEquals(1.5, SewingMachineRuntimeCalculator.elapsedHours(1_000L, 5_401_000L), 0.000001)
    }

    @Test
    fun currentHoursAddsLiveSessionToSavedMeter() {
        assertEquals(12.25, SewingMachineRuntimeCalculator.currentHours(10.0, 1_000L, 8_101_000L), 0.000001)
    }

    @Test
    fun invalidOrFutureStartDoesNotSubtractHours() {
        assertEquals(0.0, SewingMachineRuntimeCalculator.elapsedHours(0L, 10_000L), 0.000001)
        assertEquals(0.0, SewingMachineRuntimeCalculator.elapsedHours(20_000L, 10_000L), 0.000001)
    }

    @Test
    fun invalidBaseHoursAreTreatedAsZero() {
        assertEquals(1.0, SewingMachineRuntimeCalculator.currentHours(Double.NaN, 1_000L, 3_601_000L), 0.000001)
        assertEquals(1.0, SewingMachineRuntimeCalculator.currentHours(-4.0, 1_000L, 3_601_000L), 0.000001)
    }
}
