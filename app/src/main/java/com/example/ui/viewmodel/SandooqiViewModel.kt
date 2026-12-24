package com.example.ui.viewmodel

import android.app.Application
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.room.withTransaction
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupManager
import com.example.data.backup.SandooqiBackupBundle
import com.example.data.local.*
import com.example.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class SandooqiViewModel(application: Application) : AndroidViewModel(application) {
    private val db = SandooqiDatabase.getInstance(application)
    private val financialMutationMutex = Mutex()
    private val prefs = SandooqiPreferences(application)

    private val txDao = db.transactionDao()
    private val debtDao = db.creditorDebtDao()
    private val oblDao = db.obligationDao()
    private val facDao = db.facPlanDao()
    private val goalDao = db.savingsGoalDao()
    private val seasonDao = db.seasonalBudgetDao()
    private val orderDao = db.tailoringOrderDao()
    private val sewServiceDao = db.sewServiceDao()
    private val sewProjectDao = db.sewProjectDao()
    private val materialDao = db.sewMaterialDao()
    private val measDao = db.customerMeasurementDao()
    private val sewingCustomerDao = db.sewingCustomerDao()
    private val sewingPatternDao = db.sewingPatternDao()
    private val marketDao = db.marketItemDao()
    private val priceDao = db.priceCheckDao()
    private val warrantyDao = db.warrantyDao()
    private val monthDao = db.monthRecordDao()
    private val budgetEnvelopeDao = db.budgetEnvelopeDao()
    private val creditorInvoiceDao = db.creditorInvoiceDao()
    private val creditorInvoiceItemDao = db.creditorInvoiceItemDao()

    private val _selectedTab = MutableStateFlow(MainNavTab.TREASURY)
    private val _reportYM = MutableStateFlow(DateUtils.currentYM())
    private val _isUnlocked = MutableStateFlow(false)
    private val _toast = MutableStateFlow<String?>(null)
    private val _showVoice = MutableStateFlow(false)
    private val _showSearch = MutableStateFlow(false)
    private val _showMonthClose = MutableStateFlow(false)
    private val _showQuickAddSheet = MutableStateFlow(false)

    private val budgetBalancesFlow = budgetEnvelopeDao.observeBalances()
    private val budgetMovementsFlow = budgetEnvelopeDao.observeAllMovements()

    private val coreBundleFlow = combine(
        prefs.settingsFlow,
        txDao.observeAll(),
        debtDao.observeAll(),
        oblDao.observeAll(),
        facDao.observeAll()
    ) { settings, txs, debts, obls, facs ->
        CorePart(settings, txs, debts, obls, facs)
    }

    private val savingsAndSewFlow = combine(
        goalDao.observeAll(),
        seasonDao.observeAll(),
        orderDao.observeAll(),
        materialDao.observeAll(),
        measDao.observeAll()
    ) { goals, seasons, orders, mats, meas ->
        SavingsSewPart(goals, seasons, orders, mats, meas)
    }

    private val sewingBundleFlow = combine(
        savingsAndSewFlow,
        sewingPatternDao.observeAll(),
        sewingCustomerDao.observeAll()
    ) { sewingData, patterns, customers ->
        sewingData.copy(patterns = patterns, customers = customers)
    }

    private val sewWorkFlow = combine(
        sewServiceDao.observeAll(),
        sewProjectDao.observeAll()
    ) { services, projects ->
        services to projects
    }

    private val extrasFlow = combine(
        marketDao.observeAll(),
        priceDao.observeAll(),
        warrantyDao.observeAll(),
        monthDao.observeAll(),
        sewWorkFlow
    ) { market, prices, warranties, months, sewWork ->
        ExtrasPart(market, prices, warranties, months.associateBy { it.ym }, sewWork.first, sewWork.second)
    }

    private val dialogFlagsFlow = combine(
        _showVoice,
        _showSearch,
        _showMonthClose,
        _showQuickAddSheet
    ) { v, s, m, q -> DialogFlags(v, s, m, q) }

    private val uiControlsFlow = combine(
        _selectedTab,
        _reportYM,
        _isUnlocked,
        _toast,
        dialogFlagsFlow
    ) { tab, repYm, unlocked, toast, dialogs ->
        UiControlsPart(tab, repYm, unlocked, toast, dialogs.voice, dialogs.search, dialogs.monthClose, dialogs.quickAdd)
    }

    private val budgetStateFlow = combine(
        budgetBalancesFlow,
        budgetMovementsFlow
    ) { balances, movements -> balances to movements }

    private val invoiceDataFlow = combine(
        creditorInvoiceDao.observeAll(),
        creditorInvoiceItemDao.observeAll()
    ) { invoices, items -> InvoicePart(invoices, items) }

    private val appDataFlow = combine(
        budgetStateFlow,
        invoiceDataFlow
    ) { budgetState, invoiceData -> budgetState to invoiceData }

    val uiState: StateFlow<SandooqiUiState> = combine(
        coreBundleFlow,
        sewingBundleFlow,
        extrasFlow,
        uiControlsFlow,
        appDataFlow
    ) { core, sew, extras, ui, appData ->
        val budgetState = appData.first
        val invoiceData = appData.second
        val budgetBalances = budgetState.first
        val budgetMovements = budgetState.second
        val curYm = DateUtils.currentYM()
        val today = DateUtils.todayISO()
        val curRep = LedgerCalculator.computeMonthlyReport(curYm, core.txs, extras.months, core.settings)
        val selRep = LedgerCalculator.computeMonthlyReport(ui.reportYm, core.txs, extras.months, core.settings)
        val groups = LedgerCalculator.groupCreditorDebts(core.debts, today)
        val recGroups = LedgerCalculator.groupReceivableDebts(core.debts, today)
        val openDebtsCents = groups.sumOf { it.remainingCents }
        val unpaidOblCents = core.obls.sumOf {
            LedgerCalculator.obligationUnpaidMonths(it, curYm).size * max(0L, it.amountCents)
        }
        val rentAndPersonReceivables = core.debts
            .filter { (it.kind == "rent_in" || it.kind == "home_debt_in") && it.amountCents > it.paidCents && (it.dueDateISO.isBlank() || it.dueDateISO <= today) }
            .sumOf { max(0L, it.amountCents - it.paidCents) }
        val expectedNet = curRep.family.balanceCents - openDebtsCents - unpaidOblCents + rentAndPersonReceivables
        val forecast7 = LedgerCalculator.computeFamilyCashForecast(curRep.family.balanceCents, core.debts, core.obls, today, 7)
        val forecast30 = LedgerCalculator.computeFamilyCashForecast(curRep.family.balanceCents, core.debts, core.obls, today, 30)
        val totalSav = sew.goals.sumOf { max(0L, it.savedCents) }
        val workshop = LedgerCalculator.computeWorkshopSummary(sew.orders)
        val spikes = computeBillSpikes(core.txs)
        val lowMats = sew.mats.count { it.qty <= it.minQty }
        val dueToday = sew.orders.count { !it.isCancelled && !it.isDone && it.dueDateISO == today }
        val monthAgoISO = runCatching { java.time.LocalDate.parse(today).minusMonths(1).toString() }.getOrDefault(today)
        val overdueCustomerAmounts = linkedMapOf<String, Long>()
        recGroups.forEach { group ->
            group.debts.filter {
                it.amountCents > it.paidCents && it.dateISO.isNotBlank() && it.dateISO <= monthAgoISO
            }.forEach { debt ->
                val name = debt.creditor.trim().ifBlank { "زبون غير محدد" }
                overdueCustomerAmounts[name] = (overdueCustomerAmounts[name] ?: 0L) +
                    (debt.amountCents - debt.paidCents).coerceAtLeast(0L)
            }
        }
        sew.orders.filter {
            !it.isCancelled && it.client.isNotBlank() &&
                LedgerCalculator.orderRemainingCents(it) > 0L &&
                it.dateISO.isNotBlank() && it.dateISO <= monthAgoISO
        }.forEach { order ->
            val name = order.client.trim()
            overdueCustomerAmounts[name] = (overdueCustomerAmounts[name] ?: 0L) +
                LedgerCalculator.orderRemainingCents(order)
        }
        val overdueCustomerDetails = overdueCustomerAmounts
            .filterValues { it > 0L }
            .map { (name, amount) -> OverdueCustomerSummary(name, amount) }
            .sortedByDescending { it.outstandingCents }
        val monthlyObligationsDue = core.obls.filter {
            it.isRecurringBill && curYm in LedgerCalculator.obligationUnpaidMonths(it, curYm)
        }
        val locked = core.settings.appLockEnabled && !ui.unlocked

        SandooqiUiState(
            isInitialLoading = false,
            selectedTab = ui.tab,
            currentYM = curYm,
            reportYM = ui.reportYm,
            settings = core.settings,
            budgetEnvelopeBalances = budgetBalances.associate { it.envelopeId to it.balanceCents },
            budgetEnvelopeMovements = budgetMovements,
            isAppLocked = locked,
            transactions = core.txs,
            debts = core.debts,
            creditorInvoices = invoiceData.invoices,
            creditorInvoiceItems = invoiceData.items,
            obligations = core.obls,
            facPlans = core.facs,
            goals = sew.goals,
            seasonalBudgets = sew.seasons,
            orders = sew.orders,
            sewServices = extras.services,
            sewProjects = extras.projects,
            sewDebts = core.debts.filter { it.kind == "sew_debt_in" || it.kind == "sew_debt_out" },
            sewMaterials = sew.mats,
            measurements = sew.meas,
            sewingCustomers = sew.customers,
            sewingPatterns = sew.patterns,
            marketItems = extras.market,
            priceChecks = extras.prices,
            warranties = extras.warranties,
            monthRecords = extras.months,
            currentReport = curRep,
            selectedReport = selRep,
            creditorGroups = groups,
            receivableGroups = recGroups,
            openHomeAndBillDebtsCents = openDebtsCents,
            unpaidObligationsCents = unpaidOblCents,
            openRentReceivablesCents = rentAndPersonReceivables,
            expectedFamilyNetCents = expectedNet,
            familyForecast7Days = forecast7,
            familyForecast30Days = forecast30,
            totalSavingsCents = totalSav,
            workshopSummary = workshop,
            billSpikes = spikes,
            lowStockMaterialsCount = lowMats,
            dueTodayOrdersCount = dueToday,
            overdueCustomerCount = overdueCustomerDetails.size,
            overdueCustomerDetails = overdueCustomerDetails,
            monthlyObligationsDue = monthlyObligationsDue,
            toastMessage = ui.toast,
            showVoiceDialog = ui.showVoice,
            showSearchDialog = ui.showSearch,
            showMonthCloseDialog = ui.showMonthClose,
            showQuickAddSheet = ui.showQuickAdd
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SandooqiUiState())

    private fun computeBillSpikes(txs: List<TransactionEntity>): List<BillSpikeAlert> {
        val bills = txs.filter { it.category == "bill" && it.type == "out" && it.amountCents > 0 }
        return bills.groupBy { it.name.substringBefore(" (").trim() }
            .mapNotNull { (billName, list) ->
                if (list.size < 2) return@mapNotNull null
                val latest = list.first().amountCents
                val history = list.drop(1).map { it.amountCents }
                val avg = history.sum() / history.size
                if (avg > 0L && latest >= (avg * 120L) / 100L) {
                    val pct = (((latest - avg) * 100.0) / avg).roundToInt()
                    BillSpikeAlert(billName, latest, avg, pct)
                } else null
            }
    }

    fun selectTab(tab: MainNavTab) {
        if (uiState.value.settings.familyEntryOnlyMode && tab != MainNavTab.EXPENSES) {
            showToast("وضع إدخال العائلة مفعّل — أدخل الرمز السري من صفحة المصاريف للخروج")
            return
        }
        _selectedTab.value = tab
    }

    fun selectReportMonth(ym: String) { _reportYM.value = ym }
    fun clearToast() { _toast.value = null }
    fun showToast(msg: String) { _toast.value = msg }

    private fun privacyMoney(cents: Long): String =
        if (uiState.value.settings.privacyMode) "••••• دج" else MoneyFormat.formatDzd(cents)
    fun setVoiceDialog(show: Boolean) { _showVoice.value = show }
    fun setSearchDialog(show: Boolean) { _showSearch.value = show }
    fun setMonthCloseDialog(show: Boolean) { _showMonthClose.value = show }
    fun setQuickAddSheet(show: Boolean) { _showQuickAddSheet.value = show }

    fun toggleDarkMode() = viewModelScope.launch { prefs.toggleDarkMode() }
    fun setThemeStyle(style: String) = viewModelScope.launch {
        prefs.setThemeStyle(style)
        showToast("تم تحديث ثيم التطبيق")
    }
    fun setFontFamily(font: String) = viewModelScope.launch {
        prefs.setFontFamily(font)
        showToast("تم تحديث نوع الخط")
    }

    fun setLanguage(language: String) = viewModelScope.launch {
        prefs.setLanguage(language)
        showToast("تم حفظ اختيار اللغة واتجاه الواجهة")
    }
    fun setIconStyle(style: String) = viewModelScope.launch {
        prefs.setIconStyle(style)
        showToast("تم تحديث نمط الأيقونات")
    }
    fun setAppearanceStyle(style: String) = viewModelScope.launch {
        prefs.setAppearanceStyle(style)
        showToast("تم تحديث الشكل العام للواجهة")
    }
    fun setHomeLayoutStyle(style: String) = viewModelScope.launch {
        prefs.setHomeLayoutStyle(style)
        showToast(if (style == "circular") "تم تفعيل النمط الدائري للشاشة الرئيسية" else "تم تفعيل النمط الحديث للشاشة الرئيسية")
    }
    fun togglePrivacyMode() = viewModelScope.launch { prefs.togglePrivacyMode() }
    fun toggleSound() = viewModelScope.launch { prefs.toggleSound() }

    fun unlockApp(pin: String): Boolean {
        return if (pin == uiState.value.settings.appPin) {
            _isUnlocked.value = true
            true
        } else {
            showToast("الرمز السري غير صحيح")
            false
        }
    }

    fun unlockAppWithBiometrics() {
        _isUnlocked.value = true
    }

    fun lockApp() {
        if (uiState.value.settings.appLockEnabled) {
            _isUnlocked.value = false
        }
    }

    fun configureAppLock(pin: String, enabled: Boolean) = viewModelScope.launch {
        if (enabled && (pin.length !in 4..8 || pin.any { !it.isDigit() })) {
            showToast("أدخل رمزاً جديداً يتكون من 4 إلى 8 أرقام")
            return@launch
        }
        if (enabled && pin == "1234") {
            showToast("اختر رمزاً خاصاً بك ولا تستخدم الرمز الافتراضي 1234")
            return@launch
        }
        if (enabled) {
            prefs.setPin(pin, true)
        } else {
            prefs.setPin(uiState.value.settings.appPin, false)
            _isUnlocked.value = true
        }
        showToast(if (enabled) "تم حفظ الرمز وتفعيل قفل التطبيق" else "تم إيقاف قفل التطبيق")
    }

    fun enableFamilyEntryMode(member: String) = viewModelScope.launch {
        prefs.setFamilyEntryOnlyMode(true, member)
        _selectedTab.value = MainNavTab.EXPENSES
        showToast("تم تفعيل وضع إدخال العائلة لـ $member")
    }

    fun exitFamilyEntryMode(pin: String): Boolean {
        return if (pin == uiState.value.settings.appPin) {
            viewModelScope.launch { prefs.setFamilyEntryOnlyMode(false) }
            showToast("تم الخروج من وضع العائلة")
            true
        } else {
            showToast("الرمز السري غير صحيح")
            false
        }
    }

    // --- Treasury & Salaries ---
    fun saveSalaries(ym: String, s1Cents: Long, s2Cents: Long) = viewModelScope.launch {
        val existing = monthDao.getByYm(ym)
        if (existing?.isClosed == true) {
            showToast("لا يمكن تعديل رواتب شهر مغلق؛ افتح الشهر أولاً لتجنب اختلاف الترحيل")
            return@launch
        }
        monthDao.upsert(
            (existing ?: MonthRecordEntity(ym = ym)).copy(
                salary1Cents = max(0L, s1Cents),
                salary2Cents = max(0L, s2Cents)
            )
        )
        showToast("تم حفظ رواتب ${DateUtils.formatYM(ym)}")
    }

    /**
     * Cash left for new decisions in the main account after excluding money
     * already earmarked in budget envelopes. Envelope allocation is not an
     * expense, so the ledger balance alone would otherwise count it twice.
     * Must be called inside the caller's database transaction.
     */
    private suspend fun unreservedFamilyBalance(familyBalanceCents: Long): Long {
        val reserved = budgetEnvelopeDao.getAllBalances()
            .sumOf { it.balanceCents.coerceAtLeast(0L) }
        return LedgerCalculator.unreservedFamilyBalance(familyBalanceCents, reserved)
    }

    fun closeMonth(targetGoalId: Long?, savePercent: Int) = viewModelScope.launch {
        val ym = DateUtils.currentYM()
        val pct = savePercent.coerceIn(0, 100)
        var savedAmount = 0L
        var carryForwardAmount = 0L

        val error = db.withTransaction {
            val existing = monthDao.getByYm(ym) ?: MonthRecordEntity(ym = ym)
            if (existing.isClosed) {
                "تم إغلاق ${DateUtils.formatYM(ym)} مسبقاً"
            } else {
                // Recalculate from a fresh database snapshot inside the same transaction.
                // This avoids closing the month using a stale UI balance.
                val transactions = txDao.getAll()
                val monthRecords = monthDao.getAll().associateBy { it.ym }
                val settings = prefs.settingsFlow.first()
                val report = LedgerCalculator.computeMonthlyReport(ym, transactions, monthRecords, settings)
                // Budget-envelope balances are earmarked cash, not expenses.
                // Exclude them before calculating the month-end surplus so the same
                // money cannot be saved or carried forward a second time.
                val surplus = unreservedFamilyBalance(report.family.balanceCents)
                val requestedSave = (surplus / 100L) * pct + ((surplus % 100L) * pct) / 100L

                if (requestedSave > 0L && targetGoalId == null) {
                    "اختر هدف الادخار أولاً أو اجعل نسبة الادخار صفراً"
                } else {
                    val goal = if (requestedSave > 0L) goalDao.getById(targetGoalId!!) else null
                    if (requestedSave > 0L && goal == null) {
                        "هدف الادخار المحدد غير موجود؛ لم يتم إغلاق الشهر أو خصم أي مبلغ"
                    } else {
                        savedAmount = if (goal != null) requestedSave else 0L
                        // The full remaining treasury cash carries forward, including reserved
                        // envelope balances; only the actual savings transfer leaves the treasury.
                        carryForwardAmount = LedgerCalculator.carryForwardAfterMonthClose(
                            report.family.balanceCents, savedAmount
                        )
                        if (goal != null) {
                            goalDao.update(goal.copy(
                                savedCents = goal.savedCents + savedAmount,
                                fromHomeCents = goal.fromHomeCents + savedAmount
                            ))
                            txDao.insert(TransactionEntity(
                                ym = ym, dateISO = DateUtils.todayISO(), accountId = "family",
                                type = "out", category = "sav",
                                name = "ادخار من فائض إغلاق الشهر: ${goal.name}",
                                amountCents = savedAmount
                            ))
                        }
                        monthDao.upsert(existing.copy(
                            isClosed = true, closedAt = DateUtils.todayISO(),
                            savedToGoalCents = savedAmount, carriedForwardCents = carryForwardAmount,
                            mainAccountMerged = true
                        ))
                        val nextYm = DateUtils.shiftYM(ym, 1)
                        val nextRec = monthDao.getByYm(nextYm) ?: MonthRecordEntity(ym = nextYm)
                        monthDao.upsert(nextRec.copy(carryoverInCents = carryForwardAmount))
                        null
                    }
                }
            }
        }
        if (error != null) {
            showToast(error)
        } else {
            _showMonthClose.value = false
            showToast("تم إغلاق ${DateUtils.formatYM(ym)} وترحيل ${privacyMoney(carryForwardAmount)}")
        }
    }

    fun transferBetweenAccounts(
        fromAccount: String,
        toAccount: String,
        amountCents: Long,
        note: String,
        onResult: ((Boolean) -> Unit)? = null
    ) = viewModelScope.launch {
        if (!financialMutationMutex.tryLock()) {
            showToast("هناك عملية مالية قيد التنفيذ، انتظر لحظة")
            onResult?.invoke(false)
            return@launch
        }
        try {
            val ym = DateUtils.currentYM()
            val date = DateUtils.todayISO()
            // Accept old callers safely, but route legacy "personal" selections to the main account.
            val sourceAccount = LedgerCalculator.normalizeAccountId(fromAccount)
            val destinationAccount = LedgerCalculator.normalizeAccountId(toAccount)
            val error = db.withTransaction {
                val transactions = txDao.getAll()
                val monthRecords = monthDao.getAll().associateBy { it.ym }
                val settings = prefs.settingsFlow.first()
                val report = LedgerCalculator.computeMonthlyReport(ym, transactions, monthRecords, settings)
                val available = when (sourceAccount) {
                    "family" -> report.family.balanceCents
                    "sewing" -> report.sewing.balanceCents
                    else -> Long.MIN_VALUE
                }
                val validation = LedgerCalculator.validateAccountTransfer(
                    sourceAccount, destinationAccount, amountCents, available
                )
                if (validation != null) {
                    validation
                } else {
                    val previousTransferId = transactions.mapNotNull { it.transferId }.maxOrNull() ?: 0L
                    val nextTransferId = if (previousTransferId == Long.MAX_VALUE) 1L else previousTransferId + 1L
                    val tid = maxOf(System.currentTimeMillis(), nextTransferId)
                    val label = note.ifBlank {
                        "تحويل من ${accountTitle(sourceAccount)} إلى ${accountTitle(destinationAccount)}"
                    }
                    txDao.insert(
                        TransactionEntity(
                            ym = ym, dateISO = date, accountId = sourceAccount, type = "transfer",
                            category = "account_transfer", name = label, amountCents = amountCents,
                            transferId = tid, transferFromAccountId = sourceAccount, transferToAccountId = destinationAccount
                        )
                    )
                    txDao.insert(
                        TransactionEntity(
                            ym = ym, dateISO = date, accountId = destinationAccount, type = "transfer",
                            category = "account_transfer", name = label, amountCents = amountCents,
                            transferId = tid, transferFromAccountId = sourceAccount, transferToAccountId = destinationAccount
                        )
                    )
                    null
                }
            }
            if (error != null) {
                showToast(error)
                onResult?.invoke(false)
            } else {
                showToast("تم التحويل (${privacyMoney(amountCents)}) بنجاح")
                onResult?.invoke(true)
            }
        } finally {
            financialMutationMutex.unlock()
        }
    }

    fun addManualTransaction(
        accountId: String,
        type: String,
        name: String,
        amountCents: Long,
        category: String = "extra",
        onResult: ((Boolean) -> Unit)? = null
    ) = viewModelScope.launch {
        if (!financialMutationMutex.tryLock()) {
            showToast("هناك عملية مالية قيد التنفيذ، انتظر لحظة")
            onResult?.invoke(false)
            return@launch
        }
        try {
            val destinationAccount = if (accountId == "personal") "family" else accountId
            val validation = LedgerCalculator.validateManualTransaction(destinationAccount, type, name, amountCents)
            if (validation != null) {
                showToast(validation)
                onResult?.invoke(false)
                return@launch
            }
            db.withTransaction {
                txDao.insert(
                    TransactionEntity(
                        ym = DateUtils.currentYM(),
                        dateISO = DateUtils.todayISO(),
                        accountId = destinationAccount,
                        type = type,
                        category = category,
                        name = name.trim(),
                        amountCents = amountCents
                    )
                )
            }
            showToast("تم تسجيل الحركة")
            onResult?.invoke(true)
        } finally {
            financialMutationMutex.unlock()
        }
    }

    fun updateStandaloneTransaction(
        transactionId: Long,
        name: String,
        amountCents: Long,
        accountId: String
    ) = viewModelScope.launch {
        if (!financialMutationMutex.tryLock()) {
            showToast("هناك عملية مالية قيد التنفيذ، انتظر لحظة")
            return@launch
        }
        try {
            val normalizedAccount = if (accountId == "personal") "family" else accountId
            val error = db.withTransaction {
                val current = txDao.getById(transactionId)
                when {
                    current == null -> "الحركة غير موجودة أو تم تعديلها مسبقاً"
                    LedgerCalculator.isInternalTransfer(current) || current.transferId != null ->
                        "عدّل التحويل من شاشة التحويلات حتى يبقى طرفاه متطابقين"
                    current.orderId != null || current.homeDebtId != null ||
                        current.sewServiceId != null || current.sewProjectId != null ->
                        "هذه الحركة مرتبطة بسجل آخر؛ عدّلها من القسم الأصلي"
                    current.isCreditPurchase || current.idempotencyKey != null ||
                        current.category in setOf("sav", "sav_sew", "order_fabric_purchase", "order_refund", "loan_disbursement") ||
                        current.name.startsWith("شراء مخزون خياطة:") ||
                        current.name.startsWith("التزام شهري:") ||
                        current.name.startsWith("قسط خدمات:") ||
                        current.name.startsWith("قسط فاسيليتي:") ->
                        "هذه حركة مرتبطة بمخزون أو التزام أو عملية خاصة؛ عدّلها من قسمها الأصلي"
                    budgetEnvelopeDao.countMovementsForTransaction(current.id) > 0 ->
                        "هذه الحركة مرتبطة بتنظيم الميزانية؛ عدّلها من قسم الميزانية"
                    else -> {
                        val validation = LedgerCalculator.validateManualTransaction(normalizedAccount, current.type, name, amountCents)
                        if (validation != null) validation else {
                            txDao.insert(current.copy(
                                accountId = normalizedAccount,
                                name = name.trim(),
                                amountCents = amountCents
                            ))
                            null
                        }
                    }
                }
            }
            showToast(error ?: "تم تعديل الحركة وتحديث الرصيد تلقائياً")
        } finally {
            financialMutationMutex.unlock()
        }
    }

    fun deleteTransaction(tx: TransactionEntity) = viewModelScope.launch {
        val error = db.withTransaction {
            val current = txDao.getById(tx.id)
            when {
                current == null -> "العملية غير موجودة أو حُذفت مسبقاً"
                LedgerCalculator.isPersonalLoanRepayment(current) ->
                    "لا يمكن حذف حركة استرجاع قرض من السجل العام؛ استخدم إدارة القروض حتى يبقى رصيد القرض والخزينة متطابقين"
                current.transferId != null -> {
                    if (txDao.countByTransferId(current.transferId) != 2) {
                        "تعذر حذف التحويل بأمان: طرفا التحويل غير مكتملين"
                    } else {
                        txDao.deleteByTransferId(current.transferId)
                        null
                    }
                }
                current.orderId != null ->
                    "لا يمكن حذف دفعة أو استرداد مرتبط بطلبية من السجل العام؛ استخدم إدارة الطلبية حتى تبقى الدفعات متطابقة"
                current.sewServiceId != null ->
                    "لا يمكن حذف حركة مرتبطة بخدمة خياطة من السجل العام؛ احتفظ بتطابق سجل الخدمة والحركات"
                current.sewProjectId != null ->
                    "لا يمكن حذف حركة مرتبطة بمشروع خياطة من السجل العام؛ احتفظ بتطابق سجل المشروع والحركات"
                (current.category == "sav" || current.category == "sav_sew") &&
                    current.name.startsWith("إيداع في هدف الادخار:") ->
                    "لا يمكن حذف إيداع مرتبط بهدف ادخار من السجل العام؛ استخدم إدارة هدف الادخار"
                current.name.startsWith("سحب من هدف الادخار:") ->
                    "لا يمكن حذف سحب مرتبط بهدف ادخار من السجل العام؛ استخدم إدارة هدف الادخار"
                current.name.startsWith("التزام شهري:") ||
                    current.name.startsWith("قسط خدمات:") ||
                    current.name.startsWith("قسط فاسيليتي:") ->
                    "لا يمكن حذف دفعة مرتبطة بالتزام أو خطة أقساط من السجل العام؛ استخدم إدارة الالتزامات"
                current.name.startsWith("تسديد دين مشتريات للمحل:") ||
                    current.name.startsWith("تسديد فاتورة للمحل:") ||
                    current.name.startsWith("تسديد كراء للمحل:") ||
                    current.name.startsWith("تحصيل مستحق من:") ||
                    current.name.startsWith("تسديد بند (") ||
                    current.name.startsWith("تحصيل بند (") ||
                    current.name.startsWith("تسديد كراء (") ||
                    current.name.startsWith("تحصيل كراء له (") ||
                    current.name.startsWith("تحصيل دفعة دين من ") ||
                    current.name.startsWith("تسديد دفعة دين إلى ") ->
                    "لا يمكن حذف حركة تسديد أو تحصيل مرتبطة بسجل دين من السجل العام؛ احتفظ بتطابق الدين والدفعات"
                budgetEnvelopeDao.countMovementsForTransaction(current.id) > 0 ->
                    "لا يمكن حذف حركة مرتبطة بتنظيم الميزانية؛ احفظ تطابق رصيد البند وسجل حركاته"
                else -> {
                    val linkedDebt = current.homeDebtId?.let { debtDao.getById(it) }
                    if (LedgerCalculator.isTransactionForPaidDebt(current, linkedDebt)) {
                        "لا يمكن حذف شراء بالدين بعد تسجيل تسديدات عليه؛ احذف أو صحح التسديدات أولاً"
                    } else {
                        txDao.deleteById(current.id)
                        if (linkedDebt != null) debtDao.deleteById(linkedDebt.id)
                        null
                    }
                }
            }
        }
        showToast(error ?: "تم حذف العملية")
    }

    // --- Expenses & Market ---
    fun addGroceryExpense(
        name: String,
        qty: Double,
        unit: String,
        unitPriceCents: Long,
        category: String,
        dateISO: String,
        isCredit: Boolean,
        shopOrCreditor: String,
        photoUri: String = "",
        onSaved: (() -> Unit)? = null,
        personName: String = ""
    ) = viewModelScope.launch {
        if (name.isBlank() || !qty.isFinite() || qty <= 0.0 || unitPriceCents <= 0L) {
            showToast("أدخل اسم المنتج والكمية والسعر بشكل صحيح")
            return@launch
        }
        if (isCredit && shopOrCreditor.isBlank()) {
            showToast("أدخل اسم الدائن أو اختره من القائمة")
            return@launch
        }
        val calculatedTotal = qty * unitPriceCents.toDouble()
        if (!calculatedTotal.isFinite() || calculatedTotal > Long.MAX_VALUE.toDouble()) {
            showToast("قيمة المشتريات أكبر من الحد المسموح")
            return@launch
        }
        val totalCents = Math.round(calculatedTotal).coerceAtLeast(1L)
        val ym = if (dateISO.length >= 7) dateISO.substring(0, 7) else DateUtils.currentYM()
        val desc = if (qty == 1.0 && unit == "حبة") name else "$name ($qty $unit)"
        db.withTransaction {
            var debtId: Long? = null
            if (isCredit) {
                val cred = shopOrCreditor.trim().ifBlank { "محل مواد غذائية" }
                debtId = debtDao.insert(
                    CreditorDebtEntity(
                        creditor = cred,
                        item = name,
                        activity = "مشتريات",
                        amountCents = totalCents,
                        paidCents = 0L,
                        dateISO = dateISO,
                        ym = ym,
                        expenseCategory = category,
                        photoUri = photoUri,
                        kind = "home_debt"
                    )
                )
            }
            if (shopOrCreditor.isNotBlank() && unitPriceCents > 0L) {
                priceDao.insert(
                    PriceCheckEntity(
                        product = name,
                        store = shopOrCreditor.trim(),
                        unitPriceCents = unitPriceCents,
                        dateISO = dateISO
                    )
                )
            }
            txDao.insert(
                TransactionEntity(
                    ym = ym,
                    dateISO = dateISO,
                    accountId = "family",
                    type = "out",
                    category = "shop",
                    name = if (isCredit) "شراء بالدين: $desc (${shopOrCreditor.trim()})" else "مصروف: $desc",
                    amountCents = totalCents,
                    expenseCategory = category,
                    creditor = shopOrCreditor.trim(),
                    homeDebtId = debtId,
                    isCreditPurchase = isCredit,
                    personName = personName.trim(),
                    receiptUri = photoUri
                )
            )
        }
        showToast(if (isCredit) "سُجّل ${privacyMoney(totalCents)} دين عند ${shopOrCreditor.trim()}" else "تم تسجيل مصروف ${privacyMoney(totalCents)}")
        onSaved?.invoke()
    }

    fun runQuickExpense(preset: QuickExpensePreset) = viewModelScope.launch {
        txDao.insert(
            TransactionEntity(
                ym = DateUtils.currentYM(),
                dateISO = DateUtils.todayISO(),
                accountId = "family",
                type = "out",
                category = "shop",
                name = "مصروف سريع: ${preset.name}",
                amountCents = preset.amountCents,
                expenseCategory = preset.category
            )
        )
        showToast("تم خصم ${privacyMoney(preset.amountCents)} (${preset.name})")
    }

    fun addMarketItem(name: String, qty: Double, unit: String, unitPriceCents: Long, imageUri: String = "", categoryKey: String = "") = viewModelScope.launch {
        if (name.isBlank()) return@launch
        marketDao.insert(
            MarketItemEntity(
                name = name.trim(),
                quantity = max(0.1, qty),
                unit = unit,
                unitPriceCents = max(0L, unitPriceCents),
                imageUri = imageUri,
                categoryKey = categoryKey,
                dateISO = DateUtils.todayISO()
            )
        )
        showToast("أُضيف $name لقائمة السوق")
    }

    fun toggleMarketItem(item: MarketItemEntity) = viewModelScope.launch {
        marketDao.update(item.copy(isDone = !item.isDone))
    }

    fun deleteMarketItem(id: Long) = viewModelScope.launch { marketDao.deleteById(id) }
    fun clearDoneMarket() = viewModelScope.launch { marketDao.clearDone() }
    fun setMarketBudget(cents: Long) = viewModelScope.launch { prefs.setMarketBudget(cents) }

    // --- Debts, Bills, Obligations, Rent & Family ---
    fun addManualHomeDebt(
        creditor: String,
        item: String,
        amountCents: Long,
        dueISO: String,
        activity: String,
        photoUri: String = "",
        isReceivable: Boolean = false,
        isLoan: Boolean = false
    ) = viewModelScope.launch {
        if (creditor.isBlank() || amountCents <= 0L) return@launch
        val today = DateUtils.todayISO()
        val ym = DateUtils.currentYM()
        val kind = when {
            isLoan -> "personal_loan"
            isReceivable -> "home_debt_in"
            else -> "home_debt"
        }
        val error = db.withTransaction {
            if (isLoan) {
                val report = LedgerCalculator.computeMonthlyReport(
                    ym, txDao.getAll(), monthDao.getAll().associateBy { it.ym }, prefs.settingsFlow.first()
                )
                val available = unreservedFamilyBalance(report.family.balanceCents)
                if (amountCents > available) {
                    "الرصيد المتاح غير كافٍ لإقراض هذا المبلغ؛ المتاح ${privacyMoney(available)}"
                } else {
                    val loanId = debtDao.insert(
                        CreditorDebtEntity(
                            creditor = creditor.trim(),
                            item = item.ifBlank { "قرض شخصي" },
                            activity = "قرض شخصي",
                            amountCents = amountCents,
                            dueDateISO = dueISO,
                            dateISO = today,
                            ym = ym,
                            photoUri = photoUri,
                            kind = kind
                        )
                    )
                    txDao.insert(
                        TransactionEntity(
                            ym = ym, dateISO = today, accountId = "family",
                            type = "transfer", category = "loan_disbursement",
                            name = "قرض إلى: ${creditor.trim()}",
                            amountCents = amountCents, creditor = creditor.trim(),
                            homeDebtId = loanId,
                            transferFromAccountId = "family", transferToAccountId = "external",
                            idempotencyKey = "loan-disbursement:$loanId"
                        )
                    )
                    null
                }
            } else {
                debtDao.insert(
                    CreditorDebtEntity(
                        creditor = creditor.trim(),
                        item = item.ifBlank { if (isReceivable) "مستحق عند ${creditor.trim()}" else "دين $activity" },
                        activity = activity,
                        amountCents = amountCents,
                        dueDateISO = dueISO,
                        dateISO = today,
                        ym = ym,
                        photoUri = photoUri,
                        kind = kind
                    )
                )
                null
            }
        }
        if (error != null) showToast(error)
        else showToast(
            when {
                isLoan -> "تم تسجيل القرض وخصم ${privacyMoney(amountCents)} من الرصيد"
                isReceivable -> "تم تسجيل مستحق لك عند ${creditor.trim()}"
                else -> "تم تسجيل دين عند ${creditor.trim()}"
            }
        )
    }

    fun addCustomDebtActivity(label: String) = viewModelScope.launch {
        val cleaned = label.trim()
        if (cleaned.isEmpty()) return@launch
        val existing = CatalogDefaults.defaultDebtActivities + uiState.value.settings.customDebtActivities
        if (existing.any { it.equals(cleaned, ignoreCase = true) }) {
            showToast("التسمية موجودة مسبقاً")
            return@launch
        }
        prefs.updateCustomDebtActivities(uiState.value.settings.customDebtActivities + cleaned)
        showToast("تمت إضافة تسمية $cleaned")
    }

    fun addCreditorInvoice(
        creditor: String,
        invoiceDateISO: String,
        activity: String,
        note: String,
        items: List<CreditorInvoiceLineInput>
    ) = viewModelScope.launch {
        val cleanedCreditor = creditor.trim()
        val cleanedActivity = activity.trim()
        val cleanedItems = items.map { it.copy(itemName = it.itemName.trim()) }
        val parsedDate = runCatching { LocalDate.parse(invoiceDateISO) }.getOrNull()
        if (cleanedCreditor.isBlank() ||
            cleanedActivity !in (CatalogDefaults.defaultDebtActivities + uiState.value.settings.customDebtActivities) ||
            parsedDate == null ||
            cleanedItems.isEmpty() || cleanedItems.size > 100 ||
            cleanedItems.any { it.itemName.isBlank() || !it.quantity.isFinite() || it.quantity <= 0.0 || it.unitPriceCents <= 0L }
        ) {
            showToast("تحقق من اسم المحل والتاريخ والأصناف والكميات والأسعار")
            return@launch
        }

        val lineTotals = try {
            cleanedItems.map { line ->
                BigDecimal.valueOf(line.quantity)
                    .multiply(BigDecimal.valueOf(line.unitPriceCents))
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValueExact()
            }
        } catch (_: Exception) {
            showToast("تعذر حساب مجموع الفاتورة؛ راجع الكميات والأسعار")
            return@launch
        }
        if (lineTotals.any { it <= 0L }) {
            showToast("يجب أن يكون مجموع كل صنف أكبر من الصفر")
            return@launch
        }
        val invoiceTotal = try {
            lineTotals.fold(0L) { total, amount -> Math.addExact(total, amount) }
        } catch (_: ArithmeticException) {
            showToast("مجموع الفاتورة أكبر من الحد المسموح")
            return@launch
        }

        val invoiceYM = invoiceDateISO.take(7)
        val debtKind = if (cleanedActivity == "فواتير") "bill_debt" else "home_debt"
        val result = runCatching {
            db.withTransaction {
                val invoiceId = creditorInvoiceDao.insert(
                    CreditorInvoiceEntity(
                        creditor = cleanedCreditor,
                        invoiceDateISO = invoiceDateISO,
                        ym = invoiceYM,
                        totalCents = invoiceTotal,
                        note = note.trim()
                    )
                )
                val invoiceItems = cleanedItems.mapIndexed { index, line ->
                    val lineTotal = lineTotals[index]
                    val debtId = debtDao.insert(
                        CreditorDebtEntity(
                            creditor = cleanedCreditor,
                            item = line.itemName,
                            activity = cleanedActivity,
                            amountCents = lineTotal,
                            paidCents = 0L,
                            dateISO = invoiceDateISO,
                            ym = invoiceYM,
                            kind = debtKind,
                            note = note.trim()
                        )
                    )
                    CreditorInvoiceItemEntity(
                        invoiceId = invoiceId,
                        debtId = debtId,
                        itemName = line.itemName,
                        quantity = line.quantity,
                        unitPriceCents = line.unitPriceCents,
                        totalCents = lineTotal
                    )
                }
                creditorInvoiceItemDao.insertAll(invoiceItems)
            }
        }
        if (result.isSuccess) {
            showToast("تم تسجيل فاتورة $cleanedCreditor بقيمة ${privacyMoney(invoiceTotal)} دون خصمها من الخزينة")
        } else {
            showToast("تعذر تسجيل الفاتورة؛ لم تُعتمد أي تغييرات")
        }
    }

    fun updateCreditorInvoice(
        invoiceId: Long,
        creditor: String,
        invoiceDateISO: String,
        activity: String,
        items: List<CreditorInvoiceLineInput>
    ) = viewModelScope.launch {
        val cleanedCreditor = creditor.trim()
        val cleanedActivity = activity.trim()
        val cleanedItems = items.map { it.copy(itemName = it.itemName.trim()) }
        val parsedDate = runCatching { LocalDate.parse(invoiceDateISO) }.getOrNull()
        if (invoiceId <= 0L || cleanedCreditor.isBlank() ||
            cleanedActivity !in (CatalogDefaults.defaultDebtActivities + uiState.value.settings.customDebtActivities) ||
            parsedDate == null || cleanedItems.isEmpty() || cleanedItems.size > 100 ||
            cleanedItems.any { it.itemName.isBlank() || !it.quantity.isFinite() || it.quantity <= 0.0 || it.unitPriceCents <= 0L }
        ) {
            showToast("تحقق من اسم المحل والتاريخ والأصناف والكميات والأسعار")
            return@launch
        }
        val lineTotals = try {
            cleanedItems.map { line ->
                BigDecimal.valueOf(line.quantity).multiply(BigDecimal.valueOf(line.unitPriceCents))
                    .setScale(0, RoundingMode.HALF_UP).longValueExact()
            }
        } catch (_: Exception) {
            showToast("تعذر حساب مجموع الفاتورة؛ راجع الكميات والأسعار")
            return@launch
        }
        if (lineTotals.any { it <= 0L }) {
            showToast("يجب أن يكون مجموع كل صنف أكبر من الصفر")
            return@launch
        }
        val invoiceTotal = try {
            lineTotals.fold(0L) { total, amount -> Math.addExact(total, amount) }
        } catch (_: ArithmeticException) {
            showToast("مجموع الفاتورة أكبر من الحد المسموح")
            return@launch
        }
        val result = db.withTransaction {
            val invoice = creditorInvoiceDao.getById(invoiceId)
                ?: return@withTransaction "الفاتورة غير موجودة"
            val oldItems = creditorInvoiceItemDao.getForInvoice(invoiceId)
            if (oldItems.isEmpty()) return@withTransaction "لا تحتوي الفاتورة على أصناف قابلة للتعديل"
            val debtIds = oldItems.map { it.debtId }.toSet()
            val linkedDebts = debtIds.mapNotNull { debtDao.getById(it) }
            if (linkedDebts.size != debtIds.size) return@withTransaction "تعذر مطابقة أصناف الفاتورة مع الديون"
            if (linkedDebts.any { it.paidCents > 0L }) return@withTransaction "لا يمكن تعديل فاتورة بدأ تسديدها"
            if (txDao.getAll().any { it.homeDebtId != null && it.homeDebtId in debtIds }) {
                return@withTransaction "توجد حركة تسديد مرتبطة؛ لا يمكن تعديل الفاتورة"
            }
            val invoiceYM = invoiceDateISO.take(7)
            val debtKind = if (cleanedActivity == "فواتير") "bill_debt" else "home_debt"
            val debtsById = linkedDebts.associateBy { it.id }
            val newItems = cleanedItems.mapIndexed { index, line ->
                val total = lineTotals[index]
                val oldDebt = linkedDebts.getOrNull(index)
                val debtId = if (oldDebt != null) {
                    debtDao.update(oldDebt.copy(
                        creditor = cleanedCreditor,
                        item = line.itemName,
                        activity = cleanedActivity,
                        amountCents = total,
                        dateISO = invoiceDateISO,
                        ym = invoiceYM,
                        kind = debtKind
                    ))
                    oldDebt.id
                } else {
                    debtDao.insert(CreditorDebtEntity(
                        creditor = cleanedCreditor,
                        item = line.itemName,
                        activity = cleanedActivity,
                        amountCents = total,
                        paidCents = 0L,
                        dateISO = invoiceDateISO,
                        ym = invoiceYM,
                        kind = debtKind,
                        note = invoice.note
                    ))
                }
                CreditorInvoiceItemEntity(
                    invoiceId = invoiceId,
                    debtId = debtId,
                    itemName = line.itemName,
                    quantity = line.quantity,
                    unitPriceCents = line.unitPriceCents,
                    totalCents = total
                )
            }
            // Remove any old debt lines not reused after reducing the item count.
            linkedDebts.drop(cleanedItems.size).forEach { debtDao.deleteById(it.id) }
            creditorInvoiceItemDao.deleteForInvoice(invoiceId)
            creditorInvoiceItemDao.insertAll(newItems)
            creditorInvoiceDao.update(invoice.copy(
                creditor = cleanedCreditor,
                invoiceDateISO = invoiceDateISO,
                ym = invoiceYM,
                totalCents = invoiceTotal
            ))
            null
        }
        if (result != null) showToast(result) else showToast("تم تعديل الفاتورة وأصنافها بنجاح")
    }

    fun updateCreditorInvoiceItem(
        debtId: Long,
        creditor: String,
        itemName: String,
        amountCents: Long,
        dueDateISO: String,
        activity: String
    ) = viewModelScope.launch {
        val cleanCreditor = creditor.trim()
        val cleanItem = itemName.trim()
        val cleanActivity = activity.trim()
        if (debtId <= 0L || cleanCreditor.isBlank() || cleanItem.isBlank() || amountCents <= 0L) {
            showToast("أدخل اسم المحل والصنف ومبلغاً أكبر من الصفر")
            return@launch
        }
        val result = db.withTransaction {
            val invoiceItem = creditorInvoiceItemDao.getByDebtId(debtId)
                ?: return@withTransaction "بند الفاتورة غير موجود"
            val invoice = creditorInvoiceDao.getById(invoiceItem.invoiceId)
                ?: return@withTransaction "الفاتورة المرتبطة بالبند غير موجودة"
            val currentDebt = debtDao.getById(debtId)
                ?: return@withTransaction "سجل الدين المرتبط بالبند غير موجود"
            if (amountCents < currentDebt.paidCents) {
                return@withTransaction "المبلغ الجديد أقل من إجمالي ما تم تسديده؛ لا يمكن حفظ التعديل"
            }
            if (cleanActivity !in (CatalogDefaults.defaultDebtActivities + uiState.value.settings.customDebtActivities)) {
                return@withTransaction "اختر تصنيفاً صحيحاً للدين"
            }
            val invoiceItems = creditorInvoiceItemDao.getForInvoice(invoice.id)
            if (invoiceItems.isEmpty()) return@withTransaction "لا تحتوي الفاتورة على أصناف"
            val linkedDebts = invoiceItems.map { item ->
                debtDao.getById(item.debtId)
                    ?: return@withTransaction "تعذر مطابقة جميع أصناف الفاتورة مع سجلات الديون"
            }
            val updatedItem = invoiceItem.copy(
                itemName = cleanItem,
                totalCents = amountCents,
                unitPriceCents = runCatching {
                    BigDecimal.valueOf(amountCents)
                        .divide(BigDecimal.valueOf(invoiceItem.quantity), 0, RoundingMode.HALF_UP)
                        .longValueExact()
                }.getOrElse { return@withTransaction "تعذر حساب سعر الوحدة الجديد" }
            )
            creditorInvoiceItemDao.update(updatedItem)
            linkedDebts.forEach { linked ->
                if (linked.id == debtId) {
                    debtDao.update(linked.copy(
                        creditor = cleanCreditor,
                        item = cleanItem,
                        activity = cleanActivity,
                        amountCents = amountCents,
                        dueDateISO = dueDateISO,
                        settled = amountCents == linked.paidCents
                    ))
                } else if (linked.creditor != cleanCreditor) {
                    debtDao.update(linked.copy(creditor = cleanCreditor))
                }
            }
            val newInvoiceTotal = invoiceItems.fold(0L) { total, item ->
                Math.addExact(total, if (item.debtId == debtId) amountCents else item.totalCents)
            }
            creditorInvoiceDao.update(invoice.copy(
                creditor = cleanCreditor,
                totalCents = newInvoiceTotal
            ))
            null
        }
        if (result != null) showToast(result)
        else showToast("تم تعديل بند الدين مع الاحتفاظ بجميع التسديدات وسجلها")
    }

    fun deleteCreditorInvoiceItem(debtId: Long) = viewModelScope.launch {
        val result = db.withTransaction {
            val invoiceItem = creditorInvoiceItemDao.getByDebtId(debtId)
                ?: return@withTransaction "بند الفاتورة غير موجود"
            val invoice = creditorInvoiceDao.getById(invoiceItem.invoiceId)
                ?: return@withTransaction "الفاتورة المرتبطة بالبند غير موجودة"
            val debt = debtDao.getById(debtId)
                ?: return@withTransaction "سجل الدين المرتبط بالبند غير موجود"
            when {
                debt.paidCents > 0L ->
                    "لا يمكن حذف بند سُدد منه مبلغ؛ احتفظ بسجل التسديدات"
                txDao.getAll().any { it.homeDebtId == debtId } ->
                    "توجد حركة مالية مرتبطة بهذا البند؛ لا يمكن حذفه حفاظاً على سجل الخزينة"
                else -> {
                    creditorInvoiceItemDao.deleteByDebtId(debtId)
                    debtDao.deleteById(debtId)
                    val remainingItems = creditorInvoiceItemDao.getForInvoice(invoice.id)
                    if (remainingItems.isEmpty()) {
                        creditorInvoiceDao.deleteById(invoice.id)
                    } else {
                        creditorInvoiceDao.update(
                            invoice.copy(totalCents = remainingItems.sumOf { it.totalCents })
                        )
                    }
                    null
                }
            }
        }
        if (result != null) showToast(result)
        else showToast("تم حذف بند الدين وتحديث إجمالي فاتورة المحل")
    }

    fun deleteCreditorInvoice(invoiceId: Long) = viewModelScope.launch {
        val result = db.withTransaction {
            val invoice = creditorInvoiceDao.getById(invoiceId)
                ?: return@withTransaction "الفاتورة غير موجودة"
            val items = creditorInvoiceItemDao.getForInvoice(invoiceId)
            if (items.isEmpty()) return@withTransaction "لا تحتوي الفاتورة على أصناف؛ لم يتم حذفها"
            val debtIds = items.map { it.debtId }.toSet()
            val linkedDebts = debtIds.mapNotNull { debtDao.getById(it) }
            if (linkedDebts.size != debtIds.size) {
                return@withTransaction "تعذر مطابقة جميع أصناف الفاتورة مع الديون؛ لم يتم حذف أي سجل"
            }
            if (linkedDebts.any { it.paidCents > 0L }) {
                return@withTransaction "لا يمكن حذف فاتورة سُدد جزء منها؛ احتفظ بسجل المدفوعات"
            }
            val linkedPayments = txDao.getAll().any { it.homeDebtId != null && it.homeDebtId in debtIds }
            if (linkedPayments) {
                return@withTransaction "توجد حركات مرتبطة بهذه الفاتورة؛ لا يمكن حذفها حفاظاً على سجل الخزينة"
            }
            creditorInvoiceItemDao.deleteForInvoice(invoiceId)
            linkedDebts.forEach { debtDao.deleteById(it.id) }
            creditorInvoiceDao.deleteById(invoice.id)
            null
        }
        if (result != null) showToast(result) else showToast("تم حذف الفاتورة غير المسددة وأصنافها بأمان")
    }

    fun payCreditorInvoiceItem(debtId: Long, paymentCents: Long, requestId: String) = viewModelScope.launch {
        if (debtId <= 0L || paymentCents <= 0L || requestId.isBlank()) {
            showToast("أدخل مبلغ تسديد صحيحاً")
            return@launch
        }
        val result = db.withTransaction {
            val invoiceItem = creditorInvoiceItemDao.getByDebtId(debtId)
            val current = debtDao.getById(debtId)
            val invoice = invoiceItem?.let { creditorInvoiceDao.getById(it.invoiceId) }
            when {
                invoiceItem == null || current == null -> "بند الفاتورة غير موجود"
                invoice == null -> "الفاتورة المرتبطة بهذا البند غير موجودة"
                invoiceItem.debtId != current.id ||
                    invoiceItem.totalCents != current.amountCents ||
                    invoice.creditor.trim() != current.creditor.trim() ->
                    "بيانات بند الفاتورة لا تتطابق مع سجل الدين؛ لم يتم التسديد"
                current.kind !in setOf("home_debt", "bill_debt") -> "هذا البند ليس دين فاتورة مشتريات"
                current.amountCents <= 0L || current.paidCents < 0L || current.paidCents > current.amountCents ->
                    "بيانات مبلغ الدين غير صالحة"
                // The amount fields are authoritative; legacy/imported settled flags can be stale.
                current.paidCents >= current.amountCents -> "هذا البند مسدد بالكامل"
                paymentCents > (current.amountCents - current.paidCents) -> "المبلغ أكبر من المتبقي لهذا الصنف"
                else -> {
                    val newPaid = try {
                        Math.addExact(current.paidCents, paymentCents)
                    } catch (_: ArithmeticException) {
                        return@withTransaction "تعذر تحديث المدفوع بسبب تجاوز الحد الحسابي"
                    }
                    val category = if (current.kind == "bill_debt") "bill" else "debt_payment"
                    val label = if (current.kind == "bill_debt") {
                        "تسديد فاتورة (${current.item}) لـ: ${current.creditor}"
                    } else {
                        "تسديد دين مشتريات (${current.item}) لـ: ${current.creditor}"
                    }
                    val transactionId = txDao.insertIfNew(
                        TransactionEntity(
                            ym = DateUtils.currentYM(),
                            dateISO = DateUtils.todayISO(),
                            accountId = "family",
                            type = "out",
                            category = category,
                            name = label,
                            amountCents = paymentCents,
                            creditor = current.creditor,
                            homeDebtId = current.id,
                            idempotencyKey = "invoice-item-payment:$requestId"
                        )
                    )
                    if (transactionId == -1L) {
                        "تمت معالجة طلب التسديد هذا مسبقاً"
                    } else {
                        debtDao.update(current.copy(paidCents = newPaid, settled = newPaid >= current.amountCents))
                        null
                    }
                }
            }
        }
        if (result != null) showToast(result)
        else showToast("تم تسجيل تسديد بقيمة ${privacyMoney(paymentCents)}")
    }

    fun payCreditorAmount(creditor: String, paymentCents: Long, isReceivable: Boolean = false, requestId: String, isLoan: Boolean = false) = viewModelScope.launch {
        if (paymentCents <= 0L || creditor.isBlank() || requestId.isBlank()) {
            showToast("أدخل اسم الدائن ومبلغاً أكبر من الصفر")
            return@launch
        }
        val result = db.withTransaction {
            val latestDebts = debtDao.getAll()
            val allocations = LedgerCalculator.planCreditorPayment(
                debts = latestDebts,
                creditor = creditor,
                paymentCents = paymentCents,
                isReceivable = isReceivable,
                isPersonalLoan = isLoan
            )
            if (allocations == null) {
                val eligibleKinds = when {
                    isLoan -> setOf("personal_loan")
                    isReceivable -> setOf("home_debt_in", "rent_in")
                    else -> setOf("home_debt", "bill_debt", "rent_out")
                }
                val available = latestDebts
                    .filter { it.creditor.trim().ifEmpty { "تاجر / محل" } == creditor.trim() && it.kind in eligibleKinds }
                    .sumOf { max(0L, it.amountCents - it.paidCents) }
                Pair(if (available == 0L) "لا توجد ديون مفتوحة لهذا الاسم" else "المبلغ يتجاوز إجمالي المتبقي: ${privacyMoney(available)}", 0L)
            } else {
                val invalid = allocations.any { allocation ->
                    val debt = latestDebts.firstOrNull { it.id == allocation.debtId }
                    debt == null || allocation.amountCents <= 0L ||
                        allocation.amountCents > max(0L, debt.amountCents - debt.paidCents)
                }
                if (invalid) {
                    Pair("تغيرت بيانات الدين؛ أعد المحاولة", 0L)
                } else {
                    val applied = allocations.sumOf { it.amountCents }
                    // Store one linked movement per allocated debt line. The shared request
                    // key lets the UI display the whole payment as one operation and list its items.
                    val paymentTransactions = allocations.map { allocation ->
                        val debt = latestDebts.first { it.id == allocation.debtId }
                        val isLoanDebt = debt.kind == "personal_loan"
                        val isReceivableDebt = debt.kind == "home_debt_in" || debt.kind == "rent_in"
                        val isBill = debt.kind == "bill_debt"
                        val isRent = debt.kind == "rent_out"
                        val type = when {
                            isLoanDebt -> "transfer"
                            isReceivableDebt -> "in"
                            else -> "out"
                        }
                        val category = when {
                            isLoanDebt -> "loan_repayment"
                            isReceivableDebt || isRent -> "extra"
                            isBill -> "bill"
                            else -> "debt_payment"
                        }
                        val label = when {
                            isLoanDebt -> "استرجاع دفعة قرض (${debt.item}) من: ${debt.creditor}"
                            isReceivableDebt -> "تحصيل دفعة (${debt.item}) من: ${debt.creditor}"
                            isRent -> "تسديد كراء (${debt.item}) للمحل: ${debt.creditor}"
                            isBill -> "تسديد فاتورة (${debt.item}) لـ: ${debt.creditor}"
                            else -> "تسديد دين مشتريات (${debt.item}) لـ: ${debt.creditor}"
                        }
                        TransactionEntity(
                            ym = DateUtils.currentYM(),
                            dateISO = DateUtils.todayISO(),
                            accountId = "family",
                            type = type,
                            category = category,
                            name = label,
                            amountCents = allocation.amountCents,
                            creditor = debt.creditor,
                            homeDebtId = debt.id,
                            transferFromAccountId = if (isLoanDebt) "external" else null,
                            transferToAccountId = if (isLoanDebt) "family" else null,
                            idempotencyKey = "creditor-payment:$requestId:debt:${debt.id}"
                        )
                    }
                    val insertedIds = paymentTransactions.map { txDao.insertIfNew(it) }
                    if (insertedIds.any { it == -1L }) {
                        // Roll back every newly inserted movement if any part of this grouped request already exists.
                        // Otherwise a retry could commit only some account movements without updating the debts.
                        insertedIds.filter { it > 0L }.forEach { txDao.deleteById(it) }
                        Pair("تمت معالجة طلب الدفع هذا مسبقاً", 0L)
                    } else {
                        allocations.forEach { allocation ->
                            val debt = latestDebts.first { it.id == allocation.debtId }
                            val newPaid = debt.paidCents + allocation.amountCents
                            debtDao.update(debt.copy(paidCents = newPaid, settled = newPaid >= debt.amountCents))
                        }
                        Pair(null, applied)
                    }
                }
            }
        }
        val (error, applied) = result
        if (error != null) showToast(error)
        else showToast(if (isReceivable) "تم تحصيل ${privacyMoney(applied)} من $creditor"
            else "تم تسديد ${privacyMoney(applied)} لـ $creditor")
    }

    fun paySingleDebt(debt: CreditorDebtEntity, paymentCents: Long, paymentDateISO: String, requestId: String) = viewModelScope.launch {
        val result = db.withTransaction {
            val current = debtDao.getById(debt.id)
            when {
                current == null -> null
                current.kind !in setOf("home_debt", "bill_debt", "rent_out", "home_debt_in", "rent_in", "personal_loan") -> -1L
                requestId.isBlank() -> -2L
                paymentCents <= 0L -> -3L
                runCatching { java.time.LocalDate.parse(paymentDateISO) }.isFailure -> -4L
                else -> {
                    val rem = max(0L, current.amountCents - current.paidCents)
                    if (rem <= 0L) 0L else if (paymentCents > rem) -3L else {
                        val isLoan = current.kind == "personal_loan"
                        val isReceivable = isLoan || current.kind == "home_debt_in" || current.kind == "rent_in"
                        val transactionId = txDao.insertIfNew(TransactionEntity(
                            ym = paymentDateISO.take(7), dateISO = paymentDateISO,
                            accountId = "family",
                            type = if (isLoan) "transfer" else if (isReceivable) "in" else "out",
                            category = when {
                                isLoan -> "loan_repayment"
                                isReceivable || current.kind == "rent_out" -> "extra"
                                current.kind == "bill_debt" -> "bill"
                                else -> "debt_payment"
                            },
                            name = if (isLoan) "استرجاع قرض من: ${current.creditor}" else if (isReceivable) "تحصيل بند (${current.item}) من: ${current.creditor}" else if (current.kind == "rent_out") "تسديد كراء (${current.item}) لـ: ${current.creditor}" else if (current.kind == "bill_debt") "تسديد فاتورة (${current.item}) لـ: ${current.creditor}" else "تسديد دين مشتريات (${current.item}) لـ: ${current.creditor}",
                            amountCents = paymentCents, creditor = current.creditor, homeDebtId = current.id,
                            transferFromAccountId = if (isLoan) "external" else null,
                            transferToAccountId = if (isLoan) "family" else null,
                            idempotencyKey = "single-debt-payment:$requestId"
                        ))
                        if (transactionId == -1L) 0L else {
                            val newPaid = current.paidCents + paymentCents
                            debtDao.update(current.copy(paidCents = newPaid, settled = newPaid >= current.amountCents))
                            paymentCents
                        }
                    }
                }
            }
        }
        when (result) {
            null -> showToast("الدين غير موجود")
            -1L -> showToast("نوع الدين غير مدعوم في هذه العملية")
            -2L -> showToast("تعذر التحقق من طلب الدفع")
            -3L -> showToast("مبلغ التسديد غير صالح أو يتجاوز المتبقي")
            -4L -> showToast("تاريخ التسديد غير صالح؛ استخدم YYYY-MM-DD")
            0L -> showToast("هذا الدين مسدد مسبقاً أو سبق تسجيل العملية")
            else -> showToast("تم تسجيل التسديد/التحصيل: ${privacyMoney(result)}")
        }
    }

    fun updateDebtRecord(
        id: Long, creditor: String, item: String, amountCents: Long,
        dueDateISO: String, activity: String
    ) = viewModelScope.launch {
        val cleanCreditor = creditor.trim()
        val cleanItem = item.trim()
        if (cleanCreditor.isBlank() || cleanItem.isBlank() || amountCents <= 0L) {
            showToast("أدخل اسم الطرف والبند ومبلغاً أكبر من الصفر")
            return@launch
        }
        val result = db.withTransaction {
            val current = debtDao.getById(id) ?: return@withTransaction "سجل الدين غير موجود"
            if (creditorInvoiceItemDao.getByDebtId(id) != null) {
                return@withTransaction "هذا البند تابع لفاتورة؛ استخدم تعديل الفاتورة كاملة"
            }
            if (current.orderId != null && (
                    amountCents != current.amountCents ||
                        cleanCreditor != current.creditor ||
                        cleanItem != current.item ||
                        activity.trim().ifBlank { current.activity } != current.activity
                )) {
                return@withTransaction "هذا الدين مرتبط بطلبية؛ عدّل تاريخ الاستحقاق فقط حتى لا يختلف عن حساب الطلبية"
            }
            if (amountCents < current.paidCents) {
                return@withTransaction "المبلغ الجديد أقل من المبلغ المسدد؛ لا يمكن اعتماد التعديل"
            }
            if (current.kind == "personal_loan" && amountCents != current.amountCents) {
                val disbursement = txDao.getAll().filter {
                    it.homeDebtId == id && it.category == "loan_disbursement"
                }
                if (disbursement.size != 1) {
                    return@withTransaction "تعذر مطابقة حركة صرف القرض؛ لم يتم تعديل أي مبلغ"
                }
                val delta = amountCents - current.amountCents
                if (delta > 0L) {
                    val report = LedgerCalculator.computeMonthlyReport(
                        DateUtils.currentYM(), txDao.getAll(),
                        monthDao.getAll().associateBy { it.ym }, prefs.settingsFlow.first()
                    )
                    val available = unreservedFamilyBalance(report.family.balanceCents)
                    if (delta > available) {
                        return@withTransaction "الرصيد المتاح غير كافٍ لزيادة القرض؛ المتاح " + privacyMoney(available)
                    }
                }
                txDao.insert(disbursement.single().copy(amountCents = amountCents))
            }
            debtDao.update(current.copy(
                creditor = cleanCreditor, item = cleanItem,
                activity = activity.trim().ifBlank { current.activity },
                amountCents = amountCents, dueDateISO = dueDateISO
            ))
            null
        }
        if (result != null) showToast(result)
        else showToast("تم تعديل سجل الدين وتحديث الرصيد المرتبط به")
    }

    fun deleteDebt(id: Long) = viewModelScope.launch {
        val result = db.withTransaction {
            val current = debtDao.getById(id)
            when {
                current == null -> "سجل الدين غير موجود"
                creditorInvoiceItemDao.getByDebtId(id) != null ->
                    "هذا البند تابع لفاتورة؛ استخدم حذف الفاتورة كاملة حتى لا تختل أصنافها"
                current.orderId != null ->
                    "هذا الدين مرتبط بطلبية مسلّمة؛ لا تحذفه من هنا حتى لا ينفصل عن سجل الطلبية"
                else -> {
                    val linked = txDao.getAll().filter { it.homeDebtId == id }
                    val safeToReverse = if (current.kind == "personal_loan") {
                        val disbursements = linked.filter { it.category == "loan_disbursement" }
                        val repayments = linked.filter { it.category == "loan_repayment" }.sumOf { it.amountCents }
                        disbursements.size == 1 &&
                            disbursements.single().amountCents == current.amountCents &&
                            repayments == current.paidCents
                    } else {
                        linked.sumOf { it.amountCents } == current.paidCents
                    }
                    if (!safeToReverse) {
                        "تعذر مطابقة جميع الحركات المالية مع هذا الدين؛ لم نحذف شيئاً حتى لا يتغير الرصيد خطأً"
                    } else {
                        linked.forEach { txDao.deleteById(it.id) }
                        debtDao.deleteById(id)
                        null
                    }
                }
            }
        }
        if (result != null) showToast(result)
        else showToast("تم حذف الدين وحركاته المرتبطة وإرجاع الرصيد إلى ما كان عليه")
    }

    fun addRentRecord(unit: String, party: String, amountCents: Long, isReceivable: Boolean, immediateTreasury: Boolean, dueISO: String) = viewModelScope.launch {
        if (party.isBlank() || amountCents <= 0L) return@launch
        val ym = DateUtils.currentYM()
        val today = DateUtils.todayISO()
        val rentId = db.withTransaction {
            if (isReceivable) {
                if (immediateTreasury) {
                    txDao.insert(TransactionEntity(
                        ym = ym, dateISO = today, accountId = "family", type = "in",
                        category = "extra", name = "كراء له ($unit) من: $party",
                        amountCents = amountCents, creditor = party
                    ))
                }
                debtDao.insert(CreditorDebtEntity(
                    creditor = party.trim(), item = unit, activity = "كراء له",
                    amountCents = amountCents, paidCents = if (immediateTreasury) amountCents else 0L,
                    dueDateISO = dueISO, dateISO = today, ym = ym,
                    kind = "rent_in", rentUnit = unit, settled = immediateTreasury
                ))
            } else {
                if (immediateTreasury) {
                    txDao.insert(TransactionEntity(
                        ym = ym, dateISO = today, accountId = "family", type = "out",
                        category = "extra", name = "تسديد كراء ($unit) إلى: $party",
                        amountCents = amountCents, creditor = party
                    ))
                }
                debtDao.insert(CreditorDebtEntity(
                    creditor = party.trim(), item = unit, activity = "التزامات وكراء",
                    amountCents = amountCents, paidCents = if (immediateTreasury) amountCents else 0L,
                    dueDateISO = dueISO, dateISO = today, ym = ym,
                    kind = "rent_out", rentUnit = unit, settled = immediateTreasury
                ))
            }
        }
        if (!immediateTreasury && dueISO.isNotBlank()) {
            com.example.notifications.RentDueReminderScheduler.schedule(getApplication(), rentId, dueISO)
        }
        showToast(if (!immediateTreasury && dueISO > today) "تم حفظ الكراء كموعد مستقبلي مع تذكير في تاريخ الاستحقاق" else "تم تسجيل حركة الكراء ($unit)")
    }

    fun collectRentReceivable(debt: CreditorDebtEntity, requestId: String) = viewModelScope.launch {
        val result = db.withTransaction {
            val current = debtDao.getById(debt.id)
            when {
                current == null -> null
                current.kind != "rent_in" && current.kind != "rent_out" -> -1L
                requestId.isBlank() -> -2L
                else -> {
                    val rem = max(0L, current.amountCents - current.paidCents)
                    if (rem <= 0L) 0L else {
                        val isReceivable = current.kind == "rent_in"
                        val transactionId = txDao.insertIfNew(TransactionEntity(
                            ym = DateUtils.currentYM(), dateISO = DateUtils.todayISO(), accountId = "family",
                            type = if (isReceivable) "in" else "out",
                            category = "extra",
                            name = if (isReceivable) "تحصيل كراء له (${current.rentUnit.ifBlank { current.item }}) من: ${current.creditor}"
                                else "تسديد كراء (${current.rentUnit.ifBlank { current.item }}) إلى: ${current.creditor}",
                            amountCents = rem, creditor = current.creditor,
                            idempotencyKey = "rent-settlement:$requestId"
                        ))
                        if (transactionId == -1L) 0L else {
                            debtDao.update(current.copy(paidCents = current.amountCents, settled = true))
                            rem
                        }
                    }
                }
            }
        }
        if (result == null) showToast("سجل الكراء غير موجود")
        else if (result == -1L) showToast("هذا السجل ليس من سجلات الكراء")
        else if (result == -2L) showToast("تعذر التحقق من طلب التسديد")
        else if (result == 0L) showToast("تم تسديد هذا السجل مسبقاً أو سبق تسجيل العملية")
        else showToast("تم تسجيل حركة الكراء بقيمة ${privacyMoney(result)}")
    }

    fun addBillOrObligation(name: String, amountCents: Long, creditor: String, dateISO: String, isPaid: Boolean, isRecurring: Boolean, unpaidMonths: Int, photoUri: String = "", dueDayOfMonth: Int = 1) = viewModelScope.launch {
        if (name.isBlank() || amountCents <= 0L || dueDayOfMonth !in 1..31 || unpaidMonths !in 1..120) {
            showToast("أدخل اسم الفاتورة ومبلغاً صحيحاً وعدد أشهر بين 1 و120 ويوم استحقاق من 1 إلى 31")
            return@launch
        }
        val baseYm = if (dateISO.length >= 7) dateISO.substring(0, 7) else DateUtils.currentYM()
        try {
            db.withTransaction {
                if (isRecurring) {
                    val startYm = DateUtils.shiftYM(baseYm, -(max(1, unpaidMonths) - 1))
                    oblDao.insert(
                        ObligationEntity(
                            name = name.trim(),
                            amountCents = amountCents,
                            creditor = creditor.trim(),
                            startYM = startYm,
                            paidMonthsCsv = if (isPaid) baseYm else "",
                            isRecurringBill = true,
                            photoUri = photoUri,
                            dueDayOfMonth = dueDayOfMonth
                        )
                    )
                    if (isPaid) {
                        txDao.insert(
                            TransactionEntity(
                                ym = baseYm, dateISO = dateISO, accountId = "family", type = "out",
                                category = "bill", name = "التزام شهري: ${name.trim()} (${DateUtils.formatYM(baseYm)})",
                                amountCents = amountCents, creditor = creditor.trim()
                            )
                        )
                    }
                } else if (isPaid) {
                    txDao.insert(
                        TransactionEntity(
                            ym = baseYm, dateISO = dateISO, accountId = "family", type = "out",
                            category = "bill", name = "فاتورة: ${name.trim()}",
                            amountCents = amountCents, creditor = creditor.trim()
                        )
                    )
                } else {
                    val cred = creditor.trim().ifBlank { name.trim() }
                    for (i in (max(1, unpaidMonths) - 1) downTo 0) {
                        val ym = DateUtils.shiftYM(baseYm, -i)
                        val label = if (unpaidMonths > 1) "${name.trim()} (${DateUtils.formatYM(ym)})" else name.trim()
                        debtDao.insert(
                            CreditorDebtEntity(
                                creditor = cred, item = label, activity = "فواتير",
                                amountCents = amountCents, dueDateISO = dateISO, dateISO = dateISO,
                                ym = ym, photoUri = photoUri, kind = "bill_debt"
                            )
                        )
                    }
                }
            }
            showToast(if (isRecurring) "تم تسجيل الالتزام الشهري" else if (isPaid) "سُجّلت الفاتورة كمدفوعة" else "سُجّلت الفاتورة ضمن الديون")
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            showToast("تعذر تسجيل الفاتورة؛ لم تُعتمد العملية")
        }
    }

    fun updateObligationDetails(id: Long, name: String, amountCents: Long, creditor: String, dueDayOfMonth: Int) = viewModelScope.launch {
        if (name.isBlank() || amountCents <= 0L || dueDayOfMonth !in 1..31) { showToast("تحقق من الاسم والمبلغ ويوم الاستحقاق"); return@launch }
        val current = oblDao.getById(id) ?: run { showToast("الفاتورة غير موجودة"); return@launch }
        if (current.paidMonthsCsv.isNotBlank() && amountCents != current.amountCents) {
            showToast("لا يمكن تغيير مبلغ فاتورة سُجلت لها دفعات؛ عدّل الاسم أو الجهة أو موعد الاستحقاق فقط للحفاظ على سجلها")
            return@launch
        }
        oblDao.update(current.copy(name = name.trim(), amountCents = amountCents, creditor = creditor.trim(), dueDayOfMonth = dueDayOfMonth))
        showToast("تم تحديث بيانات الفاتورة دون المساس بسجل الدفعات")
    }

    fun toggleObligationPaused(id: Long) = viewModelScope.launch {
        val result = db.withTransaction {
            val current = oblDao.getById(id) ?: return@withTransaction null
            if (!current.isPaused) {
                oblDao.update(current.copy(isPaused = true, pausedAtYM = DateUtils.currentYM()))
                "paused"
            } else {
                var cursor = current.pausedAtYM
                val now = DateUtils.currentYM()
                val suspended = current.suspendedMonthsCsv.split(",").map { it.trim() }
                    .filter { it.isNotEmpty() }.toMutableSet()
                var guard = 0
                while (cursor.isNotBlank() && cursor < now && guard < 120) {
                    suspended.add(cursor)
                    cursor = DateUtils.shiftYM(cursor, 1)
                    guard++
                }
                oblDao.update(current.copy(
                    isPaused = false,
                    pausedAtYM = "",
                    suspendedMonthsCsv = suspended.joinToString(",")
                ))
                "resumed"
            }
        }
        showToast(if (result == "paused") "تم إيقاف الاشتراك مؤقتاً" else if (result == "resumed") "تم استئناف الاشتراك" else "الفاتورة غير موجودة")
    }
    fun payObligationCurrentMonth(obligation: ObligationEntity, requestId: String) = viewModelScope.launch {
        val result = db.withTransaction {
            val current = oblDao.getById(obligation.id) ?: return@withTransaction null
            if (requestId.isBlank() || current.isPaused) return@withTransaction ""
            val targetYm = LedgerCalculator.obligationUnpaidMonths(current, DateUtils.currentYM()).firstOrNull()
                ?: return@withTransaction ""
            val paidSet = current.paidMonthsCsv.split(",").map { it.trim() }
                .filter { it.isNotEmpty() }.toMutableSet()
            paidSet.add(targetYm)
            val transactionId = txDao.insertIfNew(TransactionEntity(
                ym = DateUtils.currentYM(), dateISO = DateUtils.todayISO(), accountId = "family",
                type = "out", category = "bill",
                name = "التزام شهري: ${current.name} (${DateUtils.formatYM(targetYm)})",
                amountCents = current.amountCents, creditor = current.creditor,
                idempotencyKey = "obligation-payment:$requestId"
            ))
            if (transactionId == -1L) "" else {
                oblDao.update(current.copy(paidMonthsCsv = paidSet.joinToString(",")))
                targetYm
            }
        }
        when (result) {
            null -> showToast("الالتزام غير موجود")
            "" -> showToast("لا توجد دفعة شهرية مستحقة غير مسجلة أو سبق تسجيل هذه العملية")
            else -> showToast("تم دفع ${obligation.name} لشهر ${DateUtils.formatYM(result)}")
        }
    }

    fun payObligationMonth(obligation: ObligationEntity, targetYm: String, requestId: String) = viewModelScope.launch {
        val result = db.withTransaction {
            val current = oblDao.getById(obligation.id) ?: return@withTransaction null
            if (requestId.isBlank() || current.isPaused || !current.isRecurringBill || targetYm != DateUtils.currentYM()) {
                return@withTransaction ""
            }
            val unpaidMonths = LedgerCalculator.obligationUnpaidMonths(current, DateUtils.currentYM())
            if (targetYm !in unpaidMonths) return@withTransaction ""
            val paidSet = current.paidMonthsCsv.split(",").map { it.trim() }
                .filter { it.isNotEmpty() }.toMutableSet()
            paidSet.add(targetYm)
            val transactionId = txDao.insertIfNew(TransactionEntity(
                ym = DateUtils.currentYM(), dateISO = DateUtils.todayISO(), accountId = "family",
                type = "out", category = "bill",
                name = "التزام شهري: ${current.name} (${DateUtils.formatYM(targetYm)})",
                amountCents = current.amountCents, creditor = current.creditor,
                idempotencyKey = "obligation-payment:$requestId"
            ))
            if (transactionId == -1L) "" else {
                oblDao.update(current.copy(paidMonthsCsv = paidSet.joinToString(",")))
                targetYm
            }
        }
        when (result) {
            null -> showToast("الالتزام غير موجود")
            "" -> showToast("هذا الالتزام مسجل لهذا الشهر أو سبق تسجيل العملية")
            else -> showToast("تم تسجيل مصروف ${obligation.name} لشهر ${DateUtils.formatYM(result)}")
        }
    }

    fun deleteObligation(id: Long) = viewModelScope.launch {
        val result = db.withTransaction {
            val current = oblDao.getById(id)
            when {
                current == null -> "الالتزام غير موجود"
                current.paidMonthsCsv.isNotBlank() -> "لا يمكن حذف التزام سُجلت له دفعات؛ احتفظ بسجله للمراجعة"
                else -> { oblDao.deleteById(id); null }
            }
        }
        if (result != null) showToast(result) else showToast("تم حذف الالتزام غير المدفوع")
    }

    fun addFacPlan(
        name: String,
        installmentCents: Long,
        totalMonths: Int,
        planType: String = "fac"
    ) = viewModelScope.launch {
        if (name.isBlank() || installmentCents <= 0L || totalMonths <= 0) {
            showToast("أدخل اسم السلفة ومبلغاً وعدد أشهر صحيحاً")
            return@launch
        }
        val normalizedType = if (planType == "srv") "srv" else "fac"
        try {
            facDao.insert(
                FacPlanEntity(
                    name = name.trim(),
                    installmentCents = installmentCents,
                    totalMonths = totalMonths,
                    planType = normalizedType
                )
            )
            showToast(if (normalizedType == "srv") "تمت إضافة خطة الخدمات الشهرية" else "تمت إضافة خطة الفاسيليتي")
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            showToast("تعذر حفظ الخطة؛ تحقق من البيانات وحاول مجدداً")
        }
    }

    fun payFacInstallment(plan: FacPlanEntity) = viewModelScope.launch {
        val ym = DateUtils.currentYM()
        try {
            val result = db.withTransaction {
                val current = facDao.getById(plan.id) ?: return@withTransaction null
                if (current.paidMonths >= current.totalMonths || current.lastPaidYM == ym) {
                    return@withTransaction 0
                }
                val nextPaid = current.paidMonths + 1
                facDao.update(current.copy(paidMonths = nextPaid, lastPaidYM = ym))
                val isService = current.planType == "srv"
                txDao.insert(TransactionEntity(
                    ym = ym, dateISO = DateUtils.todayISO(), accountId = "family",
                    type = "out", category = if (isService) "srv" else "fac",
                    name = "${if (isService) "قسط خدمات" else "قسط فاسيليتي"}: ${current.name} ($nextPaid/${current.totalMonths})",
                    amountCents = current.installmentCents
                ))
                nextPaid
            }
            when (result) {
                null -> showToast("الخطة غير موجودة")
                0 -> showToast("قسط هذا الشهر مسجل بالفعل أو اكتملت الخطة")
                else -> showToast("تم تسجيل القسط رقم $result")
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            showToast("فشل تسجيل الخصم؛ لم يتم اعتماد القسط")
        }
    }

    fun deleteFacPlan(id: Long) = viewModelScope.launch {
        val result = db.withTransaction {
            val current = facDao.getById(id)
            when {
                current == null -> "الخطة غير موجودة"
                current.paidMonths > 0 -> "لا يمكن حذف خطة سُجلت لها أقساط؛ احتفظ بسجلها"
                else -> { facDao.deleteById(id); null }
            }
        }
        if (result != null) showToast(result) else showToast("تم حذف الخطة غير المدفوعة")
    }

    fun addDeduction(isService: Boolean, name: String, amountCents: Long, targetYM: String) = viewModelScope.launch {
        if (amountCents <= 0L) {
            showToast("أدخل مبلغ خصم أكبر من الصفر")
            return@launch
        }
        val cat = if (isService) "srv" else "fac"
        val label = if (isService) "اقتطاع خدمات: ${name.ifBlank { "خدمات" }} (${DateUtils.formatYM(targetYM)})"
        else "اقتطاع فاسيليتي: ${name.ifBlank { "فاسيليتي" }}"
        try {
            txDao.insert(
                TransactionEntity(
                    ym = targetYM.ifBlank { DateUtils.currentYM() },
                    dateISO = DateUtils.todayISO(),
                    accountId = "family",
                    type = "out",
                    category = cat,
                    name = label,
                    amountCents = amountCents
                )
            )
            showToast("تم تسجيل الاقتطاع")
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            showToast("تعذر تسجيل الخصم؛ لم تُعتمد العملية")
        }
    }

    fun addCustomFamilyExpensePurpose(label: String) = viewModelScope.launch {
        val cleaned = label.trim()
        if (cleaned.isEmpty()) return@launch
        val defaults = CatalogDefaults.expenseCategories
        val current = uiState.value.settings.customFamilyExpensePurposes
        if ((defaults + current).any { it.equals(cleaned, ignoreCase = true) }) {
            showToast("الغرض موجود مسبقاً")
            return@launch
        }
        prefs.updateCustomFamilyExpensePurposes(current + cleaned)
        showToast("تمت إضافة الغرض $cleaned وحفظه")
    }

    fun addFamilyExpense(person: String, item: String, amountCents: Long) = viewModelScope.launch {
        if (person.isBlank() || item.isBlank() || amountCents <= 0L) return@launch
        txDao.insert(
            TransactionEntity(
                ym = DateUtils.currentYM(),
                dateISO = DateUtils.todayISO(),
                accountId = "family",
                type = "out",
                category = "fam",
                name = "مصروف $person: $item",
                amountCents = amountCents,
                expenseCategory = item,
                personName = person
            )
        )
        showToast("سُجّل مصروف $person")
    }

    // --- Budget & Savings ---
    fun saveBudgets(monthlyCents: Long, weeklyCents: Long) = viewModelScope.launch {
        prefs.setMonthlyFamilyBudget(monthlyCents)
        prefs.setWeeklyFamilyBudget(weeklyCents)
        showToast("تم حفظ سقف الميزانية الموحد")
    }

    fun addBudgetEnvelope(name: String, amountCents: Long, expenseCategory: String = "") = viewModelScope.launch {
        if (name.isBlank()) return@launch
        val current = uiState.value.settings.budgetEnvelopes
        if (expenseCategory.isNotBlank() && current.any { it.expenseCategory == expenseCategory }) { showToast("هذه الفئة مرتبطة ببند آخر"); return@launch }
        val nextId = (current.maxOfOrNull { it.id } ?: 0L) + 1L
        prefs.updateBudgetEnvelopes(
            current + BudgetEnvelopeItem(id = nextId, name = name.trim(), amountCents = max(0L, amountCents), expenseCategory = expenseCategory)
        )
        showToast("تمت إضافة بند ${name.trim()} للميزانية")
    }

    fun updateBudgetEnvelopeAmount(id: Long, amountCents: Long) = viewModelScope.launch {
        val updated = uiState.value.settings.budgetEnvelopes.map {
            if (it.id == id) it.copy(amountCents = max(0L, amountCents)) else it
        }
        prefs.updateBudgetEnvelopes(updated)
        showToast("تم تحديث مبلغ البند")
    }

    fun deleteBudgetEnvelope(id: Long) = viewModelScope.launch {
        val balance = budgetEnvelopeDao.getBalance(id)?.balanceCents ?: 0L
        val hasHistory = uiState.value.budgetEnvelopeMovements.any {
            it.envelopeId == id || it.relatedEnvelopeId == id
        }
        if (balance != 0L || hasHistory) {
            showToast("لا يمكن حذف بند له رصيد أو سجل حركات؛ احتفظ به للمراجعة")
            return@launch
        }
        budgetEnvelopeDao.deleteBalance(id)
        val updated = uiState.value.settings.budgetEnvelopes.filterNot { it.id == id }
        prefs.updateBudgetEnvelopes(updated)
    }

    // Distribute cash already recorded in the family treasury: earmarking does not create an expense.
    fun deductBudgetEnvelopeFromTreasury(envelope: BudgetEnvelopeItem) = viewModelScope.launch {
        val amount = envelope.amountCents
        if (amount <= 0L) {
            showToast("أدخل مبلغاً أكبر من الصفر للتخصيص")
            return@launch
        }
        val allocated = db.withTransaction {
            // Recalculate from fresh database values inside the same transaction so
            // repeated/overlapping allocations cannot reserve the same treasury cash.
            val ym = DateUtils.currentYM()
            val transactions = txDao.getAll()
            val monthRecords = monthDao.getAll().associateBy { it.ym }
            val settings = prefs.settingsFlow.first()
            val available = LedgerCalculator.computeMonthlyReport(ym, transactions, monthRecords, settings)
                .family.balanceCents
            val alreadyReserved = budgetEnvelopeDao.getAllBalances().sumOf { it.balanceCents.coerceAtLeast(0L) }
            val unreservedCash = (available - alreadyReserved).coerceAtLeast(0L)
            if (amount > unreservedCash) {
                false
            } else {
                val current = budgetEnvelopeDao.getBalance(envelope.id)?.balanceCents ?: 0L
                budgetEnvelopeDao.putBalance(BudgetEnvelopeBalanceEntity(envelope.id, Math.addExact(current, amount)))
                budgetEnvelopeDao.insertMovement(BudgetEnvelopeMovementEntity(
                    envelopeId = envelope.id, kind = "allocation", amountCents = amount,
                    dateISO = DateUtils.todayISO(), note = "تخصيص من الرصيد الموجود في الخزينة"
                ))
                true
            }
        }
        showToast(
            if (allocated) "تم تخصيص ${privacyMoney(amount)} لبند ${envelope.name} دون تسجيل مصروف"
            else "المبلغ يتجاوز الرصيد المتاح غير المخصص في الخزينة"
        )
    }

    // New external income is recorded once in the family ledger and credited to the selected envelope.
    fun addIncomeToBudgetEnvelope(envelope: BudgetEnvelopeItem, amountCents: Long, description: String) = viewModelScope.launch {
        if (amountCents <= 0L || description.isBlank()) {
            showToast("أدخل البيان والمبلغ")
            return@launch
        }
        db.withTransaction {
            val txId = txDao.insert(TransactionEntity(
                ym = DateUtils.currentYM(), dateISO = DateUtils.todayISO(), accountId = "family",
                type = "in", category = "extra", name = description.trim(), amountCents = amountCents,
                expenseCategory = envelope.name
            ))
            val current = budgetEnvelopeDao.getBalance(envelope.id)?.balanceCents ?: 0L
            budgetEnvelopeDao.putBalance(BudgetEnvelopeBalanceEntity(envelope.id, Math.addExact(current, amountCents)))
            budgetEnvelopeDao.insertMovement(BudgetEnvelopeMovementEntity(
                envelopeId = envelope.id, kind = "income", amountCents = amountCents,
                dateISO = DateUtils.todayISO(), note = description.trim(), transactionId = txId
            ))
        }
        showToast("تم تسجيل الدخل وإضافته إلى بند ${envelope.name}")
    }

    // Purchase spending drains both the envelope and treasury, and is recorded as one expense.
    fun spendBudgetEnvelope(envelope: BudgetEnvelopeItem, amountCents: Long, description: String) = viewModelScope.launch {
        if (amountCents <= 0L || description.isBlank()) {
            showToast("أدخل البيان والمبلغ")
            return@launch
        }
        val success = db.withTransaction {
            val current = budgetEnvelopeDao.getBalance(envelope.id)?.balanceCents ?: 0L
            if (amountCents > current) return@withTransaction false
            // Debit the envelope before inserting the ledger transaction. If the guarded
            // debit fails, no expense row can be committed accidentally.
            if (budgetEnvelopeDao.changeBalance(envelope.id, -amountCents) != 1) return@withTransaction false
            val txId = txDao.insert(TransactionEntity(
                ym = DateUtils.currentYM(), dateISO = DateUtils.todayISO(), accountId = "family",
                type = "out", category = "shop", name = description.trim(), amountCents = amountCents,
                expenseCategory = envelope.expenseCategory.ifBlank { envelope.name }
            ))
            budgetEnvelopeDao.insertMovement(BudgetEnvelopeMovementEntity(
                envelopeId = envelope.id, kind = "purchase", amountCents = amountCents,
                dateISO = DateUtils.todayISO(), note = description.trim(), transactionId = txId
            ))
            true
        }
        showToast(if (success) "تم تسجيل المصروف مرة واحدة وخصمه من البند والخزينة" else "رصيد البند غير كافٍ")
    }

    // Cash withdrawn for a non-expense purpose leaves the treasury without appearing in expense reports.
    fun withdrawBudgetEnvelopeCash(envelope: BudgetEnvelopeItem, amountCents: Long, description: String) = viewModelScope.launch {
        if (amountCents <= 0L) {
            showToast("أدخل مبلغاً أكبر من الصفر")
            return@launch
        }
        val success = db.withTransaction {
            val current = budgetEnvelopeDao.getBalance(envelope.id)?.balanceCents ?: 0L
            if (amountCents > current) return@withTransaction false
            // Guard the envelope debit before recording the treasury transfer.
            if (budgetEnvelopeDao.changeBalance(envelope.id, -amountCents) != 1) return@withTransaction false
            val txId = txDao.insert(TransactionEntity(
                ym = DateUtils.currentYM(), dateISO = DateUtils.todayISO(), accountId = "family",
                type = "transfer", category = "budget_cash_withdraw", name = description.ifBlank { "سحب من بند ${envelope.name}" },
                amountCents = amountCents, transferFromAccountId = "family", transferToAccountId = "cash"
            ))
            budgetEnvelopeDao.insertMovement(BudgetEnvelopeMovementEntity(
                envelopeId = envelope.id, kind = "withdrawal", amountCents = amountCents,
                dateISO = DateUtils.todayISO(), note = description, transactionId = txId
            ))
            true
        }
        showToast(if (success) "تم السحب دون تسجيله كمصروف" else "رصيد البند غير كافٍ")
    }

    fun transferBetweenBudgetEnvelopes(from: BudgetEnvelopeItem, to: BudgetEnvelopeItem, amountCents: Long) = viewModelScope.launch {
        if (from.id == to.id || amountCents <= 0L) return@launch
        val success = db.withTransaction {
            val source = budgetEnvelopeDao.getBalance(from.id)?.balanceCents ?: 0L
            if (amountCents > source) return@withTransaction false
            val target = budgetEnvelopeDao.getBalance(to.id)?.balanceCents ?: 0L
            if (budgetEnvelopeDao.changeBalance(from.id, -amountCents) != 1) return@withTransaction false
            budgetEnvelopeDao.putBalance(BudgetEnvelopeBalanceEntity(to.id, Math.addExact(target, amountCents)))
            budgetEnvelopeDao.insertMovement(BudgetEnvelopeMovementEntity(
                envelopeId = from.id, relatedEnvelopeId = to.id, kind = "transfer_out",
                amountCents = amountCents, dateISO = DateUtils.todayISO(), note = "تحويل إلى ${to.name}"
            ))
            budgetEnvelopeDao.insertMovement(BudgetEnvelopeMovementEntity(
                envelopeId = to.id, relatedEnvelopeId = from.id, kind = "transfer_in",
                amountCents = amountCents, dateISO = DateUtils.todayISO(), note = "تحويل من ${from.name}"
            ))
            true
        }
        showToast(if (success) "تم التحويل بين البندين دون تغيير الخزينة" else "رصيد البند المصدر غير كافٍ")
    }

    fun quickAddIncome(accountId: String, name: String, amountCents: Long) = viewModelScope.launch {
        if (name.isBlank() || amountCents <= 0L) {
            showToast("أدخل البيان والمبلغ")
            return@launch
        }
        val destinationAccount = if (accountId == "personal") "family" else accountId
        val cat = if (destinationAccount == "sewing") "sew_in" else "extra"
        txDao.insert(
            TransactionEntity(
                ym = DateUtils.currentYM(),
                dateISO = DateUtils.todayISO(),
                accountId = destinationAccount,
                type = "in",
                category = cat,
                name = name.trim(),
                amountCents = amountCents
            )
        )
        showToast("تم تسجيل دخل ${privacyMoney(amountCents)} في ${accountTitle(destinationAccount)}")
    }

    fun addSavingsGoal(name: String, targetCents: Long) = viewModelScope.launch {
        if (name.isBlank() || targetCents <= 0L) return@launch
        goalDao.insert(SavingsGoalEntity(name = name.trim(), targetCents = targetCents))
        showToast("تم إنشاء هدف الادخار")
    }

    fun depositToGoal(goal: SavingsGoalEntity, amountCents: Long, source: String) = viewModelScope.launch {
        if (amountCents <= 0L) return@launch
        val error = db.withTransaction {
            val current = goalDao.getById(goal.id)
            if (current == null) {
                "هدف الادخار غير موجود"
            } else {
                if (source == "family" || source == "sewing") {
                    val ym = DateUtils.currentYM()
                    val transactions = txDao.getAll()
                    val monthRecords = monthDao.getAll().associateBy { it.ym }
                    val settings = prefs.settingsFlow.first()
                    val report = LedgerCalculator.computeMonthlyReport(ym, transactions, monthRecords, settings)
                    // Family envelope balances are already reserved from the main
                    // account even though allocations do not create expense transactions.
                    val available = if (source == "family") {
                        unreservedFamilyBalance(report.family.balanceCents)
                    } else {
                        report.sewing.balanceCents
                    }
                    if (amountCents > available) {
                        return@withTransaction if (source == "family") "الرصيد المتاح في الحساب العائلي غير كافٍ" else "الرصيد المتاح في حساب الخياطة غير كافٍ"
                    }
                }
                val updated = when (source) {
                    "family" -> current.copy(
                        savedCents = Math.addExact(current.savedCents, amountCents),
                        fromHomeCents = Math.addExact(current.fromHomeCents, amountCents)
                    )
                    "sewing" -> current.copy(
                        savedCents = Math.addExact(current.savedCents, amountCents),
                        fromSewingCents = Math.addExact(current.fromSewingCents, amountCents)
                    )
                    else -> current.copy(
                        savedCents = Math.addExact(current.savedCents, amountCents),
                        fromExternalCents = Math.addExact(current.fromExternalCents, amountCents)
                    )
                }
                goalDao.update(updated)
                if (source == "family" || source == "sewing") {
                    txDao.insert(
                        TransactionEntity(
                            ym = DateUtils.currentYM(), dateISO = DateUtils.todayISO(),
                            accountId = source, type = "out",
                            category = if (source == "family") "sav" else "sav_sew",
                            name = "إيداع في هدف الادخار: ${current.name}", amountCents = amountCents
                        )
                    )
                }
                null
            }
        }
        if (error != null) showToast(error) else showToast("تم إيداع ${privacyMoney(amountCents)} في ${goal.name}")
    }

    fun withdrawFromGoal(goal: SavingsGoalEntity, amountCents: Long, dest: String) = viewModelScope.launch {
        if (amountCents <= 0L) {
            showToast("أدخل مبلغاً صحيحاً للسحب")
            return@launch
        }
        // Validate against the latest database balance inside the transaction.
        // The goal passed by Compose may be a stale snapshot after a recent deposit.
        val error = db.withTransaction {
            val current = goalDao.getById(goal.id)
            when {
                current == null -> "هدف الادخار غير موجود"
                amountCents > current.savedCents -> "المبلغ أكبر من الرصيد المدخر الحالي"
                else -> {
                    goalDao.update(current.copy(savedCents = current.savedCents - amountCents))
                    if (dest == "family" || dest == "sewing") {
                        txDao.insert(
                            TransactionEntity(
                                ym = DateUtils.currentYM(), dateISO = DateUtils.todayISO(),
                                accountId = dest, type = "in",
                                category = if (dest == "family") "extra" else "sew_in",
                                name = "سحب من هدف الادخار: ${current.name}", amountCents = amountCents
                            )
                        )
                    }
                    null
                }
            }
        }
        if (error != null) showToast(error)
        else showToast("تم سحب ${privacyMoney(amountCents)} من ${goal.name}")
    }

    fun deleteGoal(goal: SavingsGoalEntity) = viewModelScope.launch {
        val result = db.withTransaction {
            val current = goalDao.getById(goal.id)
            when {
                current == null -> "هدف الادخار غير موجود"
                current.savedCents > 0L -> "اسحب الرصيد أولاً قبل حذف الهدف"
                uiState.value.goals.size <= 1 -> "يجب الإبقاء على هدف ادخار واحد على الأقل"
                else -> { goalDao.deleteById(current.id); null }
            }
        }
        if (result != null) showToast(result) else showToast("تم حذف هدف الادخار الفارغ")
    }

    fun addSeasonalBudget(name: String, emoji: String, targetCents: Long, targetYM: String) = viewModelScope.launch {
        if (name.isBlank() || targetCents <= 0L) return@launch
        seasonDao.insert(SeasonalBudgetEntity(name = name.trim(), emoji = emoji, targetCents = targetCents, targetYM = targetYM))
        showToast("تمت إضافة ميزانية $name")
    }

    fun fundSeasonalBudget(season: SeasonalBudgetEntity, addCents: Long) = viewModelScope.launch {
        if (addCents <= 0L) return@launch
        val result = db.withTransaction {
            val current = seasonDao.getById(season.id) ?: return@withTransaction false
            seasonDao.update(current.copy(savedCents = Math.addExact(current.savedCents, addCents)))
            true
        }
        showToast(if (result) "تم تخصيص ${privacyMoney(addCents)} لـ ${season.name}" else "ميزانية الموسم غير موجودة")
    }

    fun deleteSeasonalBudget(id: Long) = viewModelScope.launch {
        val result = db.withTransaction {
            val current = seasonDao.getById(id)
            when {
                current == null -> "ميزانية الموسم غير موجودة"
                current.savedCents > 0L -> "لا يمكن حذف ميزانية لها مبلغ مخصص؛ احتفظ بسجلها"
                else -> { seasonDao.deleteById(id); null }
            }
        }
        if (result != null) showToast(result) else showToast("تم حذف ميزانية الموسم الفارغة")
    }


    // --- Tailoring Workshop ---
    fun addTailoringOrder(
        client: String,
        phone: String,
        item: String,
        totalCents: Long,
        depositCents: Long,
        materialCostCents: Long,
        laborCents: Long,
        dueISO: String,
        fittingISO: String,
        fabricsSummary: String,
        measurementsSummary: String,
        photoUri: String = "",
        adjustmentCents: Long = 0L,
        suppliesSummary: String = "",
        workshopFabricBuyCents: Long = 0L,
        stockDeductions: List<Pair<Long, Double>> = emptyList(),
        pieceLinesJson: String = "",
        registerRemainingAsDebt: Boolean = false,
        onSaved: (() -> Unit)? = null
    ) = viewModelScope.launch {
        if (client.isBlank() || item.isBlank() || totalCents <= 0L) {
            showToast("أدخل اسم الزبونة والموديل والسعر الإجمالي")
            return@launch
        }
        if (depositCents < 0L || depositCents > totalCents ||
            materialCostCents < 0L || laborCents < 0L || workshopFabricBuyCents < 0L
        ) {
            showToast("راجع العربون والتكاليف: يجب أن تكون موجبة والعربون لا يتجاوز الإجمالي")
            return@launch
        }
        if (!SewingPiecePricing.isValidPayload(pieceLinesJson)) {
            showToast("تفاصيل الأعمال بالقطعة غير صالحة؛ راجع الكمية وسعر القطعة")
            return@launch
        }
        if (stockDeductions.any { !it.second.isFinite() || it.second < 0.0 }) {
            showToast("كمية الاستهلاك غير صالحة")
            return@launch
        }
        val normalizedDeductions = stockDeductions
            .filter { it.second > 0.0 }
            .groupBy { it.first }
            .mapValues { (_, entries) -> entries.sumOf { it.second } }
        if (normalizedDeductions.values.any { !it.isFinite() || it <= 0.0 }) {
            showToast("كمية الاستهلاك غير صالحة")
            return@launch
        }
        val safeDeposit = depositCents
        val matchedCustomerId = findUniqueSewingCustomerId(client, phone)
        val today = DateUtils.todayISO()
        val ym = DateUtils.currentYM()
        val stockAndOrderSaved = db.withTransaction {
            // Read the latest persisted quantities inside the same transaction as the order.
            val currentMaterials = normalizedDeductions.keys.associateWith { materialId ->
                materialDao.getById(materialId)
            }
            val stockIsAvailable = normalizedDeductions.all { (materialId, usedQty) ->
                val current = currentMaterials[materialId]
                current != null && usedQty <= current.qty + 1e-6
            }
            if (!stockIsAvailable) return@withTransaction false

            // Value stock consumed at the persisted acquisition cost. This is an order cost,
            // not a cash transaction: the cash left the treasury when the material was bought.
            val stockConsumptionCostValue = normalizedDeductions.entries.sumOf { (materialId, usedQty) ->
                val material = currentMaterials[materialId] ?: return@withTransaction false
                usedQty * material.costPerUnitCents.toDouble()
            }
            if (!stockConsumptionCostValue.isFinite() ||
                stockConsumptionCostValue > Long.MAX_VALUE.toDouble()
            ) return@withTransaction false
            val stockConsumptionCostCents = Math.round(stockConsumptionCostValue)
            if (materialCostCents > Long.MAX_VALUE - stockConsumptionCostCents) {
                return@withTransaction false
            }
            val completeMaterialCostCents = materialCostCents + stockConsumptionCostCents

            val stockUsageData = SewMaterialUsageCodec.encode(
                normalizedDeductions.mapNotNull { (materialId, usedQty) ->
                    val material = currentMaterials[materialId] ?: return@mapNotNull null
                    SewMaterialUsageSnapshot(
                        materialId = materialId,
                        quantity = usedQty,
                        unitCostCents = material.costPerUnitCents,
                        name = material.name,
                        unit = material.unit
                    )
                }
            )
            val orderId = orderDao.insert(
                TailoringOrderEntity(
                    client = client.trim(),
                    phone = phone.trim(),
                    customerId = matchedCustomerId,
                    item = item.trim(),
                    totalCents = totalCents,
                    paidCents = safeDeposit,
                    materialCostCents = max(0L, completeMaterialCostCents),
                    laborCents = max(0L, laborCents),
                    adjustmentCents = adjustmentCents,
                    dueDateISO = dueISO,
                    fittingDateISO = fittingISO,
                    dateISO = today,
                    photoUri = photoUri,
                    fabricsSummary = fabricsSummary,
                    suppliesSummary = suppliesSummary,
                    pieceLinesJson = pieceLinesJson,
                    stockUsageData = stockUsageData,
                    measurementsSummary = measurementsSummary,
                    stageHistory = "${System.currentTimeMillis()}|جديدة"
                )
            )
            if (safeDeposit > 0L) {
                txDao.insert(
                    TransactionEntity(
                        ym = ym, dateISO = today, accountId = "sewing", type = "in",
                        category = "sew_in", name = "عربون طلبية (${client.trim()}): ${item.trim()}",
                        amountCents = safeDeposit, orderId = orderId
                    )
                )
            }
            val remainingAsDebt = (totalCents - safeDeposit).coerceAtLeast(0L)
            if (registerRemainingAsDebt && remainingAsDebt > 0L) {
                debtDao.insert(
                    CreditorDebtEntity(
                        creditor = client.trim(),
                        item = "مبلغ طلبية #$orderId: ${item.trim()}",
                        activity = "خياطة",
                        amountCents = remainingAsDebt,
                        dateISO = today,
                        ym = ym,
                        kind = "sew_debt_in",
                        note = "دين مسجل عند إنشاء الطلبية رقم $orderId",
                        orderId = orderId,
                        customerId = matchedCustomerId
                    )
                )
            }
            if (workshopFabricBuyCents > 0L) {
                txDao.insert(
                    TransactionEntity(
                        ym = ym, dateISO = today, accountId = "sewing", type = "out",
                        category = "order_fabric_purchase", name = "شراء قماش للطلبية (${client.trim()}): ${item.trim()}",
                        amountCents = workshopFabricBuyCents, orderId = orderId
                    )
                )
            }
            for ((matId, usedQty) in normalizedDeductions) {
                val mat = currentMaterials[matId] ?: continue
                materialDao.update(mat.copy(qty = (mat.qty - usedQty).coerceAtLeast(0.0), purchaseEditable = false))
            }
            true
        }
        if (!stockAndOrderSaved) {
            showToast("الكمية المطلوبة أو تكلفة المخزون غير صالحة. حدّث المخزون وراجع القيم ثم أعد تسجيل الطلبية")
            return@launch
        }
        showToast("تم تسجيل طلبية ${client.trim()}")
        onSaved?.invoke()
    }

    fun updateTailoringOrder(order: TailoringOrderEntity) = viewModelScope.launch {
        val result = db.withTransaction {
            val current = orderDao.getById(order.id) ?: return@withTransaction false
            val netCollected = (current.paidCents - current.refundedCents).coerceAtLeast(0L)
            if (order.totalCents < netCollected) return@withTransaction false
            val linkedDeliveryDebt = debtDao.getByOrderId(current.id)
            if (linkedDeliveryDebt != null && (
                    order.totalCents != current.totalCents ||
                        order.client != current.client ||
                        order.item != current.item
                )) return@withTransaction false
            orderDao.update(order.copy(
                paidCents = current.paidCents,
                refundedCents = current.refundedCents,
                stage = current.stage,
                isDone = current.isDone,
                isCancelled = current.isCancelled,
                checklistMask = current.checklistMask,
                stageHistory = current.stageHistory,
                assignedWorker = current.assignedWorker,
                customerId = current.customerId,
                stockUsageData = current.stockUsageData,
                stockReturnData = current.stockReturnData
            ))
            true
        }
        showToast(if (result) "تم تحديث بيانات الطلبية مع الحفاظ على الدفعات وحالة التنفيذ" else "تعذر التحديث: الطلبية غير موجودة أو السعر أقل من صافي المبلغ المحصل أو لها دين تسليم مرتبط")
    }

    fun deleteTailoringOrder(order: TailoringOrderEntity) = viewModelScope.launch {
        val result = db.withTransaction {
            val current = orderDao.getById(order.id)
            if (current == null) {
                "الطلبية غير موجودة"
            } else if (debtDao.countByOrderId(current.id) > 0) {
                "لا يمكن حذف طلبية لها دين مرتبط؛ احتفظ بسجل الطلبية حتى لا ينفصل الدين عنها"
            } else if (current.stockUsageData.isNotBlank()) {
                "لا يمكن حذف طلبية استهلكت مواد من المخزون؛ ألغِ الطلبية وسجّل الكمية التي عادت فعلياً للمخزون للحفاظ على السجل"
            } else if (current.paidCents > 0L || current.refundedCents > 0L || txDao.countLinkedTransactions(current.id) > 0) {
                "لا يمكن حذف طلبية لها دفعات أو استردادات؛ ألغِ الطلبية واحتفظ بسجلها المالي"
            } else {
                orderDao.deleteById(current.id)
                null
            }
        }
        if (result != null) showToast(result)
        else showToast("تم حذف الطلبية التي لا تحتوي على حركات مالية")
    }

    fun setTailoringOrderHidden(order: TailoringOrderEntity, hidden: Boolean) = viewModelScope.launch {
        val error = db.withTransaction {
            val current = orderDao.getById(order.id)
            when {
                current == null -> "الطلبية غير موجودة"
                hidden && current.isCancelled -> "لا يمكن إخفاء طلبية ملغاة بهذا الخيار"
                hidden && !current.isDone -> "يمكن إخفاء الطلبيات المكتملة فقط"
                hidden && LedgerCalculator.orderRemainingCents(current) > 0L ->
                    "لا يمكن إخفاء طلبية ما زال عليها مبلغ مستحق"
                else -> {
                    orderDao.update(current.copy(isHiddenFromBook = hidden))
                    null
                }
            }
        }
        if (error != null) showToast(error)
        else showToast(if (hidden) "تم إخفاء الطلبية من الدفتر مع الاحتفاظ بسجلها المالي في الأرشيف" else "تمت إعادة الطلبية إلى دفتر الطلبيات")
    }

    fun recordOrderPayment(
        order: TailoringOrderEntity,
        amountCents: Long,
        requestId: String
    ) = viewModelScope.launch {
        val error = db.withTransaction {
            val current = orderDao.getById(order.id)
            when {
                current == null -> "الطلبية غير موجودة"
                current.isCancelled -> "لا يمكن تحصيل دفعة لطلبية ملغاة"
                amountCents <= 0L -> "أدخل مبلغاً أكبر من الصفر"
                requestId.isBlank() -> "تعذر التحقق من معرّف الدفعة؛ أعد فتح نافذة الدفع"
                debtDao.getByOrderId(current.id) != null -> "لهذه الطلبية دين مسجل؛ سجّل التحصيل من قسم الديون حتى يتحدث رصيد الطلبية"
                amountCents > LedgerCalculator.orderRemainingCents(current) -> "المبلغ يتجاوز المتبقي للطلبية"
                else -> {
                    val transactionId = txDao.insertIfNew(TransactionEntity(
                        ym = DateUtils.currentYM(), dateISO = DateUtils.todayISO(), accountId = "sewing",
                        type = "in", category = "sew_in",
                        name = "دفعة طلبية (${current.client}): ${current.item}",
                        amountCents = amountCents, orderId = current.id,
                        idempotencyKey = requestId.trim()
                    ))
                    if (transactionId == -1L) {
                        "هذه الدفعة سبق تسجيلها؛ لم يُضف أي مبلغ مرة ثانية"
                    } else {
                        orderDao.update(current.copy(
                            paidCents = current.paidCents + amountCents
                        ))
                        null
                    }
                }
            }
        }
        if (error != null) showToast(error)
        else showToast("تم تسجيل دفعة ${privacyMoney(amountCents)}")
    }

    fun completeOrderDelivery(
        order: TailoringOrderEntity,
        collectRemaining: Boolean,
        requestId: String
    ) = viewModelScope.launch {
        var failure: String? = null
        var successMessage = "تم تسليم الطلبية ونقلها إلى الأرشيف"
        db.withTransaction {
            val current = orderDao.getById(order.id)
            if (current == null) {
                failure = "الطلبية غير موجودة"
                return@withTransaction
            }
            if (current.isCancelled) {
                failure = "لا يمكن تسليم طلبية ملغاة"
                return@withTransaction
            }
            if (current.isDone) {
                failure = "هذه الطلبية مسجلة كمسلّمة مسبقاً"
                return@withTransaction
            }
            if (requestId.isBlank()) {
                failure = "تعذر التحقق من عملية التسليم؛ أعد المحاولة"
                return@withTransaction
            }

            val remaining = LedgerCalculator.orderRemainingCents(current)
            val existingDeliveryDebt = debtDao.getByOrderId(current.id)

            var nextPaid = current.paidCents
            if (remaining > 0L && collectRemaining) {
                if (existingDeliveryDebt != null) {
                    failure = "يوجد دين مرتبط بهذه الطلبية؛ سجّل تحصيله من قسم الديون لتحديث رصيد الطلبية دون تكرار"
                    return@withTransaction
                }
                val transactionId = txDao.insertIfNew(TransactionEntity(
                    ym = DateUtils.currentYM(),
                    dateISO = DateUtils.todayISO(),
                    accountId = "sewing",
                    type = "in",
                    category = "sew_in",
                    name = "تسديد باقي طلبية (${current.client}): ${current.item}",
                    amountCents = remaining,
                    orderId = current.id,
                    idempotencyKey = "order-delivery:${current.id}:${requestId.trim()}"
                ))
                if (transactionId == -1L) {
                    failure = "سبق تسجيل تسديد هذه الطلبية؛ لم يُضف المبلغ مرة ثانية"
                    return@withTransaction
                }
                nextPaid += remaining
                successMessage = "تم تسديد المتبقي وتسليم الطلبية"
            } else if (remaining > 0L) {
                if (existingDeliveryDebt != null) {
                    successMessage = "تم تسليم الطلبية مع الإبقاء على الدين المسجل مسبقاً"
                } else {
                    debtDao.insert(CreditorDebtEntity(
                        creditor = current.client,
                        item = "باقي طلبية #${current.id}: ${current.item}",
                        activity = "خياطة",
                        amountCents = remaining,
                        dateISO = DateUtils.todayISO(),
                        ym = DateUtils.currentYM(),
                        kind = "sew_debt_in",
                        note = "دين متبقٍ عند تسليم الطلبية رقم ${current.id}",
                        orderId = current.id,
                        customerId = current.customerId
                    ))
                    successMessage = "تم تسليم الطلبية وتسجيل ${privacyMoney(remaining)} ديناً على ${current.client}"
                }
            } else {
                successMessage = "تم تسليم الطلبية؛ وهي مسددة بالكامل"
            }

            val deliveryLabel = when {
                remaining <= 0L -> "تم التسليم - مسددة بالكامل"
                collectRemaining -> "تم التسليم - سُدد المتبقي"
                existingDeliveryDebt != null -> "تم التسليم - الدين مسجل"
                else -> "تم التسليم - سُجل المتبقي ديناً"
            }
            val event = "${System.currentTimeMillis()}|$deliveryLabel"
            val history = listOf(current.stageHistory.trim(), event)
                .filter { it.isNotBlank() }
                .joinToString("\n")
            orderDao.update(current.copy(
                paidCents = nextPaid,
                stage = "تم التسليم",
                isDone = true,
                stageHistory = history
            ))
        }
        if (failure != null) showToast(failure!!)
        else showToast(successMessage)
    }

    fun updateOrderStage(order: TailoringOrderEntity, newStage: String) = viewModelScope.launch {
        if (newStage == "تم التسليم") {
            showToast("استخدم تأكيد التسليم لاختيار التسديد أو تسجيل المتبقي ديناً")
            return@launch
        }
        var blockedByDeliveryDebt = false
        val updated = db.withTransaction {
            val current = orderDao.getById(order.id) ?: return@withTransaction false
            // Ignore stale UI callbacks: a cancelled order must remain cancelled and archived.
            if (current.isCancelled || current.stage == newStage) return@withTransaction false
            if (current.isDone) {
                val linkedDebt = debtDao.getByOrderId(current.id)
                if (linkedDebt != null && linkedDebt.paidCents < linkedDebt.amountCents) {
                    blockedByDeliveryDebt = true
                    return@withTransaction false
                }
            }
            val event = "${System.currentTimeMillis()}|${newStage.replace("\n", " ").replace("|", " ")}"
            val history = listOf(current.stageHistory.trim(), event)
                .filter { it.isNotBlank() }
                .joinToString("\n")
            orderDao.update(current.copy(stage = newStage, isDone = false, stageHistory = history))
            true
        }
        if (blockedByDeliveryDebt) {
            showToast("لا يمكن إعادة الطلبية إلى الجاري قبل تسديد الدين المرتبط بها")
        } else if (updated) {
            showToast("تم تحديث مرحلة الطلبية")
        }
    }

    fun assignOrderWorker(order: TailoringOrderEntity, workerName: String) = viewModelScope.launch {
        val normalizedName = workerName.trim().replace(Regex("\\s+"), " ")
        db.withTransaction {
            val current = orderDao.getById(order.id) ?: return@withTransaction
            orderDao.update(current.copy(assignedWorker = normalizedName))
        }
        showToast(if (normalizedName.isBlank()) "تم إلغاء تعيين الخياط" else "تم تعيين الطلبية إلى $normalizedName")
    }

    fun toggleOrderChecklist(order: TailoringOrderEntity, bitIndex: Int) = viewModelScope.launch {
        if (bitIndex !in 0..3) return@launch
        db.withTransaction {
            val current = orderDao.getById(order.id) ?: return@withTransaction
            val nextMask = current.checklistMask xor (1 shl bitIndex)
            orderDao.update(current.copy(checklistMask = nextMask))
        }
    }

    fun cancelOrder(
        order: TailoringOrderEntity,
        refundCents: Long,
        returnedStock: Map<Long, Double> = emptyMap()
    ) = viewModelScope.launch {
        val error = db.withTransaction {
            val current = orderDao.getById(order.id)
            when {
                current == null -> "الطلبية غير موجودة"
                current.isCancelled -> "الطلبية ملغاة مسبقاً"
                debtDao.getByOrderId(current.id)?.let { it.paidCents < it.amountCents } == true ->
                    "لا يمكن إلغاء طلبية ما زال عليها دين تسليم غير مسدد؛ حصّل الدين أولاً"
                refundCents < 0L -> "قيمة الاسترداد غير صحيحة"
                refundCents > LedgerCalculator.orderRefundableCents(current) -> "قيمة الاسترداد تتجاوز صافي المبلغ المحصل"
                else -> {
                    val usageById = SewMaterialUsageCodec.decode(current.stockUsageData)
                        .associateBy { it.materialId }
                    val invalidReturn = returnedStock.any { (materialId, quantity) ->
                        val used = usageById[materialId]?.quantity
                        !quantity.isFinite() || quantity < 0.0 ||
                            used == null || quantity > used + 1e-6
                    }
                    if (invalidReturn) {
                        return@withTransaction "كمية المادة المرتجعة غير صحيحة أو تتجاوز ما استُهلك في الطلبية"
                    }

                    val positiveReturns = returnedStock.filterValues { it > 0.0 }
                    val returnedCostValue = positiveReturns.entries.sumOf { (materialId, quantity) ->
                        val snapshot = usageById[materialId]
                            ?: return@withTransaction "تعذر العثور على سجل المادة المستهلكة"
                        quantity * snapshot.unitCostCents.toDouble()
                    }
                    if (!returnedCostValue.isFinite() || returnedCostValue > Long.MAX_VALUE.toDouble()) {
                        return@withTransaction "قيمة المواد المرتجعة تتجاوز الحد المسموح"
                    }
                    val returnedCostCents = Math.round(returnedCostValue)
                    val stockUpdates = positiveReturns.map { (materialId, quantity) ->
                        val snapshot = usageById[materialId]
                            ?: return@withTransaction "تعذر العثور على سجل المادة المستهلكة"
                        val existing = materialDao.getById(materialId)
                        val nextQty = (existing?.qty ?: 0.0) + quantity
                        if (!nextQty.isFinite()) {
                            return@withTransaction "كمية المخزون بعد الإرجاع تتجاوز الحد المسموح"
                        }
                        Triple(snapshot, existing, nextQty)
                    }

                    // Restore only the quantity the user confirms was physically returned.
                    // If the old stock row was deleted after being exhausted, recreate it
                    // from the order snapshot so the returned material is not lost.
                    stockUpdates.forEach { (snapshot, existing, nextQty) ->
                        if (existing == null) {
                            materialDao.insert(
                                SewMaterialEntity(
                                    name = snapshot.name,
                                    unit = snapshot.unit,
                                    qty = nextQty,
                                    minQty = 0.0,
                                    costPerUnitCents = snapshot.unitCostCents
                                )
                            )
                        } else {
                            materialDao.update(existing.copy(qty = nextQty))
                        }
                    }

                    orderDao.update(current.copy(
                        isCancelled = true,
                        stage = "ملغاة",
                        stageHistory = listOf(
                            current.stageHistory.trim(),
                            "${System.currentTimeMillis()}|ملغاة",
                            "${System.currentTimeMillis()}|تم تسجيل إرجاع مواد للمخزون".takeIf { positiveReturns.isNotEmpty() }.orEmpty()
                        ).filter { it.isNotBlank() }.joinToString("\n"),
                        refundedCents = current.refundedCents + refundCents,
                        materialCostCents = (current.materialCostCents - returnedCostCents).coerceAtLeast(0L),
                        stockReturnData = SewMaterialUsageCodec.encodeReturns(positiveReturns)
                    ))
                    if (refundCents > 0L) txDao.insert(TransactionEntity(
                        ym = DateUtils.currentYM(), dateISO = DateUtils.todayISO(), accountId = "sewing",
                        type = "out", category = "order_refund",
                        name = "ردّ دفعة طلبية (${current.client}): ${current.item}",
                        amountCents = refundCents, orderId = current.id
                    ))
                    null
                }
            }
        }
        if (error != null) showToast(error) else showToast("تم إلغاء الطلبية وتسجيل الاسترداد وإرجاع المواد المحددة للمخزون")
    }

    fun addSewingPattern(name: String, uri: String, mimeType: String) = viewModelScope.launch {
        if (name.isBlank() || uri.isBlank()) {
            showToast("تعذر حفظ الملف؛ تحقق من الاسم ومصدر الملف")
            return@launch
        }
        sewingPatternDao.insert(
            SewingPatternEntity(
                name = name.trim(),
                uri = uri,
                mimeType = mimeType.ifBlank { "application/octet-stream" }
            )
        )
        showToast("تم حفظ الباترون في مكتبة الورشة")
    }

    fun deleteSewingPattern(id: Long) = viewModelScope.launch {
        sewingPatternDao.deleteById(id)
        showToast("تم حذف سجل الباترون من المكتبة")
    }

    private fun materialPurchaseTotal(qty: Double, unitCostCents: Long): Long? {
        if (!qty.isFinite() || qty <= 0.0 || unitCostCents < 0L) return null
        val value = qty * unitCostCents.toDouble()
        if (!value.isFinite() || value > Long.MAX_VALUE.toDouble()) return null
        return Math.round(value)
    }

    private fun materialPurchaseAccount(source: String): String =
        if (source == "sewing") "sewing" else "family"

    private fun materialPurchaseCategory(source: String): String =
        if (source == "sewing") "sew_out" else "shop"

    private suspend fun availableForMaterialPurchase(source: String, addBackCents: Long = 0L): Long {
        val report = LedgerCalculator.computeMonthlyReport(
            DateUtils.currentYM(), txDao.getAll(),
            monthDao.getAll().associateBy { it.ym }, prefs.settingsFlow.first()
        )
        return if (source == "treasury") {
            unreservedFamilyBalance(Math.addExact(report.family.balanceCents, addBackCents))
        } else {
            Math.addExact(report.sewing.balanceCents, addBackCents)
        }
    }

    fun addSewMaterial(name: String, unit: String, qty: Double, minQty: Double, costPerUnitCents: Long, paymentSource: String) = viewModelScope.launch {
        val total = materialPurchaseTotal(qty, costPerUnitCents)
        if (name.isBlank() || total == null || !minQty.isFinite() || minQty < 0.0 ||
            paymentSource !in setOf("treasury", "sewing", "external")
        ) {
            showToast("تحقق من اسم المادة والكمية والحد الأدنى والتكلفة ومصدر الشراء")
            return@launch
        }
        val error = db.withTransaction {
            if (paymentSource != "external" && total > 0L) {
                val available = availableForMaterialPurchase(paymentSource)
                if (total > available) return@withTransaction "الرصيد غير كافٍ لتسجيل شراء هذه المادة"
            }
            val id = materialDao.insert(SewMaterialEntity(
                name = name.trim(), unit = unit, qty = qty, minQty = minQty,
                costPerUnitCents = costPerUnitCents,
                purchaseInitialQty = qty,
                purchaseUnitCostCents = costPerUnitCents,
                purchaseSource = paymentSource,
                purchaseEditable = true
            ))
            val transactionId = if (paymentSource != "external" && total > 0L) {
                txDao.insert(TransactionEntity(
                    ym = DateUtils.currentYM(), dateISO = DateUtils.todayISO(),
                    accountId = materialPurchaseAccount(paymentSource),
                    type = "out", category = materialPurchaseCategory(paymentSource),
                    name = "شراء مخزون خياطة: ${name.trim()}",
                    amountCents = total
                ))
            } else null
            val saved = materialDao.getById(id) ?: return@withTransaction "تعذر حفظ المادة"
            materialDao.update(saved.copy(purchaseTransactionId = transactionId))
            null
        }
        showToast(error ?: "تمت إضافة ${name.trim()} للمخزون وتسجيل مصدر الشراء")
    }

    fun updateSewMaterialPurchase(
        id: Long, name: String, unit: String, qty: Double, minQty: Double, costPerUnitCents: Long
    ) = viewModelScope.launch {
        val total = materialPurchaseTotal(qty, costPerUnitCents)
        if (name.isBlank() || total == null || !minQty.isFinite() || minQty < 0.0) {
            showToast("تحقق من بيانات المادة والكمية والتكلفة")
            return@launch
        }
        val error = db.withTransaction {
            val current = materialDao.getById(id) ?: return@withTransaction "المادة غير موجودة"
            if (current.purchaseSource !in setOf("treasury", "sewing", "external") ||
                !current.purchaseEditable ||
                kotlin.math.abs(current.qty - current.purchaseInitialQty) > 1e-6
            ) return@withTransaction "لا يمكن تعديل شراء قديم أو مادة تحرك مخزونها؛ بقي السجل محمياً"
            val oldTotal = materialPurchaseTotal(current.purchaseInitialQty, current.purchaseUnitCostCents)
                ?: return@withTransaction "بيانات الشراء الأصلية غير صالحة"
            val source = current.purchaseSource
            var oldTransaction = current.purchaseTransactionId?.let { txDao.getById(it) }
            if (source == "external") {
                if (current.purchaseTransactionId != null) return@withTransaction "مصدر الشراء الخارجي لا يجب أن يرتبط بحركة خزينة"
            } else if (oldTotal > 0L) {
                val expectedAccount = materialPurchaseAccount(source)
                val expectedCategory = materialPurchaseCategory(source)
                if (oldTransaction == null || oldTransaction.type != "out" ||
                    oldTransaction.accountId != expectedAccount || oldTransaction.category != expectedCategory ||
                    oldTransaction.amountCents != oldTotal ||
                    oldTransaction.name != "شراء مخزون خياطة: ${current.name}"
                ) return@withTransaction "تعذر مطابقة حركة دفع الشراء؛ لم يتم تعديل أي بيانات"
            } else if (oldTransaction != null) {
                return@withTransaction "حركة الشراء الأصلية غير متطابقة؛ لم يتم تعديل أي بيانات"
            }
            if (source != "external" && total > oldTotal) {
                val available = availableForMaterialPurchase(source, oldTotal)
                if (total > available) return@withTransaction "الرصيد المتاح غير كافٍ لزيادة قيمة الشراء"
            }
            val newTransactionId = if (source == "external") null else when {
                total == 0L -> {
                    oldTransaction?.let { txDao.deleteById(it.id) }
                    null
                }
                oldTransaction != null -> {
                    txDao.insert(oldTransaction.copy(
                        name = "شراء مخزون خياطة: ${name.trim()}",
                        amountCents = total
                    ))
                    oldTransaction.id
                }
                else -> txDao.insert(TransactionEntity(
                    ym = DateUtils.currentYM(), dateISO = DateUtils.todayISO(),
                    accountId = materialPurchaseAccount(source), type = "out",
                    category = materialPurchaseCategory(source),
                    name = "شراء مخزون خياطة: ${name.trim()}", amountCents = total
                ))
            }
            materialDao.update(current.copy(
                name = name.trim(), unit = unit, qty = qty, minQty = minQty,
                costPerUnitCents = costPerUnitCents,
                purchaseInitialQty = qty, purchaseUnitCostCents = costPerUnitCents,
                purchaseTransactionId = newTransactionId
            ))
            null
        }
        showToast(error ?: "تم تعديل شراء المادة وتحديث رصيد الحساب المرتبط")
    }

    fun consumeSewMaterial(mat: SewMaterialEntity, usedQty: Double) = viewModelScope.launch {
        if (!usedQty.isFinite() || usedQty <= 0.0) {
            showToast("أدخل كمية استهلاك صحيحة")
            return@launch
        }
        val changed = db.withTransaction {
            if (materialDao.changeQuantity(mat.id, -usedQty) != 1) return@withTransaction false
            materialDao.getById(mat.id)?.let { materialDao.update(it.copy(purchaseEditable = false)) }
            true
        }
        showToast(if (changed) "تم تحديث كمية المخزون" else "الكمية المطلوبة غير متوفرة أو تغير رصيد المخزون")
    }

    fun restockSewMaterial(mat: SewMaterialEntity, addQty: Double) = viewModelScope.launch {
        if (!addQty.isFinite() || addQty <= 0.0) {
            showToast("أدخل كمية إضافة صحيحة")
            return@launch
        }
        val changed = db.withTransaction {
            if (materialDao.changeQuantity(mat.id, addQty) != 1) return@withTransaction false
            materialDao.getById(mat.id)?.let { materialDao.update(it.copy(purchaseEditable = false)) }
            true
        }
        showToast(if (changed) "تمت إضافة الكمية إلى المخزون" else "تعذر تحديث سجل المادة")
    }

    fun deleteSewMaterial(id: Long) = viewModelScope.launch {
        val result = db.withTransaction {
            val current = materialDao.getById(id)
            when {
                current == null -> "المادة غير موجودة"
                current.purchaseSource == "legacy" && current.qty > 0.0 ->
                    "لا يمكن حذف مادة قديمة ما زالت لها كمية في المخزون"
                current.purchaseSource == "legacy" -> {
                    materialDao.deleteById(id)
                    null
                }
                !current.purchaseEditable ||
                    kotlin.math.abs(current.qty - current.purchaseInitialQty) > 1e-6 ->
                    "لا يمكن حذف شراء استُهلك أو تحرك مخزونه؛ حُفظ السجل حتى لا يختل الرصيد"
                else -> {
                    val oldTotal = materialPurchaseTotal(current.purchaseInitialQty, current.purchaseUnitCostCents)
                        ?: return@withTransaction "بيانات الشراء الأصلية غير صالحة"
                    val tx = current.purchaseTransactionId?.let { txDao.getById(it) }
                    if (current.purchaseSource == "external") {
                        if (current.purchaseTransactionId != null) return@withTransaction "مصدر الشراء الخارجي غير متطابق"
                    } else if (oldTotal > 0L) {
                        if (tx == null || tx.type != "out" ||
                            tx.accountId != materialPurchaseAccount(current.purchaseSource) ||
                            tx.category != materialPurchaseCategory(current.purchaseSource) ||
                            tx.amountCents != oldTotal ||
                            tx.name != "شراء مخزون خياطة: ${current.name}"
                        ) return@withTransaction "تعذر مطابقة حركة الدفع؛ لم يتم حذف المادة أو تغيير الرصيد"
                    } else if (tx != null) {
                        return@withTransaction "حركة الشراء الأصلية غير متطابقة"
                    }
                    tx?.let { txDao.deleteById(it.id) }
                    materialDao.deleteById(id)
                    null
                }
            }
        }
        if (result != null) showToast(result)
        else showToast("تم حذف المادة وعكس مبلغ شرائها من الحساب الأصلي")
    }

    fun addSewingMachine(machine: SewingMachine) = viewModelScope.launch {
        if (machine.name.isBlank()) {
            showToast("أدخل اسم الماكينة")
            return@launch
        }
        if (!machine.operatingHours.isFinite() || machine.operatingHours < 0.0 ||
            !machine.maintenanceIntervalHours.isFinite() || machine.maintenanceIntervalHours <= 0.0 ||
            !machine.nextMaintenanceHours.isFinite() || machine.nextMaintenanceHours < 0.0
        ) {
            showToast("تحقق من ساعات التشغيل وفاصل الصيانة")
            return@launch
        }
        val saved = prefs.updateSewingMachines { current ->
            val nextId = (current.maxOfOrNull { it.id } ?: 0L) + 1L
            current + machine.copy(id = nextId, name = machine.name.trim())
        }
        showToast(if (saved) "تمت إضافة الماكينة ${machine.name.trim()}" else "تعذر حفظ الماكينة، بيانات التخزين لم تتغير")
    }
    fun updateSewingMachine(machine: SewingMachine) = viewModelScope.launch {
        if (machine.name.isBlank()) {
            showToast("أدخل اسم الماكينة")
            return@launch
        }
        if (!machine.operatingHours.isFinite() || machine.operatingHours < 0.0 ||
            !machine.maintenanceIntervalHours.isFinite() || machine.maintenanceIntervalHours <= 0.0 ||
            !machine.nextMaintenanceHours.isFinite() || machine.nextMaintenanceHours < 0.0
        ) {
            showToast("تحقق من ساعات التشغيل وفاصل الصيانة")
            return@launch
        }
        var found = false
        val saved = prefs.updateSewingMachines { current ->
            current.map {
                if (it.id == machine.id) {
                    found = true
                    machine.copy(
                        name = machine.name.trim(),
                        isOperating = it.isOperating,
                        operatingStartedAtEpochMillis = it.operatingStartedAtEpochMillis,
                        operatingSessions = it.operatingSessions
                    )
                } else it
            }
        }
        showToast(if (!saved) "تعذر حفظ بيانات الماكينة" else if (found) "تم تحديث بيانات الماكينة" else "الماكينة غير موجودة")
    }

    fun deleteSewingMachine(id: Long) = viewModelScope.launch {
        val saved = prefs.updateSewingMachines { current -> current.filterNot { it.id == id } }
        showToast(if (saved) "تم حذف الماكينة" else "تعذر حذف الماكينة، بيانات التخزين لم تتغير")
    }

    fun startSewingMachine(id: Long) = viewModelScope.launch {
        val startedAt = System.currentTimeMillis()
        var result = "الماكينة غير موجودة"
        val saved = prefs.updateSewingMachines { current ->
            current.map { machine ->
                if (machine.id != id) machine
                else if (machine.isOperating) {
                    result = "الماكينة تعمل بالفعل"
                    machine
                } else {
                    result = "بدأ عداد تشغيل ${machine.name}"
                    machine.copy(isOperating = true, operatingStartedAtEpochMillis = startedAt)
                }
            }
        }
        showToast(if (saved) result else "تعذر بدء عداد التشغيل")
    }

    fun stopSewingMachine(id: Long) = viewModelScope.launch {
        val stoppedAt = System.currentTimeMillis()
        var result = "الماكينة غير موجودة"
        val saved = prefs.updateSewingMachines { current ->
            current.map { machine ->
                if (machine.id != id) machine
                else if (!machine.isOperating || machine.operatingStartedAtEpochMillis <= 0L) {
                    result = "عداد التشغيل غير نشط"
                    machine
                } else {
                    val addedHours = SewingMachineRuntimeCalculator.elapsedHours(
                        machine.operatingStartedAtEpochMillis,
                        stoppedAt
                    )
                    val totalHours = machine.operatingHours + addedHours
                    if (!totalHours.isFinite()) {
                        result = "تعذر احتساب مدة التشغيل"
                        machine
                    } else {
                        val sessionId = (machine.operatingSessions.maxOfOrNull { it.id } ?: 0L) + 1L
                        val completedSession = SewingMachineOperatingSession(
                            id = sessionId,
                            startedAtEpochMillis = machine.operatingStartedAtEpochMillis,
                            stoppedAtEpochMillis = stoppedAt,
                            durationHours = addedHours
                        )
                        result = "تم إيقاف العداد وحفظ %.2f ساعة".format(addedHours)
                        machine.copy(
                            operatingHours = totalHours,
                            isOperating = false,
                            operatingStartedAtEpochMillis = 0L,
                            operatingSessions = machine.operatingSessions + completedSession
                        )
                    }
                }
            }
        }
        showToast(if (saved) result else "تعذر حفظ ساعات التشغيل")
    }

    fun updateSewingMachineHours(id: Long, hours: Double) = viewModelScope.launch {
        if (!hours.isFinite() || hours < 0.0) {
            showToast("أدخل قيمة صحيحة غير سالبة لساعات التشغيل")
            return@launch
        }
        var found = false
        var running = false
        val saved = prefs.updateSewingMachines { current ->
            current.map {
                if (it.id == id) {
                    found = true
                    if (it.isOperating) {
                        running = true
                        it
                    } else it.copy(operatingHours = hours)
                } else it
            }
        }
        showToast(
            when {
                !saved -> "تعذر حفظ ساعات التشغيل"
                !found -> "الماكينة غير موجودة"
                running -> "أوقف العداد قبل تعديل الساعات يدوياً"
                else -> "تم تحديث ساعات التشغيل"
            }
        )
    }

    fun addSewingMaintenanceRecord(machineId: Long, record: SewingMaintenanceRecord) = viewModelScope.launch {
        if (!record.nextDueHours.isFinite() || record.nextDueHours < 0.0 || !record.operatingHoursAtService.isFinite() || record.operatingHoursAtService < 0.0) { showToast("تحقق من ساعات الصيانة"); return@launch }
        var machineName = ""
        val saved = prefs.updateSewingMachines { current ->
            val machine = current.firstOrNull { it.id == machineId }
            if (machine == null) current else {
                machineName = machine.name
                val nextId = (machine.maintenanceRecords.maxOfOrNull { it.id } ?: 0L) + 1L
                val nextHours = SewingMaintenanceCalculator.resolveNextDueHours(record.operatingHoursAtService, machine.maintenanceIntervalHours, record.nextDueHours)
                val savedRecord = record.copy(id = nextId, costCents = max(0L, record.costCents), operatingHoursAtService = max(0.0, record.operatingHoursAtService), nextDueHours = nextHours)
                val updated = machine.copy(lastMaintenanceDateISO = record.dateISO, nextMaintenanceHours = nextHours, nextMaintenanceDateISO = record.nextDueDateISO, maintenanceRecords = machine.maintenanceRecords + savedRecord)
                current.map { if (it.id == machineId) updated else it }
            }
        }
        showToast(if (!saved) "تعذر حفظ سجل الصيانة" else if (machineName.isNotEmpty()) "تم تسجيل صيانة $machineName" else "الماكينة غير موجودة")
    }

    fun updateSewingMaintenanceRecord(machineId: Long, record: SewingMaintenanceRecord) = viewModelScope.launch {
        if (!record.nextDueHours.isFinite() || record.nextDueHours < 0.0 || !record.operatingHoursAtService.isFinite() || record.operatingHoursAtService < 0.0) { showToast("تحقق من ساعات الصيانة"); return@launch }
        var found = false
        val saved = prefs.updateSewingMachines { current ->
            current.map { machine ->
                if (machine.id != machineId || machine.maintenanceRecords.none { it.id == record.id }) machine
                else {
                    found = true
                    val nextHours = SewingMaintenanceCalculator.resolveNextDueHours(record.operatingHoursAtService, machine.maintenanceIntervalHours, record.nextDueHours)
                    val updatedRecord = record.copy(costCents = max(0L, record.costCents), operatingHoursAtService = max(0.0, record.operatingHoursAtService), nextDueHours = nextHours)
                    val records = machine.maintenanceRecords.map { if (it.id == record.id) updatedRecord else it }
                    val latest = records.maxWithOrNull(compareBy<SewingMaintenanceRecord> { it.dateISO }.thenBy { it.id })
                    machine.copy(lastMaintenanceDateISO = latest?.dateISO.orEmpty(), nextMaintenanceHours = latest?.let { SewingMaintenanceCalculator.resolveNextDueHours(it.operatingHoursAtService, machine.maintenanceIntervalHours, it.nextDueHours) } ?: (machine.operatingHours + machine.maintenanceIntervalHours), nextMaintenanceDateISO = latest?.nextDueDateISO.orEmpty(), maintenanceRecords = records)
                }
            }
        }
        showToast(if (!saved) "تعذر حفظ سجل الصيانة" else if (found) "تم تحديث سجل الصيانة" else "سجل الصيانة غير موجود")
    }

    fun deleteSewingMaintenanceRecord(machineId: Long, recordId: Long) = viewModelScope.launch {
        var found = false
        val saved = prefs.updateSewingMachines { current ->
            current.map { machine ->
                if (machine.id != machineId || machine.maintenanceRecords.none { it.id == recordId }) machine
                else {
                    found = true
                    val records = machine.maintenanceRecords.filterNot { it.id == recordId }
                    val latest = records.maxWithOrNull(compareBy<SewingMaintenanceRecord> { it.dateISO }.thenBy { it.id })
                    machine.copy(lastMaintenanceDateISO = latest?.dateISO.orEmpty(), nextMaintenanceHours = latest?.let { SewingMaintenanceCalculator.resolveNextDueHours(it.operatingHoursAtService, machine.maintenanceIntervalHours, it.nextDueHours) } ?: (machine.operatingHours + machine.maintenanceIntervalHours), nextMaintenanceDateISO = latest?.nextDueDateISO.orEmpty(), maintenanceRecords = records)
                }
            }
        }
        showToast(if (!saved) "تعذر حذف سجل الصيانة" else if (found) "تم حذف سجل الصيانة" else "سجل الصيانة غير موجود")
    }

    fun addSewingMachineAccessory(machineId: Long, accessory: SewingMachineAccessory) = viewModelScope.launch {
        if (accessory.name.isBlank()) return@launch
        var accessoryName = ""
        var found = false
        val saved = prefs.updateSewingMachines { current ->
            current.map { machine ->
                if (machine.id != machineId) machine else {
                    found = true
                    val nextId = (machine.accessories.maxOfOrNull { it.id } ?: 0L) + 1L
                    val item = accessory.copy(id = nextId, name = accessory.name.trim(), purchasePriceCents = max(0L, accessory.purchasePriceCents), quantity = max(0.0, accessory.quantity))
                    accessoryName = item.name
                    machine.copy(accessories = machine.accessories + item)
                }
            }
        }
        showToast(if (!saved) "تعذر حفظ الإكسسوار" else if (found) "تمت إضافة الإكسسوار $accessoryName" else "الماكينة غير موجودة")
    }

    fun updateSewingMachineAccessory(machineId: Long, accessory: SewingMachineAccessory) = viewModelScope.launch {
        var found = false
        val saved = prefs.updateSewingMachines { current ->
            current.map { machine ->
                if (machine.id != machineId || machine.accessories.none { it.id == accessory.id }) machine
                else {
                    found = true
                    machine.copy(accessories = machine.accessories.map { if (it.id == accessory.id) accessory.copy(name = accessory.name.trim(), purchasePriceCents = max(0L, accessory.purchasePriceCents), quantity = max(0.0, accessory.quantity)) else it })
                }
            }
        }
        showToast(if (!saved) "تعذر تحديث الإكسسوار" else if (found) "تم تحديث الإكسسوار" else "الإكسسوار غير موجود")
    }

    fun deleteSewingMachineAccessory(machineId: Long, accessoryId: Long) = viewModelScope.launch {
        var found = false
        val saved = prefs.updateSewingMachines { current ->
            current.map { machine ->
                if (machine.id != machineId || machine.accessories.none { it.id == accessoryId }) machine
                else { found = true; machine.copy(accessories = machine.accessories.filterNot { it.id == accessoryId }) }
            }
        }
        showToast(if (!saved) "تعذر حذف الإكسسوار" else if (found) "تم حذف الإكسسوار" else "الإكسسوار غير موجود")
    }

    fun addSewingCustomer(customer: SewingCustomerEntity) = viewModelScope.launch {
        val name = customer.name.trim()
        if (name.isBlank()) {
            showToast("أدخل اسم الزبونة")
            return@launch
        }
        val now = System.currentTimeMillis()
        val duplicate = sewingCustomerDao.observeAll().first().any {
            it.name.trim().equals(name, ignoreCase = true) &&
                it.phone.filter(Char::isDigit) == customer.phone.filter(Char::isDigit)
        }
        if (duplicate) {
            showToast("هذا الملف موجود بالفعل؛ افتحيه للتعديل")
            return@launch
        }
        sewingCustomerDao.insert(customer.copy(name = name, phone = customer.phone.trim(),
            address = customer.address.trim(), notes = customer.notes.trim(), createdAt = now, updatedAt = now))
        showToast("تم إنشاء ملف الزبونة: $name")
    }

    fun updateSewingCustomer(customer: SewingCustomerEntity) = viewModelScope.launch {
        val current = sewingCustomerDao.getById(customer.id)
        if (current == null || customer.name.isBlank()) {
            showToast("تعذر تحديث ملف الزبونة")
            return@launch
        }
        val duplicate = sewingCustomerDao.observeAll().first().any {
            it.id != customer.id && it.name.trim().equals(customer.name.trim(), ignoreCase = true) &&
                it.phone.filter(Char::isDigit) == customer.phone.filter(Char::isDigit)
        }
        if (duplicate) {
            showToast("يوجد ملف آخر بالاسم ورقم الهاتف نفسيهما")
            return@launch
        }
        sewingCustomerDao.update(customer.copy(name = customer.name.trim(), phone = customer.phone.trim(),
            address = customer.address.trim(), notes = customer.notes.trim(), createdAt = current.createdAt,
            updatedAt = System.currentTimeMillis()))
        showToast("تم تحديث ملف الزبونة")
    }

    fun deleteSewingCustomer(id: Long) = viewModelScope.launch {
        val result = db.withTransaction {
            if (sewingCustomerDao.getById(id) == null) {
                "ملف الزبونة غير موجود"
            } else {
                val hasHistory = orderDao.getByCustomerId(id).isNotEmpty() ||
                    sewServiceDao.getByCustomerId(id).isNotEmpty() ||
                    measDao.getByCustomerId(id).isNotEmpty() ||
                    debtDao.getByCustomerId(id).isNotEmpty()
                if (hasHistory) {
                    "لا يمكن حذف الملف لأنه مرتبط بطلبيات أو مقاسات أو خدمات أو ديون؛ احتفظي بالسجل التاريخي"
                } else {
                    sewingCustomerDao.deleteById(id)
                    null
                }
            }
        }
        showToast(result ?: "تم حذف ملف الزبونة")
    }

    fun linkUnambiguousLegacySewingHistory(customerId: Long) = viewModelScope.launch {
        val linkedCounts = db.withTransaction {
            val customer = sewingCustomerDao.getById(customerId) ?: return@withTransaction null
            val normalize: (String) -> String = { it.trim().replace(Regex("\\s+"), " ").lowercase() }
            val allCustomers = sewingCustomerDao.observeAll().first()
            val sameNameProfiles = allCustomers.filter { normalize(it.name) == normalize(customer.name) }
            val uniqueName = sameNameProfiles.singleOrNull()?.id == customerId
            val customerPhone = customer.phone.filter(Char::isDigit)
            // A legacy order/measurement can be linked only when the combined name+phone
            // identity belongs to exactly one profile. Duplicate profiles must remain unlinked.
            val sameIdentityProfiles = allCustomers.filter {
                normalize(it.name) == normalize(customer.name) &&
                    customerPhone.isNotBlank() &&
                    it.phone.filter(Char::isDigit) == customerPhone
            }
            val uniqueIdentity = sameIdentityProfiles.singleOrNull()?.id == customerId
            var ordersLinked = 0
            var servicesLinked = 0
            var measurementsLinked = 0
            var debtsLinked = 0

            if (uniqueIdentity) {
                orderDao.getAll().filter { order ->
                    order.customerId == null && normalize(order.client) == normalize(customer.name) &&
                        order.phone.filter(Char::isDigit) == customerPhone
                }.forEach { order ->
                    orderDao.update(order.copy(customerId = customerId))
                    ordersLinked++
                }

                measDao.getAll().filter { measurement ->
                    measurement.customerId == null && normalize(measurement.name) == normalize(customer.name) &&
                        measurement.phone.filter(Char::isDigit) == customerPhone
                }.forEach { measurement ->
                    measDao.update(measurement.copy(customerId = customerId))
                    measurementsLinked++
                }
            }

            if (uniqueName) {
                sewServiceDao.getAll().filter {
                    it.customerId == null && normalize(it.client) == normalize(customer.name)
                }.forEach { service ->
                    sewServiceDao.update(service.copy(customerId = customerId))
                    servicesLinked++
                }
            }

            val linkedOrderIds = orderDao.getAll().filter { it.customerId == customerId }.map { it.id }.toSet()
            debtDao.getAll().filter { debt ->
                debt.customerId == null && debt.kind == "sew_debt_in" &&
                    debt.orderId != null && debt.orderId in linkedOrderIds
            }.forEach { debt ->
                debtDao.update(debt.copy(customerId = customerId))
                debtsLinked++
            }
            // Standalone receivables have no phone/order ID. Link them only when
            // the creditor name exactly matches this customer's unique profile name.
            debtDao.getAll().filter {
                shouldLinkLegacyStandaloneSewingReceivableDebt(
                    debt = it,
                    customerName = customer.name,
                    uniqueNameProfile = uniqueName
                )
            }.forEach { debt ->
                debtDao.update(debt.copy(customerId = customerId))
                debtsLinked++
            }
            intArrayOf(ordersLinked, servicesLinked, measurementsLinked, debtsLinked)
        }
        if (linkedCounts == null) {
            showToast("ملف الزبونة غير موجود")
        } else {
            showToast("تم ربط السجلات المؤكدة: ${linkedCounts[0]} طلبيات، ${linkedCounts[1]} خدمات، ${linkedCounts[2]} مقاسات، ${linkedCounts[3]} ديون")
        }
    }

    private suspend fun findUniqueSewingCustomerId(
        name: String,
        phone: String,
        allowUniqueNameOnly: Boolean = false
    ): Long? {
        val normalizedName = name.trim().replace(Regex("\\s+"), " ").lowercase()
        if (normalizedName.isBlank()) return null
        val sameName = sewingCustomerDao.observeAll().first().filter {
            it.name.trim().replace(Regex("\\s+"), " ").lowercase() == normalizedName
        }
        val digits = phone.filter(Char::isDigit)
        val matches = if (digits.isNotBlank()) {
            sameName.filter { it.phone.filter(Char::isDigit) == digits }
        } else if (allowUniqueNameOnly) {
            sameName.takeIf { it.size == 1 }.orEmpty()
        } else {
            sameName.filter { it.phone.filter(Char::isDigit).isBlank() }
                .takeIf { it.size == 1 }.orEmpty()
        }
        return matches.singleOrNull()?.id
    }

    fun addMeasurement(m: CustomerMeasurementEntity) = viewModelScope.launch {
        if (m.name.isBlank()) return@launch
        val linked = m.copy(customerId = m.customerId ?: findUniqueSewingCustomerId(m.name, m.phone))
        measDao.insert(linked)
        showToast("تم حفظ مقاسات ${m.name}")
    }

    fun updateMeasurement(m: CustomerMeasurementEntity) = viewModelScope.launch {
        if (m.name.isBlank()) return@launch
        val current = measDao.getById(m.id) ?: return@launch
        val linked = m.copy(
            customerId = m.customerId ?: current.customerId ?: findUniqueSewingCustomerId(m.name, m.phone)
        )
        measDao.update(linked)
        showToast("تم تحديث مقاسات ${m.name}")
    }

    fun deleteMeasurement(id: Long) = viewModelScope.launch { measDao.deleteById(id) }

    fun addSewService(
        client: String,
        item: String,
        meters: Double,
        ratePerMeterCents: Long,
        threadCostCents: Long,
        suppliesCostCents: Long,
        paidCents: Long
    ) = viewModelScope.launch {
        if (client.isBlank() || item.isBlank() || meters <= 0 || ratePerMeterCents <= 0L) {
            showToast("أدخل الزبونة والنوع والأمتار وسعر المتر")
            return@launch
        }
        val priceCents = Math.round(meters * ratePerMeterCents)
        val today = DateUtils.todayISO()
        val ym = DateUtils.currentYM()
        val safePaid = min(priceCents, max(0L, paidCents))
        val costs = max(0L, threadCostCents) + max(0L, suppliesCostCents)
        val matchedCustomerId = findUniqueSewingCustomerId(client, "", allowUniqueNameOnly = true)
        db.withTransaction {
            val serviceId = sewServiceDao.insert(
                SewServiceEntity(
                    client = client.trim(),
                    customerId = matchedCustomerId,
                    item = item.trim(),
                    meters = meters,
                    ratePerMeterCents = ratePerMeterCents,
                    priceCents = priceCents,
                    threadCostCents = max(0L, threadCostCents),
                    suppliesCostCents = max(0L, suppliesCostCents),
                    paidCents = safePaid,
                    dateISO = today,
                    ym = ym
                )
            )
            if (safePaid > 0L) {
                txDao.insert(
                    TransactionEntity(
                        ym = ym, dateISO = today, accountId = "sewing", type = "in",
                        category = "sew_in", name = "خدمة خياطة (${client.trim()}): ${item.trim()}",
                        amountCents = safePaid, sewServiceId = serviceId
                    )
                )
            }
            if (costs > 0L) {
                txDao.insert(
                    TransactionEntity(
                        ym = ym, dateISO = today, accountId = "sewing", type = "out",
                        category = "sew_out", name = "لوازم خدمة خياطة (${client.trim()})",
                        amountCents = costs, sewServiceId = serviceId
                    )
                )
            }
        }
        showToast("تم تسجيل خدمة خياطة ${client.trim()}")
    }

    fun cancelSewService(id: Long) = viewModelScope.launch {
        val result = db.withTransaction {
            val current = sewServiceDao.getById(id)
            if (current == null) {
                "الخدمة غير موجودة" to 0L
            } else {
                val linked = txDao.getLinkedTransactionsForSewService(id)
                val refundPrefix = "sew-service-refund:$id:"
                val reversalPrefix = "sew-service-refund-reversal:$id:"
                val refundedSequences = linked.mapNotNull { tx ->
                    tx.idempotencyKey?.takeIf { it.startsWith(refundPrefix) }
                        ?.removePrefix(refundPrefix)?.toIntOrNull()
                }.toSet()
                val reversedSequences = linked.mapNotNull { tx ->
                    tx.idempotencyKey?.takeIf { it.startsWith(reversalPrefix) }
                        ?.removePrefix(reversalPrefix)?.toIntOrNull()
                }.toSet()
                val outstandingSequence = (refundedSequences - reversedSequences).maxOrNull()
                val refundAmount = if (outstandingSequence != null) 0L else current.paidCents.coerceAtLeast(0L)
                if (refundAmount > 0L) {
                    val nextSequence = (refundedSequences.maxOrNull() ?: 0) + 1
                    val inserted = txDao.insertIfNew(TransactionEntity(
                        ym = DateUtils.currentYM(),
                        dateISO = DateUtils.todayISO(),
                        accountId = "sewing",
                        type = "out",
                        category = "sew_service_refund",
                        name = "استرداد خدمة خياطة (${current.client}): ${current.item}",
                        amountCents = refundAmount,
                        sewServiceId = id,
                        idempotencyKey = "$refundPrefix$nextSequence"
                    ))
                    if (inserted == -1L) {
                        return@withTransaction "تعذر تسجيل الاسترداد؛ لم يتم تغيير حالة الخدمة" to 0L
                    }
                }
                if (!current.isCancelled) sewServiceDao.update(current.copy(isCancelled = true))
                null to refundAmount
            }
        }
        val error = result.first
        if (error != null) showToast(error)
        else if (result.second > 0L) showToast("تم إلغاء الخدمة واسترداد ${privacyMoney(result.second)} من صندوق الخياطة")
        else showToast("الخدمة ملغاة؛ لا يوجد مبلغ مقبوض جديد لاسترداده")
    }

    fun restoreSewService(id: Long) = viewModelScope.launch {
        val result = db.withTransaction {
            val current = sewServiceDao.getById(id)
            when {
                current == null -> "الخدمة غير موجودة" to 0L
                !current.isCancelled -> "الخدمة غير ملغاة" to 0L
                else -> {
                    val linked = txDao.getLinkedTransactionsForSewService(id)
                    val refundPrefix = "sew-service-refund:$id:"
                    val reversalPrefix = "sew-service-refund-reversal:$id:"
                    val refundBySequence = linked.mapNotNull { tx ->
                        val sequence = tx.idempotencyKey?.takeIf { it.startsWith(refundPrefix) }
                            ?.removePrefix(refundPrefix)?.toIntOrNull()
                        if (sequence != null && tx.type == "out") sequence to tx else null
                    }.toMap()
                    val reversedSequences = linked.mapNotNull { tx ->
                        tx.idempotencyKey?.takeIf { it.startsWith(reversalPrefix) }
                            ?.removePrefix(reversalPrefix)?.toIntOrNull()
                    }.toSet()
                    val outstanding = refundBySequence.keys.filterNot { it in reversedSequences }.maxOrNull()
                    var restoredAmount = 0L
                    if (outstanding != null) {
                        val refund = refundBySequence.getValue(outstanding)
                        val inserted = txDao.insertIfNew(TransactionEntity(
                            ym = DateUtils.currentYM(),
                            dateISO = DateUtils.todayISO(),
                            accountId = "sewing",
                            type = "in",
                            category = "sew_in",
                            name = "إلغاء استرداد خدمة خياطة (${current.client}): ${current.item}",
                            amountCents = refund.amountCents,
                            sewServiceId = id,
                            idempotencyKey = "$reversalPrefix$outstanding"
                        ))
                        if (inserted == -1L) {
                            return@withTransaction "تعذر عكس الاسترداد؛ بقيت الخدمة ملغاة" to 0L
                        }
                        restoredAmount = refund.amountCents
                    }
                    sewServiceDao.update(current.copy(isCancelled = false))
                    null to restoredAmount
                }
            }
        }
        val error = result.first
        if (error != null) showToast(error)
        else if (result.second > 0L) showToast("تمت استعادة الخدمة وإرجاع ${privacyMoney(result.second)} إلى صندوق الخياطة")
        else showToast("تمت استعادة خدمة الخياطة")
    }

    fun deleteSewService(id: Long) = viewModelScope.launch {
        val result = db.withTransaction {
            val current = sewServiceDao.getById(id)
            if (current == null) {
                "الخدمة غير موجودة"
            } else {
                val legacyCount = sewServiceDao.countLegacyLinkedTransactions(
                    current.dateISO, current.ym,
                    "خدمة خياطة (${current.client}): ${current.item}",
                    "لوازم خدمة خياطة (${current.client})"
                )
                if (legacyCount > 0) {
                    "لا يمكن حذف الخدمة بأمان: توجد حركات مالية قديمة غير مرتبطة بمعرّفها، احتفظ بالسجل حتى لا تضيع المطابقة"
                } else if (current.paidCents > 0L || sewServiceDao.countLinkedTransactions(id) > 0) {
                    "لا يمكن حذف خدمة لها حركات مالية مرتبطة؛ احتفظ بسجل الدخل والمصاريف"
                } else {
                    sewServiceDao.deleteById(id)
                    null
                }
            }
        }
        if (result != null) showToast(result) else showToast("تم حذف سجل الخدمة الذي لا يحتوي على حركات مالية مرتبطة")
    }

    fun addSewProject(
        name: String,
        meters: Double,
        fabricRateCents: Long,
        suppliesCostCents: Long,
        otherCostCents: Long,
        salePriceCents: Long,
        paidCents: Long,
        status: String
    ) = viewModelScope.launch {
        if (name.isBlank() || !meters.isFinite() || meters < 0.0 ||
            fabricRateCents < 0L || suppliesCostCents < 0L || otherCostCents < 0L ||
            salePriceCents < 0L || paidCents < 0L || paidCents > salePriceCents) {
            showToast("تحقق من بيانات المشروع: الدفعة لا يمكن أن تتجاوز سعر البيع")
            return@launch
        }
        val fabricCostCents = Math.round(meters * fabricRateCents.toDouble())
        val totalCost = fabricCostCents + suppliesCostCents + otherCostCents
        val today = DateUtils.todayISO()
        val ym = DateUtils.currentYM()
        db.withTransaction {
            val projectId = sewProjectDao.insert(SewProjectEntity(
                name = name.trim(), meters = meters, fabricRateCents = fabricRateCents,
                fabricCostCents = fabricCostCents, suppliesCostCents = suppliesCostCents,
                otherCostCents = otherCostCents, salePriceCents = salePriceCents,
                paidCents = paidCents, status = status, dateISO = today, ym = ym
            ))
            if (totalCost > 0L) txDao.insert(TransactionEntity(
                ym = ym, dateISO = today, accountId = "sewing", type = "out",
                category = "sew_out", name = "تكلفة مشروع خاص: ${name.trim()}",
                amountCents = totalCost, sewProjectId = projectId
            ))
            if (paidCents > 0L) txDao.insert(TransactionEntity(
                ym = ym, dateISO = today, accountId = "sewing", type = "in",
                category = "sew_in", name = "مبيعات مشروع خاص: ${name.trim()}",
                amountCents = paidCents, sewProjectId = projectId
            ))
        }
        showToast("تم تسجيل المشروع الخاص ${name.trim()}")
    }

    fun recordSewProjectPayment(project: SewProjectEntity, amountCents: Long, requestId: String) = viewModelScope.launch {
        val error = db.withTransaction {
            val current = sewProjectDao.getById(project.id)
            when {
                current == null -> "المشروع غير موجود"
                requestId.isBlank() -> "تعذر التحقق من طلب التحصيل"
                amountCents <= 0L -> "أدخل مبلغاً صحيحاً"
                amountCents > (current.salePriceCents - current.paidCents).coerceAtLeast(0L) -> "المبلغ أكبر من المتبقي للتحصيل"
                else -> {
                    val transactionId = txDao.insertIfNew(
                        TransactionEntity(
                            ym = DateUtils.currentYM(),
                            dateISO = DateUtils.todayISO(),
                            accountId = "sewing",
                            type = "in",
                            category = "sew_in",
                            name = "دفعة مشروع خاص: ${current.name}",
                            amountCents = amountCents, sewProjectId = current.id,
                            idempotencyKey = "sew-project-payment:$requestId"
                        )
                    )
                    if (transactionId == -1L) {
                        "تم تسجيل هذه الدفعة مسبقاً"
                    } else {
                        sewProjectDao.update(current.copy(paidCents = current.paidCents + amountCents))
                        null
                    }
                }
            }
        }
        if (error != null) showToast(error)
        else showToast("تم تسجيل دفعة ${privacyMoney(amountCents)} لمشروع ${project.name}")
    }

    fun updateSewProjectStatus(project: SewProjectEntity, status: String) = viewModelScope.launch {
        db.withTransaction {
            val current = sewProjectDao.getById(project.id) ?: return@withTransaction
            sewProjectDao.update(current.copy(status = status))
        }
    }

    fun deleteSewProject(id: Long) = viewModelScope.launch {
        val result = db.withTransaction {
            val current = sewProjectDao.getById(id)
            if (current == null) {
                "المشروع غير موجود"
            } else {
                val legacyCount = sewProjectDao.countLegacyLinkedTransactions(
                    current.dateISO, current.ym,
                    "تكلفة مشروع خاص: ${current.name}",
                    "مبيعات مشروع خاص: ${current.name}",
                    "دفعة مشروع خاص: ${current.name}"
                )
                if (legacyCount > 0) {
                    "لا يمكن حذف المشروع بأمان: توجد حركات مالية قديمة غير مرتبطة بمعرّفه، احتفظ بالسجل حتى لا تضيع المطابقة"
                } else if (current.paidCents > 0L || current.fabricCostCents > 0L || current.suppliesCostCents > 0L || current.otherCostCents > 0L || sewProjectDao.countLinkedTransactions(id) > 0) {
                    "لا يمكن حذف مشروع له حركات مالية مرتبطة؛ احتفظ بسجل المبيعات والتكاليف"
                } else {
                    sewProjectDao.deleteById(id)
                    null
                }
            }
        }
        if (result != null) showToast(result) else showToast("تم حذف سجل المشروع الذي لا يحتوي على حركات مالية مرتبطة")
    }

    fun addSewingMeterIncome(meters: Double, rateCents: Long, note: String) = viewModelScope.launch {
        if (!meters.isFinite() || meters <= 0.0 || rateCents <= 0L) {
            showToast("أدخل عدد الأمتار والسعر بشكل صحيح")
            return@launch
        }
        val calculatedAmount = meters * rateCents.toDouble()
        if (!calculatedAmount.isFinite() || calculatedAmount >= Long.MAX_VALUE.toDouble()) {
            showToast("قيمة مدخول الخياطة تتجاوز الحد المسموح")
            return@launch
        }
        val amt = Math.round(calculatedAmount)
        if (amt <= 0L) {
            showToast("قيمة المدخول صغيرة جداً أو غير صالحة")
            return@launch
        }
        txDao.insert(
            TransactionEntity(
                ym = DateUtils.currentYM(), dateISO = DateUtils.todayISO(),
                accountId = "sewing", type = "in", category = "sew_in",
                name = if (note.isNotBlank()) "خياطة ($meters م): ${note.trim()}" else "مدخول خياطة ($meters متر)",
                amountCents = amt
            )
        )
        showToast("تمت إضافة ${privacyMoney(amt)} لصندوق الخياطة")
    }

    fun addSewingThreadExpense(qty: Int, priceCents: Long) = viewModelScope.launch {
        if (qty <= 0 || priceCents <= 0L || priceCents > Long.MAX_VALUE / qty.toLong()) {
            showToast("تحقق من عدد بكرات الخيط وسعر الواحدة")
            return@launch
        }
        val amt = qty.toLong() * priceCents
        txDao.insert(
            TransactionEntity(
                ym = DateUtils.currentYM(), dateISO = DateUtils.todayISO(),
                accountId = "sewing", type = "out", category = "sew_out",
                name = "استهلاك خيط ($qty بكرة)", amountCents = amt
            )
        )
        showToast("تم خصم ${privacyMoney(amt)} من صندوق الخياطة")
    }

    fun addSewDebt(isReceivable: Boolean, name: String, amountCents: Long, dueISO: String) = viewModelScope.launch {
        if (name.isBlank() || amountCents <= 0L) {
            showToast("أدخل الاسم والمبلغ")
            return@launch
        }
        debtDao.insert(
            CreditorDebtEntity(
                creditor = name.trim(),
                item = if (isReceivable) "مستحق خياطة" else "دين لوازم خياطة",
                activity = "خياطة",
                amountCents = amountCents,
                dueDateISO = dueISO,
                dateISO = DateUtils.todayISO(),
                ym = DateUtils.currentYM(),
                kind = if (isReceivable) "sew_debt_in" else "sew_debt_out"
            )
        )
        showToast("تم تسجيل دين الخياطة")
    }

    fun paySewDebt(debt: CreditorDebtEntity, amountCents: Long, requestId: String) = viewModelScope.launch {
        val error = db.withTransaction {
            val current = debtDao.getById(debt.id)
            when {
                current == null -> "الدين غير موجود"
                amountCents <= 0L || amountCents > max(0L, current.amountCents - current.paidCents) -> "المبلغ غير صالح أو يتجاوز المتبقي"
                requestId.isBlank() -> "تعذر التحقق من معرّف الدفعة؛ أعد فتح نافذة الدفع"
                current.kind != "sew_debt_in" && current.kind != "sew_debt_out" -> "نوع الدين غير صحيح"
                else -> {
                    val isIn = current.kind == "sew_debt_in"
                    val linkedOrder = current.orderId?.let { orderDao.getById(it) }
                    if (current.orderId != null && (
                            linkedOrder == null || linkedOrder.isCancelled ||
                                amountCents > LedgerCalculator.orderRemainingCents(linkedOrder)
                        )) {
                        return@withTransaction "تعذر مطابقة المبلغ مع الطلبية المرتبطة؛ لم يتم تسجيل التحصيل"
                    }
                    val transactionId = txDao.insertIfNew(TransactionEntity(
                        ym = DateUtils.currentYM(), dateISO = DateUtils.todayISO(), accountId = "sewing",
                        type = if (isIn) "in" else "out", category = if (isIn) "sew_in" else "sew_out",
                        name = (if (isIn) "تحصيل دفعة دين من " else "تسديد دفعة دين إلى ") + current.creditor,
                        amountCents = amountCents, creditor = current.creditor,
                        orderId = current.orderId,
                        idempotencyKey = requestId.trim()
                    ))
                    if (transactionId == -1L) {
                        "هذه الدفعة سبق تسجيلها؛ لم يُضف أي مبلغ مرة ثانية"
                    } else {
                        val nextPaid = current.paidCents + amountCents
                        debtDao.update(current.copy(paidCents = nextPaid, settled = nextPaid >= current.amountCents))
                        if (linkedOrder != null) {
                            orderDao.update(linkedOrder.copy(paidCents = linkedOrder.paidCents + amountCents))
                        }
                        null
                    }
                }
            }
        }
        if (error != null) showToast(error) else showToast("تم تسجيل الدفعة")
    }

    // --- Tools & Settings ---
    fun addWarranty(w: WarrantyEntity) = viewModelScope.launch {
        if (w.deviceName.isBlank()) return@launch
        warrantyDao.insert(w)
        showToast("تم حفظ ضمان ${w.deviceName}")
    }

    fun deleteWarranty(id: Long) = viewModelScope.launch { warrantyDao.deleteById(id) }

    fun addPriceCheck(product: String, store: String, unitPriceCents: Long) = viewModelScope.launch {
        if (product.isBlank() || store.isBlank() || unitPriceCents <= 0L) return@launch
        priceDao.insert(
            PriceCheckEntity(
                product = product.trim(),
                store = store.trim(),
                unitPriceCents = unitPriceCents,
                dateISO = DateUtils.todayISO()
            )
        )
        showToast("تم تسجيل سعر ${product.trim()}")
    }

    fun deletePriceCheck(id: Long) = viewModelScope.launch { priceDao.deleteById(id) }

    fun addFamilyMember(name: String) = viewModelScope.launch {
        val current = uiState.value.settings.familyMembers
        if (name.isNotBlank() && name.trim() !in current) {
            prefs.updateFamilyMembers(current + name.trim())
            showToast("تمت إضافة ${name.trim()}")
        }
    }

    fun removeFamilyMember(name: String) = viewModelScope.launch {
        val current = uiState.value.settings.familyMembers
        if (current.size <= 1) {
            showToast("يجب الإبقاء على فرد واحد على الأقل")
            return@launch
        }
        val updated = current.filterNot { it == name }
        prefs.updateFamilyMembers(updated)
        if (uiState.value.settings.activeFamilyMember == name && updated.isNotEmpty()) {
            prefs.setActiveFamilyMember(updated.first())
        }
        showToast("تمت إزالة $name")
    }

    fun addQuickExpensePreset(
        icon: String,
        name: String,
        amountCents: Long,
        category: String = "مواد غذائية"
    ) = viewModelScope.launch {
        if (name.isBlank() || amountCents <= 0L) {
            showToast("أدخل اسم المصروف والمبلغ")
            return@launch
        }
        val current = uiState.value.settings.quickExpenses
        val nextId = (current.maxOfOrNull { it.id } ?: 0L) + 1L
        val finalIcon = icon.trim().ifBlank { "🛍️" }
        prefs.updateQuickExpenses(
            current + QuickExpensePreset(
                id = nextId,
                icon = finalIcon,
                name = name.trim(),
                amountCents = amountCents,
                category = category
            )
        )
        showToast("تمت إضافة زر ${name.trim()} السريع")
    }

    fun deleteQuickExpensePreset(id: Long) = viewModelScope.launch {
        val updated = uiState.value.settings.quickExpenses.filterNot { it.id == id }
        prefs.updateQuickExpenses(updated)
        showToast("تم حذف الزر السريع")
    }

    fun addCustomProduct(
        name: String,
        emoji: String,
        categoryKey: String,
        defaultUnit: String = "حبة",
        imageUri: String = "",
        priceCents: Long = 0L
    ) = viewModelScope.launch {
        if (name.isBlank()) {
            showToast("أدخل اسم الصنف")
            return@launch
        }
        val catLabel = CatalogDefaults.categoryTabs.firstOrNull { it.first == categoryKey }?.second ?: "مواد غذائية"
        val current = uiState.value.settings.customProducts
        val finalEmoji = emoji.trim().ifBlank { "🛍️" }
        val newProd = CatalogProduct(
            name = name.trim(),
            emoji = finalEmoji,
            categoryKey = categoryKey,
            categoryLabel = catLabel,
            defaultUnit = defaultUnit,
            imageUri = imageUri,
            priceCents = priceCents.coerceAtLeast(0L)
        )
        prefs.updateCustomProducts(current.filterNot { it.name == newProd.name && it.categoryKey == categoryKey } + newProd)
        showToast("تمت إضافة ${name.trim()} إلى قائمة المنتجات")
    }

    fun updateCustomProduct(oldName: String, oldCategoryKey: String, name: String, emoji: String, categoryKey: String, defaultUnit: String, imageUri: String, priceCents: Long) = viewModelScope.launch {
        if (name.isBlank()) { showToast("أدخل اسم الصنف"); return@launch }
        val catLabel = CatalogDefaults.categoryTabs.firstOrNull { it.first == categoryKey }?.second ?: "مواد غذائية"
        val current = uiState.value.settings.customProducts
        val updated = current.filterNot { it.name == oldName && it.categoryKey == oldCategoryKey } + CatalogProduct(name = name.trim(), emoji = emoji.trim().ifBlank { "🛍️" }, categoryKey = categoryKey, categoryLabel = catLabel, defaultUnit = defaultUnit, imageUri = imageUri, priceCents = priceCents.coerceAtLeast(0L))
        prefs.updateCustomProducts(updated)
        showToast("تم تعديل المنتج")
    }

    fun setCatalogProductImage(name: String, categoryKey: String, imageUri: String) = viewModelScope.launch {
        val current = uiState.value.settings.customProducts
        val existing = current.firstOrNull { it.name == name && it.categoryKey == categoryKey }
        val base = existing ?: CatalogDefaults.products.firstOrNull {
            it.name == name && it.categoryKey == categoryKey
        } ?: return@launch
        val updated = current.filterNot { it.name == name && it.categoryKey == categoryKey } +
            base.copy(imageUri = imageUri)
        prefs.updateCustomProducts(updated)
        showToast("تم حفظ صورة $name")
    }

    fun deleteCustomProduct(name: String, categoryKey: String) = viewModelScope.launch {
        val updated = uiState.value.settings.customProducts.filterNot { it.name == name && it.categoryKey == categoryKey }
        prefs.updateCustomProducts(updated)
    }

    fun saveSewingRates(meterCents: Long, threadCents: Long) = viewModelScope.launch {
        prefs.setSewingRates(meterCents, threadCents)
        showToast("تم تحديث تسعيرة الورشة")
    }

    fun saveAccountOpenings(personalCents: Long, sewingCents: Long) = viewModelScope.launch {
        prefs.setAccountOpenings(personalCents, sewingCents)
        showToast("تم حفظ الأرصدة الافتتاحية للحسابات")
    }

    fun applyVoiceEntry(parsed: ParsedVoiceEntry, finalTitle: String, finalAmountCents: Long, finalMode: VoiceEntryMode, finalParty: String, immediateTreasury: Boolean) = viewModelScope.launch {
        val title = finalTitle.ifBlank { parsed.title }.ifBlank { "حركة سريعة" }
        if (finalAmountCents <= 0L) {
            showToast("أدخل مبلغاً صحيحاً")
            return@launch
        }
        when (finalMode) {
            VoiceEntryMode.CASH -> addGroceryExpense(title, 1.0, "حبة", finalAmountCents, "أخرى", DateUtils.todayISO(), false, "")
            VoiceEntryMode.DEBT_OUT -> addGroceryExpense(title, 1.0, "حبة", finalAmountCents, "أخرى", DateUtils.todayISO(), true, finalParty.ifBlank { "محل / تاجر" })
            VoiceEntryMode.RECEIVABLE -> addRentRecord(title, finalParty.ifBlank { "شخص" }, finalAmountCents, true, immediateTreasury, "")
        }
        _showVoice.value = false
    }

    fun searchAll(query: String): List<SearchHit> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val state = uiState.value
        val hits = mutableListOf<SearchHit>()
        state.transactions.filter { it.name.lowercase().contains(q) || it.creditor.lowercase().contains(q) }.take(15).forEach {
            hits.add(SearchHit("عملية", it.name, "${it.dateISO} • ${privacyMoney(it.amountCents)}", MainNavTab.REPORTS))
        }
        state.creditorGroups.filter { it.creditor.lowercase().contains(q) }.take(10).forEach {
            hits.add(SearchHit("دين محل", it.creditor, "المتبقي ${privacyMoney(it.remainingCents)}", MainNavTab.DEBTS))
        }
        state.orders.filter { it.client.lowercase().contains(q) || it.item.lowercase().contains(q) }.take(10).forEach {
            hits.add(SearchHit("طلبية خياطة", "${it.client} — ${it.item}", "${it.stage} • ${privacyMoney(it.totalCents)}", MainNavTab.SEWING))
        }
        state.warranties.filter { it.deviceName.lowercase().contains(q) }.take(5).forEach {
            hits.add(SearchHit("ضمان", it.deviceName, "ينتهي ${it.expiryDateISO}", MainNavTab.TOOLS))
        }
        return hits
    }

    fun exportJsonBackup(): String {
        val s = uiState.value
        var totalPatternBytes = 0L
        val patternBackups = s.sewingPatterns.map { pattern ->
            val source = File(pattern.uri)
            require(source.isFile && source.canRead()) { "تعذر قراءة ملف الباترون: ${pattern.name}" }
            val bytes = source.readBytes()
            require(bytes.isNotEmpty() && bytes.size <= 20 * 1024 * 1024) { "حجم ملف الباترون غير صالح: ${pattern.name}" }
            totalPatternBytes += bytes.size
            require(totalPatternBytes <= 80L * 1024 * 1024) { "إجمالي ملفات الباترونات يتجاوز الحد المسموح للنسخة الاحتياطية" }
            com.example.data.backup.SewingPatternBackup(
                name = pattern.name,
                mimeType = pattern.mimeType,
                addedAt = pattern.addedAt,
                contentBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            )
        }
        return BackupManager.encodeJson(
            SandooqiBackupBundle(
                version = 10,
                exportedAt = DateUtils.todayISO(),
                settings = s.settings,
                transactions = s.transactions,
                debts = s.debts,
                obligations = s.obligations,
                facPlans = s.facPlans,
                goals = s.goals,
                seasonalBudgets = s.seasonalBudgets,
                orders = s.orders,
                sewServices = s.sewServices,
                sewProjects = s.sewProjects,
                sewMaterials = s.sewMaterials,
                measurements = s.measurements,
                marketItems = s.marketItems,
                priceChecks = s.priceChecks,
                warranties = s.warranties,
                monthRecords = s.monthRecords.values.toList(),
                budgetEnvelopeBalances = s.budgetEnvelopeBalances.map { (id, balance) -> BudgetEnvelopeBalanceEntity(id, balance) },
                budgetEnvelopeMovements = s.budgetEnvelopeMovements,
                sewingPatterns = patternBackups,
                creditorInvoices = s.creditorInvoices,
                creditorInvoiceItems = s.creditorInvoiceItems,
                sewingCustomers = s.sewingCustomers
            )
        )
    }

    fun isValidJsonBackup(raw: String): Boolean {
        val bundle = BackupManager.decodeJson(raw) ?: return false
        if (bundle.version < 4) return true
        return runCatching {
            var totalEncodedChars = 0L
            bundle.sewingPatterns.forEach { pattern ->
                require(pattern.name.isNotBlank() && pattern.contentBase64.isNotBlank())
                val encodedSize = pattern.contentBase64.length.toLong()
                require(encodedSize <= 28L * 1024 * 1024)
                totalEncodedChars += encodedSize
                require(totalEncodedChars <= 112L * 1024 * 1024)
            }
            true
        }.getOrDefault(false)
    }

    fun importJsonBackup(raw: String, importSettings: Boolean = false) = viewModelScope.launch {
        val bundle = BackupManager.decodeJson(raw)
        if (bundle == null) {
            showToast("ملف النسخة الاحتياطية غير صالح")
            return@launch
        }

        var previousSettings: SandooqiSettings? = null
        val appFiles = getApplication<Application>().filesDir
        val livePatternDir = File(appFiles, "sewing_patterns")
        var stagedPatternDir: File? = null
        var previousPatternDir: File? = null
        var installedPatternDir: File? = null
        var databaseImportCommitted = false
        try {
            if (importSettings) {
                previousSettings = prefs.settingsFlow.first()
            }

            // Keep a recoverable copy of the current data before replacing anything.
            // If the safety copy cannot be written, abort the import before touching the database.
            val safetyDir = File(getApplication<Application>().filesDir, "safety_backups")
            if (!safetyDir.exists() && !safetyDir.mkdirs()) {
                throw IllegalStateException("تعذر إنشاء مجلد نسخة الحماية")
            }
            val safetyFile = File(safetyDir, "pre_import_${System.currentTimeMillis()}.json")
            withContext(Dispatchers.IO) {
                safetyFile.writeText(exportJsonBackup(), Charsets.UTF_8)
            }

            // Older backups did not contain portable pattern files; keep the current archive.
            val replacePatterns = bundle.version >= 4
            val importedPatterns = if (replacePatterns) withContext(Dispatchers.IO) {
                val stage = File(appFiles, "sewing_patterns_import_${System.currentTimeMillis()}")
                check(stage.mkdirs()) { "تعذر تجهيز ملفات الباترونات" }
                stagedPatternDir = stage
                var totalBytes = 0L
                bundle.sewingPatterns.mapIndexed { index, pattern ->
                    require(pattern.name.isNotBlank())
                    val bytes = Base64.decode(pattern.contentBase64, Base64.DEFAULT)
                    require(bytes.isNotEmpty() && bytes.size <= 20 * 1024 * 1024)
                    totalBytes += bytes.size
                    require(totalBytes <= 80L * 1024 * 1024)
                    val fileName = "pattern_${index + 1}_${System.currentTimeMillis()}.pdf"
                    val target = File(stage, fileName)
                    target.writeBytes(bytes)
                    check(target.length() == bytes.size.toLong())
                    SewingPatternEntity(
                        name = pattern.name,
                        uri = File(livePatternDir, fileName).absolutePath,
                        mimeType = pattern.mimeType.ifBlank { "application/pdf" },
                        addedAt = pattern.addedAt
                    )
                }
            } else emptyList()

            if (replacePatterns) withContext(Dispatchers.IO) {
                if (livePatternDir.exists()) {
                    val oldDir = File(appFiles, "sewing_patterns_previous_${System.currentTimeMillis()}")
                    check(livePatternDir.renameTo(oldDir)) { "تعذر حفظ ملفات الباترونات الحالية" }
                    previousPatternDir = oldDir
                }
                val stage = stagedPatternDir ?: error("مجلد الباترونات المؤقت غير موجود")
                if (!stage.renameTo(livePatternDir)) {
                    previousPatternDir?.renameTo(livePatternDir)
                    previousPatternDir = null
                    error("تعذر تثبيت ملفات الباترونات المستوردة")
                }
                stagedPatternDir = null
                installedPatternDir = livePatternDir
            }

            safetyDir.listFiles()
                ?.filter { it.isFile && it.name.startsWith("pre_import_") }
                ?.sortedByDescending { it.lastModified() }
                ?.drop(5)
                ?.forEach { it.delete() }

            db.withTransaction {
                txDao.clearAll(); txDao.insertAll(bundle.transactions)
                debtDao.clearAll(); debtDao.insertAll(bundle.debts)
                oblDao.clearAll(); oblDao.insertAll(bundle.obligations)
                facDao.clearAll(); facDao.insertAll(bundle.facPlans)
                goalDao.clearAll(); goalDao.insertAll(bundle.goals)
                seasonDao.clearAll(); seasonDao.insertAll(bundle.seasonalBudgets)
                orderDao.clearAll(); orderDao.insertAll(bundle.orders)
                sewServiceDao.clearAll(); sewServiceDao.insertAll(bundle.sewServices)
                sewProjectDao.clearAll(); sewProjectDao.insertAll(bundle.sewProjects)
                materialDao.clearAll(); materialDao.insertAll(bundle.sewMaterials)
                measDao.clearAll(); measDao.insertAll(bundle.measurements)
                marketDao.clearAll(); marketDao.insertAll(bundle.marketItems)
                marketDao.assignUndatedItemsToDate(DateUtils.todayISO())
                priceDao.clearAll(); priceDao.insertAll(bundle.priceChecks)
                warrantyDao.clearAll(); warrantyDao.insertAll(bundle.warranties)
                monthDao.clearAll(); monthDao.insertAll(bundle.monthRecords)
                // Invoice rows are replaced atomically with the rest of the imported data.
                creditorInvoiceItemDao.clearAll()
                creditorInvoiceDao.clearAll()
                if (bundle.version >= 5) {
                    creditorInvoiceDao.insertAll(bundle.creditorInvoices)
                    creditorInvoiceItemDao.insertAll(bundle.creditorInvoiceItems)
                }
                // Version 2 backups predate budget-envelope persistence. Preserve current
                // envelope balances/history when importing those older files.
                if (bundle.version >= 3) {
                    budgetEnvelopeDao.clearAllBalances(); budgetEnvelopeDao.insertAllBalances(bundle.budgetEnvelopeBalances)
                    budgetEnvelopeDao.clearAllMovements(); budgetEnvelopeDao.insertAllMovements(bundle.budgetEnvelopeMovements)
                }
                if (bundle.version >= 9) {
                    sewingCustomerDao.clearAll()
                    sewingCustomerDao.insertAll(bundle.sewingCustomers)
                }
                if (replacePatterns) {
                    sewingPatternDao.clearAll()
                    importedPatterns.forEach { sewingPatternDao.insert(it) }
                }

                // Keep settings opt-in, and include them in the guarded restore operation.
                if (importSettings) prefs.applySettings(bundle.settings)
            }
            databaseImportCommitted = true

            withContext(NonCancellable + Dispatchers.IO) {
                previousPatternDir?.deleteRecursively()
                stagedPatternDir?.deleteRecursively()
            }
            previousPatternDir = null
            installedPatternDir = null
            stagedPatternDir = null
            showToast("تمت الاستعادة بنجاح، وحُفظت نسخة حماية من البيانات السابقة داخل التطبيق")
        } catch (cancelled: CancellationException) {
            if (!databaseImportCommitted) {
                withContext(NonCancellable + Dispatchers.IO) {
                    stagedPatternDir?.deleteRecursively()
                    if (installedPatternDir != null) livePatternDir.deleteRecursively()
                    previousPatternDir?.let { previous ->
                        if (livePatternDir.exists()) livePatternDir.deleteRecursively()
                        previous.renameTo(livePatternDir)
                    }
                }
                previousSettings?.let { old ->
                    withContext(NonCancellable) { runCatching { prefs.applySettings(old) } }
                }
            }
            throw cancelled
        } catch (_: Exception) {
            // If the database transaction failed, restore only files moved by this import.
            if (!databaseImportCommitted) {
                withContext(NonCancellable + Dispatchers.IO) {
                    stagedPatternDir?.deleteRecursively()
                    if (installedPatternDir != null) livePatternDir.deleteRecursively()
                    previousPatternDir?.let { previous ->
                        if (livePatternDir.exists()) livePatternDir.deleteRecursively()
                        previous.renameTo(livePatternDir)
                    }
                }
                previousSettings?.let { old ->
                    withContext(NonCancellable) { runCatching { prefs.applySettings(old) } }
                }
            }
            showToast("تعذر استيراد النسخة الاحتياطية؛ لم يتم اعتماد التغييرات")
        }
    }

    fun selectiveReset(
        resetSalary: Boolean,
        resetFamilyMonth: Boolean,
        resetSewingAccount: Boolean,
        resetHomeDebts: Boolean,
        resetSewDebts: Boolean
    ) = viewModelScope.launch {
        val ym = DateUtils.currentYM()
        val error = db.withTransaction {
            val transactions = txDao.getAll()
            if (resetFamilyMonth) {
                val familyMonth = transactions.filter { it.accountId == "family" && it.ym == ym }
                val hasLinkedFinancialState = familyMonth.any {
                    it.homeDebtId != null || it.isCreditPurchase ||
                        it.category == "debt_payment" || it.category == "bill" ||
                        it.name.startsWith("التزام شهري:") ||
                        it.name.startsWith("تسديد كراء") || it.name.startsWith("تحصيل كراء")
                }
                if (hasLinkedFinancialState) {
                    return@withTransaction "تعذر تصفير حركات العائلة لهذا الشهر: توجد دفعات مرتبطة بديون أو التزامات أو كراء؛ احتفظ بتطابق السجلات"
                }
            }
            if (resetSewingAccount) {
                val sewingTransactions = transactions.filter {
                    it.accountId == "sewing" || it.transferFromAccountId == "sewing" || it.transferToAccountId == "sewing"
                }
                val hasLinkedFinancialState = sewingTransactions.any {
                    it.orderId != null || it.sewServiceId != null || it.sewProjectId != null ||
                        it.name.startsWith("تحصيل دفعة دين") || it.name.startsWith("تسديد دفعة دين")
                }
                if (hasLinkedFinancialState) {
                    return@withTransaction "تعذر تصفير حساب الخياطة: توجد دفعات مرتبطة بطلبيات أو خدمات أو مشاريع أو ديون؛ احتفظ بتطابق السجلات"
                }
            }
            if (resetSewDebts && debtDao.getAll().any { it.orderId != null }) {
                return@withTransaction "تعذر تصفير ديون الخياطة: توجد ديون تسليم مرتبطة بطلبيات؛ احتفظ بتطابق الدين ورصيد الطلبية"
            }
            // Complete every safety check before the first write. A normal return from
            // Room.withTransaction commits, so returning an error after a reset write
            // would otherwise leave a partially applied selective reset.
            if (resetHomeDebts) {
                val invoiceDebtIds = creditorInvoiceItemDao.getAll().map { it.debtId }.toSet()
                val hasInvoicePayments = transactions.any {
                    it.homeDebtId != null && it.homeDebtId in invoiceDebtIds
                }
                if (hasInvoicePayments) {
                    return@withTransaction "تعذر تصفير ديون المحلات: توجد تسديدات مرتبطة بفواتير؛ احتفظ بتطابق سجل الدفعات والفواتير"
                }
            }
            if (resetSalary) {
                val existing = monthDao.getByYm(ym) ?: MonthRecordEntity(ym = ym)
                monthDao.upsert(existing.copy(salary1Cents = 0L, salary2Cents = 0L))
            }
            if (resetFamilyMonth) txDao.clearFamilyMonth(ym)
            if (resetSewingAccount) txDao.clearSewingAccount()
            if (resetHomeDebts) {
                debtDao.clearHomeAndBillDebts()
                creditorInvoiceItemDao.clearAll()
                creditorInvoiceDao.clearAll()
            }
            if (resetSewDebts) debtDao.clearSewingDebts()
            null
        }
        if (error != null) showToast(error) else showToast("تم تصفير الأقسام المحددة بنجاح")
    }

    fun resetAllData() = viewModelScope.launch {
        db.withTransaction {
            txDao.clearAll()
            debtDao.clearAll()
            creditorInvoiceItemDao.clearAll()
            creditorInvoiceDao.clearAll()
            oblDao.clearAll()
            facDao.clearAll()
            goalDao.clearAll()
            seasonDao.clearAll()
            orderDao.clearAll()
            sewServiceDao.clearAll()
            sewProjectDao.clearAll()
            materialDao.clearAll()
            measDao.clearAll()
            sewingPatternDao.clearAll()
            marketDao.clearAll()
            priceDao.clearAll()
            warrantyDao.clearAll()
            monthDao.clearAll()
            budgetEnvelopeDao.clearAllBalances()
            budgetEnvelopeDao.clearAllMovements()
            monthDao.upsert(MonthRecordEntity(ym = DateUtils.currentYM(), salary1Cents = 0L, salary2Cents = 0L))
            goalDao.insert(SavingsGoalEntity(name = "حصّالة الطوارئ والعيد", targetCents = 50_000_00L))
        }

        // Pattern files live outside Room, so remove their private archive after
        // the database transaction has safely cleared the corresponding records.
        val patternsDeleted = withContext(kotlinx.coroutines.Dispatchers.IO) {
            val patternsDir = File(getApplication<Application>().filesDir, "sewing_patterns")
            !patternsDir.exists() || patternsDir.deleteRecursively()
        }
        if (patternsDeleted) {
            showToast("تم تصفير جميع البيانات")
        } else {
            showToast("تم تصفير البيانات، لكن تعذر حذف بعض ملفات الباترونات")
        }
    }

    private fun accountTitle(id: String) = when (id) {
        "personal" -> "الحساب الرئيسي"
        "sewing" -> "حساب الخياطة"
        else -> "الحساب الرئيسي"
    }

    private data class CorePart(
        val settings: SandooqiSettings,
        val txs: List<TransactionEntity>,
        val debts: List<CreditorDebtEntity>,
        val obls: List<ObligationEntity>,
        val facs: List<FacPlanEntity>
    )

    private data class SavingsSewPart(
        val goals: List<SavingsGoalEntity>,
        val seasons: List<SeasonalBudgetEntity>,
        val orders: List<TailoringOrderEntity>,
        val mats: List<SewMaterialEntity>,
        val meas: List<CustomerMeasurementEntity>,
        val patterns: List<SewingPatternEntity> = emptyList(),
        val customers: List<SewingCustomerEntity> = emptyList()
    )

    private data class ExtrasPart(
        val market: List<MarketItemEntity>,
        val prices: List<PriceCheckEntity>,
        val warranties: List<WarrantyEntity>,
        val months: Map<String, MonthRecordEntity>,
        val services: List<SewServiceEntity>,
        val projects: List<SewProjectEntity>
    )

    private data class DialogFlags(
        val voice: Boolean,
        val search: Boolean,
        val monthClose: Boolean,
        val quickAdd: Boolean
    )

    private data class InvoicePart(
        val invoices: List<CreditorInvoiceEntity>,
        val items: List<CreditorInvoiceItemEntity>
    )

    private data class UiControlsPart(
        val tab: MainNavTab,
        val reportYm: String,
        val unlocked: Boolean,
        val toast: String?,
        val showVoice: Boolean,
        val showSearch: Boolean,
        val showMonthClose: Boolean,
        val showQuickAdd: Boolean
    )
}
