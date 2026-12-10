package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SharedDebtPaymentPlannerTest {
    private fun debt(
        id: Long,
        due: String,
        amount: Long,
        paid: Long = 0L,
        kind: String = "home_debt",
        creditor: String = "المحل",
        ym: String = "2026-12"
    ) = LedgerDebtRecord(
        id = id,
        creditor = creditor,
        amountCents = amount,
        paidCents = paid,
        dueDateISO = due,
        dateISO = "$ym-01",
        ym = ym,
        kind = kind
    )

    @Test
    fun allocatesOldestDueFirstAndUsesStableTieBreakers() {
        val debts = listOf(
            debt(3, "2026-12-10", 5_000L),
            debt(2, "2026-12-01", 4_000L),
            debt(1, "2026-12-01", 3_000L)
        )
        assertEquals(
            listOf(
                SharedDebtPaymentAllocation(1, 3_000L),
                SharedDebtPaymentAllocation(2, 2_000L)
            ),
            SharedDebtPaymentPlanner.plan(debts, "المحل", 5_000L, isReceivable = false)
        )
    }

    @Test
    fun excludesPaidAndUnrelatedDebtKinds() {
        val debts = listOf(
            debt(1, "2026-12-01", 2_000L, paid = 2_000L),
            debt(2, "2026-12-02", 4_000L, kind = "rent_in"),
            debt(3, "2026-12-03", 3_000L)
        )
        assertEquals(
            listOf(SharedDebtPaymentAllocation(3, 3_000L)),
            SharedDebtPaymentPlanner.plan(debts, "المحل", 3_000L, isReceivable = false)
        )
    }

    @Test
    fun selectsReceivableAndPersonalLoanKindsExplicitly() {
        val debts = listOf(
            debt(1, "2026-12-01", 2_000L, kind = "rent_in"),
            debt(2, "2026-12-02", 3_000L, kind = "personal_loan"),
            debt(3, "2026-12-03", 4_000L, kind = "home_debt")
        )
        assertEquals(
            listOf(SharedDebtPaymentAllocation(1, 2_000L)),
            SharedDebtPaymentPlanner.plan(debts, "المحل", 2_000L, isReceivable = true)
        )
        assertEquals(
            listOf(SharedDebtPaymentAllocation(2, 3_000L)),
            SharedDebtPaymentPlanner.plan(
                debts, "المحل", 3_000L, isReceivable = false, isPersonalLoan = true
            )
        )
    }

    @Test
    fun rejectsBlankCreditorNonPositivePaymentAndOverpayment() {
        val debts = listOf(debt(1, "2026-12-01", 2_000L))
        assertNull(SharedDebtPaymentPlanner.plan(debts, " ", 1_000L, false))
        assertNull(SharedDebtPaymentPlanner.plan(debts, "المحل", 0L, false))
        assertNull(SharedDebtPaymentPlanner.plan(debts, "المحل", 2_001L, false))
    }

    @Test
    fun usesLegacyFallbackCreditorLabelForBlankNames() {
        val debts = listOf(debt(7, "2026-12-01", 1_500L, creditor = "  "))
        assertEquals(
            listOf(SharedDebtPaymentAllocation(7, 1_500L)),
            SharedDebtPaymentPlanner.plan(debts, "تاجر / محل", 1_500L, false)
        )
    }
}
