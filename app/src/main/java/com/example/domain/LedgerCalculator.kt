package com.example.domain

import com.example.data.local.CreditorDebtEntity
import com.example.data.local.MonthRecordEntity
import com.example.data.local.ObligationEntity
import com.example.data.local.SandooqiSettings
import com.example.data.local.TailoringOrderEntity
import com.example.data.local.TransactionEntity
import kotlin.math.max

data class AccountCashSummary(
    val accountId: String,
    val title: String,
    val openingCents: Long,
    val externalIncomeCents: Long, // salary + other external income
    val cashOutCents: Long,        // cash outflows (non-transfer)
    val refundOutCents: Long,      // customer refunds: cash outflow, not an ordinary expense
    val transferInCents: Long,
    val transferOutCents: Long,
    val recordedExpenseCents: Long // includes credit purchases & excludes double counting settlements
) {
    val totalInDisplayCents: Long get() = openingCents + externalIncomeCents + transferInCents
    val totalOutDisplayCents: Long get() = cashOutCents + transferOutCents
    val balanceCents: Long get() = openingCents + externalIncomeCents + transferInCents - transferOutCents - cashOutCents
}

data class MonthlyCashReport(
    val ym: String,
    val salary1Cents: Long,
    val salary2Cents: Long,
    val family: AccountCashSummary,
    val personal: AccountCashSummary,
    val sewing: AccountCashSummary,
    val isPreviousMonthClosed: Boolean,
    val hasOpenAutoCarryover: Boolean
) {
    val combinedBalanceCents: Long
        get() = family.balanceCents + sewing.balanceCents

    val combinedIncomeCents: Long
        get() = family.externalIncomeCents + sewing.externalIncomeCents

    val combinedOutCashCents: Long
        get() = family.cashOutCents + sewing.cashOutCents

    val combinedRecordedExpenseCents: Long
        get() = family.recordedExpenseCents + sewing.recordedExpenseCents

    val combinedRefundOutCents: Long
        get() = family.refundOutCents + sewing.refundOutCents

    val combinedNetFlowCents: Long
        get() = combinedIncomeCents - combinedOutCashCents
}

data class CreditorGroupSummary(
    val creditor: String,
    val debts: List<CreditorDebtEntity>,
    val totalAmountCents: Long,
    val paidCents: Long,
    val remainingCents: Long,
    val earliestDueISO: String,
    val hasOverdue: Boolean
)

data class DebtPaymentAllocation(val debtId: Long, val amountCents: Long)

data class FamilyCashForecast(
    val days: Int,
    val projectedBalanceCents: Long,
    val scheduledOutflowsCents: Long,
    val scheduledInflowsCents: Long
)

data class WorkshopSummary(
    val totalOrdersCount: Int,
    val openOrdersCount: Int,
    val activeSalesCents: Long,
    val activeCostsCents: Long,
    val collectedNetCents: Long,
    val clientReceivablesCents: Long,
    val realizedProfitCents: Long,
    val projectedActiveProfitCents: Long
)

object LedgerCalculator {

    /**
     * Allocates a grouped payment to the oldest due debt first.
     * Returns null for invalid amounts or overpayment; never silently discards excess.
     */
    fun planCreditorPayment(
        debts: List<CreditorDebtEntity>,
        creditor: String,
        paymentCents: Long,
        isReceivable: Boolean,
        isPersonalLoan: Boolean = false
    ): List<DebtPaymentAllocation>? {
        if (creditor.isBlank() || paymentCents <= 0L) return null
        val kinds = when {
            isPersonalLoan -> setOf("personal_loan")
            isReceivable -> setOf("home_debt_in", "rent_in")
            else -> setOf("home_debt", "bill_debt", "rent_out")
        }
        val open = debts.filter {
            it.creditor.trim().ifEmpty { "تاجر / محل" } == creditor.trim() &&
                it.kind in kinds && it.amountCents > it.paidCents && (it.dueDateISO.isBlank() || it.dueDateISO <= DateUtils.todayISO())
        }.sortedWith(compareBy<CreditorDebtEntity> { it.dateISO.ifBlank { "9999-99-99" } }.thenBy { it.id })
        val totalRemaining = open.sumOf { (it.amountCents - it.paidCents).coerceAtLeast(0L) }
        if (open.isEmpty() || paymentCents > totalRemaining) return null
        var left = paymentCents
        val allocations = mutableListOf<DebtPaymentAllocation>()
        for (debt in open) {
            if (left == 0L) break
            val part = minOf(left, (debt.amountCents - debt.paidCents).coerceAtLeast(0L))
            if (part > 0L) allocations += DebtPaymentAllocation(debt.id, part)
            left -= part
        }
        return allocations.takeIf { left == 0L }
    }

    fun orderTotalAfterAdjustment(subtotalCents: Long, adjustmentCents: Long): Long? {
        if (subtotalCents < 0L || adjustmentCents < -subtotalCents) return null
        return try { Math.addExact(subtotalCents, adjustmentCents) } catch (_: ArithmeticException) { null }
    }

    fun validateAccountTransfer(
        fromAccount: String,
        toAccount: String,
        amountCents: Long,
        availableCents: Long
    ): String? = when {
        fromAccount !in setOf("family", "personal", "sewing") ||
            toAccount !in setOf("family", "personal", "sewing") ->
            "اختر حساباً صحيحاً للتحويل"
        fromAccount == toAccount -> "يجب اختيار حسابين مختلفين"
        amountCents <= 0L -> "أدخل مبلغاً أكبر من الصفر"
        amountCents > availableCents -> "الرصيد المتاح في الحساب المصدر غير كافٍ"
        else -> null
    }

    fun validateManualTransaction(
        accountId: String,
        type: String,
        name: String,
        amountCents: Long
    ): String? = when {
        accountId !in setOf("family", "personal", "sewing") ->
            "اختر حساباً صحيحاً"
        type !in setOf("in", "out") ->
            "نوع الحركة غير صحيح"
        name.isBlank() -> "أدخل بيان الحركة"
        amountCents <= 0L -> "أدخل مبلغاً أكبر من الصفر"
        else -> null
    }

    /** Normalizes the retired personal account alias to the current main account. */
    fun normalizeAccountId(accountId: String): String =
        if (accountId == "personal") "family" else accountId

    /** Cash reserved in budget envelopes is not available for new saving or lending. */
    fun unreservedFamilyBalance(familyBalanceCents: Long, reservedEnvelopeCents: Long): Long =
        (familyBalanceCents - reservedEnvelopeCents.coerceAtLeast(0L)).coerceAtLeast(0L)

    /** Reserved envelope cash remains part of treasury carryover; only actual savings leave it. */
    fun carryForwardAfterMonthClose(familyBalanceCents: Long, savedAmountCents: Long): Long =
        familyBalanceCents - savedAmountCents.coerceAtLeast(0L)

    /** A linked purchase transaction cannot be removed after its debt has any recorded repayment. */
    fun isTransactionForPaidDebt(tx: TransactionEntity, debt: CreditorDebtEntity?): Boolean =
        debt != null && tx.homeDebtId == debt.id && debt.paidCents > 0L

    /** Identifies a returned personal-loan transfer that must stay linked to its debt record. */
    fun isPersonalLoanRepayment(tx: TransactionEntity): Boolean =
        tx.category == "loan_repayment" || tx.name.startsWith("استرجاع قرض من:")

    fun isInternalTransfer(tx: TransactionEntity): Boolean =
        tx.type == "transfer" || tx.category == "account_transfer" || tx.category == "transfer"

    fun transferDirectionFor(tx: TransactionEntity, accountId: String): String {
        if (!isInternalTransfer(tx)) return ""
        return when {
            tx.transferFromAccountId == accountId -> "out"
            tx.transferToAccountId == accountId -> "in"
            tx.accountId == accountId && tx.type == "out" -> "out"
            tx.accountId == accountId && tx.type == "in" -> "in"
            else -> ""
        }
    }

    /**
     * Identifies cash payments that settle an existing family debt rather than a new
     * ordinary expense. Some legacy debt kinds use bill/extra categories, so category
     * alone is not sufficient. Immediate rent payments ("إلى:") remain ordinary expenses.
     */
    fun isDebtRepayment(tx: TransactionEntity): Boolean {
        if (tx.type != "out" || isInternalTransfer(tx)) return false
        if (tx.category == "debt_payment") return true
        if (tx.accountId != "family") return false
        return tx.name.startsWith("تسديد فاتورة للمحل:") ||
            tx.name.startsWith("تسديد كراء للمحل:") ||
            tx.name.startsWith("تسديد فاتورة (") ||
            (tx.name.startsWith("تسديد كراء (") && tx.name.contains(" لـ: "))
    }

    /**
     * Exact single-source-of-truth monthly ledger across all 3 accounts.
     * Fixes:
     * 1) Family account chains prior month closing balance automatically if previous month wasn't manually closed,
     *    or respects explicit MonthRecord.carryoverInCents when closed.
     * 2) Credit purchases (isCreditPurchase = true) count toward recordedExpenseCents without draining cash until paid;
     *    recognized debt repayments drain cash without being counted as ordinary expenses.
     */
    fun computeMonthlyReport(
        ym: String,
        allTransactions: List<TransactionEntity>,
        monthRecords: Map<String, MonthRecordEntity>,
        settings: SandooqiSettings
    ): MonthlyCashReport {
        val currentRecord = monthRecords[ym]
        val salary1 = currentRecord?.salary1Cents ?: 0L
        val salary2 = currentRecord?.salary2Cents ?: 0L

        // Legacy personal balances are folded into the main account. After a month is
        // closed with mainAccountMerged=true, its carry-forward already contains that
        // balance, so do not add the old personal history a second time.
        val lastMergedClosedYm = monthRecords.values
            .filter { it.ym < ym && it.isClosed && it.mainAccountMerged }
            .maxOfOrNull { it.ym }
        var personalOpening = if (lastMergedClosedYm == null) settings.personalOpeningCents else 0L
        var sewingOpening = settings.sewingOpeningCents

        for (tx in allTransactions) {
            if (tx.ym >= ym || tx.isCreditPurchase ||
                (lastMergedClosedYm != null && tx.ym <= lastMergedClosedYm)) continue
            if (isInternalTransfer(tx)) {
                when (tx.accountId) {
                    "personal" -> if (transferDirectionFor(tx, "personal") == "in") personalOpening += tx.amountCents else personalOpening -= tx.amountCents
                    "sewing" -> if (transferDirectionFor(tx, "sewing") == "in") sewingOpening += tx.amountCents else sewingOpening -= tx.amountCents
                }
            } else {
                when (tx.accountId) {
                    "personal" -> if (tx.type == "in") personalOpening += tx.amountCents else if (tx.type == "out") personalOpening -= tx.amountCents
                    "sewing" -> if (tx.type == "in") sewingOpening += tx.amountCents else if (tx.type == "out") sewingOpening -= tx.amountCents
                }
            }
        }

        // Family opening balance: explicit closed carryover OR cumulative prior family cashflow
        val explicitCarryover = currentRecord?.carryoverInCents
        val prevYm = DateUtils.shiftYM(ym, -1)
        val prevClosed = monthRecords[prevYm]?.isClosed == true
        var autoFamilyCarryover = 0L
        var hasPriorFamilyActivity = false
        if (explicitCarryover == null) {
            val priorMonths = (allTransactions.filter { it.ym < ym && it.accountId == "family" }.map { it.ym } +
                monthRecords.keys.filter { it < ym }).distinct().sorted()
            var runningFamily = 0L
            for (pm in priorMonths) {
                hasPriorFamilyActivity = true
                val pmRec = monthRecords[pm]
                if (pmRec?.carryoverInCents != null) {
                    runningFamily = pmRec.carryoverInCents
                }
                runningFamily += (pmRec?.salary1Cents ?: 0L) + (pmRec?.salary2Cents ?: 0L)
                for (tx in allTransactions) {
                    if (tx.ym != pm || tx.accountId != "family" || tx.isCreditPurchase) continue
                    if (isInternalTransfer(tx)) {
                        if (transferDirectionFor(tx, "family") == "in") runningFamily += tx.amountCents
                        else if (transferDirectionFor(tx, "family") == "out") runningFamily -= tx.amountCents
                    } else {
                        if (tx.type == "in") runningFamily += tx.amountCents
                        else if (tx.type == "out") runningFamily -= tx.amountCents
                    }
                }
                if (pmRec?.isClosed == true) {
                    runningFamily = pmRec.carriedForwardCents
                }
            }
            autoFamilyCarryover = runningFamily
        }
        val familyOpening = explicitCarryover ?: autoFamilyCarryover

        // Aggregate current month
        val monthTx = allTransactions.filter { it.ym == ym }

        fun summarize(accountId: String, title: String, opening: Long, baseSalary: Long): AccountCashSummary {
            var extIn = baseSalary
            var cashOut = 0L
            var tIn = 0L
            var tOut = 0L
            var creditPurchases = 0L
            var debtPayments = 0L
            var refundOut = 0L

            for (tx in monthTx) {
                if (tx.accountId != accountId) continue
                if (isInternalTransfer(tx)) {
                    when (transferDirectionFor(tx, accountId)) {
                        "in" -> tIn += tx.amountCents
                        "out" -> tOut += tx.amountCents
                    }
                    continue
                }
                if (tx.isCreditPurchase) {
                    creditPurchases += tx.amountCents
                    continue
                }
                if (tx.type == "in") {
                    extIn += tx.amountCents
                } else if (tx.type == "out") {
                    cashOut += tx.amountCents
                    if (isDebtRepayment(tx)) {
                        debtPayments += tx.amountCents
                    }
                    if (tx.category == "order_refund") {
                        refundOut += tx.amountCents
                    }
                }
            }

            // Refunds reduce the customer's net proceeds; they remain in cashOut for
            // the real balance, but must not inflate ordinary operating expenses.
            val recordedExpense = max(0L, cashOut - debtPayments - refundOut + creditPurchases)
            return AccountCashSummary(
                accountId = accountId,
                title = title,
                openingCents = opening,
                externalIncomeCents = extIn,
                cashOutCents = cashOut,
                refundOutCents = refundOut,
                transferInCents = tIn,
                transferOutCents = tOut,
                recordedExpenseCents = recordedExpense
            )
        }

        val familyRaw = summarize("family", "الحساب الرئيسي", familyOpening, salary1 + salary2)
        val personalRaw = summarize("personal", "حركات شخصية سابقة", personalOpening, 0L)
        val mainAccount = AccountCashSummary(
            accountId = "family",
            title = "الحساب الرئيسي",
            openingCents = familyRaw.openingCents + personalRaw.openingCents,
            externalIncomeCents = familyRaw.externalIncomeCents + personalRaw.externalIncomeCents,
            cashOutCents = familyRaw.cashOutCents + personalRaw.cashOutCents,
            refundOutCents = familyRaw.refundOutCents + personalRaw.refundOutCents,
            transferInCents = familyRaw.transferInCents + personalRaw.transferInCents,
            transferOutCents = familyRaw.transferOutCents + personalRaw.transferOutCents,
            recordedExpenseCents = familyRaw.recordedExpenseCents + personalRaw.recordedExpenseCents
        )

        return MonthlyCashReport(
            ym = ym,
            salary1Cents = salary1,
            salary2Cents = salary2,
            family = mainAccount,
            // Retained internally for legacy-history reconciliation; no longer a separate UI account.
            personal = personalRaw,
            sewing = summarize("sewing", "حساب الخياطة", sewingOpening, 0L),
            isPreviousMonthClosed = prevClosed,
            hasOpenAutoCarryover = explicitCarryover == null && hasPriorFamilyActivity && !prevClosed && (autoFamilyCarryover + personalOpening) > 0L
        )
    }

    fun obligationUnpaidMonths(obligation: ObligationEntity, endYm: String): List<String> {
        val start = obligation.startYM.ifBlank { endYm }
        val effectiveEndYm = if (obligation.isPaused && obligation.pausedAtYM.isNotBlank()) {
            DateUtils.shiftYM(obligation.pausedAtYM, -1).let { if (it < endYm) it else endYm }
        } else endYm
        if (start > effectiveEndYm) return emptyList()
        val paidSet = obligation.paidMonthsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val suspendedSet = obligation.suspendedMonthsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val result = mutableListOf<String>()
        var cursor = start
        var guard = 0
        while (cursor <= effectiveEndYm && guard < 120) {
            if (cursor !in paidSet && cursor !in suspendedSet) result.add(cursor)
            cursor = DateUtils.shiftYM(cursor, 1)
            guard++
        }
        return result
    }

    fun groupCreditorDebts(debts: List<CreditorDebtEntity>, todayISO: String): List<CreditorGroupSummary> {
        return groupDebtsByKind(debts, setOf("home_debt", "bill_debt", "rent_out"), todayISO)
    }

    fun groupReceivableDebts(debts: List<CreditorDebtEntity>, todayISO: String): List<CreditorGroupSummary> {
        return groupDebtsByKind(debts, setOf("home_debt_in", "rent_in"), todayISO) +
            groupDebtsByKind(debts, setOf("personal_loan"), todayISO)
    }

    private fun groupDebtsByKind(
        debts: List<CreditorDebtEntity>,
        kinds: Set<String>,
        todayISO: String
    ): List<CreditorGroupSummary> {
        // Fully paid debts stay in the archive, not in active creditor groups.
        return debts.filter { it.kind in kinds && it.amountCents > it.paidCents && (it.dueDateISO.isBlank() || it.dueDateISO <= todayISO) }
            .groupBy { it.creditor.trim().ifEmpty { "تاجر / محل" } }
            .map { (creditor, list) ->
                val total = list.sumOf { it.amountCents }
                val paid = list.sumOf { it.paidCents }
                val rem = list.sumOf { max(0L, it.amountCents - it.paidCents) }
                val open = list.filter { it.amountCents > it.paidCents }
                val earliest = open.mapNotNull { it.dueDateISO.takeIf { d -> d.isNotBlank() } }.minOrNull().orEmpty()
                val overdue = earliest.isNotBlank() && earliest < todayISO && rem > 0L
                CreditorGroupSummary(
                    creditor = creditor,
                    debts = list.sortedBy { it.dateISO },
                    totalAmountCents = total,
                    paidCents = paid,
                    remainingCents = rem,
                    earliestDueISO = earliest,
                    hasOverdue = overdue
                )
            }
            .sortedWith(compareByDescending<CreditorGroupSummary> { it.remainingCents > 0L }.thenByDescending { it.remainingCents })
    }

    /**
     * Conservative family-cash forecast from dated debts/receivables and monthly obligations.
     * Undated debts are deliberately excluded; recurring obligations are assumed due on month-end.
     * This is an estimate only and never changes the ledger balance.
     */
    fun computeFamilyCashForecast(
        currentBalanceCents: Long,
        debts: List<CreditorDebtEntity>,
        obligations: List<ObligationEntity>,
        todayISO: String,
        days: Int
    ): FamilyCashForecast {
        require(days >= 0)
        val endISO = shiftDateISO(todayISO, days)
        val datedDebts = debts.filter {
            it.dueDateISO.isNotBlank() &&
                it.dueDateISO <= endISO && it.amountCents > it.paidCents
        }
        val outgoing = datedDebts.filter { it.kind in setOf("home_debt", "bill_debt", "rent_out") }
            .sumOf { (it.amountCents - it.paidCents).coerceAtLeast(0L) }
        val incoming = datedDebts.filter { it.kind in setOf("home_debt_in", "rent_in") }
            .sumOf { (it.amountCents - it.paidCents).coerceAtLeast(0L) }

        var obligationOut = 0L
        for (obligation in obligations) {
            var month = obligation.startYM.ifBlank { todayISO.take(7) }
            var guard = 0
            while (month.isNotBlank() && month <= endISO.take(7) && guard < 36) {
                val monthEnd = monthEndISO(month)
                val paid = obligation.paidMonthsCsv.split(",").map { it.trim() }.any { it == month }
                if (!paid && monthEnd >= todayISO && monthEnd <= endISO) {
                    obligationOut += max(0L, obligation.amountCents)
                }
                month = DateUtils.shiftYM(month, 1)
                guard++
            }
        }
        val totalOut = outgoing + obligationOut
        return FamilyCashForecast(
            days = days,
            projectedBalanceCents = currentBalanceCents - totalOut + incoming,
            scheduledOutflowsCents = totalOut,
            scheduledInflowsCents = incoming
        )
    }

    private fun shiftDateISO(iso: String, days: Int): String {
        return try {
            val parts = iso.split("-")
            if (parts.size != 3) return iso
            val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"), java.util.Locale.US)
            cal.clear()
            cal.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
            cal.add(java.util.Calendar.DAY_OF_MONTH, days)
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }.format(cal.time)
        } catch (_: Exception) {
            iso
        }
    }

    private fun monthEndISO(ym: String): String {
        return try {
            val parts = ym.split("-")
            if (parts.size != 2) return ""
            val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"), java.util.Locale.US)
            cal.clear()
            cal.set(parts[0].toInt(), parts[1].toInt() - 1, 1)
            cal.set(java.util.Calendar.DAY_OF_MONTH, cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH))
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }.format(cal.time)
        } catch (_: Exception) {
            ""
        }
    }

    fun computeWorkshopSummary(orders: List<TailoringOrderEntity>): WorkshopSummary {
        var activeSales = 0L
        var activeCosts = 0L
        var collectedNet = 0L
        var receivables = 0L
        var openCount = 0

        for (o in orders) {
            if (!o.isCancelled) {
                val netPaid = (o.paidCents - o.refundedCents).coerceAtLeast(0L)
                collectedNet += netPaid
                if (!o.isDone) openCount++
                activeSales += o.totalCents
                // laborCents is the tailoring service price charged to the customer, not a workshop expense.
                // Only actual material costs are deducted when calculating order profitability.
                activeCosts += o.materialCostCents
                receivables += max(0L, o.totalCents - netPaid)
            }
        }
        return WorkshopSummary(
            totalOrdersCount = orders.count { !it.isCancelled },
            openOrdersCount = openCount,
            activeSalesCents = activeSales,
            activeCostsCents = activeCosts,
            collectedNetCents = collectedNet,
            clientReceivablesCents = receivables,
            realizedProfitCents = collectedNet - activeCosts,
            projectedActiveProfitCents = activeSales - activeCosts
        )
    }

    fun orderRefundableCents(order: TailoringOrderEntity): Long =
        (order.paidCents - order.refundedCents).coerceAtLeast(0L)

    fun orderRemainingCents(order: TailoringOrderEntity): Long {
        if (order.isCancelled) return 0L
        val netPaid = orderRefundableCents(order)
        return max(0L, order.totalCents - netPaid)
    }
}
