package com.example.domain

/**
 * Platform-neutral records used at the persistence boundary.
 * These deliberately contain no Room, Android, or UI types.
 */
data class LedgerTransactionRecord(
    val id: Long = 0,
    val ym: String,
    val accountId: String,
    val type: String,
    val category: String,
    val name: String,
    val amountCents: Long,
    val isCreditPurchase: Boolean = false,
    val homeDebtId: Long? = null,
    val transferFromAccountId: String? = null,
    val transferToAccountId: String? = null,
    val transferId: Long? = null
)

data class LedgerDebtRecord(
    val id: Long = 0,
    val creditor: String,
    val amountCents: Long,
    val paidCents: Long = 0L,
    val dueDateISO: String = "",
    val dateISO: String,
    val ym: String,
    val kind: String = "home_debt"
)

data class LedgerObligationRecord(
    val id: Long = 0,
    val amountCents: Long,
    val startYM: String,
    val paidMonthsCsv: String = "",
    val isPaused: Boolean = false,
    val pausedAtYM: String = "",
    val suspendedMonthsCsv: String = ""
)

data class LedgerMonthRecord(
    val ym: String,
    val salary1Cents: Long = 0L,
    val salary2Cents: Long = 0L,
    val carryoverInCents: Long? = null,
    val isClosed: Boolean = false,
    val carriedForwardCents: Long = 0L,
    val mainAccountMerged: Boolean = false
)

data class LedgerAccountSettings(
    val personalOpeningCents: Long = 0L,
    val sewingOpeningCents: Long = 0L
)

data class LedgerOrderRecord(
    val id: Long = 0,
    val totalCents: Long,
    val paidCents: Long = 0L,
    val refundedCents: Long = 0L,
    val materialCostCents: Long = 0L,
    val isDone: Boolean = false,
    val isCancelled: Boolean = false
)
