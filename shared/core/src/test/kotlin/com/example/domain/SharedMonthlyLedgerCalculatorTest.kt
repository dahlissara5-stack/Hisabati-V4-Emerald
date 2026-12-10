package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedMonthlyLedgerCalculatorTest {
    private fun tx(
        ym: String = "2026-12",
        account: String = "family",
        type: String = "out",
        category: String = "shop",
        name: String = "مصروف",
        amount: Long,
        credit: Boolean = false,
        from: String? = null,
        to: String? = null
    ) = LedgerTransactionRecord(
        ym = ym, accountId = account, type = type, category = category,
        name = name, amountCents = amount, isCreditPurchase = credit,
        transferFromAccountId = from, transferToAccountId = to
    )

    @Test
    fun explicitCarryoverAndCurrentMonthTotalsPreserveCreditAndDebtRules() {
        val report = SharedMonthlyLedgerCalculator.compute(
            ym = "2026-12",
            allTransactions = listOf(
                tx(amount = 2_000L),
                tx(amount = 5_000L, credit = true),
                tx(category = "debt_payment", name = "تسديد دين", amount = 3_000L),
                tx(account = "family", type = "in", amount = 7_000L)
            ),
            monthRecords = mapOf(
                "2026-12" to LedgerMonthRecord(
                    ym = "2026-12", salary1Cents = 10_000L,
                    carryoverInCents = 20_000L
                )
            ),
            settings = LedgerAccountSettings()
        )
        assertEquals(20_000L, report.family.openingCents)
        assertEquals(17_000L, report.family.externalIncomeCents)
        assertEquals(5_000L, report.family.cashOutCents)
        assertEquals(7_000L, report.family.recordedExpenseCents)
        assertEquals(32_000L, report.family.balanceCents)
    }

    @Test
    fun automaticCarryoverIncludesPriorMonthAndRespectsClosedMonthForwardValue() {
        val report = SharedMonthlyLedgerCalculator.compute(
            ym = "2026-12",
            allTransactions = listOf(
                tx(ym = "2026-11", amount = 4_000L),
                tx(ym = "2026-11", type = "in", amount = 15_000L)
            ),
            monthRecords = mapOf(
                "2026-11" to LedgerMonthRecord(
                    ym = "2026-11", salary1Cents = 10_000L,
                    isClosed = true, carriedForwardCents = 25_000L
                )
            ),
            settings = LedgerAccountSettings()
        )
        assertEquals(25_000L, report.family.openingCents)
        assertTrue(report.isPreviousMonthClosed)
        assertFalse(report.hasOpenAutoCarryover)
    }

    @Test
    fun internalTransfersRemainSeparateFromExternalIncomeAndCashExpense() {
        val report = SharedMonthlyLedgerCalculator.compute(
            ym = "2026-12",
            allTransactions = listOf(
                tx(type = "transfer", category = "account_transfer", amount = 6_000L,
                    from = "sewing", to = "family"),
                tx(account = "sewing", type = "transfer", category = "account_transfer",
                    amount = 6_000L, from = "sewing", to = "family")
            ),
            monthRecords = emptyMap(),
            settings = LedgerAccountSettings()
        )
        assertEquals(6_000L, report.family.transferInCents)
        assertEquals(0L, report.family.externalIncomeCents)
        assertEquals(6_000L, report.sewing.transferOutCents)
        assertEquals(0L, report.sewing.cashOutCents)
    }
}
