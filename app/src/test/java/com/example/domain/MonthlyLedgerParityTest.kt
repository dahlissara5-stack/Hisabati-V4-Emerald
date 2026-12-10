package com.example.domain

import com.example.data.local.MonthRecordEntity
import com.example.data.local.SandooqiSettings
import com.example.data.local.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Differential tests: the platform-neutral monthly ledger must match the
 * existing Android calculation before any production delegation is allowed.
 */
class MonthlyLedgerParityTest {

    private fun assertParity(
        ym: String,
        transactions: List<TransactionEntity>,
        monthRecords: Map<String, MonthRecordEntity>,
        settings: SandooqiSettings
    ) {
        val legacy = LedgerCalculator.computeMonthlyReport(ym, transactions, monthRecords, settings)
        val shared = SharedMonthlyLedgerCalculator.compute(
            ym = ym,
            allTransactions = transactions.map { it.toLedgerRecord() },
            monthRecords = monthRecords.mapValues { it.value.toLedgerRecord() },
            settings = settings.toLedgerRecord()
        )

        assertEquals(legacy.ym, shared.ym)
        assertEquals(legacy.salary1Cents, shared.salary1Cents)
        assertEquals(legacy.salary2Cents, shared.salary2Cents)
        assertEquals(legacy.isPreviousMonthClosed, shared.isPreviousMonthClosed)
        assertEquals(legacy.hasOpenAutoCarryover, shared.hasOpenAutoCarryover)

        fun compareAccount(
            expected: AccountCashSummary,
            actual: SharedAccountCashSummary
        ) {
            assertEquals(expected.accountId, actual.accountId)
            assertEquals(expected.title, actual.title)
            assertEquals(expected.openingCents, actual.openingCents)
            assertEquals(expected.externalIncomeCents, actual.externalIncomeCents)
            assertEquals(expected.cashOutCents, actual.cashOutCents)
            assertEquals(expected.transferInCents, actual.transferInCents)
            assertEquals(expected.transferOutCents, actual.transferOutCents)
            assertEquals(expected.recordedExpenseCents, actual.recordedExpenseCents)
            assertEquals(expected.balanceCents, actual.balanceCents)
            assertEquals(expected.totalInDisplayCents, actual.totalInDisplayCents)
            assertEquals(expected.totalOutDisplayCents, actual.totalOutDisplayCents)
        }

        compareAccount(legacy.family, shared.family)
        compareAccount(legacy.personal, shared.personal)
        compareAccount(legacy.sewing, shared.sewing)
        assertEquals(legacy.combinedBalanceCents, shared.combinedBalanceCents)
        assertEquals(legacy.combinedIncomeCents, shared.combinedIncomeCents)
        assertEquals(legacy.combinedOutCashCents, shared.combinedOutCashCents)
        assertEquals(legacy.combinedRecordedExpenseCents, shared.combinedRecordedExpenseCents)
        assertEquals(legacy.combinedNetFlowCents, shared.combinedNetFlowCents)
    }

    private fun tx(
        ym: String,
        account: String,
        type: String,
        amount: Long,
        category: String = "shop",
        name: String = "حركة",
        credit: Boolean = false,
        from: String? = null,
        to: String? = null
    ) = TransactionEntity(
        ym = ym,
        dateISO = "$ym-15",
        accountId = account,
        type = type,
        category = category,
        name = name,
        amountCents = amount,
        isCreditPurchase = credit,
        transferFromAccountId = from,
        transferToAccountId = to
    )

    @Test
    fun matchesLegacyForExplicitCarryoverCreditsDebtRepaymentsAndTransfers() {
        val transactions = listOf(
            tx("2026-12", "family", "out", 2_000L),
            tx("2026-12", "family", "out", 5_000L, credit = true),
            tx("2026-12", "family", "out", 3_000L, category = "debt_payment", name = "تسديد دين"),
            tx("2026-12", "family", "in", 7_000L, category = "other_income"),
            tx("2026-12", "family", "transfer", 6_000L, category = "account_transfer", from = "sewing", to = "family"),
            tx("2026-12", "sewing", "transfer", 6_000L, category = "account_transfer", from = "sewing", to = "family"),
            tx("2026-11", "personal", "in", 4_000L),
            tx("2026-11", "personal", "out", 1_000L),
            tx("2026-11", "sewing", "in", 9_000L)
        )
        val records = mapOf(
            "2026-11" to MonthRecordEntity(
                ym = "2026-11", salary1Cents = 11_000L,
                carryoverInCents = 8_000L, isClosed = true,
                carriedForwardCents = 12_000L, mainAccountMerged = false
            ),
            "2026-12" to MonthRecordEntity(
                ym = "2026-12", salary1Cents = 10_000L,
                salary2Cents = 2_000L, carryoverInCents = 20_000L
            )
        )
        assertParity(
            "2026-12", transactions, records,
            SandooqiSettings(personalOpeningCents = 3_000L, sewingOpeningCents = 5_000L)
        )
    }

    @Test
    fun matchesLegacyForAutomaticCarryoverAndMergedPersonalHistory() {
        val transactions = listOf(
            tx("2026-10", "family", "in", 30_000L),
            tx("2026-10", "family", "out", 8_000L),
            tx("2026-10", "personal", "in", 7_000L),
            tx("2026-10", "sewing", "out", 2_000L),
            tx("2026-11", "family", "out", 4_000L),
            tx("2026-11", "family", "in", 15_000L),
            tx("2026-11", "personal", "out", 1_000L)
        )
        val records = mapOf(
            "2026-10" to MonthRecordEntity(
                ym = "2026-10", salary1Cents = 10_000L,
                isClosed = true, carriedForwardCents = 25_000L,
                mainAccountMerged = true
            ),
            "2026-11" to MonthRecordEntity(
                ym = "2026-11", salary1Cents = 5_000L,
                isClosed = true, carriedForwardCents = 31_000L
            )
        )
        assertParity(
            "2026-12", transactions, records,
            SandooqiSettings(personalOpeningCents = 99_000L, sewingOpeningCents = 12_000L)
        )
    }
}
