package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedLedgerClassificationTest {
    private fun tx(
        accountId: String = "family",
        type: String = "out",
        category: String = "shop",
        name: String = "مصروف",
        from: String? = null,
        to: String? = null
    ) = LedgerTransactionRecord(
        ym = "2026-12",
        accountId = accountId,
        type = type,
        category = category,
        name = name,
        amountCents = 100L,
        transferFromAccountId = from,
        transferToAccountId = to
    )

    @Test
    fun internalTransferRecognitionAndDirectionPreserveExplicitAndLegacyRows() {
        val outgoing = tx(type = "transfer", category = "account_transfer", from = "family", to = "sewing")
        assertTrue(SharedLedgerClassification.isInternalTransfer(outgoing))
        assertEquals("out", SharedLedgerClassification.transferDirectionFor(outgoing, "family"))
        assertEquals("in", SharedLedgerClassification.transferDirectionFor(outgoing, "sewing"))

        val legacyIncoming = tx(type = "in", category = "transfer", accountId = "sewing")
        assertEquals("in", SharedLedgerClassification.transferDirectionFor(legacyIncoming, "sewing"))

        val ordinary = tx()
        assertFalse(SharedLedgerClassification.isInternalTransfer(ordinary))
        assertEquals("", SharedLedgerClassification.transferDirectionFor(ordinary, "family"))
    }

    @Test
    fun debtRepaymentClassificationPreservesLegacyNamesAndImmediateRentDistinction() {
        assertTrue(SharedLedgerClassification.isDebtRepayment(tx(category = "debt_payment")))
        assertTrue(SharedLedgerClassification.isDebtRepayment(
            tx(category = "bill", name = "تسديد فاتورة للمحل: البقال")
        ))
        assertTrue(SharedLedgerClassification.isDebtRepayment(
            tx(category = "extra", name = "تسديد كراء (المحل) لـ: المالك")
        ))
        assertFalse(SharedLedgerClassification.isDebtRepayment(
            tx(category = "extra", name = "تسديد كراء (المحل) إلى: المالك")
        ))
        // Match the legacy Android rule: the explicit debt_payment category is
        // accepted before the family-account-only legacy-name checks.
        assertTrue(SharedLedgerClassification.isDebtRepayment(
            tx(accountId = "sewing", category = "debt_payment")
        ))
        assertFalse(SharedLedgerClassification.isDebtRepayment(
            tx(type = "transfer", category = "debt_payment")
        ))
        assertFalse(SharedLedgerClassification.isDebtRepayment(tx(category = "bill", name = "فاتورة عادية")))
    }
}
