package com.example.domain

/**
 * Pure financial validation and balance rules shared by Android and desktop.
 *
 * Keep these rules free of persistence and UI types. Their behavior is mirrored
 * by the Android LedgerCalculator facade and covered by parity tests.
 */
object SharedLedgerRules {
    fun orderTotalAfterAdjustment(subtotalCents: Long, adjustmentCents: Long): Long? {
        if (subtotalCents < 0L || adjustmentCents < -subtotalCents) return null
        return try {
            Math.addExact(subtotalCents, adjustmentCents)
        } catch (_: ArithmeticException) {
            null
        }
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

    fun normalizeAccountId(accountId: String): String =
        if (accountId == "personal") "family" else accountId

    fun unreservedFamilyBalance(familyBalanceCents: Long, reservedEnvelopeCents: Long): Long =
        (familyBalanceCents - reservedEnvelopeCents.coerceAtLeast(0L)).coerceAtLeast(0L)

    fun carryForwardAfterMonthClose(familyBalanceCents: Long, savedAmountCents: Long): Long =
        (familyBalanceCents - savedAmountCents.coerceAtLeast(0L)).coerceAtLeast(0L)
}
