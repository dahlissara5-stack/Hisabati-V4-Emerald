package com.example.domain

import com.example.data.local.CreditorDebtEntity
import com.example.data.local.TransactionEntity
import java.time.LocalDate

enum class FinancialIssueSeverity { WARNING, ERROR }

data class FinancialAuditIssue(
    val code: String,
    val title: String,
    val description: String,
    val severity: FinancialIssueSeverity,
    val affectedCount: Int = 1
)

/** Read-only checks. Findings are hints for manual review, never mutations. */
object FinancialAudit {
    fun scan(transactions: List<TransactionEntity>, debts: List<CreditorDebtEntity>): List<FinancialAuditIssue> {
        val issues = mutableListOf<FinancialAuditIssue>()
        val duplicates = transactions.asSequence()
            .filter { it.idempotencyKey.isNullOrBlank() && !LedgerCalculator.isInternalTransfer(it) }
            .filter { it.amountCents > 0L && it.name.isNotBlank() && it.dateISO.isNotBlank() }
            .groupBy { listOf(it.accountId, it.type, it.dateISO, it.amountCents.toString(), it.name.trim(), it.category).joinToString("|") }
            .filterValues { it.size > 1 }
        duplicates.forEach { (_, entries) ->
            issues += FinancialAuditIssue("possible_duplicate_transaction", "عمليات قد تكون مكررة",
                "وُجدت " + entries.size + " عمليات متطابقة في الحساب والتاريخ والبيان والمبلغ. راجعها قبل اعتبارها خطأ.",
                FinancialIssueSeverity.WARNING, entries.size)
        }
        transactions.forEach { tx ->
            if (tx.amountCents <= 0L) issues += FinancialAuditIssue("invalid_transaction_amount", "مبلغ حركة غير صالح",
                "الحركة «" + tx.name.ifBlank { "بلا بيان" } + "» تحمل مبلغاً صفرياً أو سالباً.", FinancialIssueSeverity.ERROR)
            val parsedTransactionDate = tx.dateISO.takeIf { it.isNotBlank() }
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            if (parsedTransactionDate == null || tx.ym != tx.dateISO.take(7)) {
                issues += FinancialAuditIssue("transaction_date_mismatch",
                    "تاريخ الحركة يحتاج مراجعة", "تاريخ الحركة «" + tx.name.ifBlank { "بلا بيان" } + "» مفقود أو غير صالح أو لا يتطابق مع الشهر المسجل.", FinancialIssueSeverity.WARNING)
            }
            if (tx.accountId !in setOf("family", "personal", "sewing")) issues += FinancialAuditIssue("unknown_account",
                "حساب غير معروف", "الحركة «" + tx.name.ifBlank { "بلا بيان" } + "» مرتبطة بمعرّف حساب غير معروف.", FinancialIssueSeverity.WARNING)
            if (tx.type !in setOf("in", "out", "transfer")) issues += FinancialAuditIssue("unknown_transaction_type",
                "نوع حركة غير معروف", "الحركة «" + tx.name.ifBlank { "بلا بيان" } + "» تحمل نوعاً غير معروف.", FinancialIssueSeverity.WARNING)
        }
        debts.forEach { debt ->
            if (debt.amountCents < 0L || debt.paidCents < 0L || debt.paidCents > debt.amountCents) issues += FinancialAuditIssue(
                "debt_amount_inconsistency", "مراجعة مبلغ دين",
                "الدين «" + debt.item.ifBlank { debt.creditor } + "» يحتوي مبلغاً أو مبلغاً مدفوعاً خارج الحدود المتوقعة.", FinancialIssueSeverity.ERROR)
        }
        return issues
    }
}
