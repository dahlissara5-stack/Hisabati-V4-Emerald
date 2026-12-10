package com.example.domain

import java.time.YearMonth

data class SharedAccountCashSummary(
    val accountId: String,
    val title: String,
    val openingCents: Long,
    val externalIncomeCents: Long,
    val cashOutCents: Long,
    val transferInCents: Long,
    val transferOutCents: Long,
    val recordedExpenseCents: Long
) {
    val totalInDisplayCents: Long get() = openingCents + externalIncomeCents + transferInCents
    val totalOutDisplayCents: Long get() = cashOutCents + transferOutCents
    val balanceCents: Long get() = openingCents + externalIncomeCents + transferInCents - transferOutCents - cashOutCents
}

data class SharedMonthlyCashReport(
    val ym: String,
    val salary1Cents: Long,
    val salary2Cents: Long,
    val family: SharedAccountCashSummary,
    val personal: SharedAccountCashSummary,
    val sewing: SharedAccountCashSummary,
    val isPreviousMonthClosed: Boolean,
    val hasOpenAutoCarryover: Boolean
) {
    val combinedBalanceCents: Long get() = family.balanceCents + sewing.balanceCents
    val combinedIncomeCents: Long get() = family.externalIncomeCents + sewing.externalIncomeCents
    val combinedOutCashCents: Long get() = family.cashOutCents + sewing.cashOutCents
    val combinedRecordedExpenseCents: Long get() = family.recordedExpenseCents + sewing.recordedExpenseCents
    val combinedNetFlowCents: Long get() = combinedIncomeCents - combinedOutCashCents
}

/**
 * Platform-neutral monthly cash ledger. Inputs are immutable records, never Room entities.
 * Keep this calculation behavior-compatible with the Android ledger implementation.
 */
object SharedMonthlyLedgerCalculator {
    fun compute(
        ym: String,
        allTransactions: List<LedgerTransactionRecord>,
        monthRecords: Map<String, LedgerMonthRecord>,
        settings: LedgerAccountSettings
    ): SharedMonthlyCashReport {
        val currentRecord = monthRecords[ym]
        val salary1 = currentRecord?.salary1Cents ?: 0L
        val salary2 = currentRecord?.salary2Cents ?: 0L

        val lastMergedClosedYm = monthRecords.values
            .filter { it.ym < ym && it.isClosed && it.mainAccountMerged }
            .maxOfOrNull { it.ym }
        var personalOpening = if (lastMergedClosedYm == null) settings.personalOpeningCents else 0L
        val sewingOpening = settings.sewingOpeningCents

        for (tx in allTransactions) {
            if (tx.ym >= ym || tx.isCreditPurchase ||
                (lastMergedClosedYm != null && tx.ym <= lastMergedClosedYm)) continue
            if (SharedLedgerClassification.isInternalTransfer(tx)) {
                when (tx.accountId) {
                    "personal" -> if (SharedLedgerClassification.transferDirectionFor(tx, "personal") == "in") personalOpening += tx.amountCents else personalOpening -= tx.amountCents
                    "sewing" -> if (SharedLedgerClassification.transferDirectionFor(tx, "sewing") == "in") sewingOpening += tx.amountCents else sewingOpening -= tx.amountCents
                }
            } else {
                when (tx.accountId) {
                    "personal" -> if (tx.type == "in") personalOpening += tx.amountCents else if (tx.type == "out") personalOpening -= tx.amountCents
                    "sewing" -> if (tx.type == "in") sewingOpening += tx.amountCents else if (tx.type == "out") sewingOpening -= tx.amountCents
                }
            }
        }

        val explicitCarryover = currentRecord?.carryoverInCents
        val previousYm = try {
            YearMonth.parse(ym).minusMonths(1).toString()
        } catch (_: Exception) {
            ym
        }
        val prevClosed = monthRecords[previousYm]?.isClosed == true
        var autoFamilyCarryover = 0L
        var hasPriorFamilyActivity = false
        if (explicitCarryover == null) {
            val priorMonths = (allTransactions.filter { it.ym < ym && it.accountId == "family" }.map { it.ym } +
                monthRecords.keys.filter { it < ym }).distinct().sorted()
            var runningFamily = 0L
            for (pm in priorMonths) {
                hasPriorFamilyActivity = true
                val pmRec = monthRecords[pm]
                if (pmRec?.carryoverInCents != null) runningFamily = pmRec.carryoverInCents
                runningFamily += (pmRec?.salary1Cents ?: 0L) + (pmRec?.salary2Cents ?: 0L)
                for (tx in allTransactions) {
                    if (tx.ym != pm || tx.accountId != "family" || tx.isCreditPurchase) continue
                    if (SharedLedgerClassification.isInternalTransfer(tx)) {
                        when (SharedLedgerClassification.transferDirectionFor(tx, "family")) {
                            "in" -> runningFamily += tx.amountCents
                            "out" -> runningFamily -= tx.amountCents
                        }
                    } else {
                        if (tx.type == "in") runningFamily += tx.amountCents
                        else if (tx.type == "out") runningFamily -= tx.amountCents
                    }
                }
                if (pmRec?.isClosed == true) runningFamily = pmRec.carriedForwardCents
            }
            autoFamilyCarryover = runningFamily
        }
        val familyOpening = explicitCarryover ?: autoFamilyCarryover
        val monthTx = allTransactions.filter { it.ym == ym }

        fun summarize(accountId: String, title: String, opening: Long, baseSalary: Long): SharedAccountCashSummary {
            var extIn = baseSalary
            var cashOut = 0L
            var tIn = 0L
            var tOut = 0L
            var creditPurchases = 0L
            var debtPayments = 0L
            for (tx in monthTx) {
                if (tx.accountId != accountId) continue
                if (SharedLedgerClassification.isInternalTransfer(tx)) {
                    when (SharedLedgerClassification.transferDirectionFor(tx, accountId)) {
                        "in" -> tIn += tx.amountCents
                        "out" -> tOut += tx.amountCents
                    }
                    continue
                }
                if (tx.isCreditPurchase) {
                    creditPurchases += tx.amountCents
                    continue
                }
                if (tx.type == "in") extIn += tx.amountCents
                else if (tx.type == "out") {
                    cashOut += tx.amountCents
                    if (SharedLedgerClassification.isDebtRepayment(tx)) debtPayments += tx.amountCents
                }
            }
            val recordedExpense = maxOf(0L, cashOut - debtPayments + creditPurchases)
            return SharedAccountCashSummary(
                accountId, title, opening, extIn, cashOut, tIn, tOut, recordedExpense
            )
        }

        val familyRaw = summarize("family", "الحساب الرئيسي", familyOpening, salary1 + salary2)
        val personalRaw = summarize("personal", "حركات شخصية سابقة", personalOpening, 0L)
        val mainAccount = SharedAccountCashSummary(
            accountId = "family",
            title = "الحساب الرئيسي",
            openingCents = familyRaw.openingCents + personalRaw.openingCents,
            externalIncomeCents = familyRaw.externalIncomeCents + personalRaw.externalIncomeCents,
            cashOutCents = familyRaw.cashOutCents + personalRaw.cashOutCents,
            transferInCents = familyRaw.transferInCents + personalRaw.transferInCents,
            transferOutCents = familyRaw.transferOutCents + personalRaw.transferOutCents,
            recordedExpenseCents = familyRaw.recordedExpenseCents + personalRaw.recordedExpenseCents
        )
        return SharedMonthlyCashReport(
            ym, salary1, salary2, mainAccount, personalRaw,
            summarize("sewing", "حساب الخياطة", sewingOpening, 0L),
            prevClosed,
            explicitCarryover == null && hasPriorFamilyActivity && !prevClosed &&
                (autoFamilyCarryover + personalOpening) > 0L
        )
    }
}
