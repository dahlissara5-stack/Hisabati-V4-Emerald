package com.example

import com.example.domain.BalanceSummaryCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class BalanceSummaryCalculatorTest {
    @Test
    fun availableCash_excludesPositiveReservedEnvelopeBalances() {
        assertEquals(
            2_000L,
            BalanceSummaryCalculator.availableMainBalanceCents(
                mainAccountBalanceCents = 10_000L,
                envelopeBalancesCents = listOf(5_000L, 3_000L, -700L)
            )
        )
    }

    @Test
    fun availableCash_neverGoesBelowZero() {
        assertEquals(
            0L,
            BalanceSummaryCalculator.availableMainBalanceCents(
                mainAccountBalanceCents = 4_000L,
                envelopeBalancesCents = listOf(5_000L, 1_000L)
            )
        )
    }

    @Test
    fun totalWealth_addsSavingsOnceAfterAccountBalances() {
        // Goal deposits have already reduced account cash; savings are a separate asset.
        assertEquals(
            39_000L,
            BalanceSummaryCalculator.totalWealthCents(
                mainAccountBalanceCents = 20_000L,
                sewingBalanceCents = 9_000L,
                savingsBalanceCents = 10_000L
            )
        )
    }
}
