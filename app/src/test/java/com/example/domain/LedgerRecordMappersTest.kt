package com.example.domain

import com.example.data.local.CreditorDebtEntity
import com.example.data.local.MonthRecordEntity
import com.example.data.local.ObligationEntity
import com.example.data.local.SandooqiSettings
import com.example.data.local.TailoringOrderEntity
import com.example.data.local.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class LedgerRecordMappersTest {
    @Test
    fun transactionMapperPreservesLedgerIdentityTransferAndCreditFields() {
        val source = TransactionEntity(
            id = 41L,
            ym = "2026-12",
            dateISO = "2026-12-09",
            accountId = "family",
            type = "transfer",
            category = "account_transfer",
            name = "تحويل داخلي",
            amountCents = 12_500L,
            transferId = 8L,
            transferFromAccountId = "family",
            transferToAccountId = "sewing",
            homeDebtId = 9L,
            isCreditPurchase = true
        )

        val record = source.toLedgerRecord()

        assertEquals(source.id, record.id)
        assertEquals(source.ym, record.ym)
        assertEquals(source.accountId, record.accountId)
        assertEquals(source.type, record.type)
        assertEquals(source.category, record.category)
        assertEquals(source.name, record.name)
        assertEquals(source.amountCents, record.amountCents)
        assertEquals(source.isCreditPurchase, record.isCreditPurchase)
        assertEquals(source.homeDebtId, record.homeDebtId)
        assertEquals(source.transferId, record.transferId)
        assertEquals(source.transferFromAccountId, record.transferFromAccountId)
        assertEquals(source.transferToAccountId, record.transferToAccountId)
    }

    @Test
    fun debtMapperPreservesPaymentAndDueDateFields() {
        val source = CreditorDebtEntity(
            id = 17L,
            creditor = "محل الخياطة",
            item = "قماش",
            amountCents = 30_000L,
            paidCents = 7_500L,
            dueDateISO = "2026-12-20",
            dateISO = "2026-12-01",
            ym = "2026-12",
            kind = "home_debt"
        )

        val record = source.toLedgerRecord()

        assertEquals(source.id, record.id)
        assertEquals(source.creditor, record.creditor)
        assertEquals(source.amountCents, record.amountCents)
        assertEquals(source.paidCents, record.paidCents)
        assertEquals(source.dueDateISO, record.dueDateISO)
        assertEquals(source.dateISO, record.dateISO)
        assertEquals(source.ym, record.ym)
        assertEquals(source.kind, record.kind)
    }

    @Test
    fun obligationMapperPreservesIdentityAndPauseHistory() {
        val source = ObligationEntity(
            id = 23L,
            name = "فاتورة شهرية",
            amountCents = 2_500L,
            startYM = "2026-10",
            paidMonthsCsv = "2026-10,2026-11",
            isPaused = true,
            pausedAtYM = "2026-12",
            suspendedMonthsCsv = "2026-12"
        )

        val record = source.toLedgerRecord()

        assertEquals(source.id, record.id)
        assertEquals(source.amountCents, record.amountCents)
        assertEquals(source.startYM, record.startYM)
        assertEquals(source.paidMonthsCsv, record.paidMonthsCsv)
        assertEquals(source.isPaused, record.isPaused)
        assertEquals(source.pausedAtYM, record.pausedAtYM)
        assertEquals(source.suspendedMonthsCsv, record.suspendedMonthsCsv)
    }

    @Test
    fun monthAndSettingsMappersPreserveOpeningAndCarryoverValues() {
        val month = MonthRecordEntity(
            ym = "2026-12",
            salary1Cents = 100_000L,
            salary2Cents = 20_000L,
            carryoverInCents = 30_000L,
            isClosed = true,
            carriedForwardCents = 25_000L,
            mainAccountMerged = true
        )
        val settings = SandooqiSettings(
            personalOpeningCents = 5_000L,
            sewingOpeningCents = 8_000L
        )

        val monthRecord = month.toLedgerRecord()
        val accountSettings = settings.toLedgerRecord()

        assertEquals(month.ym, monthRecord.ym)
        assertEquals(month.salary1Cents, monthRecord.salary1Cents)
        assertEquals(month.salary2Cents, monthRecord.salary2Cents)
        assertEquals(month.carryoverInCents, monthRecord.carryoverInCents)
        assertEquals(month.isClosed, monthRecord.isClosed)
        assertEquals(month.carriedForwardCents, monthRecord.carriedForwardCents)
        assertEquals(month.mainAccountMerged, monthRecord.mainAccountMerged)
        assertEquals(settings.personalOpeningCents, accountSettings.personalOpeningCents)
        assertEquals(settings.sewingOpeningCents, accountSettings.sewingOpeningCents)
    }

    @Test
    fun orderMapperPreservesRefundAndWorkshopCostFields() {
        val source = TailoringOrderEntity(
            id = 31L,
            client = "زبون",
            item = "قميص",
            totalCents = 50_000L,
            paidCents = 20_000L,
            refundedCents = 2_000L,
            materialCostCents = 8_000L,
            isDone = true,
            isCancelled = false,
            dateISO = "2026-12-05"
        )

        val record = source.toLedgerRecord()

        assertEquals(source.id, record.id)
        assertEquals(source.totalCents, record.totalCents)
        assertEquals(source.paidCents, record.paidCents)
        assertEquals(source.refundedCents, record.refundedCents)
        assertEquals(source.materialCostCents, record.materialCostCents)
        assertEquals(source.isDone, record.isDone)
        assertEquals(source.isCancelled, record.isCancelled)
    }
}
