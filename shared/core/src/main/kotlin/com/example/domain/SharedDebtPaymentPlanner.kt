package com.example.domain

/** Platform-neutral allocation produced by the shared debt payment planner. */
data class SharedDebtPaymentAllocation(val debtId: Long, val amountCents: Long)

/**
 * Allocates grouped payments to the oldest due debt first.
 * Invalid amounts and overpayments return null; excess is never discarded.
 */
object SharedDebtPaymentPlanner {
    fun plan(
        debts: List<LedgerDebtRecord>,
        creditor: String,
        paymentCents: Long,
        isReceivable: Boolean,
        isPersonalLoan: Boolean = false
    ): List<SharedDebtPaymentAllocation>? {
        if (creditor.isBlank() || paymentCents <= 0L) return null
        val kinds = when {
            isPersonalLoan -> setOf("personal_loan")
            isReceivable -> setOf("home_debt_in", "rent_in")
            else -> setOf("home_debt", "bill_debt", "rent_out")
        }
        val open = debts.filter {
            it.creditor.trim().ifEmpty { "تاجر / محل" } == creditor.trim() &&
                it.kind in kinds && it.amountCents > it.paidCents
        }.sortedWith(
            compareBy<LedgerDebtRecord> { it.dueDateISO.ifBlank { "9999-99-99" } }
                .thenBy { it.ym }
                .thenBy { it.id }
        )
        val totalRemaining = open.sumOf {
            (it.amountCents - it.paidCents).coerceAtLeast(0L)
        }
        if (open.isEmpty() || paymentCents > totalRemaining) return null

        var left = paymentCents
        val allocations = mutableListOf<SharedDebtPaymentAllocation>()
        for (debt in open) {
            if (left == 0L) break
            val part = minOf(left, (debt.amountCents - debt.paidCents).coerceAtLeast(0L))
            if (part > 0L) allocations += SharedDebtPaymentAllocation(debt.id, part)
            left -= part
        }
        return allocations.takeIf { left == 0L }
    }
}
