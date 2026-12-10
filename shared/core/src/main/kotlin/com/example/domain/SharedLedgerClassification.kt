package com.example.domain

/**
 * Platform-neutral transaction classification shared by Android and desktop.
 * Keep these predicates behavior-compatible with the Android ledger facade.
 */
object SharedLedgerClassification {
    fun isInternalTransfer(tx: LedgerTransactionRecord): Boolean =
        tx.type == "transfer" || tx.category == "account_transfer" || tx.category == "transfer"

    fun transferDirectionFor(tx: LedgerTransactionRecord, accountId: String): String {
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
     * A debt settlement reduces cash but is excluded from ordinary expense totals.
     * Preserve legacy Arabic descriptions and the distinction between rent paid
     * immediately ("إلى:") and repayment of an already-recorded rent debt ("لـ:").
     */
    fun isDebtRepayment(tx: LedgerTransactionRecord): Boolean {
        if (tx.type != "out" || isInternalTransfer(tx)) return false
        if (tx.category == "debt_payment") return true
        if (tx.accountId != "family") return false
        return tx.name.startsWith("تسديد فاتورة للمحل:") ||
            tx.name.startsWith("تسديد كراء للمحل:") ||
            tx.name.startsWith("تسديد فاتورة (") ||
            (tx.name.startsWith("تسديد كراء (") && tx.name.contains(" لـ: "))
    }
}
