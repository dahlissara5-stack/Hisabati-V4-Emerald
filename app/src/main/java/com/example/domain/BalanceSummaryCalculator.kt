package com.example.domain

/**
 * Shared cash/wealth arithmetic used by the dashboard and budget summary.
 * Reserved envelope balances are cash already held aside, not expenses.
 */
object BalanceSummaryCalculator {
    fun availableMainBalanceCents(
        mainAccountBalanceCents: Long,
        envelopeBalancesCents: Collection<Long>
    ): Long {
        val reserved = envelopeBalancesCents.sumOf { it.coerceAtLeast(0L) }
        return (mainAccountBalanceCents - reserved).coerceAtLeast(0L)
    }

    fun totalWealthCents(
        mainAccountBalanceCents: Long,
        sewingBalanceCents: Long,
        savingsBalanceCents: Long
    ): Long = mainAccountBalanceCents + sewingBalanceCents + savingsBalanceCents
}
