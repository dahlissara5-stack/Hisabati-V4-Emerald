package com.example

import com.example.data.backup.BackupManager
import com.example.data.backup.SandooqiBackupBundle
import com.example.data.backup.SewingPatternBackup
import com.example.data.local.CreditorDebtEntity
import com.example.data.local.CustomerMeasurementEntity
import com.example.data.local.CreditorInvoiceEntity
import com.example.data.local.CreditorInvoiceItemEntity
import com.example.data.local.MonthRecordEntity
import com.example.data.local.ObligationEntity
import com.example.data.local.SandooqiSettings
import com.example.data.local.TailoringOrderEntity
import com.example.data.local.SewServiceEntity
import com.example.data.local.SewMaterialEntity
import com.example.data.local.SewingCustomerEntity
import com.example.domain.SewingMonthlyReportCalculator
import com.example.domain.shouldLinkLegacyStandaloneSewingReceivableDebt
import com.example.data.local.TransactionEntity
import com.example.domain.CatalogDefaults
import com.example.domain.LedgerCalculator
import com.example.domain.MoneyFormat
import com.example.domain.SewMaterialUsageCodec
import com.example.domain.SewMaterialUsageSnapshot
import com.example.domain.VoiceEntryMode
import com.example.domain.VoiceParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

class SandooqiDomainUnitTest {

    @Test
    fun sewingCustomerLinking_matchesStandaloneReceivableOnlyForUniqueExactCustomerName() {
        val debt = CreditorDebtEntity(
            creditor = "سارة محمد",
            item = "مستحق خياطة",
            amountCents = 5_000L,
            dateISO = "2026-12-01",
            ym = "2026-12",
            kind = "sew_debt_in"
        )
        assertTrue(shouldLinkLegacyStandaloneSewingReceivableDebt(debt, "سارة محمد", true))
        assertFalse(shouldLinkLegacyStandaloneSewingReceivableDebt(debt, "سارة محمد", false))
        assertFalse(shouldLinkLegacyStandaloneSewingReceivableDebt(debt.copy(creditor = "سارة"), "سارة محمد", true))
    }

    @Test
    fun sewingCustomerLinking_neverLinksPayablesOrAlreadyLinkedOrOrderDebtsAsStandalone() {
        val debt = CreditorDebtEntity(
            creditor = "سارة محمد",
            item = "دين",
            amountCents = 5_000L,
            dateISO = "2026-12-01",
            ym = "2026-12",
            kind = "sew_debt_in"
        )
        assertFalse(shouldLinkLegacyStandaloneSewingReceivableDebt(debt.copy(kind = "sew_debt_out"), "سارة محمد", true))
        assertFalse(shouldLinkLegacyStandaloneSewingReceivableDebt(debt.copy(customerId = 9L), "سارة محمد", true))
        assertFalse(shouldLinkLegacyStandaloneSewingReceivableDebt(debt.copy(orderId = 12L), "سارة محمد", true))
    }

    @Test
    fun personalLoanRepaymentsAreRecognizedAndProtectedFromGeneralLedgerDeletion() {
        val repayment = TransactionEntity(
            ym = "2026-12", dateISO = "2026-12-07", accountId = "family",
            type = "transfer", category = "loan_repayment",
            name = "استرجاع قرض من: أحمد", amountCents = 100_000L,
            transferFromAccountId = "external", transferToAccountId = "family"
        )
        val legacyNamedRepayment = repayment.copy(category = "transfer")
        val disbursement = repayment.copy(
            category = "loan_disbursement",
            name = "قرض إلى: أحمد",
            transferFromAccountId = "family",
            transferToAccountId = "external"
        )
        val ordinaryIncome = repayment.copy(
            type = "in", category = "extra", name = "دخل إضافي",
            transferFromAccountId = null, transferToAccountId = null
        )

        assertTrue(LedgerCalculator.isPersonalLoanRepayment(repayment))
        assertTrue(LedgerCalculator.isPersonalLoanRepayment(legacyNamedRepayment))
        assertTrue(!LedgerCalculator.isPersonalLoanRepayment(disbursement))
        assertTrue(!LedgerCalculator.isPersonalLoanRepayment(ordinaryIncome))
    }

    @Test
    fun personalLoanDisbursementAndRepaymentChangeCashOnlyNotIncomeOrExpenses() {
        val loan = CreditorDebtEntity(
            creditor = "أحمد", item = "قرض شخصي", activity = "قرض شخصي",
            amountCents = 300_000L, dateISO = "2026-12-07", ym = "2026-12",
            kind = "personal_loan"
        )
        val disbursement = TransactionEntity(
            ym = "2026-12", dateISO = "2026-12-07", accountId = "family",
            type = "transfer", category = "loan_disbursement", name = "قرض إلى: أحمد",
            amountCents = 300_000L, transferFromAccountId = "family",
            transferToAccountId = "external"
        )
        val repayment = TransactionEntity(
            ym = "2026-12", dateISO = "2026-12-07", accountId = "family",
            type = "transfer", category = "loan_repayment", name = "استرجاع قرض من: أحمد",
            amountCents = 100_000L, transferFromAccountId = "external",
            transferToAccountId = "family"
        )

        val afterLoan = LedgerCalculator.computeMonthlyReport(
            "2026-12", listOf(disbursement), emptyMap(), SandooqiSettings()
        ).family
        assertEquals(-300_000L, afterLoan.balanceCents)
        assertEquals(0L, afterLoan.externalIncomeCents)
        assertEquals(0L, afterLoan.recordedExpenseCents)

        val afterPartialRepayment = LedgerCalculator.computeMonthlyReport(
            "2026-12", listOf(disbursement, repayment), emptyMap(), SandooqiSettings()
        ).family
        assertEquals(-200_000L, afterPartialRepayment.balanceCents)
        assertEquals(0L, afterPartialRepayment.externalIncomeCents)
        assertEquals(0L, afterPartialRepayment.recordedExpenseCents)

        val otherReceivable = loan.copy(id = 2L, item = "مبلغ آخر مستحق", kind = "home_debt_in")
        val groups = LedgerCalculator.groupReceivableDebts(listOf(loan, otherReceivable), "2026-12-07")
        assertEquals("القرض والمستحق الآخر يجب أن يظهرا كسجلين منفصلين", 2, groups.size)
        val loanGroup = groups.single { it.debts.all { debt -> debt.kind == "personal_loan" } }
        assertEquals(300_000L, loanGroup.remainingCents)
        assertEquals(100_000L, LedgerCalculator.planCreditorPayment(
            listOf(loan, otherReceivable), "أحمد", 100_000L,
            isReceivable = true, isPersonalLoan = true
        )?.sumOf { it.amountCents })
    }


    @Test
    fun ledgerCalculator_combinesLegacyPersonalIntoMainAndKeepsSewingSeparate() {
        val settings = SandooqiSettings(
            personalOpeningCents = 500L,
            sewingOpeningCents = 300L
        )
        val transactions = listOf(
            TransactionEntity(
                id = 1L, ym = "2026-12", dateISO = "2026-12-02",
                accountId = "family", type = "in", category = "extra",
                name = "راتب", amountCents = 1_000L
            ),
            TransactionEntity(
                id = 2L, ym = "2026-12", dateISO = "2026-12-03",
                accountId = "personal", type = "in", category = "extra",
                name = "دخل إضافي قديم", amountCents = 400L
            ),
            TransactionEntity(
                id = 3L, ym = "2026-12", dateISO = "2026-12-04",
                accountId = "personal", type = "out", category = "shop",
                name = "شراء قديم", amountCents = 250L
            ),
            TransactionEntity(
                id = 4L, ym = "2026-12", dateISO = "2026-12-05",
                accountId = "family", type = "transfer", category = "account_transfer",
                name = "تحويل داخلي", amountCents = 200L,
                transferId = 10L, transferFromAccountId = "family", transferToAccountId = "personal"
            ),
            TransactionEntity(
                id = 5L, ym = "2026-12", dateISO = "2026-12-05",
                accountId = "personal", type = "transfer", category = "account_transfer",
                name = "تحويل داخلي", amountCents = 200L,
                transferId = 10L, transferFromAccountId = "family", transferToAccountId = "personal"
            )
        )

        val report = LedgerCalculator.computeMonthlyReport(
            "2026-12", transactions, emptyMap(), settings
        )

        assertEquals("الحساب الرئيسي", report.family.title)
        assertEquals(500L, report.family.openingCents)
        assertEquals(1_400L, report.family.externalIncomeCents)
        assertEquals(250L, report.family.cashOutCents)
        assertEquals(200L, report.family.transferInCents)
        assertEquals(200L, report.family.transferOutCents)
        assertEquals(1_650L, report.family.balanceCents)
        assertEquals(300L, report.sewing.openingCents)
        assertEquals(1_950L, report.combinedBalanceCents)
    }

    @Test
    fun ledgerCalculator_mergedCloseCarryoverDoesNotCountLegacyPersonalHistoryTwice() {
        val settings = SandooqiSettings(personalOpeningCents = 500L)
        val closedNovember = MonthRecordEntity(
            ym = "2026-11",
            isClosed = true,
            carriedForwardCents = 900L,
            mainAccountMerged = true
        )
        val december = MonthRecordEntity(
            ym = "2026-12",
            carryoverInCents = 900L
        )
        val legacyPersonalTransaction = TransactionEntity(
            id = 1L, ym = "2026-11", dateISO = "2026-11-10",
            accountId = "personal", type = "in", category = "extra",
            name = "دخل شخصي قديم", amountCents = 400L
        )

        val report = LedgerCalculator.computeMonthlyReport(
            "2026-12",
            listOf(legacyPersonalTransaction),
            mapOf("2026-11" to closedNovember, "2026-12" to december),
            settings
        )

        assertEquals(900L, report.family.openingCents)
        assertEquals(900L, report.family.balanceCents)
        assertEquals(0L, report.personal.openingCents)
    }


    @Test
    fun familyForecast_countsOnlyDatedDebtsAndMonthEndObligationsWithinHorizon() {
        val debts = listOf(
            CreditorDebtEntity(
                creditor = "محل", item = "دين مستحق", amountCents = 1_000L,
                paidCents = 0L, dueDateISO = "2026-12-05", dateISO = "2026-11-01",
                ym = "2026-11", kind = "home_debt"
            ),
            CreditorDebtEntity(
                creditor = "زبونة", item = "مبلغ منتظر", amountCents = 500L,
                dueDateISO = "2026-12-10", dateISO = "2026-11-01",
                ym = "2026-11", kind = "home_debt_in"
            ),
            CreditorDebtEntity(
                creditor = "غير محدد", item = "بلا موعد", amountCents = 9_000L,
                dueDateISO = "", dateISO = "2026-11-01", ym = "2026-11",
                kind = "bill_debt"
            )
        )
        val obligations = listOf(
            ObligationEntity(
                name = "فاتورة شهرية", amountCents = 2_000L,
                startYM = "2026-12", paidMonthsCsv = ""
            )
        )

        val sevenDays = LedgerCalculator.computeFamilyCashForecast(
            10_000L, debts, obligations, "2026-12-01", 7
        )
        val thirtyDays = LedgerCalculator.computeFamilyCashForecast(
            10_000L, debts, obligations, "2026-12-01", 30
        )

        assertEquals(9_000L, sevenDays.projectedBalanceCents)
        assertEquals(1_000L, sevenDays.scheduledOutflowsCents)
        assertEquals(0L, sevenDays.scheduledInflowsCents)
        assertEquals(7_500L, thirtyDays.projectedBalanceCents)
        assertEquals(3_000L, thirtyDays.scheduledOutflowsCents)
        assertEquals(500L, thirtyDays.scheduledInflowsCents)
    }

    @Test
    fun moneyFormat_parsesArabicAndLatinNumeralsAccurately() {
        assertEquals(150_000_00L, MoneyFormat.parseToCents("١٥٠٠٠٠"))
        assertEquals(125_50L, MoneyFormat.parseToCents("125,5"))
        assertEquals("\u2066150 000.00\u2069 دج", MoneyFormat.formatDzd(150_000_00L))
        assertEquals("\u2066-150 000.00\u2069 دج", MoneyFormat.formatDzd(-150_000_00L))
        assertEquals("\u20663 000.00\u2069 دج", MoneyFormat.formatDzd(3_000_00L))
        assertEquals("3000.00", MoneyFormat.formatNumberOnly(3_000_00L))
        assertEquals("\u2066150 000.00\u2069 دج", MoneyFormat.formatDzd(150_000_00L, privacyMode = true))
        assertEquals("\u20669 999 999.99\u2069 دج", MoneyFormat.formatDzd(9_999_999_99L, privacyMode = true))
        assertTrue(MoneyFormat.formatDzd(150_000_00L, privacyMode = true).any { it.isDigit() })
    }

    @Test
    fun ledgerCalculator_autoChainsOpenFamilyCarryoverAndRespectsClosedMonth() {
        val settings = SandooqiSettings()
        val m1 = MonthRecordEntity(
            ym = "2026-10",
            salary1Cents = 120_000_00L,
            salary2Cents = 30_000_00L,
            isClosed = false
        )
        val txs = listOf(
            TransactionEntity(
                id = 1L, ym = "2026-10", dateISO = "2026-10-05",
                accountId = "family", type = "out", category = "shop",
                name = "مقاضي", amountCents = 20_000_00L
            )
        )
        val repNov = LedgerCalculator.computeMonthlyReport("2026-11", txs, mapOf("2026-10" to m1), settings)
        assertEquals(130_000_00L, repNov.family.openingCents)
        assertTrue(repNov.hasOpenAutoCarryover)
    }

    @Test
    fun ledgerCalculator_preservesNegativeAutomaticFamilyCarryover() {
        val settings = SandooqiSettings()
        val priorMonth = MonthRecordEntity(
            ym = "2026-10",
            salary1Cents = 10_000L,
            salary2Cents = 0L,
            isClosed = false
        )
        val transactions = listOf(
            TransactionEntity(
                id = 1L,
                ym = "2026-10",
                dateISO = "2026-10-20",
                accountId = "family",
                type = "out",
                category = "shop",
                name = "مصروف يتجاوز الدخل",
                amountCents = 12_500L
            )
        )

        val report = LedgerCalculator.computeMonthlyReport(
            "2026-11",
            transactions,
            mapOf("2026-10" to priorMonth),
            settings
        )

        assertEquals(-2_500L, report.family.openingCents)
    }

    @Test
    fun savingsWithdrawalAndMonthRollover_preserveRemainingGoalAndCashBalance() {
        val settings = SandooqiSettings()
        val november = MonthRecordEntity(
            ym = "2026-11",
            salary1Cents = 34_000_00L,
            salary2Cents = 0L
        )
        val novemberTransactions = listOf(
            TransactionEntity(
                id = 1L, ym = "2026-11", dateISO = "2026-11-05",
                accountId = "family", type = "out", category = "sav",
                name = "إيداع في هدف الادخار: هاتف", amountCents = 5_000_00L
            ),
            TransactionEntity(
                id = 2L, ym = "2026-11", dateISO = "2026-11-20",
                accountId = "family", type = "in", category = "extra",
                name = "سحب من هدف الادخار: هاتف", amountCents = 2_000_00L
            )
        )

        val novemberReport = LedgerCalculator.computeMonthlyReport(
            "2026-11", novemberTransactions, mapOf("2026-11" to november), settings
        )
        assertEquals(31_000_00L, novemberReport.family.balanceCents)

        // Closing November carries the available 31,000 DZD into December.
        // The 3,000 DZD left in the savings goal is stored independently of this cash carryover.
        val closedNovember = november.copy(
            isClosed = true,
            carriedForwardCents = novemberReport.family.balanceCents
        )
        val december = MonthRecordEntity(
            ym = "2026-12",
            salary1Cents = 34_000_00L,
            salary2Cents = 0L,
            carryoverInCents = closedNovember.carriedForwardCents
        )
        val decemberReport = LedgerCalculator.computeMonthlyReport(
            "2026-12",
            novemberTransactions,
            mapOf("2026-11" to closedNovember, "2026-12" to december),
            settings
        )

        assertEquals(31_000_00L, decemberReport.family.openingCents)
        assertEquals(65_000_00L, decemberReport.family.balanceCents)
    }

    @Test
    fun ledgerCalculator_avoidsDoubleCountingCreditPurchasesOnSettlement() {
        val settings = SandooqiSettings()
        val m1 = MonthRecordEntity(ym = "2026-11", salary1Cents = 100_000_00L)
        val txs = listOf(
            TransactionEntity(
                id = 1L, ym = "2026-11", dateISO = "2026-11-02",
                accountId = "family", type = "out", category = "shop",
                name = "خبز بالدين", amountCents = 2_000_00L, isCreditPurchase = true
            ),
            TransactionEntity(
                id = 2L, ym = "2026-11", dateISO = "2026-11-10",
                accountId = "family", type = "out", category = "debt_payment",
                name = "تسديد البقال", amountCents = 2_000_00L
            )
        )
        val rep = LedgerCalculator.computeMonthlyReport("2026-11", txs, mapOf("2026-11" to m1), settings)
        assertEquals(98_000_00L, rep.family.balanceCents)
        assertEquals(2_000_00L, rep.family.recordedExpenseCents)
    }

    @Test
    fun ledgerCalculator_cashVsCreditVsDebtSettlementKeepsExpectedNetExact() {
        val settings = SandooqiSettings()
        val m = MonthRecordEntity(ym = "2026-11", salary1Cents = 50_000_00L)

        // 1) Cash purchase: 3,000 DZD + Credit purchase: 4,500 DZD
        val creditTx = TransactionEntity(
            id = 1L, ym = "2026-11", dateISO = "2026-11-03",
            accountId = "family", type = "out", category = "shop",
            name = "توابل بالدين", amountCents = 4_500_00L, isCreditPurchase = true, homeDebtId = 10L
        )
        val cashTx = TransactionEntity(
            id = 2L, ym = "2026-11", dateISO = "2026-11-04",
            accountId = "family", type = "out", category = "shop",
            name = "خضر نقدا", amountCents = 3_000_00L, isCreditPurchase = false
        )
        val openDebtBefore = CreditorDebtEntity(
            id = 10L, creditor = "العطار", item = "توابل",
            amountCents = 4_500_00L, paidCents = 0L, dateISO = "2026-11-03", ym = "2026-11"
        )
        val repBeforePay = LedgerCalculator.computeMonthlyReport("2026-11", listOf(creditTx, cashTx), mapOf("2026-11" to m), settings)
        val groupsBefore = LedgerCalculator.groupCreditorDebts(listOf(openDebtBefore), "2026-11-26")
        assertEquals(47_000_00L, repBeforePay.family.balanceCents)
        assertEquals(7_500_00L, repBeforePay.family.recordedExpenseCents)
        assertEquals(4_500_00L, groupsBefore.sumOf { it.remainingCents })
        assertEquals(42_500_00L, repBeforePay.family.balanceCents - groupsBefore.sumOf { it.remainingCents })

        // 2) Partial settlement of 2,000 DZD
        val partialPayTx = TransactionEntity(
            id = 3L, ym = "2026-11", dateISO = "2026-11-12",
            accountId = "family", type = "out", category = "debt_payment",
            name = "تسديد العطار", amountCents = 2_000_00L
        )
        val openDebtAfter = openDebtBefore.copy(paidCents = 2_000_00L)
        val repAfterPay = LedgerCalculator.computeMonthlyReport("2026-11", listOf(creditTx, cashTx, partialPayTx), mapOf("2026-11" to m), settings)
        val groupsAfter = LedgerCalculator.groupCreditorDebts(listOf(openDebtAfter), "2026-11-26")
        assertEquals(45_000_00L, repAfterPay.family.balanceCents)
        assertEquals(7_500_00L, repAfterPay.family.recordedExpenseCents)
        assertEquals(2_500_00L, groupsAfter.sumOf { it.remainingCents })
        assertEquals(42_500_00L, repAfterPay.family.balanceCents - groupsAfter.sumOf { it.remainingCents })
    }

    @Test
    fun ledgerCalculator_countsImmediateAndDeferredRentPaymentsAsExpenses() {
        val settings = SandooqiSettings()
        val month = MonthRecordEntity(ym = "2026-11", salary1Cents = 100_000L)
        val transactions = listOf(
            // Rent paid immediately when recorded.
            TransactionEntity(
                id = 1L, ym = "2026-11", dateISO = "2026-11-03",
                accountId = "family", type = "out", category = "extra",
                name = "تسديد كراء محل", amountCents = 30_000L
            ),
            // Rent that was recorded as payable earlier, then paid later.
            TransactionEntity(
                id = 2L, ym = "2026-11", dateISO = "2026-11-15",
                accountId = "family", type = "out", category = "extra",
                name = "تسديد كراء محل مؤجل", amountCents = 20_000L
            ),
            // A credit-purchase settlement remains excluded from expenses to avoid duplication.
            TransactionEntity(
                id = 3L, ym = "2026-11", dateISO = "2026-11-20",
                accountId = "family", type = "out", category = "debt_payment",
                name = "تسديد مشتريات بالدين", amountCents = 10_000L
            ),
            TransactionEntity(
                id = 4L, ym = "2026-11", dateISO = "2026-11-01",
                accountId = "family", type = "out", category = "shop",
                name = "مشتريات بالدين", amountCents = 10_000L, isCreditPurchase = true
            )
        )

        val report = LedgerCalculator.computeMonthlyReport(
            "2026-11", transactions, mapOf("2026-11" to month), settings
        )

        assertEquals(40_000L, report.family.balanceCents)
        assertEquals(60_000L, report.family.recordedExpenseCents)
    }

    @Test
    fun ledgerCalculator_transfersAcrossFamilyPersonalAndSewingPreserveCombinedTotal() {
        val settings = SandooqiSettings(
            personalOpeningCents = 10_000_00L,
            sewingOpeningCents = 25_000_00L
        )
        val mOct = MonthRecordEntity(ym = "2026-10", salary1Cents = 80_000_00L)
        val mNov = MonthRecordEntity(ym = "2026-11", salary1Cents = 80_000_00L)
        val txs = listOf(
            // Oct transfer 15,000 from sewing -> family
            TransactionEntity(
                id = 1L, ym = "2026-10", dateISO = "2026-10-15",
                accountId = "sewing", type = "transfer", category = "account_transfer",
                name = "تحويل", amountCents = 15_000_00L,
                transferId = 100L, transferFromAccountId = "sewing", transferToAccountId = "family"
            ),
            TransactionEntity(
                id = 2L, ym = "2026-10", dateISO = "2026-10-15",
                accountId = "family", type = "transfer", category = "account_transfer",
                name = "تحويل", amountCents = 15_000_00L,
                transferId = 100L, transferFromAccountId = "sewing", transferToAccountId = "family"
            ),
            // Nov transfer 5,000 from family -> personal, plus 2,000 personal cash expense & 12,000 sewing income
            TransactionEntity(
                id = 3L, ym = "2026-11", dateISO = "2026-11-05",
                accountId = "family", type = "transfer", category = "account_transfer",
                name = "تحويل", amountCents = 5_000_00L,
                transferId = 200L, transferFromAccountId = "family", transferToAccountId = "personal"
            ),
            TransactionEntity(
                id = 4L, ym = "2026-11", dateISO = "2026-11-05",
                accountId = "personal", type = "transfer", category = "account_transfer",
                name = "تحويل", amountCents = 5_000_00L,
                transferId = 200L, transferFromAccountId = "family", transferToAccountId = "personal"
            ),
            TransactionEntity(
                id = 5L, ym = "2026-11", dateISO = "2026-11-08",
                accountId = "personal", type = "out", category = "extra",
                name = "مصروف شخصي", amountCents = 2_000_00L
            ),
            TransactionEntity(
                id = 6L, ym = "2026-11", dateISO = "2026-11-09",
                accountId = "sewing", type = "in", category = "sew_in",
                name = "مداخيل خياطة", amountCents = 12_000_00L
            )
        )
        val repNov = LedgerCalculator.computeMonthlyReport(
            "2026-11", txs, mapOf("2026-10" to mOct, "2026-11" to mNov), settings
        )
        // Main account combines legacy family (170k) and personal (13k) balances.
        assertEquals(183_000_00L, repNov.family.balanceCents)
        // The legacy personal subtotal remains available internally for reconciliation only.
        assertEquals(13_000_00L, repNov.personal.balanceCents)
        // Sewing remains independent: (25k - 15k = 10k opening) + 12k in = 22k.
        assertEquals(22_000_00L, repNov.sewing.balanceCents)
        // Combined total is unchanged by merging: 183k main + 22k sewing = 205k.
        assertEquals(205_000_00L, repNov.combinedBalanceCents)
    }

    @Test
    fun accountTransferValidation_rejectsInvalidAccountsAmountsAndInsufficientBalance() {
        assertEquals("اختر حساباً صحيحاً للتحويل",
            LedgerCalculator.validateAccountTransfer("cash", "family", 100L, 1_000L))
        assertEquals("يجب اختيار حسابين مختلفين",
            LedgerCalculator.validateAccountTransfer("family", "family", 100L, 1_000L))
        assertEquals("أدخل مبلغاً أكبر من الصفر",
            LedgerCalculator.validateAccountTransfer("family", "personal", 0L, 1_000L))
        assertEquals("الرصيد المتاح في الحساب المصدر غير كافٍ",
            LedgerCalculator.validateAccountTransfer("family", "sewing", 1_001L, 1_000L))
        assertNull(LedgerCalculator.validateAccountTransfer("family", "sewing", 1_000L, 1_000L))
    }

    @Test
    fun manualTransactionValidation_acceptsOnlySupportedAccountsAndInOutTypes() {
        assertEquals("اختر حساباً صحيحاً",
            LedgerCalculator.validateManualTransaction("cash", "in", "إيداع", 100L))
        assertEquals("نوع الحركة غير صحيح",
            LedgerCalculator.validateManualTransaction("family", "transfer", "تحويل", 100L))
        assertEquals("أدخل بيان الحركة",
            LedgerCalculator.validateManualTransaction("family", "out", "  ", 100L))
        assertEquals("أدخل مبلغاً أكبر من الصفر",
            LedgerCalculator.validateManualTransaction("family", "in", "راتب", -1L))
        assertNull(LedgerCalculator.validateManualTransaction("sewing", "out", "مواد", 100L))
    }

    @Test
    fun catalogDefaults_containsSpicesCategoryAndReceivablesGrouping() {
        assertTrue(CatalogDefaults.categoryTabs.any { it.first == "spices" && it.second == "توابل" })
        assertTrue(CatalogDefaults.products.count { it.categoryKey == "spices" } >= 10)
        assertTrue(CatalogDefaults.expenseCategories.contains("توابل وبهارات"))
        listOf("مواد غذائية", "دواء", "كنكايري", "أدوات مدرسية", "دخان وتبغ", "خضر", "لحوم", "دجاج").forEach {
            assertTrue("Missing debt activity: $it", CatalogDefaults.defaultDebtActivities.contains(it))
        }

        val rec = CreditorDebtEntity(
            id = 1L, creditor = "سعيد", item = "سلفة",
            amountCents = 10_000_00L, paidCents = 3_000_00L,
            dateISO = "2026-11-01", ym = "2026-11", kind = "home_debt_in"
        )
        val rentReceivable = CreditorDebtEntity(
            id = 2L, creditor = "مستأجر المحل", item = "كراء محل",
            amountCents = 25_000_00L, paidCents = 5_000_00L,
            dateISO = "2026-11-03", ym = "2026-11", kind = "rent_in"
        )
        val recGroups = LedgerCalculator.groupReceivableDebts(listOf(rec, rentReceivable), "2026-11-26")
        assertEquals(2, recGroups.size)
        assertEquals(27_000_00L, recGroups.sumOf { it.remainingCents })
        assertTrue(recGroups.any { it.debts.any { debt -> debt.kind == "rent_in" } })
    }

    @Test
    fun workshopSummary_excludesCancelledOrderCostsFromActiveProfit() {
        val orders = listOf(
            TailoringOrderEntity(
                id = 1L, client = "سارة", item = "قفطان",
                totalCents = 12_000_00L, paidCents = 12_000_00L,
                materialCostCents = 4_000_00L, laborCents = 2_000_00L, dateISO = "2026-11-01"
            ),
            TailoringOrderEntity(
                id = 2L, client = "ليلى", item = "فستان",
                totalCents = 10_000_00L, paidCents = 3_000_00L, refundedCents = 3_000_00L,
                materialCostCents = 5_000_00L, dateISO = "2026-11-02", isCancelled = true
            )
        )
        val summary = LedgerCalculator.computeWorkshopSummary(orders)
        assertEquals(12_000_00L, summary.activeSalesCents)
        assertEquals(4_000_00L, summary.activeCostsCents)
        assertEquals(8_000_00L, summary.realizedProfitCents)
    }

    @Test
    fun cancelledOrderRefundRemainsCashOutflowButIsNotAnOrdinaryExpense() {
        val refund = TransactionEntity(
            ym = "2026-12", dateISO = "2026-12-10", accountId = "sewing",
            type = "out", category = "order_refund",
            name = "ردّ دفعة طلبية (ليلى): فستان",
            amountCents = 20_000L, orderId = 21L
        )
        val ordinaryExpense = TransactionEntity(
            ym = "2026-12", dateISO = "2026-12-10", accountId = "sewing",
            type = "out", category = "sew_out",
            name = "لوازم ورشة", amountCents = 5_000L
        )
        val cancelledOrder = TailoringOrderEntity(
            id = 21L, client = "ليلى", item = "فستان",
            totalCents = 20_000L, paidCents = 20_000L, refundedCents = 20_000L,
            materialCostCents = 4_000L, dateISO = "2026-12-08", isCancelled = true
        )

        val report = LedgerCalculator.computeMonthlyReport(
            "2026-12", listOf(refund, ordinaryExpense), emptyMap(),
            SandooqiSettings(sewingOpeningCents = 30_000L)
        )
        val workshop = LedgerCalculator.computeWorkshopSummary(listOf(cancelledOrder))

        assertEquals(25_000L, report.sewing.cashOutCents)
        assertEquals(20_000L, report.sewing.refundOutCents)
        assertEquals(5_000L, report.sewing.recordedExpenseCents)
        assertEquals(5_000L, report.combinedRecordedExpenseCents)
        assertEquals(20_000L, report.combinedRefundOutCents)
        assertEquals(5_000L, report.sewing.balanceCents)
        assertEquals(0L, workshop.activeSalesCents)
        assertEquals(0L, workshop.activeCostsCents)
        assertEquals(0L, workshop.realizedProfitCents)
    }

    @Test
    fun orderRefundableCents_capsRefundAtNetCollectedAmountAndTracksRemainingBalance() {
        val partiallyRefunded = TailoringOrderEntity(
            id = 21L, client = "عميل", item = "قميص",
            totalCents = 10_000L, paidCents = 6_000L, refundedCents = 2_000L,
            dateISO = "2026-12-01"
        )
        val fullyRefunded = partiallyRefunded.copy(refundedCents = 6_000L)
        val inconsistentRefund = partiallyRefunded.copy(refundedCents = 7_000L)
        val cancelled = partiallyRefunded.copy(isCancelled = true)

        assertEquals(4_000L, LedgerCalculator.orderRefundableCents(partiallyRefunded))
        assertEquals(0L, LedgerCalculator.orderRefundableCents(fullyRefunded))
        assertEquals(0L, LedgerCalculator.orderRefundableCents(inconsistentRefund))
        assertEquals(6_000L, LedgerCalculator.orderRemainingCents(partiallyRefunded))
        assertEquals(10_000L, LedgerCalculator.orderRemainingCents(inconsistentRefund))
        assertEquals(0L, LedgerCalculator.orderRemainingCents(cancelled))
    }

    @Test
    fun debtPaymentPlan_allocatesOldestDueFirstAndRejectsOverpayment() {
        val debts = listOf(
            CreditorDebtEntity(
                id = 2L, creditor = "المحل", item = "مواد", amountCents = 5_000L,
                paidCents = 1_000L, dueDateISO = "2026-12-10", dateISO = "2026-11-02", ym = "2026-11"
            ),
            CreditorDebtEntity(
                id = 1L, creditor = "المحل", item = "مواد", amountCents = 4_000L,
                paidCents = 0L, dueDateISO = "2026-11-30", dateISO = "2026-11-01", ym = "2026-11"
            )
        )
        val plan = LedgerCalculator.planCreditorPayment(debts, "المحل", 5_000L, false)
        assertEquals(2, plan?.size)
        assertEquals(4_000L, plan?.first()?.amountCents)
        assertEquals(1_000L, plan?.last()?.amountCents)
        assertNull(LedgerCalculator.planCreditorPayment(debts, "المحل", 9_000L, false))
        assertNull(LedgerCalculator.planCreditorPayment(debts, "المحل", 0L, false))
    }

    @Test
    fun orderAdjustment_treatsNegativeAsDiscountAndRejectsDiscountAboveSubtotal() {
        assertEquals(8_000L, LedgerCalculator.orderTotalAfterAdjustment(10_000L, -2_000L))
        assertEquals(12_000L, LedgerCalculator.orderTotalAfterAdjustment(10_000L, 2_000L))
        assertNull(LedgerCalculator.orderTotalAfterAdjustment(10_000L, -10_001L))
        assertNull(LedgerCalculator.orderTotalAfterAdjustment(-1L, 0L))
    }

    @Test
    fun voiceParser_detectsModePartyAndAmount() {
        val debt = VoiceParser.parseArabicVoiceEntry("خبز وحليب 350 دين عند البقال")
        assertEquals(VoiceEntryMode.DEBT_OUT, debt.mode)
        assertEquals("350", debt.amountText)
        assertEquals("البقال", debt.party)

        val rec = VoiceParser.parseArabicVoiceEntry("كراء محل 15000 له من أحمد")
        assertEquals(VoiceEntryMode.RECEIVABLE, rec.mode)
        assertEquals("15000", rec.amountText)
        assertEquals("أحمد", rec.party)
    }

    private fun emptyBackupBundle(version: Int = 3) = SandooqiBackupBundle(
        version = version,
        exportedAt = "2026-12-01",
        settings = SandooqiSettings(),
        transactions = emptyList(),
        debts = emptyList(),
        obligations = emptyList(),
        facPlans = emptyList(),
        goals = emptyList(),
        seasonalBudgets = emptyList(),
        orders = emptyList(),
        sewMaterials = emptyList(),
        measurements = emptyList(),
        marketItems = emptyList(),
        priceChecks = emptyList(),
        warranties = emptyList(),
        monthRecords = emptyList(),
        sewingCustomers = emptyList()
    )

    @Test
    fun ledgerCalculator_countsDeferredBillOnPaymentButExcludesCreditPurchaseSettlement() {
        val settings = SandooqiSettings()
        val month = MonthRecordEntity(ym = "2026-11", salary1Cents = 20_000L)
        val transactions = listOf(
            TransactionEntity(
                id = 1L, ym = "2026-11", dateISO = "2026-11-10",
                accountId = "family", type = "out", category = "bill",
                name = "تسديد فاتورة مؤجلة", amountCents = 3_000L
            ),
            TransactionEntity(
                id = 2L, ym = "2026-11", dateISO = "2026-11-11",
                accountId = "family", type = "out", category = "debt_payment",
                name = "تسديد مشتريات بالدين", amountCents = 5_000L
            ),
            TransactionEntity(
                id = 3L, ym = "2026-11", dateISO = "2026-11-01",
                accountId = "family", type = "out", category = "shop",
                name = "شراء بالدين", amountCents = 5_000L, isCreditPurchase = true
            )
        )

        val report = LedgerCalculator.computeMonthlyReport(
            "2026-11", transactions, mapOf("2026-11" to month), settings
        )

        assertEquals(12_000L, report.family.balanceCents)
        assertEquals(8_000L, report.family.recordedExpenseCents)
    }

    @Test
    fun backupManager_roundTripsDurableSewingCustomerProfilesInVersionNine() {
        val customer = SewingCustomerEntity(
            id = 7L, name = "سارة", phone = "0550000000",
            address = "الأغواط", notes = "تفضل التواصل مساءً",
            createdAt = 100L, updatedAt = 200L
        )
        val bundle = emptyBackupBundle(version = 9).copy(sewingCustomers = listOf(customer))
        val decoded = BackupManager.decodeJson(BackupManager.encodeJson(bundle))
        assertEquals(listOf(customer), decoded?.sewingCustomers)
    }

    @Test
    fun backupManager_rejectsDuplicateSewingCustomerIds() {
        val first = SewingCustomerEntity(id = 1L, name = "سارة")
        val second = SewingCustomerEntity(id = 1L, name = "ليلى")
        val decoded = BackupManager.decodeJson(
            BackupManager.encodeJson(emptyBackupBundle(version = 9).copy(sewingCustomers = listOf(first, second)))
        )
        assertNull(decoded)
    }

    @Test
    fun backupManager_validatesCustomerLinksInVersionTen() {
        val customer = SewingCustomerEntity(id = 7L, name = "سارة")
        val order = TailoringOrderEntity(
            id = 12L, client = "سارة", item = "قفطان",
            totalCents = 20_000L, dateISO = "2026-12-01", customerId = 7L
        )
        val measurement = CustomerMeasurementEntity(
            id = 3L, name = "سارة", customerId = 7L
        )
        val service = SewServiceEntity(
            id = 4L, client = "سارة", item = "تقصير",
            dateISO = "2026-12-01", ym = "2026-12", customerId = 7L
        )
        val valid = emptyBackupBundle(version = 10).copy(
            sewingCustomers = listOf(customer), orders = listOf(order),
            measurements = listOf(measurement), sewServices = listOf(service)
        )
        assertEquals(10, BackupManager.decodeJson(BackupManager.encodeJson(valid))?.version)
        val invalid = valid.copy(orders = listOf(order.copy(customerId = 99L)))
        assertNull(BackupManager.decodeJson(BackupManager.encodeJson(invalid)))
    }

    @Test
    fun backupManager_rejectsDebtLinkedToDifferentCustomerThanItsOrder() {
        val firstCustomer = SewingCustomerEntity(id = 7L, name = "سارة")
        val secondCustomer = SewingCustomerEntity(id = 8L, name = "ليلى")
        val order = TailoringOrderEntity(
            id = 12L, client = "سارة", item = "قفطان",
            totalCents = 20_000L, dateISO = "2026-12-01", customerId = 7L
        )
        val mismatchedDebt = CreditorDebtEntity(
            id = 5L, creditor = "سارة", item = "باقي طلبية #12",
            activity = "خياطة", amountCents = 20_000L, paidCents = 0L,
            dateISO = "2026-12-01", ym = "2026-12",
            kind = "sew_debt_in", orderId = 12L, customerId = 8L
        )
        val invalid = emptyBackupBundle(version = 10).copy(
            sewingCustomers = listOf(firstCustomer, secondCustomer),
            orders = listOf(order), debts = listOf(mismatchedDebt)
        )

        assertNull(BackupManager.decodeJson(BackupManager.encodeJson(invalid)))
    }

    @Test
    fun backupManager_missingVersionDefaultsToLegacyVersionTwo() {
        val jsonWithoutVersion = BackupManager.encodeJson(emptyBackupBundle())
            .replace(Regex("""(?m)^\s*"version"\s*:\s*3,\s*\n"""), "")

        val decoded = BackupManager.decodeJson(jsonWithoutVersion)

        assertEquals(2, decoded?.version)
    }

    @Test
    fun backupManager_preservesExplicitVersionThree() {
        val decoded = BackupManager.decodeJson(BackupManager.encodeJson(emptyBackupBundle(version = 3)))

        assertEquals(3, decoded?.version)
    }

    @Test
    fun monthlyCsv_includesOnlyTailoringOrdersFromSelectedMonth() {
        val orders = listOf(
            TailoringOrderEntity(
                id = 1L, client = "سارة", item = "قفطان",
                totalCents = 12_000L, dateISO = "2026-11-10"
            ),
            TailoringOrderEntity(
                id = 2L, client = "ليلى", item = "فستان",
                totalCents = 18_000L, dateISO = "2026-12-02"
            )
        )

        val csv = BackupManager.buildMonthlyCsv("2026-11", emptyList(), orders)

        assertTrue(csv.contains("سارة"))
        assertTrue(csv.contains("قفطان"))
        assertTrue(!csv.contains("ليلى"))
        assertTrue(!csv.contains("فستان"))
    }


    @Test
    fun backupManager_roundTripsPortableSewingPatternFiles() {
        val pattern = SewingPatternBackup(
            name = "باترون قفطان.pdf",
            mimeType = "application/pdf",
            addedAt = 1_796_000_000_000L,
            contentBase64 = "JVBERi0xLjQK"
        )
        val json = BackupManager.encodeJson(
            emptyBackupBundle(version = 4).copy(sewingPatterns = listOf(pattern))
        )

        val decoded = BackupManager.decodeJson(json)

        assertEquals(listOf(pattern), decoded?.sewingPatterns)
    }

    @Test
    fun backupManager_legacyBackupWithoutPatternListDefaultsToEmpty() {
        val json = BackupManager.encodeJson(emptyBackupBundle(version = 3))
            .replace(Regex(""",\s*"sewingPatterns"\s*:\s*\[\]"""), "")

        val decoded = BackupManager.decodeJson(json)

        assertEquals(emptyList<SewingPatternBackup>(), decoded?.sewingPatterns)
    }

    @Test
    fun backupManager_acceptsVersionsFourToTenAndRejectsUnsupportedVersions() {
        val legacySupportedBackup = BackupManager.encodeJson(emptyBackupBundle(version = 4))
        val previousBackup = BackupManager.encodeJson(emptyBackupBundle(version = 5))
        val stockHistoryBackup = BackupManager.encodeJson(emptyBackupBundle(version = 6))
        val purchaseHistoryBackup = BackupManager.encodeJson(emptyBackupBundle(version = 7))
        val deliveryDebtBackup = BackupManager.encodeJson(emptyBackupBundle(version = 8))
        val customerDirectoryBackup = BackupManager.encodeJson(emptyBackupBundle(version = 9))
        val currentBackup = BackupManager.encodeJson(emptyBackupBundle(version = 10))
        val unsupportedLegacyBackup = BackupManager.encodeJson(emptyBackupBundle(version = 1))
        val futureBackup = BackupManager.encodeJson(emptyBackupBundle(version = 11))

        assertEquals(4, BackupManager.decodeJson(legacySupportedBackup)?.version)
        assertEquals(5, BackupManager.decodeJson(previousBackup)?.version)
        assertEquals(6, BackupManager.decodeJson(stockHistoryBackup)?.version)
        assertEquals(7, BackupManager.decodeJson(purchaseHistoryBackup)?.version)
        assertEquals(8, BackupManager.decodeJson(deliveryDebtBackup)?.version)
        assertEquals(9, BackupManager.decodeJson(customerDirectoryBackup)?.version)
        assertEquals(10, BackupManager.decodeJson(currentBackup)?.version)
        assertNull(BackupManager.decodeJson(unsupportedLegacyBackup))
        assertNull(BackupManager.decodeJson(futureBackup))
    }


    @Test
    fun backupManager_validatesMaterialPurchaseSourceAndLinkedPaymentInVersionSeven() {
        val material = SewMaterialEntity(
            id = 11L, name = "خيط", unit = "بكرة", qty = 5.0, minQty = 1.0,
            costPerUnitCents = 12_000L, purchaseInitialQty = 5.0,
            purchaseUnitCostCents = 12_000L, purchaseSource = "treasury",
            purchaseTransactionId = 91L, purchaseEditable = true
        )
        val payment = TransactionEntity(
            id = 91L, ym = "2026-12", dateISO = "2026-12-11",
            accountId = "family", type = "out", category = "shop",
            name = "شراء مخزون خياطة: خيط", amountCents = 60_000L
        )
        val valid = emptyBackupBundle(version = 7).copy(
            sewMaterials = listOf(material), transactions = listOf(payment)
        )
        val mismatchedPayment = valid.copy(
            transactions = listOf(payment.copy(amountCents = 59_000L))
        )
        val externalPurchase = valid.copy(
            sewMaterials = listOf(material.copy(
                purchaseSource = "external", purchaseTransactionId = null
            )),
            transactions = emptyList()
        )

        assertEquals(7, BackupManager.decodeJson(BackupManager.encodeJson(valid))?.version)
        assertNull(BackupManager.decodeJson(BackupManager.encodeJson(mismatchedPayment)))
        assertEquals(7, BackupManager.decodeJson(BackupManager.encodeJson(externalPurchase))?.version)
    }

    @Test
    fun backupManager_validatesOrderDeliveryDebtLinkInVersionEight() {
        val order = TailoringOrderEntity(
            id = 41L, client = "زبون", item = "قميص",
            totalCents = 5_000L, paidCents = 2_000L,
            dateISO = "2026-12-11", stage = "تم التسليم", isDone = true
        )
        val debt = CreditorDebtEntity(
            id = 72L, creditor = "زبون", item = "باقي طلبية #41: قميص",
            activity = "خياطة", amountCents = 3_000L,
            dateISO = "2026-12-11", ym = "2026-12",
            kind = "sew_debt_in", orderId = 41L
        )
        val valid = emptyBackupBundle(version = 8).copy(orders = listOf(order), debts = listOf(debt))
        val missingOrder = valid.copy(debts = listOf(debt.copy(orderId = 99L)))
        val wrongDebtType = valid.copy(debts = listOf(debt.copy(kind = "sew_debt_out")))
        val mismatchedBalance = valid.copy(debts = listOf(debt.copy(amountCents = 2_500L)))
        val duplicateLink = valid.copy(debts = listOf(debt, debt.copy(id = 73L)))

        assertEquals(8, BackupManager.decodeJson(BackupManager.encodeJson(valid))?.version)
        assertNull(BackupManager.decodeJson(BackupManager.encodeJson(missingOrder)))
        assertNull(BackupManager.decodeJson(BackupManager.encodeJson(wrongDebtType)))
        assertNull(BackupManager.decodeJson(BackupManager.encodeJson(mismatchedBalance)))
        assertNull(BackupManager.decodeJson(BackupManager.encodeJson(duplicateLink)))
    }

    @Test
    fun backupManager_validatesConsumedAndReturnedStockInVersionSix() {
        val usage = listOf(
            SewMaterialUsageSnapshot(
                materialId = 5L,
                quantity = 0.5,
                unitCostCents = 12_000L,
                name = "خيط",
                unit = "بكرة"
            )
        )
        val order = TailoringOrderEntity(
            id = 1L,
            client = "زبونة",
            item = "عباية",
            totalCents = 50_000L,
            dateISO = "2026-12-11",
            isCancelled = true,
            stockUsageData = SewMaterialUsageCodec.encode(usage),
            stockReturnData = SewMaterialUsageCodec.encodeReturns(mapOf(5L to 0.25))
        )
        val validBackup = BackupManager.encodeJson(
            emptyBackupBundle(version = 6).copy(orders = listOf(order))
        )
        val invalidBackup = BackupManager.encodeJson(
            emptyBackupBundle(version = 6).copy(
                orders = listOf(order.copy(
                    stockReturnData = SewMaterialUsageCodec.encodeReturns(mapOf(5L to 0.6))
                ))
            )
        )

        assertEquals(6, BackupManager.decodeJson(validBackup)?.version)
        assertNull(BackupManager.decodeJson(invalidBackup))
    }

    @Test
    fun backupManager_roundTripsSupplierInvoicesAndLineItemsInVersionFive() {
        val invoice = CreditorInvoiceEntity(
            id = 12L,
            creditor = "محل النور",
            invoiceDateISO = "2026-12-03",
            ym = "2026-12",
            totalCents = 15_500L,
            note = "مشتريات بالدين",
            createdAt = 1_796_000_000_000L
        )
        val item = CreditorInvoiceItemEntity(
            id = 24L,
            invoiceId = 12L,
            debtId = 37L,
            itemName = "قماش",
            quantity = 2.5,
            unitPriceCents = 6_200L,
            totalCents = 15_500L
        )
        val debt = CreditorDebtEntity(
            id = 37L,
            creditor = "محل النور",
            item = "قماش",
            amountCents = 15_500L,
            paidCents = 0L,
            dateISO = "2026-12-03",
            ym = "2026-12",
            kind = "home_debt"
        )
        val bundle = emptyBackupBundle(version = 5).copy(
            debts = listOf(debt),
            creditorInvoices = listOf(invoice),
            creditorInvoiceItems = listOf(item)
        )
        val encoded = BackupManager.encodeJson(bundle)

        val decoded = BackupManager.decodeJson(encoded)

        assertEquals(listOf(invoice), decoded?.creditorInvoices)
        assertEquals(listOf(item), decoded?.creditorInvoiceItems)
        assertEquals(listOf(debt), decoded?.debts)

        val inconsistent = BackupManager.encodeJson(
            bundle.copy(debts = listOf(debt.copy(amountCents = 15_499L)))
        )
        assertNull(BackupManager.decodeJson(inconsistent))
    }

    @Test
    fun monthClose_keepsReservedBudgetEnvelopeCashInTreasuryCarryover() {
        val familyCash = 10_000L
        val reservedEnvelopes = 3_000L
        val actualSavings = 1_000L

        assertEquals(
            7_000L,
            LedgerCalculator.unreservedFamilyBalance(familyCash, reservedEnvelopes)
        )
        // Saving is limited to unreserved cash, but the reserved 3,000 remains
        // physically in the treasury and must not disappear from next month's cash.
        assertEquals(
            9_000L,
            LedgerCalculator.carryForwardAfterMonthClose(familyCash, actualSavings)
        )
    }

    @Test
    fun monthClose_preservesNegativeTreasuryBalanceAsNextMonthCarryover() {
        assertEquals(
            -2_500L,
            LedgerCalculator.carryForwardAfterMonthClose(-2_500L, 0L)
        )
    }

    @Test
    fun monthClose_doesNotCreateSavingsWhenTreasuryIsNegative() {
        val familyBalance = -2_500L
        val availableForSaving = LedgerCalculator.unreservedFamilyBalance(familyBalance, 0L)
        assertEquals(0L, availableForSaving)
        assertEquals(-2_500L, LedgerCalculator.carryForwardAfterMonthClose(familyBalance, 0L))
    }

    @Test
    fun monthClose_preservesDeficitAndKeepsPositiveCarryoverRules() {
        assertEquals(9_000L, LedgerCalculator.carryForwardAfterMonthClose(10_000L, 1_000L))
        assertEquals(10_000L, LedgerCalculator.carryForwardAfterMonthClose(10_000L, 0L))
        assertEquals(-2_500L, LedgerCalculator.carryForwardAfterMonthClose(-2_500L, 0L))
    }

    @Test
    fun legacyPersonalTransferAlias_isNormalizedOnBothTransferRows() {
        assertEquals("family", LedgerCalculator.normalizeAccountId("personal"))
        assertEquals("sewing", LedgerCalculator.normalizeAccountId("sewing"))

        val from = LedgerCalculator.normalizeAccountId("sewing")
        val to = LedgerCalculator.normalizeAccountId("personal")
        val transferRows = listOf(
            TransactionEntity(
                id = 1L, ym = "2026-12", dateISO = "2026-12-07",
                accountId = from, type = "transfer", category = "account_transfer",
                name = "تحويل", amountCents = 1_000L,
                transferFromAccountId = from, transferToAccountId = to
            ),
            TransactionEntity(
                id = 2L, ym = "2026-12", dateISO = "2026-12-07",
                accountId = to, type = "transfer", category = "account_transfer",
                name = "تحويل", amountCents = 1_000L,
                transferFromAccountId = from, transferToAccountId = to
            )
        )
        val report = LedgerCalculator.computeMonthlyReport(
            "2026-12", transferRows, emptyMap(),
            SandooqiSettings(sewingOpeningCents = 5_000L)
        )

        assertEquals(1_000L, report.family.transferInCents)
        assertEquals(1_000L, report.sewing.transferOutCents)
        assertEquals(1_000L, report.family.balanceCents)
        assertEquals(4_000L, report.sewing.balanceCents)
    }

    @Test
    fun linkedDebtTransaction_isProtectedOnlyAfterDebtHasBeenPartiallyPaid() {
        val debt = CreditorDebtEntity(
            id = 77L, creditor = "المحل", item = "مشتريات",
            amountCents = 5_000L, paidCents = 1_000L,
            dateISO = "2026-12-01", ym = "2026-12", kind = "home_debt"
        )
        val linkedPayment = TransactionEntity(
            id = 8L, ym = "2026-12", dateISO = "2026-12-07",
            accountId = "family", type = "out", category = "debt_payment",
            name = "تسديد دين مشتريات", amountCents = 4_000L,
            homeDebtId = debt.id
        )

        assertTrue(LedgerCalculator.isTransactionForPaidDebt(linkedPayment, debt))
        assertTrue(!LedgerCalculator.isTransactionForPaidDebt(linkedPayment, debt.copy(paidCents = 0L)))
        assertTrue(!LedgerCalculator.isTransactionForPaidDebt(linkedPayment.copy(homeDebtId = null), debt))
    }


    @Test
    fun debtSummariesUseOutstandingBalanceWhenSettledFlagIsStale() {
        val staleDebt = CreditorDebtEntity(
            creditor = "محل المواد", item = "فاتورة مشتريات",
            amountCents = 10_000L, paidCents = 4_000L,
            dueDateISO = "2026-12-15", dateISO = "2026-12-01",
            ym = "2026-12", kind = "home_debt", settled = true
        )

        val groups = LedgerCalculator.groupCreditorDebts(
            listOf(staleDebt), "2026-12-01"
        )
        assertEquals(1, groups.size)
        assertEquals(10_000L, groups.single().totalAmountCents)
        assertEquals(4_000L, groups.single().paidCents)
        assertEquals(6_000L, groups.single().remainingCents)

        val forecast = LedgerCalculator.computeFamilyCashForecast(
            currentBalanceCents = 20_000L,
            debts = listOf(staleDebt),
            obligations = emptyList(),
            todayISO = "2026-12-01",
            days = 30
        )
        assertEquals(6_000L, forecast.scheduledOutflowsCents)
        assertEquals(14_000L, forecast.projectedBalanceCents)
    }

    @Test
    fun ledgerCalculator_separatesLegacyBillAndRentDebtRepaymentsFromOrdinaryExpenses() {
        val month = MonthRecordEntity(ym = "2026-12", salary1Cents = 5_000L)
        val transactions = listOf(
            TransactionEntity(
                id = 1L, ym = "2026-12", dateISO = "2026-12-01",
                accountId = "family", type = "out", category = "debt_payment",
                name = "تسديد دين مشتريات للمحل: البقال", amountCents = 100L
            ),
            TransactionEntity(
                id = 2L, ym = "2026-12", dateISO = "2026-12-02",
                accountId = "family", type = "out", category = "bill",
                name = "تسديد فاتورة (الكهرباء) لـ: المحل", amountCents = 200L
            ),
            TransactionEntity(
                id = 3L, ym = "2026-12", dateISO = "2026-12-03",
                accountId = "family", type = "out", category = "extra",
                name = "تسديد كراء (المحل) لـ: المالك", amountCents = 300L
            ),
            TransactionEntity(
                id = 4L, ym = "2026-12", dateISO = "2026-12-04",
                accountId = "family", type = "out", category = "extra",
                name = "تسديد كراء (المحل) إلى: المالك", amountCents = 400L
            ),
            TransactionEntity(
                id = 5L, ym = "2026-12", dateISO = "2026-12-05",
                accountId = "family", type = "out", category = "bill",
                name = "فاتورة عادية", amountCents = 500L
            )
        )

        val report = LedgerCalculator.computeMonthlyReport(
            "2026-12", transactions, mapOf("2026-12" to month), SandooqiSettings()
        )
        val familyDebtPayments = transactions
            .filter { it.accountId == "family" && LedgerCalculator.isDebtRepayment(it) }
            .sumOf { it.amountCents }

        assertEquals(1_500L, report.family.cashOutCents)
        assertEquals(900L, report.family.recordedExpenseCents)
        assertEquals(600L, familyDebtPayments)
        assertTrue(!LedgerCalculator.isDebtRepayment(transactions[3]))
        assertTrue(!LedgerCalculator.isDebtRepayment(transactions[4]))
    }


    @Test
    fun sewingMonthlyReport_excludesCancelledServiceSalesButKeepsItsRecordedCosts() {
        val active = SewServiceEntity(
            client = "زبونة نشطة", item = "فستان",
            priceCents = 1_000L, threadCostCents = 60L, suppliesCostCents = 40L,
            paidCents = 500L, dateISO = "2026-12-10", ym = "2026-12"
        )
        val cancelled = SewServiceEntity(
            client = "زبونة ملغاة", item = "قميص",
            priceCents = 3_000L, threadCostCents = 400L, suppliesCostCents = 300L,
            paidCents = 1_000L, dateISO = "2026-12-09", ym = "2026-12",
            isCancelled = true
        )

        val summary = SewingMonthlyReportCalculator.calculate(
            "2026-12", emptyList(), listOf(active, cancelled)
        )

        assertEquals(1, summary.serviceCount)
        assertEquals(1, summary.uniqueClients)
        assertEquals(1_000L, summary.salesCents)
        assertEquals(800L, summary.costsCents)
        assertEquals(500L, summary.collectedCents)
    }

    @Test
    fun futureRentIsScheduledAndDoesNotAppearAsActiveDebtUntilDue() {
        val futurePayable = CreditorDebtEntity(
            id = 901L, creditor = "مالك السكن", item = "سكن",
            amountCents = 600_000L, paidCents = 0L,
            dueDateISO = "2099-01-05", dateISO = "2026-12-19",
            ym = "2026-12", kind = "rent_out", rentUnit = "سكن"
        )
        val futureReceivable = CreditorDebtEntity(
            id = 902L, creditor = "مستأجر المحل", item = "محل",
            amountCents = 600_000L, paidCents = 0L,
            dueDateISO = "2099-01-05", dateISO = "2026-12-19",
            ym = "2026-12", kind = "rent_in", rentUnit = "محل"
        )
        assertTrue(LedgerCalculator.groupCreditorDebts(listOf(futurePayable), "2026-12-19").isEmpty())
        assertTrue(LedgerCalculator.groupReceivableDebts(listOf(futureReceivable), "2026-12-19").isEmpty())
        assertNull(LedgerCalculator.planCreditorPayment(listOf(futurePayable), "مالك السكن", 10_000L, false))

        val dueNow = futurePayable.copy(dueDateISO = "2000-01-05")
        assertEquals(600_000L, LedgerCalculator.groupCreditorDebts(listOf(dueNow), "2026-12-19").single().remainingCents)
    }
}
