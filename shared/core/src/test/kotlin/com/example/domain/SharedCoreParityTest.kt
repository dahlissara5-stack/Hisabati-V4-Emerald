package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SharedCoreParityTest {
    @Test
    fun availableBalanceMatchesAndroidBaselineRules() {
        assertEquals(
            2_000L,
            BalanceSummaryCalculator.availableMainBalanceCents(
                mainAccountBalanceCents = 10_000L,
                envelopeBalancesCents = listOf(5_000L, 3_000L, -700L)
            )
        )
        assertEquals(
            0L,
            BalanceSummaryCalculator.availableMainBalanceCents(
                mainAccountBalanceCents = 4_000L,
                envelopeBalancesCents = listOf(5_000L, 1_000L)
            )
        )
    }

    @Test
    fun totalWealthCountsSavingsAsASeparateAssetOnce() {
        assertEquals(
            39_000L,
            BalanceSummaryCalculator.totalWealthCents(
                mainAccountBalanceCents = 20_000L,
                sewingBalanceCents = 9_000L,
                savingsBalanceCents = 10_000L
            )
        )
    }

    @Test
    fun moneyParsingAndFormattingMatchAndroidBaseline() {
        assertEquals(15_000_000L, MoneyFormat.parseToCents("١٥٠٠٠٠"))
        assertEquals(12_550L, MoneyFormat.parseToCents("125,5"))
        assertEquals(12_550L, MoneyFormat.parseToCents("۱۲۵٫۵"))
        assertNull(MoneyFormat.parseToCents("Infinity"))
        assertEquals("\u2066150 000.00\u2069 دج", MoneyFormat.formatDzd(15_000_000L))
        assertEquals("\u2066-150 000.00\u2069 دج", MoneyFormat.formatDzd(-15_000_000L))
        assertEquals("3000.00", MoneyFormat.formatNumberOnly(300_000L))
        assertEquals(12_550L, MoneyFormat.toCents(MoneyFormat.fromCents(12_550L)))
    }
}
