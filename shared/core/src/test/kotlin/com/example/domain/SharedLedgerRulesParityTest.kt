package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SharedLedgerRulesParityTest {
    @Test
    fun orderAdjustmentMatchesAndroidLedgerRulesIncludingOverflow() {
        assertEquals(8_000L, SharedLedgerRules.orderTotalAfterAdjustment(10_000L, -2_000L))
        assertEquals(12_000L, SharedLedgerRules.orderTotalAfterAdjustment(10_000L, 2_000L))
        assertNull(SharedLedgerRules.orderTotalAfterAdjustment(10_000L, -10_001L))
        assertNull(SharedLedgerRules.orderTotalAfterAdjustment(-1L, 0L))
        assertNull(SharedLedgerRules.orderTotalAfterAdjustment(Long.MAX_VALUE, 1L))
    }

    @Test
    fun accountTransferValidationPreservesExistingArabicMessagesAndOrder() {
        assertEquals("اختر حساباً صحيحاً للتحويل",
            SharedLedgerRules.validateAccountTransfer("cash", "family", 100L, 1_000L))
        assertEquals("يجب اختيار حسابين مختلفين",
            SharedLedgerRules.validateAccountTransfer("family", "family", 100L, 1_000L))
        assertEquals("أدخل مبلغاً أكبر من الصفر",
            SharedLedgerRules.validateAccountTransfer("family", "personal", 0L, 1_000L))
        assertEquals("الرصيد المتاح في الحساب المصدر غير كافٍ",
            SharedLedgerRules.validateAccountTransfer("family", "sewing", 1_001L, 1_000L))
        assertNull(SharedLedgerRules.validateAccountTransfer("family", "sewing", 1_000L, 1_000L))
    }

    @Test
    fun manualTransactionValidationPreservesExistingArabicMessagesAndOrder() {
        assertEquals("اختر حساباً صحيحاً",
            SharedLedgerRules.validateManualTransaction("cash", "in", "إيداع", 100L))
        assertEquals("نوع الحركة غير صحيح",
            SharedLedgerRules.validateManualTransaction("family", "transfer", "تحويل", 100L))
        assertEquals("أدخل بيان الحركة",
            SharedLedgerRules.validateManualTransaction("family", "out", "  ", 100L))
        assertEquals("أدخل مبلغاً أكبر من الصفر",
            SharedLedgerRules.validateManualTransaction("family", "in", "راتب", -1L))
        assertNull(SharedLedgerRules.validateManualTransaction("sewing", "out", "مواد", 100L))
    }

    @Test
    fun legacyAccountAliasAndMonthCloseCashRulesRemainUnchanged() {
        assertEquals("family", SharedLedgerRules.normalizeAccountId("personal"))
        assertEquals("sewing", SharedLedgerRules.normalizeAccountId("sewing"))
        assertEquals(7_000L, SharedLedgerRules.unreservedFamilyBalance(10_000L, 3_000L))
        assertEquals(10_000L, SharedLedgerRules.unreservedFamilyBalance(10_000L, -500L))
        assertEquals(0L, SharedLedgerRules.unreservedFamilyBalance(1_000L, 2_000L))
        assertEquals(9_000L, SharedLedgerRules.carryForwardAfterMonthClose(10_000L, 1_000L))
        assertEquals(10_000L, SharedLedgerRules.carryForwardAfterMonthClose(10_000L, -500L))
    }
}
