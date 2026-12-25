package com.example

import com.example.domain.SewingMachineRuntimeCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class SewingMachineRuntimeCalculatorTest {
    @Test
    fun elapsedHours_convertsMillisecondsToHours() {
        assertEquals(
            2.5,
            SewingMachineRuntimeCalculator.elapsedHours(1_000L, 9_001_000L),
            0.000001
        )
    }

    @Test
    fun elapsedHours_returnsZeroWhenStartTimestampIsMissing() {
        assertEquals(0.0, SewingMachineRuntimeCalculator.elapsedHours(0L, 3_600_000L), 0.0)
    }

    @Test
    fun elapsedHours_neverReturnsNegativeDurationWhenClockMovesBackwards() {
        assertEquals(0.0, SewingMachineRuntimeCalculator.elapsedHours(9_000L, 8_000L), 0.0)
    }

    @Test
    fun currentHours_addsLiveSessionToPersistedMachineHours() {
        assertEquals(
            12.5275,
            SewingMachineRuntimeCalculator.currentHours(10.0, 1_000L, 9_100_000L),
            0.000001
        )
    }

    @Test
    fun currentHours_sanitizesInvalidPersistedBaseHours() {
        assertEquals(
            1.0,
            SewingMachineRuntimeCalculator.currentHours(Double.NaN, 1_000L, 3_601_000L),
            0.000001
        )
    }
}
