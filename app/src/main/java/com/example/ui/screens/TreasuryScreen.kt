package com.example.ui.screens

import com.example.ui.components.SectionPdfExportButton
import com.example.ui.components.FinanceAreaSwitcher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AccountCashSummary
import com.example.domain.DateUtils
import com.example.domain.LedgerCalculator
import com.example.domain.MoneyFormat
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MoneyText
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.SandooqiCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel

@Composable
fun TreasuryScreen(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    val report = state.currentReport
    val privacy = state.settings.privacyMode
    val familyHistory = (state.monthRecords.keys + state.transactions.filter { it.accountId == "family" }.map { it.ym })
        .distinct().filter { it < state.currentYM }.sortedDescending().take(8).map { month ->
            month to LedgerCalculator.computeMonthlyReport(month, state.transactions, state.monthRecords, state.settings).family.balanceCents
        }

    var s1Text by remember(report.ym, report.salary1Cents) {
        mutableStateOf(if (report.salary1Cents > 0L) MoneyFormat.formatNumberOnly(report.salary1Cents) else "")
    }
    var s2Text by remember(report.ym, report.salary2Cents) {
        mutableStateOf(if (report.salary2Cents > 0L) MoneyFormat.formatNumberOnly(report.salary2Cents) else "")
    }

    var fromAcc by remember { mutableStateOf("family") }
    var toAcc by remember { mutableStateOf("personal") }
    var transferAmt by remember { mutableStateOf("") }
    var transferNote by remember { mutableStateOf("") }

    var manualAcc by remember { mutableStateOf("family") }
    var manualType by remember { mutableStateOf("in") }
    var manualName by remember { mutableStateOf("") }
    var manualAmt by remember { mutableStateOf("") }

    var historyFilter by remember { mutableStateOf("all") }
    var historySearch by remember { mutableStateOf("") }

    val filteredHistory = remember(state.transactions, historyFilter, historySearch, state.currentYM) {
        val query = historySearch.trim().lowercase()
        state.transactions.filter { tx ->
            tx.ym == state.currentYM &&
                (historyFilter == "all" || tx.accountId == historyFilter) &&
                (query.isEmpty() || tx.name.lowercase().contains(query) ||
                    tx.category.lowercase().contains(query) ||
                    tx.expenseCategory.lowercase().contains(query) ||
                    tx.creditor.lowercase().contains(query))
        }.take(30)
    }

    // Read-only category summary: excludes internal transfers and debt repayments
    // so those movements are not presented as ordinary spending.
    val expenseSummary = remember(state.transactions, state.currentYM, historyFilter) {
        state.transactions.asSequence()
            .filter { tx ->
                tx.ym == state.currentYM &&
                    (historyFilter == "all" || tx.accountId == historyFilter) &&
                    !LedgerCalculator.isInternalTransfer(tx) &&
                    tx.category != "debt_payment" &&
                    (tx.isCreditPurchase || tx.type == "out")
            }
            .groupBy { tx ->
                tx.expenseCategory.trim().ifBlank {
                    tx.category.trim().takeIf { it != "debt_payment" }.orEmpty().ifBlank { "غير مصنف" }
                }
            }
            .map { (category, entries) -> category to entries.sumOf { it.amountCents } }
            .sortedByDescending { it.second }
    }
    val totalExpenseSummaryCents = expenseSummary.sumOf { it.second }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 136.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            FinanceAreaSwitcher(
                selectedBudget = false,
                onSelectTreasury = { viewModel.selectTab(com.example.ui.viewmodel.MainNavTab.TREASURY) },
                onSelectBudget = { viewModel.selectTab(com.example.ui.viewmodel.MainNavTab.BUDGET) },
                language = state.settings.language
            )
        }
        item {
            TreasuryOverviewHero(
                totalBalance = report.combinedBalanceCents,
                totalIncome = report.combinedIncomeCents,
                netFlow = report.combinedNetFlowCents,
                privacy = privacy
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionPdfExportButton(
                    title = "الخزينة والحسابات",
                    fileName = "Hisabati_Treasury_${state.currentYM}.pdf",
                    details = buildList {
                        add("الفترة: ${DateUtils.formatYM(state.currentYM)}")
                        listOf(report.family, report.personal, report.sewing).forEach { account ->
                            add("")
                            add(account.title)
                            add("الرصيد الافتتاحي: ${MoneyFormat.formatDzd(account.openingCents, false)}")
                            add("المداخيل الخارجية: ${MoneyFormat.formatDzd(account.externalIncomeCents, false)}")
                            add("المصروف النقدي: ${MoneyFormat.formatDzd(account.cashOutCents, false)}")
                            add("التحويلات الواردة: ${MoneyFormat.formatDzd(account.transferInCents, false)}")
                            add("التحويلات الصادرة: ${MoneyFormat.formatDzd(account.transferOutCents, false)}")
                            add("المصروف المسجل: ${MoneyFormat.formatDzd(account.recordedExpenseCents, false)}")
                            add("الرصيد النهائي: ${MoneyFormat.formatDzd(account.balanceCents, false)}")
                        }
                        add("")
                        add("ملخص الحسابات")
                        add("الرصيد الإجمالي: ${MoneyFormat.formatDzd(report.combinedBalanceCents, false)}")
                        add("إجمالي المداخيل: ${MoneyFormat.formatDzd(report.combinedIncomeCents, false)}")
                        add("إجمالي المصروف النقدي: ${MoneyFormat.formatDzd(report.combinedOutCashCents, false)}")
                        add("صافي التدفق: ${MoneyFormat.formatDzd(report.combinedNetFlowCents, false)}")
                        add("")
                        add("سجل الحركات")
                        state.transactions.filter { it.ym == state.currentYM }.sortedBy { it.dateISO }.forEach { tx ->
                            add("${tx.dateISO} | ${tx.name} | ${tx.accountId} | ${tx.category} | ${tx.type} | ${MoneyFormat.formatDzd(tx.amountCents, false)} | ${tx.note}")
                        }
                    },
                    iconOnly = true
                )
                com.example.ui.components.FintechScreenHeader(
                    title = "الخزينة والحسابات",
                    subtitle = "الأرصدة والتحويلات والحركات المالية",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        // 3 Account Cards matching screenshot
        item {
            AccountBalanceCard(
                summary = report.family,
                privacyMode = privacy,
                testTag = "card_account_family",
                accentColor = IncomeGreen,
                accountIcon = Icons.Rounded.HomeWork
            )
        }
        item {
            val reservedBudgetCents = state.budgetEnvelopeBalances.values.sumOf { it.coerceAtLeast(0L) }
            val spentFromBudgetThisMonthCents = state.budgetEnvelopeMovements
                .filter { it.kind == "purchase" && it.dateISO.startsWith(state.currentYM) }
                .sumOf { it.amountCents }
            BudgetReserveSummaryCard(
                familyBalanceCents = report.family.balanceCents,
                reservedCents = reservedBudgetCents,
                spentThisMonthCents = spentFromBudgetThisMonthCents,
                privacy = privacy
            )
        }
        item {
            AccountBalanceCard(
                summary = report.personal,
                privacyMode = privacy,
                testTag = "card_account_personal",
                accentColor = ElectricBlue,
                accountIcon = Icons.Rounded.Person
            )
        }
        item {
            AccountBalanceCard(
                summary = report.sewing,
                privacyMode = privacy,
                testTag = "card_account_sewing",
                accentColor = GoldAccent,
                accountIcon = Icons.Rounded.ContentCut
            )
        }

        // Detailed family balance audit belongs with treasury account details, not the home dashboard.
        item {
            FamilyBalanceAuditCard(
                summary = report.family,
                history = familyHistory,
                privacy = privacy
            )
        }

        item {
            ExpenseCategorySummaryCard(
                categories = expenseSummary,
                totalCents = totalExpenseSummaryCents,
                privacy = privacy
            )
        }

        // Salaries & Close Month Card (matching screenshot Card 4)
        item {
            RoyalGlassCard(modifier = Modifier.testTag("card_salaries_close_month")) {
                Text(
                    text = "رواتب ${DateUtils.formatYM(state.currentYM)} وإغلاق الشهر",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "الرصيد المرحّل للشهر الحالي: ${MoneyFormat.formatDzd(report.family.openingCents, privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (report.hasOpenAutoCarryover) {
                    Text(
                        text = "تم احتساب ترحيل تلقائي من الشهر السابق المفتوح.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { viewModel.setMonthCloseDialog(true) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_close_month_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EventAvailable,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "إغلاق الشهر وترحيل الفائض",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = s1Text,
                        onValueChange = { s1Text = it },
                        label = { Text("الراتب الأول (دج)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("salary_1_input")
                    )
                    OutlinedTextField(
                        value = s2Text,
                        onValueChange = { s2Text = it },
                        label = { Text("الراتب الثاني (دج)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("salary_2_input")
                    )
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val c1 = MoneyFormat.parseToCents(s1Text) ?: 0L
                        val c2 = MoneyFormat.parseToCents(s2Text) ?: 0L
                        viewModel.saveSalaries(state.currentYM, c1, c2)
                    },
                    modifier = Modifier
                        .widthIn(min = 180.dp, max = 280.dp)
                        .align(Alignment.CenterHorizontally)
                        .heightIn(min = 48.dp)
                        .testTag("save_salaries_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("حفظ رواتب الشهر")
                }
            }
        }

        // Smart Salary Allocator
        item {
            val totalSal = report.salary1Cents + report.salary2Cents
            RoyalGlassCard {
                SectionHeader(
                    title = "التوزيع الذكي للرواتب",
                    subtitle = if (totalSal > 0L) "إجمالي الرواتب: ${MoneyFormat.formatDzd(totalSal, privacy)}" else "أدخل الرواتب لتفعيل التوزيع السريع",
                    icon = Icons.Rounded.PieChart,
                    subtitleModifier = if (privacy) Modifier.blur(7.dp) else Modifier
                )
                Spacer(Modifier.height(10.dp))
                if (totalSal > 0L) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AllocationPresetButton(
                            label = "60/20/20",
                            sub = "عائلي/شخصي/ادخار",
                            modifier = Modifier.width(148.dp)
                        ) {
                            val personalPart = (totalSal * 20L) / 100L
                            val goal = state.goals.firstOrNull()
                            viewModel.transferBetweenAccounts("family", "personal", personalPart, "توزيع راتب 60/20/20")
                            if (goal != null) {
                                viewModel.depositToGoal(goal, (totalSal * 20L) / 100L, "family")
                            }
                        }
                        AllocationPresetButton(
                            label = "50/30/20",
                            sub = "مرن ومتوازن",
                            modifier = Modifier.width(148.dp)
                        ) {
                            val personalPart = (totalSal * 30L) / 100L
                            val goal = state.goals.firstOrNull()
                            viewModel.transferBetweenAccounts("family", "personal", personalPart, "توزيع راتب 50/30/20")
                            if (goal != null) {
                                viewModel.depositToGoal(goal, (totalSal * 20L) / 100L, "family")
                            }
                        }
                        AllocationPresetButton(
                            label = "70/15/15",
                            sub = "أولوية البيت",
                            modifier = Modifier.width(148.dp)
                        ) {
                            val personalPart = (totalSal * 15L) / 100L
                            val goal = state.goals.firstOrNull()
                            viewModel.transferBetweenAccounts("family", "personal", personalPart, "توزيع راتب 70/15/15")
                            if (goal != null) {
                                viewModel.depositToGoal(goal, (totalSal * 15L) / 100L, "family")
                            }
                        }
                    }
                }
            }
        }

        // Internal Transfer Card
        item {
            RoyalGlassCard {
                SectionHeader(
                    title = "تحويل بين الحسابات",
                    subtitle = "تحويل متوازن لا يغيّر صافي الثروة",
                    icon = Icons.Rounded.SwapHoriz
                )
                Spacer(Modifier.height(10.dp))
                Text("من حساب:", style = MaterialTheme.typography.labelMedium)
                AccountChoiceRow(selected = fromAcc, onSelect = { fromAcc = it })
                Spacer(Modifier.height(6.dp))
                Text("إلى حساب:", style = MaterialTheme.typography.labelMedium)
                AccountChoiceRow(selected = toAcc, onSelect = { toAcc = it })
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = transferAmt,
                        onValueChange = { transferAmt = it },
                        label = { Text("المبلغ (دج)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("transfer_amount_input")
                    )
                    OutlinedTextField(
                        value = transferNote,
                        onValueChange = { transferNote = it },
                        label = { Text("ملاحظة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val cents = MoneyFormat.parseToCents(transferAmt) ?: 0L
                        viewModel.transferBetweenAccounts(fromAcc, toAcc, cents, transferNote) { success ->
                            if (success) {
                                transferAmt = ""
                                transferNote = ""
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("execute_transfer_button")
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("تنفيذ التحويل")
                }
            }
        }

        // External Income / Expense Card
        item {
            SandooqiCard {
                SectionHeader(
                    title = "تسجيل مدخول أو مصروف مباشر",
                    subtitle = "إضافة حركة مباشرة لأي حساب",
                    icon = Icons.Rounded.AddCard
                )
                Spacer(Modifier.height(10.dp))
                AccountChoiceRow(selected = manualAcc, onSelect = { manualAcc = it })
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = manualType == "in",
                        onClick = { manualType = "in" },
                        label = {
                            Text(
                                "مدخول (+)",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        border = if (manualType == "in") {
                            BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                            )
                        } else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    )
                    FilterChip(
                        selected = manualType == "out",
                        onClick = { manualType = "out" },
                        label = {
                            Text(
                                "مصروف (-)",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        border = if (manualType == "out") {
                            BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                            )
                        } else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = manualName,
                        onValueChange = { manualName = it },
                        label = { Text("البيان") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = manualAmt,
                        onValueChange = { manualAmt = it },
                        label = { Text("المبلغ (دج)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = {
                        val cents = MoneyFormat.parseToCents(manualAmt) ?: 0L
                        viewModel.addManualTransaction(manualAcc, manualType, manualName, cents) { success ->
                            if (success) {
                                manualName = ""
                                manualAmt = ""
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("add_manual_tx_button")
                ) {
                    Text("تسجيل الحركة في الخزينة")
                }
            }
        }

        // Treasury History Header + Filter Chips
        item {
            SectionHeader(
                title = "سجل حركات الخزينة",
                subtitle = DateUtils.formatYM(state.currentYM),
                icon = Icons.Rounded.History
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = historySearch,
                onValueChange = { historySearch = it },
                label = { Text("بحث في الحركات والبيانات...") },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                trailingIcon = {
                    if (historySearch.isNotEmpty()) {
                        IconButton(onClick = { historySearch = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("treasury_history_search")
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("all" to "الكل", "family" to "العائلي", "personal" to "الشخصي", "sewing" to "الخياطة").forEach { (id, label) ->
                    FilterChip(
                        selected = historyFilter == id,
                        onClick = { historyFilter = id },
                        label = {
                            Text(
                                label,
                                maxLines = 1,
                                fontWeight = if (historyFilter == id) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (historyFilter == id) MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.68f)
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.heightIn(min = 40.dp)
                    )
                }
            }
        }

        if (filteredHistory.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "لا توجد حركات مسجلة في هذا الفلتر",
                    description = "يمكنك تسجيل مدخول، مصروف أو تحويل بين الحسابات من الأعلى.",
                    icon = Icons.Rounded.AccountBalanceWallet
                )
            }
        } else {
            items(filteredHistory, key = { it.id }) { tx ->
                val isTransfer = LedgerCalculator.isInternalTransfer(tx)
                val isCredit = tx.isCreditPurchase
                val isIn = tx.type == "in" || (isTransfer && LedgerCalculator.transferDirectionFor(tx, tx.accountId) == "in")
                val amtColor = when {
                    isTransfer -> MaterialTheme.colorScheme.primary
                    isCredit -> GoldAccent
                    isIn -> IncomeGreen
                    else -> ExpenseRed
                }
                val prefix = if (isIn) "+" else "-"
                SandooqiCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val movementColor = when {
                                isTransfer -> MaterialTheme.colorScheme.primary
                                isCredit -> GoldAccent
                                isIn -> IncomeGreen
                                else -> ExpenseRed
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = movementColor.copy(alpha = 0.13f),
                                border = BorderStroke(1.dp, movementColor.copy(alpha = 0.22f))
                            ) {
                                Icon(
                                    imageVector = when {
                                        isTransfer -> Icons.Rounded.SwapHoriz
                                        isCredit -> Icons.Rounded.CreditCard
                                        isIn -> Icons.Rounded.ArrowDownward
                                        else -> Icons.Rounded.ArrowUpward
                                    },
                                    contentDescription = null,
                                    tint = movementColor,
                                    modifier = Modifier.padding(10.dp).size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    tx.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${tx.dateISO} • ${accountLabel(tx.accountId)}" + if (isCredit) " • دين" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "$prefix${MoneyFormat.formatDzd(tx.amountCents, privacy)}",
                                color = amtColor,
                                modifier = Modifier.widthIn(max = 116.dp).then(if (privacy) Modifier.blur(7.dp) else Modifier),
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp, fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(onClick = { viewModel.deleteTransaction(tx) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "حذف العملية",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountBalanceCard(
    summary: AccountCashSummary,
    privacyMode: Boolean,
    testTag: String,
    accentColor: androidx.compose.ui.graphics.Color,
    accountIcon: androidx.compose.ui.graphics.vector.ImageVector
) {
    val isNegative = summary.balanceCents < 0L
    val balanceText = MoneyFormat.formatDzd(summary.balanceCents, privacyMode)
    val balanceFontSize = when {
        balanceText.length > 17 -> 18.sp
        balanceText.length > 14 -> 20.sp
        balanceText.length > 11 -> 23.sp
        else -> 27.sp
    }
    Surface(
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = accentColor.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = accountIcon,
                            contentDescription = summary.title,
                            tint = accentColor,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        summary.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(accountIcon, contentDescription = null, tint = accentColor, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "حساب مالي مستقل",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Text(
                text = balanceText,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = balanceFontSize,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = com.example.ui.theme.AlexandriaDisplayFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                color = if (isNegative) ExpenseRed else accentColor,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().then(if (privacyMode) Modifier.blur(7.dp) else Modifier)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(13.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("دخل", color = IncomeGreen, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(
                            MoneyFormat.formatDzd(summary.totalInDisplayCents, privacyMode),
                            modifier = if (privacyMode) Modifier.blur(7.dp) else Modifier,
                            color = IncomeGreen,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 11.sp, lineHeight = 13.sp, fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 2,
                            softWrap = true
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(13.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("خروج", color = ExpenseRed, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(
                            MoneyFormat.formatDzd(summary.totalOutDisplayCents, privacyMode),
                            modifier = if (privacyMode) Modifier.blur(7.dp) else Modifier,
                            color = ExpenseRed,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 11.sp, lineHeight = 13.sp, fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 2,
                            softWrap = true
                        )
                    }
                }

            }
        }
    }
}

@Composable
private fun BudgetReserveSummaryCard(
    familyBalanceCents: Long,
    reservedCents: Long,
    spentThisMonthCents: Long,
    privacy: Boolean
) {
    val availableCents = familyBalanceCents - reservedCents
    SandooqiCard(modifier = Modifier.fillMaxWidth().testTag("family_budget_reserve_summary")) {
        SectionHeader(
            title = "مخصصات الميزانية العائلية",
            subtitle = "الأموال المحجوزة والمصروف منها والمتاح في الحساب",
            icon = Icons.Rounded.PieChart
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BudgetReserveMetric(
                    title = "المخصص حالياً",
                    amount = reservedCents,
                    privacy = privacy,
                    accent = GoldAccent,
                    modifier = Modifier.weight(1f)
                )
                BudgetReserveMetric(
                    title = "المصروف هذا الشهر",
                    amount = spentThisMonthCents,
                    privacy = privacy,
                    accent = ExpenseRed,
                    modifier = Modifier.weight(1f)
                )
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "المتاح خارج المخصصات",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        MoneyFormat.formatDzd(availableCents, privacy), modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (availableCents >= 0L) IncomeGreen else ExpenseRed,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetReserveMetric(
    title: String,
    amount: Long,
    privacy: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
            Text(
                MoneyFormat.formatDzd(amount, privacy), modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                color = accent,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                softWrap = true,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun FamilyBalanceAuditCard(
    summary: AccountCashSummary,
    history: List<Pair<String, Long>>,
    privacy: Boolean
) {
    SandooqiCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(
            title = "كشف تكوين الرصيد العائلي",
            subtitle = "تفصيل مصادر الرصيد والحركات المؤثرة فيه",
            icon = Icons.Rounded.AccountBalance
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("الرصيد العائلي الحالي", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text(
                    MoneyFormat.formatDzd(summary.balanceCents, privacy), modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        val rows = listOf(
            "الرصيد الافتتاحي" to summary.openingCents,
            "المداخيل الخارجية" to summary.externalIncomeCents,
            "التحويلات الواردة" to summary.transferInCents,
            "المصروف النقدي" to -summary.cashOutCents,
            "التحويلات الصادرة" to -summary.transferOutCents,
            "المصروف المسجل" to -summary.recordedExpenseCents
        )
        rows.forEachIndexed { index, (label, amount) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    MoneyFormat.formatDzd(kotlin.math.abs(amount), privacy).let { if (amount < 0L) "−$it" else it }, modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = if (amount < 0L) ExpenseRed else IncomeGreen
                )
            }
            if (index != rows.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.20f))
        }
        if (history.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("تطور الرصيد في الأشهر السابقة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            history.forEach { (month, balance) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(DateUtils.formatYM(month), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        MoneyFormat.formatDzd(balance, privacy), modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun AllocationPresetButton(
    label: String,
    sub: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 6.dp),
        modifier = modifier.heightIn(min = 56.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            Text(sub, fontSize = 10.sp, maxLines = 2, softWrap = true)
        }
    }
}

@Composable
private fun AccountChoiceRow(
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("family" to "العائلي", "personal" to "الشخصي", "sewing" to "الخياطة").forEach { (id, label) ->
            FilterChip(
                selected = selected == id,
                onClick = { onSelect(id) },
                label = {
                    Text(
                        label,
                        maxLines = 1,
                        fontWeight = if (selected == id) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                border = if (selected == id) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.78f))
                } else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
            )
        }
    }
}

private fun accountLabel(id: String): String = when (id) {
    "personal" -> "الشخصي"
    "sewing" -> "الخياطة"
    else -> "العائلي"
}

@Composable
private fun TreasuryOverviewHero(
    totalBalance: Long,
    totalIncome: Long,
    netFlow: Long,
    privacy: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.primary,
        shadowElevation = 12.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary,
                            MaterialTheme.colorScheme.secondary
                        )
                    )
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "إجمالي الرصيد",
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        MoneyFormat.formatDzd(totalBalance, privacy),
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        modifier = if (privacy) Modifier.blur(7.dp) else Modifier
                    )
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
                ) {
                    Icon(
                        Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(14.dp).size(30.dp)
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TreasuryHeroMetric(
                    title = "مداخيل الشهر",
                    amount = totalIncome,
                    privacy = privacy,
                    icon = Icons.Rounded.TrendingUp,
                    modifier = Modifier.weight(1f)
                )
                TreasuryHeroMetric(
                    title = "صافي الحركة",
                    amount = netFlow,
                    privacy = privacy,
                    icon = Icons.Rounded.AutoGraph,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TreasuryHeroMetric(
    title: String,
    amount: Long,
    privacy: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(
                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
                RoundedCornerShape(16.dp)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(17.dp))
            Text(title, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f), style = MaterialTheme.typography.labelMedium)
        }
        Text(
            MoneyFormat.formatDzd(amount, privacy),
            color = MaterialTheme.colorScheme.onPrimary,
            fontWeight = FontWeight.ExtraBold,
            style = MaterialTheme.typography.titleMedium,
            modifier = if (privacy) Modifier.blur(7.dp) else Modifier
        )
    }
}

@Composable
private fun ExpenseCategorySummaryCard(
    categories: List<Pair<String, Long>>,
    totalCents: Long,
    privacy: Boolean
) {
    SandooqiCard(modifier = Modifier.fillMaxWidth().testTag("treasury_expense_category_summary")) {
        SectionHeader(
            title = "ملخص المصروف حسب التصنيف",
            subtitle = "مصروفات الشهر الحالي دون التحويلات أو تسديد الديون المكررة",
            icon = Icons.Rounded.PieChart
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "إجمالي المصروف",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
            Text(
                MoneyFormat.formatDzd(totalCents, privacy),
                modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.ExtraBold
            )
        }
        if (categories.isEmpty()) {
            Text(
                "لا توجد مصروفات مسجلة في الشهر الحالي.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            categories.forEach { (category, amount) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        category,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        MoneyFormat.formatDzd(amount, privacy),
                        modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

