package com.example

import com.example.domain.SewingMachine
import com.example.domain.SewingMachineOperatingSession
import com.example.domain.SewingMachineRuntimeCalculator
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
    fun newMachineDefaultsToStoppedWithNoSessionHistory() {
        val machine = SewingMachine(id = 1L, name = "Machine")
        assertEquals(false, machine.isOperating)
        assertEquals(0L, machine.operatingStartedAtEpochMillis)
        assertEquals(0, machine.operatingSessions.size)
    }

    @Test
    fun completedSessionStoresItsTimeRangeAndDuration() {
        val session = SewingMachineOperatingSession(
            id = 1L,
            startedAtEpochMillis = 1_000L,
            stoppedAtEpochMillis = 3_601_000L,
            durationHours = SewingMachineRuntimeCalculator.elapsedHours(1_000L, 3_601_000L)
        )
        assertEquals(1.0, session.durationHours, 0.000001)
        assertEquals(1_000L, session.startedAtEpochMillis)
        assertEquals(3_601_000L, session.stoppedAtEpochMillis)
    }
}
