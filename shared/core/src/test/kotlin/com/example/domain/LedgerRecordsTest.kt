package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class LedgerRecordsTest {
    @Test
    fun ledgerRecordsKeepStableMoneyAndIdentityFields() {
        val tx = LedgerTransactionRecord(
            id = 41L,
            ym = "2026-12",
            accountId = "family",
            type = "out",
            category = "shop",
            name = "مواد",
            amountCents = 12_500L,
            isCreditPurchase = true,
            homeDebtId = 9L
        )
        assertEquals(41L, tx.id)
        assertEquals(12_500L, tx.amountCents)
        assertEquals(9L, tx.homeDebtId)

        val debt = LedgerDebtRecord(
            id = 9L,
            creditor = "المحل",
            amountCents = 20_000L,
            paidCents = 5_000L,
            dateISO = "2026-12-01",
            ym = "2026-12"
        )
        assertEquals(15_000L, debt.amountCents - debt.paidCents)

        val month = LedgerMonthRecord(
            ym = "2026-12",
            carryoverInCents = 30_000L,
            isClosed = true,
            carriedForwardCents = 25_000L,
            mainAccountMerged = true
        )
        assertEquals(30_000L, month.carryoverInCents)
        assertEquals(true, month.mainAccountMerged)

        val order = LedgerOrderRecord(
            id = 7L,
            totalCents = 50_000L,
            paidCents = 20_000L,
            refundedCents = 2_000L,
            materialCostCents = 8_000L
        )
        assertEquals(18_000L, order.paidCents - order.refundedCents)
    }
}
