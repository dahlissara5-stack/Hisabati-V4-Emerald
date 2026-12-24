package com.example.domain

import com.example.data.local.CreditorDebtEntity

/**
 * Legacy standalone sewing receivables have no customer ID, phone, or order link.
 * Match only exact creditor names when the customer name is unique in the directory.
 * Payables and order-linked debts are handled by their own explicit paths.
 */
internal fun shouldLinkLegacyStandaloneSewingReceivableDebt(
    debt: CreditorDebtEntity,
    customerName: String,
    uniqueNameProfile: Boolean
): Boolean {
    if (debt.customerId != null || debt.kind != "sew_debt_in" || debt.orderId != null || !uniqueNameProfile) {
        return false
    }
    fun normalize(value: String) = value.trim().replace(Regex("\\s+"), " ").lowercase()
    val expectedName = normalize(customerName)
    return expectedName.isNotBlank() && normalize(debt.creditor) == expectedName
}
