package com.example

import com.example.data.local.CreditorDebtEntity
import com.example.data.local.TransactionEntity
import com.example.domain.FinancialAudit
import com.example.domain.FinancialIssueSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialAuditTest {
    @Test fun scanFlagsPossibleDuplicateButExcludesInternalTransferPair() {
        val first = TransactionEntity(id = 1, ym = "2026-12", dateISO = "2026-12-03", accountId = "family", type = "out", category = "shop", name = "شراء قماش", amountCents = 250_000)
        val second = first.copy(id = 2)
        val transferA = first.copy(id = 3, type = "transfer", category = "account_transfer", name = "تحويل داخلي", transferId = 50, transferFromAccountId = "family", transferToAccountId = "sewing")
        val transferB = transferA.copy(id = 4, accountId = "sewing")
        val issues = FinancialAudit.scan(listOf(first, second, transferA, transferB), emptyList())
        assertEquals(1, issues.count { it.code == "possible_duplicate_transaction" })
        assertEquals(2, issues.single { it.code == "possible_duplicate_transaction" }.affectedCount)
    }
    @Test fun scanFlagsInvalidDateAmountAndDebtPaidBeyondTotal() {
        val tx = TransactionEntity(id = 1, ym = "2026-11", dateISO = "2026-12-03", accountId = "family", type = "out", category = "shop", name = "شراء", amountCents = 0)
        val debt = CreditorDebtEntity(creditor = "زبون", item = "دين خياطة", amountCents = 100, paidCents = 120, dateISO = "2026-12-01", ym = "2026-12")
        val issues = FinancialAudit.scan(listOf(tx), listOf(debt))
        assertTrue(issues.any { it.code == "invalid_transaction_amount" && it.severity == FinancialIssueSeverity.ERROR })
        assertTrue(issues.any { it.code == "transaction_date_mismatch" })
        assertTrue(issues.any { it.code == "debt_amount_inconsistency" })
    }
    @Test fun scanFlagsMissingTransactionDate() {
        val tx = TransactionEntity(id = 1, ym = "2026-12", dateISO = "", accountId = "family", type = "out", category = "shop", name = "شراء", amountCents = 100)
        val issues = FinancialAudit.scan(listOf(tx), emptyList())
        assertTrue(issues.any { it.code == "transaction_date_mismatch" })
    }
    @Test fun scanDoesNotFlagValidLedgerEntries() {
        val tx = TransactionEntity(id = 1, ym = "2026-12", dateISO = "2026-12-03", accountId = "family", type = "out", category = "shop", name = "شراء", amountCents = 250_000)
        val debt = CreditorDebtEntity(creditor = "زبون", item = "دين خياطة", amountCents = 100, paidCents = 40, dateISO = "2026-12-01", ym = "2026-12")
        assertTrue(FinancialAudit.scan(listOf(tx), listOf(debt)).isEmpty())
    }
}
