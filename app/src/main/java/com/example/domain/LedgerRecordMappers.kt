package com.example.domain

import com.example.data.local.CreditorDebtEntity
import com.example.data.local.MonthRecordEntity
import com.example.data.local.ObligationEntity
import com.example.data.local.SandooqiSettings
import com.example.data.local.TailoringOrderEntity
import com.example.data.local.TransactionEntity

/**
 * Android persistence adapters. The shared records stay free of Room annotations;
 * this file is the only bridge for these ledger inputs.
 */
internal fun TransactionEntity.toLedgerRecord() = LedgerTransactionRecord(
    id = id,
    ym = ym,
    accountId = accountId,
    type = type,
    category = category,
    name = name,
    amountCents = amountCents,
    isCreditPurchase = isCreditPurchase,
    homeDebtId = homeDebtId,
    transferFromAccountId = transferFromAccountId,
    transferToAccountId = transferToAccountId,
    transferId = transferId
)

internal fun CreditorDebtEntity.toLedgerRecord() = LedgerDebtRecord(
    id = id,
    creditor = creditor,
    amountCents = amountCents,
    paidCents = paidCents,
    dueDateISO = dueDateISO,
    dateISO = dateISO,
    ym = ym,
    kind = kind
)

internal fun ObligationEntity.toLedgerRecord() = LedgerObligationRecord(
    id = id,
    amountCents = amountCents,
    startYM = startYM,
    paidMonthsCsv = paidMonthsCsv,
    isPaused = isPaused,
    pausedAtYM = pausedAtYM,
    suspendedMonthsCsv = suspendedMonthsCsv
)

internal fun MonthRecordEntity.toLedgerRecord() = LedgerMonthRecord(
    ym = ym,
    salary1Cents = salary1Cents,
    salary2Cents = salary2Cents,
    carryoverInCents = carryoverInCents,
    isClosed = isClosed,
    carriedForwardCents = carriedForwardCents,
    mainAccountMerged = mainAccountMerged
)

internal fun SandooqiSettings.toLedgerRecord() = LedgerAccountSettings(
    personalOpeningCents = personalOpeningCents,
    sewingOpeningCents = sewingOpeningCents
)

internal fun TailoringOrderEntity.toLedgerRecord() = LedgerOrderRecord(
    id = id,
    totalCents = totalCents,
    paidCents = paidCents,
    refundedCents = refundedCents,
    materialCostCents = materialCostCents,
    isDone = isDone,
    isCancelled = isCancelled
)
