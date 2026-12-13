package com.example.ui.screens

import com.example.ui.components.SandooqiActionButton

import com.example.ui.components.SectionPdfExportButton
import com.example.ui.components.RecordActionIconButton

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.FacPlanEntity
import com.example.data.local.ObligationEntity
import com.example.domain.CatalogDefaults
import com.example.domain.CreditorGroupSummary
import com.example.domain.DateUtils
import com.example.domain.LedgerCalculator
import com.example.domain.MoneyFormat
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SandooqiCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.PhotographicScreenBanner
import com.example.ui.components.StatTile
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IncomeGreen
import com.example.data.local.CreditorDebtEntity
import com.example.data.local.TransactionEntity
import com.example.ui.viewmodel.CreditorInvoiceLineInput
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtsScreen(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    val context = LocalContext.current
    val privacy = state.settings.privacyMode
    val today = remember { DateUtils.todayISO() }
    var subTab by remember { mutableIntStateOf(0) } // 0=Shops/Rent, 1=Bills/Obligations, 2=Fac/Deductions, 3=Family
    var payingCreditor by remember { mutableStateOf<Pair<CreditorGroupSummary, Boolean>?>(null) }
    var payingRequestId by remember { mutableStateOf("") }
    var payAmountText by remember { mutableStateOf("") }
    var selectedInvoicePaymentDebt by remember { mutableStateOf<CreditorDebtEntity?>(null) }
    var expandedCreditorInvoiceId by remember { mutableStateOf<Long?>(null) }
    var editingCreditorInvoiceId by remember { mutableStateOf<Long?>(null) }
    var editInvoiceCreditor by remember { mutableStateOf("") }
    var editInvoiceDate by remember { mutableStateOf("") }
    var editInvoiceActivity by remember { mutableStateOf("") }
    var editInvoiceActivityMenuExpanded by remember { mutableStateOf(false) }
    val editInvoiceLines = remember { mutableStateListOf<InvoiceLineDraft>() }
    var invoicePaymentAmount by remember { mutableStateOf("") }
    var selectedSingleDebtPayment by remember { mutableStateOf<CreditorDebtEntity?>(null) }
    var singleDebtPaymentAmount by remember { mutableStateOf("") }
    var singleDebtPaymentDate by remember { mutableStateOf("") }
    var selectedPaymentOperation by remember { mutableStateOf<List<TransactionEntity>?>(null) }
    var previewPhotoUri by remember { mutableStateOf<String?>(null) }
    var pendingDeleteLabel by remember { mutableStateOf<String?>(null) }
    var pendingDeleteAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var editingDebt by remember { mutableStateOf<CreditorDebtEntity?>(null) }
    var editDebtCreditor by remember { mutableStateOf("") }
    var editDebtItem by remember { mutableStateOf("") }
    var editDebtAmount by remember { mutableStateOf("") }
    var editDebtDue by remember { mutableStateOf("") }
    var editDebtActivity by remember { mutableStateOf("") }
    var editDebtActivityMenuExpanded by remember { mutableStateOf(false) }


    fun requestDelete(label: String, action: () -> Unit) {
        pendingDeleteLabel = label
        pendingDeleteAction = action
    }

    // Manual Debt inputs (عليه / له)
    var debtIsReceivable by remember { mutableStateOf(false) }
    var debtIsLoan by remember { mutableStateOf(false) }
    var debtCreditor by remember { mutableStateOf("") }
    var debtItem by remember { mutableStateOf("") }
    var debtAmount by remember { mutableStateOf("") }
    var debtDue by remember { mutableStateOf("") }
    var debtActivity by remember { mutableStateOf(CatalogDefaults.defaultDebtActivities.first()) }
    var debtActivityMenuExpanded by remember { mutableStateOf(false) }
    var debtPhotoUri by remember { mutableStateOf("") }
    val manualInvoiceLines = remember { mutableStateListOf(InvoiceLineDraft()) }
    var showAddActivityDialog by remember { mutableStateOf(false) }
    var newActivityLabel by remember { mutableStateOf("") }

    val allDebtActivities = remember(state.settings.customDebtActivities) {
        (CatalogDefaults.defaultDebtActivities + state.settings.customDebtActivities).distinct()
    }

    var debtSearch by remember { mutableStateOf("") }
    var debtDirFilter by remember { mutableStateOf("all") } // "all", "out", "in"
    var debtArchiveExpanded by remember { mutableStateOf(false) }

    val debtPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            debtPhotoUri = uri.toString()
        }
    }

    // Rent inputs
    var rentExpanded by remember { mutableStateOf(false) }
    var rentFilter by remember { mutableStateOf("all") } // "all", "in", "out"
    var rentUnit by remember { mutableStateOf(CatalogDefaults.rentUnits.first()) }
    var rentParty by remember { mutableStateOf("") }
    var rentAmount by remember { mutableStateOf("") }
    var rentDue by remember { mutableStateOf("") }
    var rentIsReceivable by remember { mutableStateOf(true) }
    var rentImmediate by remember { mutableStateOf(false) }

    // Bills inputs
    var billName by remember { mutableStateOf("فاتورة كهرباء وغاز") }
    var billNameMenuExpanded by remember { mutableStateOf(false) }
    val billNameOptions = listOf("فاتورة كهرباء وغاز", "فاتورة ماء", "فاتورة إنترنت", "فاتورة الهاتف", "فاتورة الغاز", "فاتورة الكهرباء")
    var billAmount by remember { mutableStateOf("") }
    var billCreditor by remember { mutableStateOf("") }
    var billPaid by remember { mutableStateOf(true) }
    var billRecurring by remember { mutableStateOf(true) }
    var billMonths by remember { mutableStateOf("1") }
    var billDueDay by remember { mutableStateOf("1") }
    var editingObligation by remember { mutableStateOf<ObligationEntity?>(null) }
    var editBillName by remember { mutableStateOf("") }
    var editBillAmount by remember { mutableStateOf("") }
    var editBillCreditor by remember { mutableStateOf("") }
    var editBillDueDay by remember { mutableStateOf("1") }

    // Fac & Services monthly plan inputs
    var facPlanType by remember { mutableStateOf("fac") } // "fac" or "srv"
    var planListFilter by remember { mutableStateOf("all") } // "all", "fac", "srv"
    var facName by remember { mutableStateOf("") }
    var facInst by remember { mutableStateOf("") }
    var facMonths by remember { mutableStateOf("6") }
    var dedName by remember { mutableStateOf("") }
    var dedAmt by remember { mutableStateOf("") }
    var dedIsSrv by remember { mutableStateOf(false) }

    // Family member expense inputs
    var famPerson by remember(state.settings.familyMembers) {
        mutableStateOf(state.settings.familyMembers.firstOrNull() ?: "إسلام")
    }
    var famItem by remember { mutableStateOf(CatalogDefaults.expenseCategories.first()) }
    var famItemMenuExpanded by remember { mutableStateOf(false) }
    var showAddFamPurposeDialog by remember { mutableStateOf(false) }
    var newFamPurpose by remember { mutableStateOf("") }
    val familyExpensePurposes = remember(state.settings.customFamilyExpensePurposes) {
        (CatalogDefaults.expenseCategories + state.settings.customFamilyExpensePurposes).distinct()
    }
    var famAmt by remember { mutableStateOf("") }

    val allRentRecords = remember(state.debts) {
        state.debts.filter { it.kind == "rent_in" || it.kind == "rent_out" }
    }
    val openRentPayablesCents = remember(allRentRecords) {
        allRentRecords.filter { it.kind == "rent_out" && it.amountCents > it.paidCents }
            .sumOf { (it.amountCents - it.paidCents).coerceAtLeast(0L) }
    }
    // Total actually paid toward debts owed by the user, including fully settled archived records.
    val totalPaidDebtCents = remember(state.debts) {
        state.debts.asSequence()
            .filter { it.kind in setOf("home_debt", "bill_debt", "rent_out", "sew_debt_out") }
            .sumOf { it.paidCents.coerceAtLeast(0L) }
    }
    val recentCreditors = remember(state.debts) {
        state.debts.map { it.creditor.trim() }.filter { it.isNotEmpty() }.distinct().take(6)
    }

    Column(modifier = Modifier.fillMaxSize().background(Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.surface,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f),
                MaterialTheme.colorScheme.surface
            )
        ))) {
        com.example.ui.components.FintechScreenHeader(
            title = "الديون والالتزامات",
            subtitle = "إدارة المستحقات والمدفوعات بوضوح",
            icon = Icons.Rounded.ReceiptLong,
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 8.dp)
        )
    Column(modifier = Modifier.weight(1f)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 4.dp)
        ) {
            listOf(
                0 to "المحلات والكراء",
                1 to "الفواتير",
                2 to "السلف",
                3 to "العائلة"
            ).forEach { (idx, label) ->
                val tabAccent = MaterialTheme.colorScheme.primary
                val tabIcon = when (idx) {
                    0 -> Icons.Rounded.HomeWork
                    1 -> Icons.Rounded.ReceiptLong
                    2 -> Icons.Rounded.CreditScore
                    else -> Icons.Rounded.FamilyRestroom
                }
                FilterChip(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    label = {
                        Text(
                            label,
                            maxLines = 2,
                            softWrap = true,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = tabIcon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (subTab == idx) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.82f),
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        iconColor = tabAccent,
                        selectedContainerColor = tabAccent,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        if (subTab == idx) 1.25.dp else 0.7.dp,
                        if (subTab == idx) tabAccent.copy(alpha = 0.9f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
                    ),
                    modifier = Modifier.testTag("debts_subtab_$idx")
                )
            }
        }

        AnimatedContent(
            targetState = subTab,
            transitionSpec = {
                (fadeIn(tween(durationMillis = 400, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(durationMillis = 400, easing = FastOutSlowInEasing)) { it / 20 })
                    .togetherWith(fadeOut(tween(durationMillis = 240, easing = FastOutSlowInEasing)))
            },
            modifier = Modifier.weight(1f),
            label = "debts_subtab_transition"
        ) { targetSubTab ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
        item {
            SectionPdfExportButton(
                title = "الديون والفواتير والالتزامات",
                fileName = "Hisabati_Debts_${state.currentYM}.pdf",
                details = buildList {
                        add("تاريخ التقرير: ${DateUtils.todayISO()}")
                        val payableKinds = setOf("home_debt", "bill_debt", "rent_out", "sew_debt_out")
                        val receivableKinds = setOf("home_debt_in", "rent_in", "personal_loan", "sew_debt_in")
                        val payableDebts = state.debts.filter { it.kind in payableKinds }
                        val receivableDebts = state.debts.filter { it.kind in receivableKinds }
                        add("الديون التي عليّ — الأصل: ${MoneyFormat.formatDzd(payableDebts.sumOf { it.amountCents }, false)}")
                        add("الديون التي عليّ — المدفوع: ${MoneyFormat.formatDzd(payableDebts.sumOf { it.paidCents.coerceAtLeast(0L) }, false)}")
                        add("الديون التي عليّ — المتبقي: ${MoneyFormat.formatDzd(payableDebts.sumOf { (it.amountCents - it.paidCents).coerceAtLeast(0L) }, false)}")
                        add("المستحقات التي لي — الأصل: ${MoneyFormat.formatDzd(receivableDebts.sumOf { it.amountCents }, false)}")
                        add("المستحقات التي لي — المحصل: ${MoneyFormat.formatDzd(receivableDebts.sumOf { it.paidCents.coerceAtLeast(0L) }, false)}")
                        add("المستحقات التي لي — المتبقي: ${MoneyFormat.formatDzd(receivableDebts.sumOf { (it.amountCents - it.paidCents).coerceAtLeast(0L) }, false)}")
                        add("الالتزامات الشهرية غير المسددة: ${MoneyFormat.formatDzd(state.unpaidObligationsCents, false)}")
                        add("")
                        add("سجل الديون والمستحقات")
                        state.debts.sortedBy { it.dateISO }.forEach { debt ->
                            add("${debt.dateISO} | ${debt.creditor} | ${debt.item} | ${debt.kind} | الأصل: ${MoneyFormat.formatDzd(debt.amountCents, false)} | المدفوع: ${MoneyFormat.formatDzd(debt.paidCents, false)} | المتبقي: ${MoneyFormat.formatDzd((debt.amountCents - debt.paidCents).coerceAtLeast(0L), false)} | الاستحقاق: ${debt.dueDateISO} | ${debt.note}")
                        }
                        add("")
                        add("الفواتير والالتزامات")
                        state.obligations.forEach { obligation ->
                            add("${obligation.name} | الجهة: ${obligation.creditor} | المبلغ: ${MoneyFormat.formatDzd(obligation.amountCents, false)} | البداية: ${obligation.startYM} | متكرر: ${obligation.isRecurringBill} | الأشهر المسددة: ${obligation.paidMonthsCsv}")
                        }
                        add("")
                        add("التسهيلات والخدمات")
                        state.facPlans.forEach { plan ->
                            add("${plan.name} | ${if (plan.planType == "srv") "خدمات" else "تسهيلات"} | القسط: ${MoneyFormat.formatDzd(plan.installmentCents, false)} | الأقساط: ${plan.paidMonths}/${plan.totalMonths} | آخر تسديد: ${plan.lastPaidYM}")
                        }
                    },
                modifier = Modifier.fillMaxWidth()
            )
        }

                when (targetSubTab) {
            0 -> {
                // Wide liquid-glass debt summary cards
                item {
                    val personalLoansOutstandingCents = state.debts
                        .filter { it.kind == "personal_loan" && !it.settled }
                        .sumOf { (it.amountCents - it.paidCents).coerceAtLeast(0L) }
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            StatTile(
                                label = "ديون مفتوحة (عليه)",
                                value = MoneyFormat.formatDzd(state.openHomeAndBillDebtsCents, privacy),
                                accentColor = ExpenseRed,
                                icon = Icons.Rounded.TrendingUp,
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.weight(1f),
                                privacyMode = privacy,
                                compact = true
                            )
                            StatTile(
                                label = "مستحقات وكراء (له)",
                                value = MoneyFormat.formatDzd(state.openRentReceivablesCents, privacy),
                                accentColor = IncomeGreen,
                                icon = Icons.Rounded.AccountBalanceWallet,
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.weight(1f),
                                privacyMode = privacy,
                                compact = true
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            StatTile(
                                label = "قروض أقرضتها للآخرين",
                                value = MoneyFormat.formatDzd(personalLoansOutstandingCents, privacy),
                                accentColor = MaterialTheme.colorScheme.primary,
                                icon = Icons.Rounded.Handshake,
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.weight(1f),
                                privacyMode = privacy,
                                compact = true
                            )
                            StatTile(
                                label = "كراء للدفع (عليه)",
                                value = MoneyFormat.formatDzd(openRentPayablesCents, privacy),
                                accentColor = GoldAccent,
                                icon = Icons.Rounded.HomeWork,
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.weight(1f),
                                privacyMode = privacy,
                                compact = true
                            )
                        }
                        StatTile(
                            label = "إجمالي المبلغ المسدّد من الديون",
                            value = MoneyFormat.formatDzd(totalPaidDebtCents, privacy),
                            accentColor = IncomeGreen,
                            icon = Icons.Rounded.CheckCircle,
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth(),
                            privacyMode = privacy,
                            compact = true
                        )
                    }
                }

                // Overdue debt reminder: amount and count, derived from open grouped debts only.
                val overdueGroups = state.creditorGroups.filter { it.hasOverdue && it.remainingCents > 0L }
                item {
                    if (overdueGroups.isNotEmpty()) {
                        SandooqiCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("تنبيه: ديون تجاوزت موعدها", color = ExpenseRed, fontWeight = FontWeight.Bold)
                                    Text("${overdueGroups.size} جهة • ${MoneyFormat.formatDzd(overdueGroups.sumOf { it.remainingCents }, privacy)} متبقية", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = ExpenseRed)
                            }
                        }
                    }
                }

                // Collapsible Rent section (له وعليه)
                item {
                    SandooqiCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { rentExpanded = !rentExpanded }
                                .testTag("toggle_rent_section"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.HomeWork, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text(
                                        text = "قسم الكراء (سكن / محل) — له وعليه (${allRentRecords.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (rentExpanded) "اضغط للطي" else "اضغط لتسجيل أو متابعة الكراء",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (rentExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (rentExpanded) "طي" else "توسيع"
                            )
                        }

                        AnimatedVisibility(
                            visible = rentExpanded,
                            enter = expandVertically(tween(durationMillis = 380, easing = FastOutSlowInEasing)) +
                                fadeIn(tween(durationMillis = 320)),
                            exit = shrinkVertically(tween(durationMillis = 300, easing = FastOutSlowInEasing)) +
                                fadeOut(tween(durationMillis = 240))
                        ) {
                            Column {
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = rentIsReceivable,
                                        onClick = { rentIsReceivable = true },
                                        label = { Text("محل أملكه: إيجار مستحق لي", maxLines = 1) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = !rentIsReceivable,
                                        onClick = { rentIsReceivable = false },
                                        label = { Text("محل أستأجره: إيجار مستحق عليّ", maxLines = 1) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CatalogDefaults.rentUnits.forEach { unit ->
                                        FilterChip(
                                            selected = rentUnit == unit,
                                            onClick = { rentUnit = unit },
                                            label = { Text(unit) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = rentParty,
                                        onValueChange = { rentParty = it },
                                        label = { Text(if (rentIsReceivable) "اسم المستأجر" else "اسم مالك المحل / المؤجر") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = rentAmount,
                                        onValueChange = { rentAmount = it },
                                        label = { Text("المبلغ (دج)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = rentDue,
                                    onValueChange = { rentDue = it },
                                    label = { Text("تاريخ الاستحقاق (اختياري YYYY-MM-DD)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { rentImmediate = !rentImmediate }
                                ) {
                                    Checkbox(checked = rentImmediate, onCheckedChange = { rentImmediate = it })
                                    Text(
                                        if (rentIsReceivable) "تم قبض الإيجار الآن وإضافته إلى الإيرادات والرصيد"
                                        else "تم دفع الإيجار الآن وخصمه من المصروفات والرصيد",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                SandooqiActionButton(
                                    onClick = {
                                        val c = MoneyFormat.parseToCents(rentAmount) ?: 0L
                                        viewModel.addRentRecord(rentUnit, rentParty, c, rentIsReceivable, rentImmediate, rentDue)
                                        if (rentParty.isNotBlank() && c > 0L) {
                                            rentParty = ""; rentAmount = ""; rentDue = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_rent_button")
                                ) { Text("حفظ حركة الكراء") }

                                if (allRentRecords.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("all" to "الكل", "in" to "له", "out" to "عليه").forEach { (k, lbl) ->
                                            FilterChip(
                                                selected = rentFilter == k,
                                                onClick = { rentFilter = k },
                                                label = { Text(lbl, maxLines = 1) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    val visibleRents = when (rentFilter) {
                                        "in" -> allRentRecords.filter { it.kind == "rent_in" }
                                        "out" -> allRentRecords.filter { it.kind == "rent_out" }
                                        else -> allRentRecords
                                    }
                                    visibleRents.forEach { r ->
                                        val isRec = r.kind == "rent_in"
                                        val remRent = (r.amountCents - r.paidCents).coerceAtLeast(0L)
                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            tonalElevation = 1.dp,
                                            shadowElevation = 2.dp,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${if (isRec) "كراء له" else "كراء عليه"}: ${r.creditor} (${r.rentUnit.ifBlank { r.item }})",
                                                        style = MaterialTheme.typography.titleSmall
                                                    )
                                                    Text(
                                                        text = if (r.settled) {
                                                            if (isRec) "مُحصّل • ${MoneyFormat.formatDzd(r.amountCents, privacy)}"
                                                            else "مسدد • ${MoneyFormat.formatDzd(r.amountCents, privacy)}"
                                                        } else {
                                                            "قيد الانتظار • ${MoneyFormat.formatDzd(remRent, privacy)}"
                                                        }, modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (r.settled) MaterialTheme.colorScheme.onSurfaceVariant else if (isRec) IncomeGreen else ExpenseRed,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 2,
                                                        softWrap = true
                                                    )
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (!r.settled) {
                                                        OutlinedButton(
                                                            onClick = { viewModel.collectRentReceivable(r, java.util.UUID.randomUUID().toString()) },
                                                            modifier = Modifier.testTag("settle_rent_${r.id}")
                                                        ) {
                                                            Text(if (isRec) "تحصيل" else "تسديد")
                                                        }
                                                    }
                                                    IconButton(onClick = { requestDelete("حركة الكراء") { viewModel.deleteDebt(r.id) } }) {
                                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف حركة الكراء")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Enhanced Debt Entry Card (له / عليه + Photo + Recent Creditors + Activity)
                item {
                    SandooqiCard {
                        SectionHeader(
                            title = "تسجيل دين أو قرض — المحلات والأشخاص",
                            subtitle = "سجّل الديون المستحقة أو الأموال التي أقرضتها وتابع استرجاعها",
                            icon = Icons.Rounded.Storefront
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !debtIsReceivable && !debtIsLoan,
                                onClick = { debtIsReceivable = false; debtIsLoan = false },
                                label = { Text("عليّ", maxLines = 1) },
                                modifier = Modifier.weight(1f).testTag("debt_dir_out_chip")
                            )
                            FilterChip(
                                selected = debtIsReceivable,
                                onClick = { debtIsReceivable = true; debtIsLoan = false },
                                label = { Text("لي عنده", maxLines = 1) },
                                modifier = Modifier.weight(1f).testTag("debt_dir_in_chip")
                            )
                            FilterChip(
                                selected = debtIsLoan,
                                onClick = { debtIsLoan = true; debtIsReceivable = false },
                                label = { Text("أقرضته", maxLines = 1) },
                                modifier = Modifier.weight(1f).testTag("debt_dir_loan_chip")
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = debtCreditor,
                            onValueChange = { debtCreditor = it },
                            label = { Text(if (debtIsLoan) "اسم الشخص الذي أقرضته" else if (debtIsReceivable) "اسم الشخص / الجهة المدينة لك" else "التاجر / المحل / الدائن") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("debt_creditor_input")
                        )
                        if (recentCreditors.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                recentCreditors.forEach { rc ->
                                    AssistChip(
                                        onClick = { debtCreditor = rc },
                                        label = { Text(rc) }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        ExposedDropdownMenuBox(expanded = debtActivityMenuExpanded, onExpandedChange = { expanded -> debtActivityMenuExpanded = expanded }) {
                            OutlinedTextField(
                                value = debtActivity,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("تصنيف الدين") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Category,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = debtActivityMenuExpanded) },
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.045f),
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f)
                                ),
                                modifier = Modifier.menuAnchor().fillMaxWidth().testTag("debt_activity_dropdown")
                            )
                            ExposedDropdownMenu(expanded = debtActivityMenuExpanded, onDismissRequest = { debtActivityMenuExpanded = false }) {
                                allDebtActivities.forEach { cat ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                cat,
                                                fontWeight = if (debtActivity == cat) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                if (debtActivity == cat) Icons.Rounded.CheckCircle else Icons.Rounded.Circle,
                                                contentDescription = null,
                                                tint = if (debtActivity == cat) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outline
                                            )
                                        },
                                        onClick = { debtActivity = cat; debtActivityMenuExpanded = false }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("إضافة تسمية جديدة") },
                                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                    onClick = { debtActivityMenuExpanded = false; newActivityLabel = ""; showAddActivityDialog = true },
                                    modifier = Modifier.testTag("add_debt_activity_chip")
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        if (!debtIsReceivable && !debtIsLoan) {
                            Text("تفاصيل مشتريات المحل", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            manualInvoiceLines.forEachIndexed { index, line ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(Modifier.fillMaxWidth().padding(9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("المادة ${index + 1}", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                            if (manualInvoiceLines.size > 1) {
                                                IconButton(onClick = { manualInvoiceLines.removeAt(index) }) {
                                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف المادة")
                                                }
                                            }
                                        }
                                        OutlinedTextField(
                                            value = line.itemName,
                                            onValueChange = { line.itemName = it },
                                            label = { Text("اسم المادة") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth().testTag("manual_debt_item_$index")
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = line.quantity,
                                                onValueChange = { line.quantity = it },
                                                label = { Text("الكمية") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                modifier = Modifier.weight(0.75f)
                                            )
                                            OutlinedTextField(
                                                value = line.unitPrice,
                                                onValueChange = { line.unitPrice = it },
                                                label = { Text("سعر الوحدة (دج)") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                modifier = Modifier.weight(1.25f)
                                            )
                                        }
                                        val quantityValue = line.quantity.trim().replace(',', '.').toDoubleOrNull()
                                        val unitPrice = MoneyFormat.parseToCents(line.unitPrice) ?: 0L
                                        val lineTotal = if (quantityValue != null && quantityValue.isFinite() && quantityValue > 0.0 && unitPrice > 0L) {
                                            runCatching {
                                                java.math.BigDecimal.valueOf(quantityValue)
                                                    .multiply(java.math.BigDecimal.valueOf(unitPrice))
                                                    .setScale(0, java.math.RoundingMode.HALF_UP)
                                                    .longValueExact()
                                            }.getOrDefault(0L)
                                        } else 0L
                                        Text(
                                            "مبلغ المادة: ${MoneyFormat.formatDzd(lineTotal, privacy)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { manualInvoiceLines.add(InvoiceLineDraft()) },
                                modifier = Modifier.fillMaxWidth().testTag("add_manual_debt_item_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("إضافة مادة أخرى")
                            }
                            val manualTotal = manualInvoiceLines.sumOf { line ->
                                val quantityValue = line.quantity.trim().replace(',', '.').toDoubleOrNull()
                                val unitPrice = MoneyFormat.parseToCents(line.unitPrice) ?: 0L
                                if (quantityValue == null || !quantityValue.isFinite() || quantityValue <= 0.0 || unitPrice <= 0L) 0L
                                else runCatching {
                                    java.math.BigDecimal.valueOf(quantityValue)
                                        .multiply(java.math.BigDecimal.valueOf(unitPrice))
                                        .setScale(0, java.math.RoundingMode.HALF_UP)
                                        .longValueExact()
                                }.getOrDefault(0L)
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("إجمالي العملية", fontWeight = FontWeight.Bold)
                                    Text(MoneyFormat.formatDzd(manualTotal, privacy), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = debtItem,
                                    onValueChange = { debtItem = it },
                                    label = { Text("الغرض / البيان") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.1f).testTag("debt_item_input")
                                )
                                OutlinedTextField(
                                    value = debtAmount,
                                    onValueChange = { debtAmount = it },
                                    label = { Text("المبلغ (دج)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(0.9f).testTag("debt_amount_input")
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (debtIsReceivable || debtIsLoan) {
                                OutlinedButton(
                                    onClick = {
                                        debtPhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.heightIn(min = 52.dp).testTag("debt_photo_picker_button")
                                ) {
                                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("صورة ورقة الكريدي", maxLines = 1)
                                }
                            }
                            OutlinedTextField(
                                value = debtDue,
                                onValueChange = { debtDue = it },
                                label = { Text("تاريخ الاستحقاق (اختياري)") },
                                placeholder = { Text("YYYY-MM-DD") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("debt_due_input")
                            )
                        }
                        if ((debtIsReceivable || debtIsLoan) && debtPhotoUri.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AsyncImage(
                                    model = debtPhotoUri,
                                    contentDescription = "صورة ورقة الكريدي",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                TextButton(onClick = { debtPhotoUri = "" }) {
                                    Text("إزالة الصورة")
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (!debtIsReceivable && !debtIsLoan) {
                                    val invoiceLines = manualInvoiceLines.mapNotNull { line ->
                                        val quantityValue = line.quantity.trim().replace(',', '.').toDoubleOrNull()
                                        val unitPrice = MoneyFormat.parseToCents(line.unitPrice) ?: 0L
                                        if (line.itemName.isBlank() || quantityValue == null || !quantityValue.isFinite() || quantityValue <= 0.0 || unitPrice <= 0L) null
                                        else CreditorInvoiceLineInput(line.itemName.trim(), quantityValue, unitPrice)
                                    }
                                    viewModel.addCreditorInvoice(
                                        creditor = debtCreditor,
                                        invoiceDateISO = today,
                                        activity = debtActivity,
                                        note = if (debtDue.isBlank()) "" else "تاريخ الاستحقاق: ${debtDue.trim()}",
                                        items = invoiceLines
                                    )
                                    if (debtCreditor.isNotBlank() && invoiceLines.isNotEmpty() && invoiceLines.size == manualInvoiceLines.size) {
                                        debtCreditor = ""
                                        debtDue = ""
                                        debtPhotoUri = ""
                                        manualInvoiceLines.clear()
                                        manualInvoiceLines.add(InvoiceLineDraft())
                                    }
                                } else {
                                    val cents = MoneyFormat.parseToCents(debtAmount) ?: 0L
                                    viewModel.addManualHomeDebt(
                                        creditor = debtCreditor,
                                        item = debtItem,
                                        amountCents = cents,
                                        dueISO = debtDue,
                                        activity = debtActivity,
                                        photoUri = debtPhotoUri,
                                        isReceivable = debtIsReceivable,
                                        isLoan = debtIsLoan
                                    )
                                    if (debtCreditor.isNotBlank() && cents > 0L) {
                                        debtCreditor = ""; debtItem = ""; debtAmount = ""; debtDue = ""; debtPhotoUri = ""
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            enabled = if (!debtIsReceivable && !debtIsLoan) {
                                debtCreditor.isNotBlank() && manualInvoiceLines.isNotEmpty() &&
                                    manualInvoiceLines.all { line ->
                                        val quantityValue = line.quantity.trim().replace(',', '.').toDoubleOrNull()
                                        val unitPrice = MoneyFormat.parseToCents(line.unitPrice) ?: 0L
                                        line.itemName.isNotBlank() && quantityValue != null && quantityValue.isFinite() && quantityValue > 0.0 && unitPrice > 0L
                                    }
                            } else debtCreditor.isNotBlank() && (MoneyFormat.parseToCents(debtAmount) ?: 0L) > 0L,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("add_manual_debt_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (debtIsLoan) "تسجيل القرض وخصمه من الرصيد" else if (debtIsReceivable) "إضافة مستحق (له)" else "حفظ عملية المشتريات كدين",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Search & Filter Card
                item {
                    SandooqiCard {
                        OutlinedTextField(
                            value = debtSearch,
                            onValueChange = { debtSearch = it },
                            label = { Text("بحث باسم الجهة أو الغرض...") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            trailingIcon = {
                                if (debtSearch.isNotEmpty()) {
                                    IconButton(onClick = { debtSearch = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                                    }
                                }
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f)
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("debt_search_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "all" to "الكل",
                                "out" to "عليه",
                                "in" to "له"
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = debtDirFilter == key,
                                    onClick = { debtDirFilter = key },
                                    label = { Text(label, maxLines = 1, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = Color.Transparent,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        selectedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                                        selectedLabelColor = MaterialTheme.colorScheme.primary
                                    ),
                                    border = if (debtDirFilter == key) {
                                        androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f))
                                    } else null,
                                    modifier = Modifier.weight(1f).heightIn(min = 42.dp).testTag("debt_filter_$key")
                                )
                            }
                        }
                    }
                }

                val combinedGroups = buildList {
                    if (debtDirFilter == "all" || debtDirFilter == "out") {
                        state.creditorGroups.forEach { add(it to false) }
                    }
                    if (debtDirFilter == "all" || debtDirFilter == "in") {
                        state.receivableGroups.forEach { add(it to true) }
                    }
                }.filter { (group, _) ->
                    val q = debtSearch.trim()
                    if (q.isEmpty()) true
                    else group.creditor.contains(q, ignoreCase = true) ||
                        group.debts.any { it.item.contains(q, ignoreCase = true) || it.activity.contains(q, ignoreCase = true) }
                }

                if (combinedGroups.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "لا توجد ديون أو مستحقات مطابقة",
                            description = "جميع الديون المسجلة مسددة أو لا توجد نتائج مطابقة للبحث.",
                            icon = Icons.Rounded.CheckCircle
                        )
                    }
                } else {
                    items(
                        items = combinedGroups,
                        key = { (group, isRec) ->
                            "${if (isRec) "in" else "out"}_${if (group.debts.all { it.kind == "personal_loan" }) "loan" else "debt"}_${group.creditor}"
                        }
                    ) { (group, isRec) ->
                        var expanded by remember { mutableStateOf(false) }
                        val accentColor = if (isRec) IncomeGreen else ExpenseRed
                        val activityTag = group.debts.firstOrNull()?.activity?.takeIf { it.isNotBlank() } ?: "عام"
                        SandooqiCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expanded = !expanded },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(group.creditor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                        Surface(
                                            color = accentColor.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = if (isRec) "له" else "عليه",
                                                color = accentColor,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = activityTag,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = "(${group.debts.size})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("المتبقي", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                MoneyFormat.formatDzd(group.remainingCents, privacy),
                                                modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.Bold,
                                                color = if (group.remainingCents > 0L) accentColor else IncomeGreen,
                                                maxLines = 2,
                                                softWrap = true,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("المدفوع", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                MoneyFormat.formatDzd(group.paidCents, privacy),
                                                modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.Bold,
                                                color = IncomeGreen,
                                                maxLines = 2,
                                                softWrap = true,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("الأصلي", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                MoneyFormat.formatDzd(group.totalAmountCents, privacy),
                                                modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                softWrap = true,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            if (expanded) "إخفاء التفاصيل" else "عرض التفاصيل",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Icon(
                                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            if (group.remainingCents > 0L) {
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        payingCreditor = group to isRec
                                        payingRequestId = java.util.UUID.randomUUID().toString()
                                        payAmountText = MoneyFormat.formatNumberOnly(group.remainingCents)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isRec) IncomeGreen else MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                                ) {
                                    Icon(Icons.Rounded.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isRec) "تحصيل دفعة" else "تسديد دفعة")
                                }
                            }
                            AnimatedVisibility(
                                visible = expanded,
                                enter = expandVertically(tween(durationMillis = 380, easing = FastOutSlowInEasing)) +
                                    fadeIn(tween(durationMillis = 320)),
                                exit = shrinkVertically(tween(durationMillis = 300, easing = FastOutSlowInEasing)) +
                                    fadeOut(tween(durationMillis = 240))
                            ) {
                                Column {
                                    Spacer(Modifier.height(8.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                    group.debts.forEach { d ->
                                        val remItem = (d.amountCents - d.paidCents).coerceAtLeast(0L)
                                        val overdueDays = if (remItem > 0L && d.dueDateISO.isNotBlank()) {
                                            (DateUtils.daysBetweenISO(d.dueDateISO, today) ?: 0).coerceAtLeast(0)
                                        } else 0
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(d.item, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                                        Text(d.activity, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                    Column(horizontalAlignment = Alignment.End) {
                                                        Text(d.dateISO, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f))
                                                        if (overdueDays > 0) {
                                                            Text("متأخر ${overdueDays} يوم", style = MaterialTheme.typography.labelSmall, color = GoldAccent, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }
                                                if (d.photoUri.isNotBlank()) {
                                                    Spacer(Modifier.height(4.dp))
                                                    AsyncImage(
                                                        model = d.photoUri,
                                                        contentDescription = "صورة ورقة الكريدي",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .size(44.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable { previewPhotoUri = d.photoUri }
                                                    )
                                                }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (remItem > 0L) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            selectedSingleDebtPayment = d
                                                            singleDebtPaymentAmount = MoneyFormat.formatNumberOnly(remItem)
                                                            singleDebtPaymentDate = DateUtils.todayISO()
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                        modifier = Modifier.heightIn(min = 40.dp).testTag("pay_single_debt_${d.id}")
                                                    ) {
                                                        Text(if (d.kind == "personal_loan") "استرجاع القرض" else if (isRec) "تحصيل البند" else "تسديد البند", maxLines = 1)
                                                    }
                                                }
                                                RecordActionIconButton(
                                                    onClick = {
                                                        editingDebt = d
                                                        editDebtCreditor = d.creditor
                                                        editDebtItem = d.item
                                                        editDebtAmount = MoneyFormat.formatNumberOnly(d.amountCents)
                                                        editDebtDue = d.dueDateISO
                                                        editDebtActivity = d.activity
                                                    },
                                                    icon = Icons.Rounded.Edit,
                                                    contentDescription = "تعديل الدين"
                                                )
                                                RecordActionIconButton(
                                                    onClick = { requestDelete("الدين") { viewModel.deleteDebt(d.id) } },
                                                    icon = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "حذف الدين",
                                                    destructive = true
                                                )
                                            }
                                        }
                                    }

                                    val groupDebtIds = group.debts.map { it.id }.toSet()
                                    val creditorPaymentOperations = if (isRec) emptyList() else state.transactions
                                        .filter { tx ->
                                            val key = tx.idempotencyKey.orEmpty()
                                            (key.startsWith("creditor-payment:") || key.startsWith("single-debt-payment:")) &&
                                                (tx.creditor.trim().equals(group.creditor.trim(), ignoreCase = true) ||
                                                    tx.homeDebtId?.let { it in groupDebtIds } == true)
                                        }
                                        .groupBy { tx ->
                                            val key = tx.idempotencyKey.orEmpty()
                                            when {
                                                key.startsWith("creditor-payment:") -> key.split(":").take(2).joinToString(":")
                                                key.startsWith("single-debt-payment:") -> key
                                                else -> "transaction:${tx.id}"
                                            }
                                        }
                                        .values
                                        .map { it.sortedBy { tx -> tx.id } }
                                        .sortedByDescending { operation -> operation.maxOfOrNull { it.createdAt } ?: 0L }

                                    if (creditorPaymentOperations.isNotEmpty()) {
                                        Spacer(Modifier.height(12.dp))
                                        Text(
                                            "سجل عمليات التسديد",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        creditorPaymentOperations.forEach { operation ->
                                            val operationAmount = operation.sumOf { it.amountCents }
                                            val operationDate = operation.maxOfOrNull { it.dateISO }.orEmpty()
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 6.dp)
                                                    .clickable { selectedPaymentOperation = operation },
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(11.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text("عملية تسديد", fontWeight = FontWeight.Bold)
                                                        Text(operationDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        Text("${operation.size} بند مرتبط", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                    Text(
                                                        MoneyFormat.formatDzd(operationAmount, privacy),
                                                        modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                                        color = IncomeGreen,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "تفاصيل العملية")
                                                }
                                            }
                                        }
                                    }

                                    // Keep supplier invoice details inside the creditor's debt card,
                                    // not only in the separate invoice register below.
                                    val groupInvoices = if (isRec) emptyList() else state.creditorInvoices.filter { invoice ->
                                        invoice.creditor.trim().equals(group.creditor.trim(), ignoreCase = true) &&
                                            state.creditorInvoiceItems.any { it.invoiceId == invoice.id && it.debtId in groupDebtIds }
                                    }
                                    if (groupInvoices.isNotEmpty()) {
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            "تفاصيل فواتير مشتريات المحل",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        groupInvoices.forEachIndexed { invoiceIndex, invoice ->
                                            // Keep every line visible while any line in this invoice remains open.
                                            // Fully paid lines must not disappear from the invoice breakdown.
                                            val invoiceItems = state.creditorInvoiceItems.filter {
                                                it.invoiceId == invoice.id
                                            }
                                            Surface(
                                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                            ) {
                                                Column(
                                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                                ) {
                                                    val invoiceDebtIds = invoiceItems.map { it.debtId }.toSet()
                                                    val canManageInvoice = invoiceItems.isNotEmpty() &&
                                                        invoiceItems.all { item -> state.debts.firstOrNull { it.id == item.debtId }?.paidCents == 0L } &&
                                                        state.transactions.none { it.homeDebtId != null && it.homeDebtId in invoiceDebtIds }
                                                    val isInvoiceExpanded = expandedCreditorInvoiceId == invoice.id
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth().clickable {
                                                            expandedCreditorInvoiceId = if (isInvoiceExpanded) null else invoice.id
                                                        },
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text("فاتورة ${invoiceIndex + 1}", fontWeight = FontWeight.Bold)
                                                            Text(invoice.invoiceDateISO, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        }
                                                        Text(
                                                            MoneyFormat.formatDzd(invoice.totalCents, privacy),
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                        Icon(
                                                            if (isInvoiceExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                            contentDescription = if (isInvoiceExpanded) "إخفاء التفاصيل" else "عرض التفاصيل"
                                                        )
                                                    }
                                                    if (canManageInvoice) {
                                                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                                            TextButton(onClick = {
                                                                editingCreditorInvoiceId = invoice.id
                                                                editInvoiceCreditor = invoice.creditor
                                                                editInvoiceDate = invoice.invoiceDateISO
                                                                editInvoiceActivity = invoiceItems.firstOrNull()?.let { item ->
                                                                    state.debts.firstOrNull { it.id == item.debtId }?.activity
                                                                } ?: CatalogDefaults.defaultDebtActivities.first()
                                                                editInvoiceLines.clear()
                                                                invoiceItems.forEach { item ->
                                                                    editInvoiceLines.add(InvoiceLineDraft().apply {
                                                                        itemName = item.itemName
                                                                        quantity = item.quantity.toString()
                                                                        unitPrice = MoneyFormat.formatNumberOnly(item.unitPriceCents)
                                                                    })
                                                                }
                                                            }, modifier = Modifier.testTag("edit_supplier_invoice_${invoice.id}")) {
                                                                Icon(Icons.Rounded.Edit, contentDescription = null)
                                                                Text("تعديل")
                                                            }
                                                            TextButton(
                                                                onClick = { requestDelete("فاتورة ${invoiceIndex + 1}") { viewModel.deleteCreditorInvoice(invoice.id) } },
                                                                modifier = Modifier.testTag("delete_supplier_invoice_${invoice.id}")
                                                            ) {
                                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                                                Text("حذف", color = MaterialTheme.colorScheme.error)
                                                            }
                                                        }
                                                    } else {
                                                        Text("لا يمكن التعديل أو الحذف بعد بدء التسديد", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                    if (isInvoiceExpanded) {
                                                    invoiceItems.forEach { invoiceItem ->
                                                        val invoiceDebt = state.debts.firstOrNull { it.id == invoiceItem.debtId }
                                                        val itemPaid = invoiceDebt?.paidCents ?: 0L
                                                        val itemRemaining = (invoiceItem.totalCents - itemPaid).coerceAtLeast(0L)
                                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                            Text(
                                                                invoiceItem.itemName,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                            Text(
                                                                "${invoiceItem.quantity} × ${MoneyFormat.formatDzd(invoiceItem.unitPriceCents, privacy)}",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Text("مجموع الصنف: ${MoneyFormat.formatDzd(invoiceItem.totalCents, privacy)}", style = MaterialTheme.typography.labelSmall)
                                                                    Text("المدفوع: ${MoneyFormat.formatDzd(itemPaid, privacy)}", style = MaterialTheme.typography.labelSmall, color = IncomeGreen)
                                                                    Text("المتبقي: ${MoneyFormat.formatDzd(itemRemaining, privacy)}", style = MaterialTheme.typography.labelSmall, color = if (itemRemaining > 0L) ExpenseRed else IncomeGreen)
                                                                }
                                                                if (invoiceDebt != null && itemRemaining > 0L) {
                                                                    OutlinedButton(
                                                                        onClick = {
                                                                            selectedInvoicePaymentDebt = invoiceDebt
                                                                            invoicePaymentAmount = MoneyFormat.formatNumberOnly(itemRemaining)
                                                                        },
                                                                        modifier = Modifier.testTag("pay_invoice_line_${invoiceItem.id}")
                                                                    ) { Text("تسديد") }
                                                                }
                                                            }
                                                        }
                                                        if (invoiceItem != invoiceItems.lastOrNull()) {
                                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                        }
                                                    }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val archivedDebts = state.debts.filter { debt ->
                    debt.kind in setOf("home_debt", "bill_debt", "rent_out", "home_debt_in", "rent_in", "personal_loan") &&
                        (debt.amountCents <= debt.paidCents) &&
                        (debtDirFilter == "all" ||
                            (debtDirFilter == "out" && debt.kind in setOf("home_debt", "bill_debt", "rent_out")) ||
                            (debtDirFilter == "in" && debt.kind in setOf("home_debt_in", "rent_in", "personal_loan"))) &&
                        (debtSearch.isBlank() || debt.creditor.contains(debtSearch.trim(), ignoreCase = true) ||
                            debt.item.contains(debtSearch.trim(), ignoreCase = true) ||
                            debt.activity.contains(debtSearch.trim(), ignoreCase = true))
                }.sortedByDescending { it.dateISO }

                if (archivedDebts.isNotEmpty()) {
                    item {
                        SandooqiCard {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .clickable { debtArchiveExpanded = !debtArchiveExpanded }
                                    .testTag("toggle_debt_archive"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Archive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text("أرشيف الديون", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                        Text("${archivedDebts.size} دين مسدد بالكامل", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Icon(
                                    if (debtArchiveExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (debtArchiveExpanded) "طي الأرشيف" else "عرض الأرشيف"
                                )
                            }
                            AnimatedVisibility(visible = debtArchiveExpanded) {
                                Column {
                                    Spacer(Modifier.height(8.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    archivedDebts.forEach { debt ->
                                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(debt.creditor, fontWeight = FontWeight.Bold)
                                                    Text(debt.item, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Text("مسدد", color = IncomeGreen, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                            }
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                "الأصل: ${MoneyFormat.formatDzd(debt.amountCents, privacy)}  •  المدفوع: ${MoneyFormat.formatDzd(debt.paidCents, privacy)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text("تاريخ التسجيل: ${debt.dateISO}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Bill spikes & standard bills / obligations
                if (state.billSpikes.isNotEmpty()) {
                    item {
                        SandooqiCard(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)) {
                            SectionHeader(title = "تنبيه ارتفاع الفواتير", icon = Icons.Rounded.TrendingUp)
                            Spacer(Modifier.height(6.dp))
                            state.billSpikes.forEach { spike ->
                                Text(
                                    "• ${spike.name}: ${MoneyFormat.formatDzd(spike.latestCents, privacy)} (+${spike.increasePct}% عن المتوسط)", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ExpenseRed
                                )
                            }
                        }
                    }
                }
                item {
                    SandooqiCard {
                        SectionHeader(title = "الفواتير والالتزامات الشهرية", icon = Icons.Rounded.ReceiptLong)
                        Spacer(Modifier.height(8.dp))
                        ExposedDropdownMenuBox(
                            expanded = billNameMenuExpanded,
                            onExpandedChange = { billNameMenuExpanded = it },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = billName,
                                onValueChange = { billName = it },
                                readOnly = false,
                                label = { Text("نوع الفاتورة أو اسم مخصص") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = billNameMenuExpanded) },
                                singleLine = true,
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = billNameMenuExpanded,
                                onDismissRequest = { billNameMenuExpanded = false }
                            ) {
                                billNameOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option, fontWeight = if (billName == option) FontWeight.Bold else FontWeight.Normal) },
                                        onClick = {
                                            billName = option
                                            billNameMenuExpanded = false
                                            if (billCreditor.isBlank()) {
                                                billCreditor = when (option) {
                                                    "فاتورة كهرباء وغاز", "فاتورة الغاز", "فاتورة الكهرباء" -> "سونلغاز"
                                                    "فاتورة إنترنت", "فاتورة الهاتف" -> "اتصالات"
                                                    else -> ""
                                                }
                                            }
                                        },
                                        trailingIcon = {
                                            if (billName == option) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = billCreditor, onValueChange = { billCreditor = it }, label = { Text("الجهة / المستفيد (مثل: سونلغاز، اتصالات)") }, singleLine = true, textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center), modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = billAmount,
                                onValueChange = { billAmount = it },
                                label = { Text("المبلغ (دج)") },
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = billMonths,
                                onValueChange = { billMonths = it },
                                label = { Text("عدد الأشهر") },
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(0.7f)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = billDueDay,
                            onValueChange = { billDueDay = it.filter(Char::isDigit).take(2) },
                            label = { Text("يوم الاستحقاق الشهري (1 إلى 31)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = billRecurring, onClick = { billRecurring = !billRecurring }, label = { Text("التزام شهري متكرر") }, modifier = Modifier.weight(1f))
                            FilterChip(selected = billPaid, onClick = { billPaid = !billPaid }, label = { Text("مدفوعة الآن") }, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val c = MoneyFormat.parseToCents(billAmount) ?: 0L
                                val m = billMonths.toIntOrNull()
                                val day = billDueDay.toIntOrNull()
                                when {
                                    billName.isBlank() -> viewModel.showToast("أدخل اسم الفاتورة")
                                    c <= 0L -> viewModel.showToast("أدخل مبلغاً صحيحاً أكبر من الصفر")
                                    m == null || m !in 1..120 -> viewModel.showToast("عدد الأشهر يجب أن يكون بين 1 و120")
                                    day == null || day !in 1..31 -> viewModel.showToast("يوم الاستحقاق يجب أن يكون بين 1 و31")
                                    else -> {
                                        viewModel.addBillOrObligation(billName, c, billCreditor, DateUtils.todayISO(), billPaid, billRecurring, m, dueDayOfMonth = day)
                                        billAmount = ""
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("تسجيل فاتورة جديدة")
                            }
                        }
                    }
                }
                items(state.obligations, key = { it.id }) { obl ->
                    val unpaid = LedgerCalculator.obligationUnpaidMonths(obl, state.currentYM)
                    val dueDay = obl.dueDayOfMonth.coerceIn(1, DateUtils.daysInMonth(state.currentYM))
                    val overdue = !obl.isPaused && state.currentYM == DateUtils.currentYM() && DateUtils.dayOfMonth() > dueDay && state.currentYM !in obl.paidMonthsCsv.split(",").map { it.trim() }
                    SandooqiCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    obl.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                if (obl.isPaused) Text("الاشتراك موقوف مؤقتاً", color = GoldAccent, fontWeight = FontWeight.Bold)
                                Text(
                                    "موعد الاستحقاق: يوم $dueDay من كل شهر",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    if (obl.isPaused) "متوقف — لا تُضاف أشهر جديدة" else if (unpaid.isEmpty()) "مسددة حتى ${DateUtils.formatYM(state.currentYM)}"
                                    else "أشهر غير مدفوعة: ${unpaid.size} (${MoneyFormat.formatDzd(obl.amountCents * unpaid.size, privacy)})", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = if (unpaid.isEmpty()) IncomeGreen else if (overdue) ExpenseRed else GoldAccent,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Row {
                                IconButton(onClick = {
                                    editingObligation = obl
                                    editBillName = obl.name
                                    editBillAmount = (obl.amountCents / 100.0).toString()
                                    editBillCreditor = obl.creditor
                                    editBillDueDay = obl.dueDayOfMonth.toString()
                                }) { Icon(Icons.Rounded.Edit, contentDescription = "تعديل الفاتورة") }
                                IconButton(onClick = { viewModel.toggleObligationPaused(obl.id) }) {
                                    Icon(if (obl.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = if (obl.isPaused) "استئناف" else "إيقاف مؤقت")
                                }
                                if (unpaid.isNotEmpty() && !obl.isPaused) {
                                    Button(onClick = { viewModel.payObligationCurrentMonth(obl, java.util.UUID.randomUUID().toString()) }) { Text("دفع شهر") }
                                }
                                IconButton(onClick = { requestDelete("الالتزام") { viewModel.deleteObligation(obl.id) } }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف")
                                }
                            }
                        }
                        if (editingObligation?.id == obl.id) {
                            AlertDialog(
                                onDismissRequest = { editingObligation = null },
                                title = { Text("تعديل بيانات الفاتورة") },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(value = editBillName, onValueChange = { editBillName = it }, label = { Text("اسم الفاتورة") }, singleLine = true)
                                        OutlinedTextField(value = editBillCreditor, onValueChange = { editBillCreditor = it }, label = { Text("الجهة") }, singleLine = true)
                                        OutlinedTextField(value = editBillAmount, onValueChange = { editBillAmount = it }, label = { Text("المبلغ (دج)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                                        OutlinedTextField(value = editBillDueDay, onValueChange = { editBillDueDay = it.filter(Char::isDigit).take(2) }, label = { Text("يوم الاستحقاق (1-31)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                                    }
                                },
                                confirmButton = {
                                    TextButton(onClick = {
                                        val amount = MoneyFormat.parseToCents(editBillAmount) ?: 0L
                                        val day = editBillDueDay.toIntOrNull() ?: 0
                                        viewModel.updateObligationDetails(obl.id, editBillName, amount, editBillCreditor, day)
                                        editingObligation = null
                                    }) { Text("حفظ التعديلات") }
                                },
                                dismissButton = { TextButton(onClick = { editingObligation = null }) { Text("إلغاء") } }
                            )
                        }
                    }
                }
            }

            2 -> {
                // Facility & Services Monthly Plans + Quick Deductions
                val facMonthlyDue = state.facPlans
                    .filter { it.planType != "srv" && it.paidMonths < it.totalMonths }
                    .sumOf { it.installmentCents }
                val srvMonthlyDue = state.facPlans
                    .filter { it.planType == "srv" && it.paidMonths < it.totalMonths }
                    .sumOf { it.installmentCents }
                val filteredPlans = when (planListFilter) {
                    "fac" -> state.facPlans.filter { it.planType != "srv" }
                    "srv" -> state.facPlans.filter { it.planType == "srv" }
                    else -> state.facPlans
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile(
                            label = "أقساط فاسيليتي/شهر",
                            value = MoneyFormat.formatDzd(facMonthlyDue, privacy),
                            accentColor = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.weight(1f)
                        , privacyMode = privacy)
                        StatTile(
                            label = "أقساط خدمات/شهر",
                            value = MoneyFormat.formatDzd(srvMonthlyDue, privacy),
                            accentColor = GoldAccent,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.weight(1f)
                        , privacyMode = privacy)
                    }
                }
                item {
                    SandooqiCard {
                        SectionHeader(
                            title = "برمجة سلفة أو قسط",
                            subtitle = "تسجيل الخصم الشهري ومتابعة المبالغ المتبقية",
                            icon = Icons.Rounded.CreditScore
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = facPlanType == "fac",
                                onClick = { facPlanType = "fac" },
                                label = { Text("خطة فاسيليتي", maxLines = 1) },
                                modifier = Modifier.weight(1f).testTag("plan_type_fac_chip")
                            )
                            FilterChip(
                                selected = facPlanType == "srv",
                                onClick = { facPlanType = "srv" },
                                label = { Text("خطة خدمات شهرية", maxLines = 1) },
                                modifier = Modifier.weight(1f).testTag("plan_type_srv_chip")
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = facName,
                            onValueChange = { facName = it },
                            label = {
                                Text(
                                    if (facPlanType == "srv") "اسم الخدمة / الاشتراك الشهري"
                                    else "اسم الغرض / خطة الفاسيليتي"
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("plan_name_input")
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = facInst,
                                onValueChange = { facInst = it },
                                label = { Text("القسط الشهري (دج)") },
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f).testTag("plan_installment_input")
                            )
                            OutlinedTextField(
                                value = facMonths,
                                onValueChange = { facMonths = it },
                                label = { Text("عدد الأشهر") },
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(0.8f).testTag("plan_months_input")
                            )
                        }
                        val previewAmount = MoneyFormat.parseToCents(facInst) ?: 0L
                        val previewMonths = facMonths.toIntOrNull() ?: 0
                        if (previewAmount > 0L && previewMonths > 0) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                tonalElevation = 1.dp,
                                shadowElevation = 2.dp,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(11.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text("بيان الخصم الشهري", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text(
                                        "سيُخصم ${MoneyFormat.formatDzd(previewAmount, privacy)} شهرياً لمدة $previewMonths أشهر", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        "إجمالي المبلغ المبرمج: ${MoneyFormat.formatDzd(previewAmount * previewMonths, privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val c = MoneyFormat.parseToCents(facInst) ?: 0L
                                val m = facMonths.toIntOrNull() ?: 6
                                viewModel.addFacPlan(facName, c, m, facPlanType)
                                if (facName.isNotBlank() && c > 0L) {
                                    facName = ""
                                    facInst = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("add_fac_plan_button")
                        ) {
                            Text(
                                if (facPlanType == "srv") "إضافة خطة خدمات شهرية"
                                else "إضافة خطة فاسيليتي"
                            )
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "all" to "الكل (${state.facPlans.size})",
                            "fac" to "فاسيليتي (${state.facPlans.count { it.planType != "srv" }})",
                            "srv" to "خدمات (${state.facPlans.count { it.planType == "srv" }})"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = planListFilter == key,
                                onClick = { planListFilter = key },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.weight(1f).testTag("plan_filter_$key")
                            )
                        }
                    }
                }
                if (filteredPlans.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "لا توجد خطط مسجلة",
                            description = "أضف خطة فاسيليتي أو خدمات شهرية بالأعلى لمتابعة الأقساط والخصم الشهري.",
                            icon = Icons.Rounded.CreditScore
                        )
                    }
                } else {
                    items(filteredPlans, key = { it.id }) { plan ->
                        InstallmentPlanCard(
                            plan = plan,
                            currentYM = state.currentYM,
                            privacy = privacy,
                            onPay = { viewModel.payFacInstallment(plan) },
                            onDelete = { requestDelete("خطة التسهيلات أو الخدمات") { viewModel.deleteFacPlan(plan.id) } }
                        )
                    }
                }
                item {
                    SandooqiCard {
                        SectionHeader(title = "خصم مباشر من الحساب العائلي", icon = Icons.Rounded.Payments)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = !dedIsSrv, onClick = { dedIsSrv = false }, label = { Text("فاسيليتي") }, modifier = Modifier.weight(1f))
                            FilterChip(selected = dedIsSrv, onClick = { dedIsSrv = true }, label = { Text("خدمات اجتماعية") }, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = dedName, onValueChange = { dedName = it }, label = { Text("البيان") }, singleLine = true, modifier = Modifier.weight(1.2f))
                            OutlinedTextField(
                                value = dedAmt,
                                onValueChange = { dedAmt = it },
                                label = { Text("المبلغ (دج)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        val directAmount = MoneyFormat.parseToCents(dedAmt) ?: 0L
                        if (directAmount > 0L) {
                            Text(
                                "سيتم خصم ${MoneyFormat.formatDzd(directAmount, privacy)} من الحساب العائلي هذا الشهر",
                                modifier = Modifier.fillMaxWidth().then(if (privacy) Modifier.blur(7.dp) else Modifier),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = {
                                val c = MoneyFormat.parseToCents(dedAmt) ?: 0L
                                viewModel.addDeduction(dedIsSrv, dedName, c, state.currentYM)
                                if (c > 0L) { dedName = ""; dedAmt = "" }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("خصم من الحساب العائلي") }
                    }
                }

                item {
                    val facilityTransactions = state.transactions
                        .filter { it.type == "out" && (it.category == "fac" || it.category == "srv") }
                        .sortedByDescending { it.createdAt }
                    SandooqiCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionHeader(
                                title = "سجل خصومات السلف والفاسيليتي",
                                subtitle = "كل الأقساط والاقتطاعات المسجلة من الحسابات",
                                icon = Icons.Rounded.ReceiptLong
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                ) {
                                    Text(
                                        "عدد العمليات: ${facilityTransactions.size}",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            if (facilityTransactions.isEmpty()) {
                                EmptyStateCard(
                                    title = "لا توجد خصومات مسجلة بعد",
                                    description = "ستظهر هنا تفاصيل كل قسط أو خصم فاسيليتي وخدمات فور تسجيله.",
                                    icon = Icons.Rounded.ReceiptLong
                                )
                            } else {
                                facilityTransactions.take(40).forEachIndexed { index, tx ->
                                    if (index > 0) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                    }
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = (if (tx.category == "srv") GoldAccent else ExpenseRed).copy(alpha = 0.13f)
                                                ) {
                                                    Icon(
                                                        if (tx.category == "srv") Icons.Rounded.Handshake else Icons.Rounded.CreditScore,
                                                        contentDescription = null,
                                                        tint = if (tx.category == "srv") GoldAccent else ExpenseRed,
                                                        modifier = Modifier.padding(9.dp).size(20.dp)
                                                    )
                                                }
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Text(
                                                        tx.name,
                                                        modifier = Modifier.fillMaxWidth(),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 2,
                                                        softWrap = true
                                                    )
                                                    Text(
                                                        "${tx.dateISO} • ${when (tx.accountId) {
                                                            "family" -> "الحساب العائلي"
                                                            "personal" -> "الحساب الشخصي"
                                                            "sewing" -> "حساب الورشة"
                                                            else -> tx.accountId
                                                        }}",
                                                        modifier = Modifier.fillMaxWidth(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
                                                        softWrap = true
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = ExpenseRed.copy(alpha = 0.13f),
                                                    border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.22f))
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.ArrowUpward,
                                                        contentDescription = "خصم",
                                                        tint = ExpenseRed,
                                                        modifier = Modifier.padding(6.dp).size(15.dp)
                                                    )
                                                }
                                                Spacer(Modifier.width(7.dp))
                                                Text(
                                                    "− ${MoneyFormat.formatDzd(tx.amountCents, privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = ExpenseRed,
                                                    textAlign = TextAlign.End,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                                if (facilityTransactions.size > 40) {
                                    Text(
                                        "يُعرض أحدث 40 خصماً من أصل ${facilityTransactions.size} عملية.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                // Family expenses & Family-Only Entry Mode
                item {
                    SandooqiCard {
                        SectionHeader(title = "مصروف أفراد العائلة", icon = Icons.Rounded.FamilyRestroom)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.settings.familyMembers.forEach { member ->
                                FilterChip(selected = famPerson == member, onClick = { famPerson = member }, label = { Text(member, maxLines = 1) })
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    OutlinedTextField(
                                        value = famItem,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("الغرض") },
                                        singleLine = true,
                                        trailingIcon = {
                                            IconButton(onClick = { famItemMenuExpanded = true }) {
                                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = "اختيار الغرض")
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().clickable { famItemMenuExpanded = true }.testTag("family_expense_purpose_selector")
                                    )
                                    DropdownMenu(
                                        expanded = famItemMenuExpanded,
                                        onDismissRequest = { famItemMenuExpanded = false },
                                        modifier = Modifier.heightIn(max = 320.dp)
                                    ) {
                                        familyExpensePurposes.forEach { option ->
                                            DropdownMenuItem(
                                                text = { Text(option) },
                                                onClick = {
                                                    famItem = option
                                                    famItemMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { newFamPurpose = ""; showAddFamPurposeDialog = true },
                                    modifier = Modifier.testTag("add_family_expense_purpose_button")
                                ) {
                                    Icon(Icons.Rounded.AddCircle, contentDescription = "إضافة غرض جديد", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            OutlinedTextField(
                                value = famAmt,
                                onValueChange = { famAmt = it },
                                label = { Text("المبلغ (دج)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val c = MoneyFormat.parseToCents(famAmt) ?: 0L
                                viewModel.addFamilyExpense(famPerson, famItem, c)
                                if (c > 0L) { famItem = familyExpensePurposes.first(); famAmt = "" }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("تسجيل مصروف لـ $famPerson") }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { viewModel.enableFamilyEntryMode(famPerson) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.LockPerson, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("تفعيل وضع إدخال العائلة لـ $famPerson")
                        }
                    }
                }
            }
        }
    }
    }

    editingDebt?.let { debt ->
        AlertDialog(
            onDismissRequest = { editingDebt = null },
            title = { Text("تعديل سجل الدين") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = editDebtCreditor, onValueChange = { editDebtCreditor = it }, label = { Text("اسم الطرف") }, singleLine = true)
                    OutlinedTextField(value = editDebtItem, onValueChange = { editDebtItem = it }, label = { Text("البند") }, singleLine = true)
                    OutlinedTextField(
                        value = editDebtAmount, onValueChange = { editDebtAmount = it },
                        label = { Text("المبلغ بالدينار") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    ExposedDropdownMenuBox(
                        expanded = editDebtActivityMenuExpanded,
                        onExpandedChange = { editDebtActivityMenuExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = editDebtActivity,
                            onValueChange = {
                                editDebtActivity = it
                                editDebtActivityMenuExpanded = true
                            },
                            label = { Text("النشاط / التصنيف") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = editDebtActivityMenuExpanded) },
                            singleLine = true,
                            modifier = Modifier.menuAnchor().fillMaxWidth().testTag("edit_debt_activity_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = editDebtActivityMenuExpanded,
                            onDismissRequest = { editDebtActivityMenuExpanded = false }
                        ) {
                            allDebtActivities
                                .filter { it.contains(editDebtActivity, ignoreCase = true) }
                                .forEach { activity ->
                                    DropdownMenuItem(
                                        text = { Text(activity) },
                                        onClick = {
                                            editDebtActivity = activity
                                            editDebtActivityMenuExpanded = false
                                        }
                                    )
                                }
                        }
                    }
                    OutlinedTextField(value = editDebtDue, onValueChange = { editDebtDue = it }, label = { Text("تاريخ الاستحقاق") }, singleLine = true)
                    Text("المدفوع سابقاً سيبقى محفوظاً. إذا كان قرضاً، سيُعدّل مبلغ الصرف معه.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateDebtRecord(
                        debt.id, editDebtCreditor, editDebtItem,
                        MoneyFormat.parseToCents(editDebtAmount) ?: 0L,
                        editDebtDue, editDebtActivity
                    )
                    editingDebt = null
                }) { Text("حفظ التعديل") }
            },
            dismissButton = { TextButton(onClick = { editingDebt = null }) { Text("إلغاء") } }
        )
    }

    if (pendingDeleteAction != null) {
        AlertDialog(
            onDismissRequest = {
                pendingDeleteAction = null
                pendingDeleteLabel = null
            },
            title = { Text("تأكيد الحذف") },
            text = { Text("هل تريد حذف ${pendingDeleteLabel ?: "هذا العنصر"}؟ لن يتم الحذف إلا بعد التأكيد.") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteAction?.invoke()
                        pendingDeleteAction = null
                        pendingDeleteLabel = null
                    },
                    modifier = Modifier.testTag("confirm_delete_debt_item_button")
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingDeleteAction = null
                    pendingDeleteLabel = null
                }) { Text("إلغاء") }
            }
        )
    }

    editingCreditorInvoiceId?.let { invoiceId ->
        AlertDialog(
            onDismissRequest = { editingCreditorInvoiceId = null; editInvoiceLines.clear() },
            title = { Text("تعديل الفاتورة") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = editInvoiceCreditor, onValueChange = { editInvoiceCreditor = it }, label = { Text("اسم المحل") }, singleLine = true)
                    OutlinedTextField(value = editInvoiceDate, onValueChange = { editInvoiceDate = it }, label = { Text("التاريخ (YYYY-MM-DD)") }, singleLine = true)
                    ExposedDropdownMenuBox(
                        expanded = editInvoiceActivityMenuExpanded,
                        onExpandedChange = { editInvoiceActivityMenuExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = editInvoiceActivity,
                            onValueChange = {
                                editInvoiceActivity = it
                                editInvoiceActivityMenuExpanded = true
                            },
                            label = { Text("التصنيف") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = editInvoiceActivityMenuExpanded) },
                            singleLine = true,
                            modifier = Modifier.menuAnchor().fillMaxWidth().testTag("edit_invoice_activity_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = editInvoiceActivityMenuExpanded,
                            onDismissRequest = { editInvoiceActivityMenuExpanded = false }
                        ) {
                            allDebtActivities
                                .filter { it.contains(editInvoiceActivity, ignoreCase = true) }
                                .forEach { activity ->
                                    DropdownMenuItem(
                                        text = { Text(activity) },
                                        onClick = {
                                            editInvoiceActivity = activity
                                            editInvoiceActivityMenuExpanded = false
                                        }
                                    )
                                }
                        }
                    }
                    Text("المواد", fontWeight = FontWeight.Bold)
                    editInvoiceLines.forEachIndexed { index, line ->
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)) {
                            Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("المادة ${index + 1}", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                    if (editInvoiceLines.size > 1) IconButton(onClick = { editInvoiceLines.removeAt(index) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف المادة")
                                    }
                                }
                                OutlinedTextField(value = line.itemName, onValueChange = { line.itemName = it }, label = { Text("اسم المادة") }, singleLine = true)
                                OutlinedTextField(value = line.quantity, onValueChange = { line.quantity = it }, label = { Text("الكمية") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                                OutlinedTextField(value = line.unitPrice, onValueChange = { line.unitPrice = it }, label = { Text("سعر الوحدة (دج)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                            }
                        }
                    }
                    OutlinedButton(onClick = { editInvoiceLines.add(InvoiceLineDraft()) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Text("إضافة مادة")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = editInvoiceLines.mapNotNull { line ->
                        val quantity = line.quantity.trim().replace(',', '.').toDoubleOrNull()
                        val unitPrice = MoneyFormat.parseToCents(line.unitPrice) ?: 0L
                        if (line.itemName.isBlank() || quantity == null || !quantity.isFinite() || quantity <= 0.0 || unitPrice <= 0L) null
                        else CreditorInvoiceLineInput(line.itemName.trim(), quantity, unitPrice)
                    }
                    if (parsed.size == editInvoiceLines.size && parsed.isNotEmpty()) {
                        viewModel.updateCreditorInvoice(invoiceId, editInvoiceCreditor, editInvoiceDate, editInvoiceActivity, parsed)
                        editingCreditorInvoiceId = null
                        editInvoiceLines.clear()
                    }
                }, enabled = editInvoiceCreditor.isNotBlank() && editInvoiceDate.isNotBlank() &&
                    editInvoiceActivity.isNotBlank() && editInvoiceLines.isNotEmpty() &&
                    editInvoiceLines.all { it.itemName.isNotBlank() && (it.quantity.trim().replace(',', '.').toDoubleOrNull() ?: 0.0) > 0.0 && (MoneyFormat.parseToCents(it.unitPrice) ?: 0L) > 0L }
                ) { Text("حفظ التعديل") }
            },
            dismissButton = {
                TextButton(onClick = { editingCreditorInvoiceId = null; editInvoiceLines.clear() }) { Text("إلغاء") }
            }
        )
    }

    if (showAddFamPurposeDialog) {
        AlertDialog(
            onDismissRequest = { showAddFamPurposeDialog = false },
            title = { Text("إضافة غرض مصروف جديد") },
            text = {
                OutlinedTextField(
                    value = newFamPurpose,
                    onValueChange = { newFamPurpose = it },
                    label = { Text("اسم الغرض") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_family_expense_purpose_input")
                )
            },
            confirmButton = {
                Button(onClick = {
                    val cleaned = newFamPurpose.trim()
                    if (cleaned.isNotEmpty()) {
                        viewModel.addCustomFamilyExpensePurpose(cleaned)
                        famItem = cleaned
                        showAddFamPurposeDialog = false
                    }
                }, modifier = Modifier.testTag("confirm_add_family_expense_purpose_button")) { Text("إضافة") }
            },
            dismissButton = {
                TextButton(onClick = { showAddFamPurposeDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showAddActivityDialog) {
        AlertDialog(
            onDismissRequest = { showAddActivityDialog = false },
            title = { Text("إضافة تسمية دين جديدة") },
            text = {
                OutlinedTextField(
                    value = newActivityLabel,
                    onValueChange = { newActivityLabel = it },
                    label = { Text("اسم التصنيف (مثل: مخبزة، حلاقة، كوزميتيك)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_debt_activity_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = newActivityLabel.trim()
                        if (cleaned.isNotEmpty()) {
                            viewModel.addCustomDebtActivity(cleaned)
                            debtActivity = cleaned
                            showAddActivityDialog = false
                            newActivityLabel = ""
                        }
                    },
                    modifier = Modifier.testTag("confirm_add_debt_activity_button")
                ) { Text("إضافة") }
            },
            dismissButton = {
                TextButton(onClick = { showAddActivityDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (selectedPaymentOperation != null) {
        val operation = selectedPaymentOperation!!
        val operationAmount = operation.sumOf { it.amountCents }
        AlertDialog(
            onDismissRequest = { selectedPaymentOperation = null },
            title = { Text("تفاصيل عملية التسديد") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text("التاريخ: ${operation.maxOfOrNull { it.dateISO }.orEmpty()}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "مبلغ العملية: ${MoneyFormat.formatDzd(operationAmount, privacy)}",
                        modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                        color = IncomeGreen,
                        fontWeight = FontWeight.Bold
                    )
                    HorizontalDivider()
                    operation.forEach { tx ->
                        val debt = tx.homeDebtId?.let { debtId -> state.debts.firstOrNull { it.id == debtId } }
                        val invoiceLine = debt?.let { linkedDebt ->
                            state.creditorInvoiceItems.firstOrNull { it.debtId == linkedDebt.id }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                invoiceLine?.itemName ?: debt?.item ?: tx.name,
                                fontWeight = FontWeight.Bold
                            )
                            if (invoiceLine != null) {
                                Text(
                                    "${invoiceLine.quantity} × ${MoneyFormat.formatDzd(invoiceLine.unitPriceCents, privacy)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "المبلغ المسدد لهذا البند: ${MoneyFormat.formatDzd(tx.amountCents, privacy)}",
                                modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                color = IncomeGreen,
                                style = MaterialTheme.typography.labelMedium
                            )
                            if (debt == null) {
                                Text(
                                    "هذه دفعة قديمة لم يُربط سجلها ببند محدد، لذلك لا يمكن تحديد المواد الخاصة بها بدقة.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (tx != operation.lastOrNull()) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedPaymentOperation = null }) { Text("إغلاق") }
            }
        )
    }

    if (selectedSingleDebtPayment != null) {
        val debt = selectedSingleDebtPayment!!
        val remaining = (debt.amountCents - debt.paidCents).coerceAtLeast(0L)
        val paymentAmount = MoneyFormat.parseToCents(singleDebtPaymentAmount) ?: 0L
        val validPaymentDate = runCatching { java.time.LocalDate.parse(singleDebtPaymentDate) }.isSuccess
        AlertDialog(
            onDismissRequest = {
                selectedSingleDebtPayment = null
                singleDebtPaymentAmount = ""
                singleDebtPaymentDate = ""
            },
            title = { Text("تسديد البند") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(debt.creditor, fontWeight = FontWeight.Bold)
                    Text(debt.item, style = MaterialTheme.typography.bodyMedium)
                    Text("المتبقي: ${MoneyFormat.formatDzd(remaining, privacy)}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = singleDebtPaymentAmount,
                        onValueChange = { singleDebtPaymentAmount = it },
                        label = { Text("مبلغ التسديد (دج)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("single_debt_payment_amount")
                    )
                    OutlinedTextField(
                        value = singleDebtPaymentDate,
                        onValueChange = { singleDebtPaymentDate = it },
                        label = { Text("تاريخ التسديد (YYYY-MM-DD)") },
                        placeholder = { Text(DateUtils.todayISO()) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        modifier = Modifier.fillMaxWidth().testTag("single_debt_payment_date")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.paySingleDebt(
                            debt = debt,
                            paymentCents = paymentAmount,
                            paymentDateISO = singleDebtPaymentDate,
                            requestId = java.util.UUID.randomUUID().toString()
                        )
                        selectedSingleDebtPayment = null
                        singleDebtPaymentAmount = ""
                        singleDebtPaymentDate = ""
                    },
                    enabled = paymentAmount in 1L..remaining && validPaymentDate
                ) { Text("تأكيد التسديد") }
            },
            dismissButton = {
                TextButton(onClick = {
                    selectedSingleDebtPayment = null
                    singleDebtPaymentAmount = ""
                    singleDebtPaymentDate = ""
                }) { Text("إلغاء") }
            }
        )
    }

    if (selectedInvoicePaymentDebt != null) {
        val debt = selectedInvoicePaymentDebt!!
        val remaining = (debt.amountCents - debt.paidCents).coerceAtLeast(0L)
        AlertDialog(
            onDismissRequest = { selectedInvoicePaymentDebt = null; invoicePaymentAmount = "" },
            title = { Text("تسديد صنف الفاتورة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(debt.item, fontWeight = FontWeight.Bold)
                    Text("المبلغ الأصلي: ${MoneyFormat.formatDzd(debt.amountCents, privacy)}")
                    Text("المدفوع: ${MoneyFormat.formatDzd(debt.paidCents, privacy)}")
                    Text("المتبقي: ${MoneyFormat.formatDzd(remaining, privacy)}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = invoicePaymentAmount,
                        onValueChange = { invoicePaymentAmount = it },
                        label = { Text("مبلغ التسديد (دج)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("invoice_line_payment_amount")
                    )
                }
            },
            confirmButton = {
                val amount = MoneyFormat.parseToCents(invoicePaymentAmount) ?: 0L
                Button(
                    onClick = {
                        viewModel.payCreditorInvoiceItem(
                            debtId = debt.id,
                            paymentCents = amount,
                            requestId = java.util.UUID.randomUUID().toString()
                        )
                        selectedInvoicePaymentDebt = null
                        invoicePaymentAmount = ""
                    },
                    enabled = amount in 1L..remaining
                ) { Text("تأكيد التسديد") }
            },
            dismissButton = {
                TextButton(onClick = { selectedInvoicePaymentDebt = null; invoicePaymentAmount = "" }) { Text("إلغاء") }
            }
        )
    }

    if (payingCreditor != null) {
        val (group, isRec) = payingCreditor!!
        AlertDialog(
            onDismissRequest = { payingCreditor = null; payingRequestId = "" },
            title = { Text(if (isRec && group.debts.all { it.kind == "personal_loan" }) "استرجاع قرض: ${group.creditor}" else if (isRec && group.debts.any { it.kind == "personal_loan" }) "تحصيل / استرجاع من: ${group.creditor}" else if (isRec) "تحصيل مستحق: ${group.creditor}" else "تسديد دين: ${group.creditor}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("المتبقي: ${MoneyFormat.formatDzd(group.remainingCents, privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier)
                    OutlinedTextField(
                        value = payAmountText,
                        onValueChange = { payAmountText = it },
                        label = { Text(if (isRec && group.debts.all { it.kind == "personal_loan" }) "المبلغ المسترجع (دج)" else if (isRec && group.debts.any { it.kind == "personal_loan" }) "المبلغ المسترجع / المحصّل (دج)" else if (isRec) "المبلغ المحصّل (دج)" else "المبلغ المدفوع (دج)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cents = MoneyFormat.parseToCents(payAmountText) ?: 0L
                    viewModel.payCreditorAmount(
                        group.creditor, cents, isRec, payingRequestId,
                        isLoan = group.debts.all { it.kind == "personal_loan" }
                    )
                    payingCreditor = null
                    payingRequestId = ""
                }) { Text(if (isRec && group.debts.all { it.kind == "personal_loan" }) "إرجاع إلى الرصيد" else if (isRec && group.debts.any { it.kind == "personal_loan" }) "تسجيل التحصيل والاسترجاع" else if (isRec) "إضافة للخزينة" else "تسديد من الخزينة") }
            },
            dismissButton = { TextButton(onClick = { payingCreditor = null; payingRequestId = "" }) { Text("إلغاء") } }
        )
    }

    if (!previewPhotoUri.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = { previewPhotoUri = null },
            title = { Text("صورة ورقة الكريدي") },
            text = {
                AsyncImage(
                    model = previewPhotoUri,
                    contentDescription = "معاينة ورقة الكريدي",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            },
            confirmButton = {
                TextButton(onClick = { previewPhotoUri = null }) { Text("إغلاق") }
            }
        )
    }
}
}
}

private class InvoiceLineDraft {
    var itemName by mutableStateOf("")
    var quantity by mutableStateOf("1")
    var unitPrice by mutableStateOf("")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreditorInvoicesSection(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    var creditor by remember { mutableStateOf("") }
    var invoiceDate by remember { mutableStateOf(DateUtils.todayISO()) }
    var activity by remember { mutableStateOf(CatalogDefaults.defaultDebtActivities.first()) }
    var activityExpanded by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    val lines = remember { mutableStateListOf(InvoiceLineDraft()) }
    var selectedPaymentDebt by remember { mutableStateOf<CreditorDebtEntity?>(null) }
    var paymentAmount by remember { mutableStateOf("") }
    var pendingInvoiceDelete by remember { mutableStateOf<Long?>(null) }

    fun parsedLines(): List<CreditorInvoiceLineInput> = lines.mapNotNull { line ->
        val quantityValue = line.quantity.trim().replace(',', '.').toDoubleOrNull()
        val unitPrice = MoneyFormat.parseToCents(line.unitPrice) ?: 0L
        if (line.itemName.isBlank() || quantityValue == null || unitPrice <= 0L) null
        else CreditorInvoiceLineInput(line.itemName.trim(), quantityValue, unitPrice)
    }

    val invoiceRecentCreditors = remember(state.debts) {
        state.debts.map { it.creditor.trim() }.filter { it.isNotEmpty() }.distinct().take(8)
    }

    val previewTotal = lines.sumOf { line ->
        val quantityValue = line.quantity.trim().replace(',', '.').toDoubleOrNull()
        val unitPrice = MoneyFormat.parseToCents(line.unitPrice) ?: 0L
        if (quantityValue == null || !quantityValue.isFinite() || quantityValue <= 0.0 || unitPrice <= 0L) 0L
        else runCatching {
            java.math.BigDecimal.valueOf(quantityValue)
                .multiply(java.math.BigDecimal.valueOf(unitPrice))
                .setScale(0, java.math.RoundingMode.HALF_UP)
                .longValueExact()
        }.getOrDefault(0L)
    }

    SandooqiCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader(
                title = "فواتير مشتريات المحلات بالدين",
                subtitle = "سجّل عدة أصناف في فاتورة واحدة، والدفع يُخصم عند التسديد فقط",
                icon = Icons.Rounded.ReceiptLong
            )
            OutlinedTextField(
                value = creditor,
                onValueChange = { creditor = it },
                label = { Text("اسم المحل / الدائن") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("invoice_creditor_input")
            )
            if (invoiceRecentCreditors.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    invoiceRecentCreditors.forEach { recent ->
                        AssistChip(onClick = { creditor = recent }, label = { Text(recent) })
                    }
                }
            }
            OutlinedTextField(
                value = invoiceDate,
                onValueChange = { invoiceDate = it },
                label = { Text("تاريخ الفاتورة") },
                placeholder = { Text("YYYY-MM-DD") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("invoice_date_input")
            )
            ExposedDropdownMenuBox(
                expanded = activityExpanded,
                onExpandedChange = { activityExpanded = !activityExpanded }
            ) {
                OutlinedTextField(
                    value = activity,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("تصنيف الفاتورة") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = activityExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth().testTag("invoice_activity_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = activityExpanded,
                    onDismissRequest = { activityExpanded = false }
                ) {
                    CatalogDefaults.defaultDebtActivities.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = { activity = option; activityExpanded = false }
                        )
                    }
                }
            }

            Text("أصناف الفاتورة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            lines.forEachIndexed { index, line ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("الصنف ${index + 1}", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                            if (lines.size > 1) {
                                IconButton(onClick = { lines.removeAt(index) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف الصنف")
                                }
                            }
                        }
                        OutlinedTextField(
                            value = line.itemName,
                            onValueChange = { line.itemName = it },
                            label = { Text("اسم الصنف") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("invoice_item_name_$index")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = line.quantity,
                                onValueChange = { line.quantity = it },
                                label = { Text("الكمية") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(0.8f)
                            )
                            OutlinedTextField(
                                value = line.unitPrice,
                                onValueChange = { line.unitPrice = it },
                                label = { Text("سعر الوحدة (دج)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1.2f)
                            )
                        }
                        val quantityValue = line.quantity.trim().replace(',', '.').toDoubleOrNull()
                        val unitPrice = MoneyFormat.parseToCents(line.unitPrice) ?: 0L
                        val lineTotal = if (quantityValue != null && quantityValue.isFinite() && quantityValue > 0.0 && unitPrice > 0L) {
                            runCatching {
                                java.math.BigDecimal.valueOf(quantityValue)
                                    .multiply(java.math.BigDecimal.valueOf(unitPrice))
                                    .setScale(0, java.math.RoundingMode.HALF_UP)
                                    .longValueExact()
                            }.getOrDefault(0L)
                        } else 0L
                        Text(
                            "مجموع الصنف: ${MoneyFormat.formatDzd(lineTotal, state.settings.privacyMode)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = { lines.add(InvoiceLineDraft()) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("إضافة صنف آخر")
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("ملاحظة للفاتورة (اختياري)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 1,
                maxLines = 3
            )
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("إجمالي الفاتورة", fontWeight = FontWeight.Bold)
                    Text(
                        MoneyFormat.formatDzd(previewTotal, state.settings.privacyMode),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            SandooqiActionButton(
                onClick = {
                    viewModel.addCreditorInvoice(
                        creditor = creditor,
                        invoiceDateISO = invoiceDate,
                        activity = activity,
                        note = note,
                        items = parsedLines()
                    )
                },
                enabled = creditor.isNotBlank() && previewTotal > 0L && parsedLines().size == lines.size,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_creditor_invoice_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("حفظ الفاتورة كدين دون خصم من الرصيد")
            }

            if (state.creditorInvoices.isNotEmpty()) {
                Divider()
                Text("ملخص حساب كل محل", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                state.creditorInvoices.groupBy { it.creditor.trim() }.toSortedMap().forEach { (shopName, shopInvoices) ->
                    val shopInvoiceIds = shopInvoices.map { it.id }.toSet()
                    val shopItems = state.creditorInvoiceItems.filter { it.invoiceId in shopInvoiceIds }
                    val shopDebtIds = shopItems.map { it.debtId }.toSet()
                    val shopTotal = shopInvoices.sumOf { it.totalCents }
                    val shopPaid = shopItems.sumOf { item ->
                        state.debts.firstOrNull { it.id == item.debtId }?.paidCents ?: 0L
                    }
                    val shopRemaining = (shopTotal - shopPaid).coerceAtLeast(0L)
                    val shopPayments = state.transactions
                        .filter { it.accountId == "family" && it.type == "out" && it.homeDebtId != null && it.homeDebtId in shopDebtIds }
                        .sortedWith(compareByDescending<com.example.data.local.TransactionEntity> { it.dateISO }.thenByDescending { it.id })
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(shopName, fontWeight = FontWeight.Bold)
                            Text("الفواتير: ${shopInvoices.size}  •  الإجمالي: ${MoneyFormat.formatDzd(shopTotal, state.settings.privacyMode)}")
                            Text("المدفوع: ${MoneyFormat.formatDzd(shopPaid, state.settings.privacyMode)}  •  المتبقي: ${MoneyFormat.formatDzd(shopRemaining, state.settings.privacyMode)}", fontWeight = FontWeight.SemiBold)
                            if (shopPayments.isNotEmpty()) {
                                Divider()
                                Text("سجل دفعات المحل", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                shopPayments.forEach { payment ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(payment.name, style = MaterialTheme.typography.bodySmall)
                                            Text(payment.dateISO, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(MoneyFormat.formatDzd(payment.amountCents, state.settings.privacyMode), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
                Divider()
                Text("سجل فواتير المحلات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                state.creditorInvoices.forEach { invoice ->
                    val invoiceItems = state.creditorInvoiceItems.filter { it.invoiceId == invoice.id }
                    val paid = invoiceItems.sumOf { item ->
                        state.debts.firstOrNull { it.id == item.debtId }?.paidCents ?: 0L
                    }
                    val remaining = (invoice.totalCents - paid).coerceAtLeast(0L)
                    val invoiceDebtIdsForDelete = invoiceItems.map { it.debtId }.toSet()
                    val canDeleteInvoice = invoiceItems.isNotEmpty() &&
                        invoiceItems.all { item -> state.debts.firstOrNull { it.id == item.debtId }?.paidCents == 0L } &&
                        state.transactions.none { it.homeDebtId != null && it.homeDebtId in invoiceDebtIdsForDelete }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(invoice.creditor, fontWeight = FontWeight.Bold)
                                    Text(invoice.invoiceDateISO, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        MoneyFormat.formatDzd(invoice.totalCents, state.settings.privacyMode),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (canDeleteInvoice) {
                                        IconButton(
                                            onClick = {
                                                pendingInvoiceDelete = invoice.id
                                            },
                                            modifier = Modifier.testTag("delete_supplier_invoice_${invoice.id}")
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف الفاتورة غير المسددة", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                            Text(
                                "المدفوع: ${MoneyFormat.formatDzd(paid, state.settings.privacyMode)}  •  المتبقي: ${MoneyFormat.formatDzd(remaining, state.settings.privacyMode)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            invoiceItems.forEach { invoiceItem ->
                                val debt = state.debts.firstOrNull { it.id == invoiceItem.debtId }
                                val itemPaid = debt?.paidCents ?: 0L
                                val itemRemaining = (invoiceItem.totalCents - itemPaid).coerceAtLeast(0L)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        "${invoiceItem.itemName} • ${invoiceItem.quantity} × ${MoneyFormat.formatDzd(invoiceItem.unitPriceCents, state.settings.privacyMode)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            "الإجمالي: ${MoneyFormat.formatDzd(invoiceItem.totalCents, state.settings.privacyMode)} • المدفوع: ${MoneyFormat.formatDzd(itemPaid, state.settings.privacyMode)} • الباقي: ${MoneyFormat.formatDzd(itemRemaining, state.settings.privacyMode)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (itemRemaining > 0L && debt != null) {
                                            TextButton(onClick = {
                                                selectedPaymentDebt = debt
                                                paymentAmount = MoneyFormat.formatDzd(itemRemaining, false).replace(" دج", "")
                                            }) { Text("تسديد") }
                                        }
                                    }
                                }
                            }
                            val invoiceDebtIds = invoiceItems.map { it.debtId }.toSet()
                            val invoicePayments = state.transactions
                                .filter { it.accountId == "family" && it.type == "out" && it.homeDebtId != null && it.homeDebtId in invoiceDebtIds }
                                .sortedWith(compareByDescending<com.example.data.local.TransactionEntity> { it.dateISO }.thenByDescending { it.id })
                            if (invoicePayments.isNotEmpty()) {
                                Divider()
                                Text("سجل تسديدات هذه الفاتورة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                invoicePayments.forEach { payment ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(payment.name, style = MaterialTheme.typography.bodySmall)
                                            Text(payment.dateISO, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(
                                            MoneyFormat.formatDzd(payment.amountCents, state.settings.privacyMode),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val debtToPay = selectedPaymentDebt
    if (debtToPay != null) {
        val remaining = (debtToPay.amountCents - debtToPay.paidCents).coerceAtLeast(0L)
        AlertDialog(
            onDismissRequest = { selectedPaymentDebt = null; paymentAmount = "" },
            title = { Text("تسديد صنف من الفاتورة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${debtToPay.item} • المتبقي: ${MoneyFormat.formatDzd(remaining, state.settings.privacyMode)}")
                    OutlinedTextField(
                        value = paymentAmount,
                        onValueChange = { paymentAmount = it },
                        label = { Text("مبلغ التسديد (دج)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cents = MoneyFormat.parseToCents(paymentAmount) ?: 0L
                    viewModel.payCreditorInvoiceItem(
                        debtId = debtToPay.id,
                        paymentCents = cents,
                        requestId = java.util.UUID.randomUUID().toString()
                    )
                    selectedPaymentDebt = null
                    paymentAmount = ""
                }, enabled = (MoneyFormat.parseToCents(paymentAmount) ?: 0L) in 1L..remaining) {
                    Text("تأكيد التسديد")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedPaymentDebt = null; paymentAmount = "" }) { Text("إلغاء") }
            }
        )
    }

    pendingInvoiceDelete?.let { invoiceId ->
        AlertDialog(
            onDismissRequest = { pendingInvoiceDelete = null },
            title = { Text("حذف فاتورة مشتريات") },
            text = { Text("هل تريد حذف هذه الفاتورة وأصنافها؟ لن يُسمح بالحذف إذا وُجد أي تسديد أو حركة مرتبطة بها.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteCreditorInvoice(invoiceId)
                        pendingInvoiceDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("حذف الفاتورة") }
            },
            dismissButton = {
                TextButton(onClick = { pendingInvoiceDelete = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun InstallmentPlanCard(
    plan: FacPlanEntity,
    currentYM: String,
    privacy: Boolean,
    onPay: () -> Unit,
    onDelete: () -> Unit
) {
    val isService = plan.planType == "srv"
    val badgeColor = if (isService) GoldAccent else MaterialTheme.colorScheme.primary
    val badgeLabel = if (isService) "خدمات" else "فاسيليتي"
    val totalMonthsSafe = plan.totalMonths.coerceAtLeast(1)
    val remainingMonths = (plan.totalMonths - plan.paidMonths).coerceAtLeast(0)
    val remainingTotalCents = remainingMonths.toLong() * plan.installmentCents
    val isCompleted = plan.paidMonths >= plan.totalMonths
    val isPaidThisMonth = plan.lastPaidYM == currentYM
    val progress = (plan.paidMonths.toFloat() / totalMonthsSafe.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "plan_progress_${plan.id}"
    )

    SandooqiCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(plan.name, style = MaterialTheme.typography.titleSmall)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = badgeColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${plan.paidMonths}/${plan.totalMonths} شهر • ${MoneyFormat.formatDzd(plan.installmentCents, privacy)} شهرياً", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        if (isCompleted) "خطة مكتملة بالكامل"
                        else "المتبقي: $remainingMonths أشهر (${MoneyFormat.formatDzd(remainingTotalCents, privacy)})", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isCompleted) IncomeGreen else badgeColor
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isCompleted && !isPaidThisMonth) {
                        Button(
                            onClick = onPay,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("pay_plan_${plan.id}")
                        ) { Text("خصم قسط") }
                    } else if (!isCompleted && isPaidThisMonth) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = IncomeGreen.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "مدفوع هذا الشهر",
                                style = MaterialTheme.typography.labelSmall,
                                color = IncomeGreen,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_plan_${plan.id}")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف")
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "نسبة الإنجاز",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isCompleted) IncomeGreen else badgeColor,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            LinearProgressIndicator(
                progress = { animatedProgress },
                color = if (isCompleted) IncomeGreen else badgeColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
        }
    }
}

