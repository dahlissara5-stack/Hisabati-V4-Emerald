package com.example.ui.screens

import com.example.ui.components.SectionPdfExportButton
import com.example.ui.components.FinanceAreaSwitcher
import com.example.ui.components.RecordActionIconButton
import com.example.ui.components.SandooqiActionButton

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.SeasonalBudgetEntity
import com.example.domain.BalanceSummaryCalculator
import com.example.domain.CatalogDefaults
import com.example.domain.BudgetEnvelopeItem
import com.example.domain.DateUtils
import com.example.domain.MoneyFormat
import com.example.ui.components.SandooqiCard
import com.example.ui.components.SectionHeader
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel
import com.example.ui.theme.LocalSandooqiVisualIdentity
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    val privacy = state.settings.privacyMode
    val darkFinance = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val visualIdentity = LocalSandooqiVisualIdentity.current
    var monthlyText by remember(state.settings.monthlyFamilyBudgetCents) {
        mutableStateOf(MoneyFormat.formatNumberOnly(state.settings.monthlyFamilyBudgetCents))
    }
    var weeklyText by remember(state.settings.weeklyFamilyBudgetCents) {
        mutableStateOf(
            if (state.settings.weeklyFamilyBudgetCents > 0L) MoneyFormat.formatNumberOnly(state.settings.weeklyFamilyBudgetCents) else ""
        )
    }

    var newGoalName by remember { mutableStateOf("") }
    var newGoalTarget by remember { mutableStateOf("") }

    var actionGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var isWithdraw by remember { mutableStateOf(false) }
    var goalAmtText by remember { mutableStateOf("") }
    var goalAccount by remember { mutableStateOf("family") }

    var seasonName by remember { mutableStateOf(CatalogDefaults.seasonalOccasions.first().first) }
    var seasonEmoji by remember { mutableStateOf(CatalogDefaults.seasonalOccasions.first().second) }
    var seasonTarget by remember { mutableStateOf("") }
    var seasonYm by remember { mutableStateOf(DateUtils.shiftYM(state.currentYM, 2)) }

    var fundingSeason by remember { mutableStateOf<SeasonalBudgetEntity?>(null) }
    var seasonFundAmt by remember { mutableStateOf("") }

    var showEditBudgetDialog by remember { mutableStateOf(false) }
    var budgetDialogText by remember(state.settings.monthlyFamilyBudgetCents) {
        mutableStateOf(
            if (state.settings.monthlyFamilyBudgetCents > 0L) MoneyFormat.formatNumberOnly(state.settings.monthlyFamilyBudgetCents) else ""
        )
    }
    var newEnvName by remember { mutableStateOf("") }
    var newEnvAmt by remember { mutableStateOf("") }
    var newEnvCategory by remember { mutableStateOf("") }
    var envelopeNameMenuExpanded by remember { mutableStateOf(false) }
    var showNewEnvelopeLabelDialog by remember { mutableStateOf(false) }
    var newEnvelopeLabelText by remember { mutableStateOf("") }
    var activeEnvelope by remember { mutableStateOf<BudgetEnvelopeItem?>(null) }
    var envelopeAction by remember { mutableStateOf("") }
    var envelopeActionAmount by remember { mutableStateOf("") }
    var envelopeActionDescription by remember { mutableStateOf("") }
    var envelopeTargetId by remember { mutableStateOf<Long?>(null) }
    var envelopeTargetMenuExpanded by remember { mutableStateOf(false) }

    // The budget overview follows current total wealth, not a fixed monthly income cap.
    // The monthly spending limit remains a separate setting used by the Expenses screen.
    val effectiveBudgetTotalCents = (
        state.currentReport.combinedBalanceCents + state.totalSavingsCents
    ).coerceAtLeast(0L)
    // Only money actually reserved in envelope balances is counted as allocated.
    // The envelope amount is a spending cap, not proof that cash has been set aside.
    val allocatedSumCents = state.budgetEnvelopeBalances.values.sumOf { it.coerceAtLeast(0L) }
    // Reserved envelope cash is already part of total wealth, but is not freely spendable.
    val plannedRemainingBudgetCents = effectiveBudgetTotalCents - allocatedSumCents
    // Keep the available-cash calculation identical to the dashboard.
    // Legacy personal history is already included in the family account balance.
    val mainAccountBalanceCents = state.currentReport.family.balanceCents
    val remainingBudgetCents = BalanceSummaryCalculator.availableMainBalanceCents(
        mainAccountBalanceCents, state.budgetEnvelopeBalances.values
    )
    val allocatedFraction = if (effectiveBudgetTotalCents > 0L) {
        (allocatedSumCents.toFloat() / effectiveBudgetTotalCents.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedAllocatedFraction by animateFloatAsState(
        targetValue = allocatedFraction,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "budget_allocated_progress"
    )
    val allocatedPct = if (effectiveBudgetTotalCents > 0L) {
        ((allocatedSumCents * 100.0) / effectiveBudgetTotalCents).toInt()
    } else 0
    val openDebtsAlertCount = state.creditorGroups.count { it.remainingCents > 0L }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 136.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            FinanceAreaSwitcher(
                selectedBudget = true,
                onSelectTreasury = { viewModel.selectTab(com.example.ui.viewmodel.MainNavTab.TREASURY) },
                onSelectBudget = { viewModel.selectTab(com.example.ui.viewmodel.MainNavTab.BUDGET) },
                language = state.settings.language
            )
        }
        item {
            com.example.ui.components.FintechScreenHeader(
                title = "تنظيم الميزانية والادخار",
                subtitle = "توزيع الأموال ومتابعة المخصصات وأهداف الادخار",
                icon = Icons.Rounded.Savings
            )
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().shadow(12.dp, RoundedCornerShape(visualIdentity.cardRadius.coerceIn(16, 32).dp)),
                shape = RoundedCornerShape(visualIdentity.cardRadius.coerceIn(16, 32).dp),
                color = MaterialTheme.colorScheme.primary,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.tertiary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(17.dp),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)),
                            modifier = Modifier.shadow(6.dp, RoundedCornerShape(17.dp))
                        ) {
                            Icon(
                                Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(14.dp).size(30.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "خطّط أموالك بثقة",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Text(
                                "نظّم المخصصات وتابع أهداف الادخار",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.86f)
                            )
                        }
                        Icon(
                            Icons.Rounded.AutoGraph,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f),
                            modifier = Modifier.size(27.dp)
                        )
                    }
                }
            }
        }
        item {
            SectionPdfExportButton(
                title = "تنظيم الميزانية والادخار",
                fileName = "Hisabati_Budget_${state.currentYM}.pdf",
                details = buildList {
                    add("الفترة: ${DateUtils.formatYM(state.currentYM)}")
                    add("الميزانية الشهرية: ${MoneyFormat.formatDzd(state.settings.monthlyFamilyBudgetCents, false)}")
                    add("الميزانية الأسبوعية: ${MoneyFormat.formatDzd(state.settings.weeklyFamilyBudgetCents, false)}")
                    add("ميزانية السوق: ${MoneyFormat.formatDzd(state.settings.marketBudgetCents, false)}")
                    add("إجمالي المخصصات: ${MoneyFormat.formatDzd(state.settings.budgetEnvelopes.sumOf { it.amountCents }, false)}")
                    add("")
                    add("تنظيم الميزانية")
                    state.settings.budgetEnvelopes.forEach { envelope ->
                        add("${envelope.name} | الفئة: ${envelope.expenseCategory} | المبلغ المخصص: ${MoneyFormat.formatDzd(envelope.amountCents, false)}")
                    }
                    add("")
                    add("أهداف الادخار")
                    add("إجمالي المدخرات: ${MoneyFormat.formatDzd(state.totalSavingsCents, false)}")
                    state.goals.forEach { goal ->
                        add("${goal.name} | الهدف: ${MoneyFormat.formatDzd(goal.targetCents, false)} | المدخر: ${MoneyFormat.formatDzd(goal.savedCents, false)} | المتبقي: ${MoneyFormat.formatDzd((goal.targetCents - goal.savedCents).coerceAtLeast(0L), false)} | الموعد: ${goal.deadlineYM}")
                    }
                    add("")
                    add("الميزانيات الموسمية")
                    state.seasonalBudgets.forEach { season ->
                        add("${season.name} | المستهدف: ${MoneyFormat.formatDzd(season.targetCents, false)} | المدخر: ${MoneyFormat.formatDzd(season.savedCents, false)} | الشهر المستهدف: ${season.targetYM}")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Monthly Budget Organizer (matching V12 design)
        item {
            SandooqiCard {
                Spacer(Modifier.height(2.dp))
                SandooqiActionButton(
                    onClick = {
                        budgetDialogText = if (state.settings.monthlyFamilyBudgetCents > 0L) {
                            MoneyFormat.formatNumberOnly(state.settings.monthlyFamilyBudgetCents)
                        } else ""
                        showEditBudgetDialog = true
                    },
                    modifier = Modifier.heightIn(min = 44.dp).testTag("edit_monthly_budget_button")
                ) {
                    Text("تعديل مبلغ الميزانية")
                }
                Spacer(Modifier.height(12.dp))

                // Flat, readable overview with full-width values.
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    @Composable
                    fun BudgetOverviewRow(
                        title: String,
                        value: String,
                        icon: androidx.compose.ui.graphics.vector.ImageVector,
                        accent: androidx.compose.ui.graphics.Color,
                        privacyMode: Boolean = false
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accent.copy(alpha = 0.12f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(
                                title,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                value,
                                modifier = (if (privacyMode) Modifier.blur(7.dp) else Modifier).widthIn(max = 190.dp),
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                maxLines = 2,
                                softWrap = true,
                                textAlign = androidx.compose.ui.text.style.TextAlign.End
                            )
                        }
                    }
                    BudgetOverviewRow(
                        "إجمالي الثروة",
                        MoneyFormat.formatDzd(effectiveBudgetTotalCents, privacy),
                        Icons.Rounded.AccountBalanceWallet,
                        MaterialTheme.colorScheme.primary,
                        privacy
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    BudgetOverviewRow(
                        "المخصص فعلياً",
                        MoneyFormat.formatDzd(allocatedSumCents, privacy),
                        Icons.Rounded.PieChart,
                        MaterialTheme.colorScheme.tertiary,
                        privacy
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    BudgetOverviewRow(
                        "المتاح فعلياً",
                        MoneyFormat.formatDzd(remainingBudgetCents, privacy),
                        Icons.Rounded.Savings,
                        if (remainingBudgetCents >= 0L) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                        privacy
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "نسبة التوزيع من الميزانية",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$allocatedPct%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (plannedRemainingBudgetCents >= 0L) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { animatedAllocatedFraction },
                    color = if (plannedRemainingBudgetCents >= 0L) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50))
                )

                Spacer(Modifier.height(14.dp))

                // Envelope cards
                SectionHeader(title = "تنظيم الميزانية")
                Spacer(Modifier.height(8.dp))
                state.settings.budgetEnvelopes.forEach { env ->
                    val envBalanceCents = state.budgetEnvelopeBalances[env.id] ?: 0L
                    val envSpentCents = if (env.expenseCategory.isNotBlank()) state.transactions.filter { it.ym == state.currentYM && it.accountId == "family" && it.type == "out" && it.category != "debt_payment" && it.expenseCategory == env.expenseCategory }.sumOf { it.amountCents } else 0L
                    val envRemainingCents = env.amountCents - envSpentCents
                    val envSpendPct = if (env.amountCents > 0L) (envSpentCents * 100.0 / env.amountCents).toInt() else 0
                    val envAccent = when (env.name.length % 4) {
                        0 -> MaterialTheme.colorScheme.primary
                        1 -> MaterialTheme.colorScheme.tertiary
                        2 -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.secondary
                    }

                    var envAmtText by remember(env.id, env.amountCents) {
                        mutableStateOf(MoneyFormat.formatNumberOnly(env.amountCents))
                    }
                    val envPct = if (effectiveBudgetTotalCents > 0L) {
                        ((env.amountCents * 100.0) / effectiveBudgetTotalCents).toInt()
                    } else 0

                    Surface(
                        shape = RoundedCornerShape(visualIdentity.cardRadius.coerceIn(14, 30).dp),
                        color = envAccent.copy(alpha = if (darkFinance) 0.13f else 0.065f),
                        border = BorderStroke(1.dp, envAccent.copy(alpha = 0.38f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .shadow(8.dp, RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(11.dp),
                                        color = envAccent.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, envAccent.copy(alpha = 0.24f)),
                                        modifier = Modifier.shadow(3.dp, RoundedCornerShape(11.dp))
                                    ) {
                                        Icon(
                                            Icons.Rounded.Category,
                                            contentDescription = null,
                                            tint = envAccent,
                                            modifier = Modifier.padding(9.dp).size(19.dp)
                                        )
                                    }
                                    Text(
                                        text = env.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        softWrap = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Text(
                                            text = "$envPct%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.deleteBudgetEnvelope(env.id) },
                                    modifier = Modifier.testTag("delete_envelope_${env.id}")
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف التخصيص")
                                }
                            }

                            if (env.expenseCategory.isNotBlank()) {
                                Text("الفئة: ${env.expenseCategory}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("المصروف", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(MoneyFormat.formatDzd(envSpentCents), modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error, maxLines = 2, softWrap = true)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("الميزانية", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(MoneyFormat.formatDzd(env.amountCents), modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 2, softWrap = true)
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("المتبقي من سقف البند", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(MoneyFormat.formatDzd(envRemainingCents), modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold, color = if (envRemainingCents < 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary, maxLines = 2, softWrap = true)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("الرصيد المخصص", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(MoneyFormat.formatDzd(envBalanceCents), modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 2, softWrap = true)
                                        }
                                    }
                                }
                                LinearProgressIndicator(progress = { if (env.amountCents > 0L) (envSpentCents.toFloat() / env.amountCents.toFloat()).coerceIn(0f, 1f) else 0f }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)), color = if (envSpendPct >= 100) MaterialTheme.colorScheme.error else if (envSpendPct >= 80) MaterialTheme.colorScheme.tertiary else envAccent, trackColor = MaterialTheme.colorScheme.surfaceVariant)
                                if (env.amountCents > 0L) {
                                    Text("نسبة استهلاك التخصيص: $envSpendPct%", style = MaterialTheme.typography.labelSmall, color = if (envSpendPct >= 100) MaterialTheme.colorScheme.error else if (envSpendPct >= 80) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            } else {
                                Text("اربط فئة المصروف لعرض الاستهلاك", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = envAmtText,
                                    onValueChange = {
                                        envAmtText = it
                                        val parsed = MoneyFormat.parseToCents(it)
                                        if (parsed != null) {
                                            viewModel.updateBudgetEnvelopeAmount(env.id, parsed)
                                        }
                                    },
                                    suffix = { Text("دج") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth().testTag("envelope_amount_${env.id}")
                                )
                                OutlinedButton(
                                    onClick = {
                                        val parsed = (MoneyFormat.parseToCents(envAmtText) ?: env.amountCents).coerceAtLeast(0L)
                                        if (parsed != env.amountCents) {
                                            viewModel.updateBudgetEnvelopeAmount(env.id, parsed)
                                        }
                                        // Allocate only the shortfall between the target and the
                                        // amount already reserved; repeated taps cannot duplicate it.
                                        val amountToAllocate = (parsed - envBalanceCents).coerceAtLeast(0L)
                                        if (amountToAllocate > 0L) {
                                            viewModel.deductBudgetEnvelopeFromTreasury(env.copy(amountCents = amountToAllocate))
                                        } else {
                                            viewModel.showToast("المبلغ المحدد مخصص بالكامل لهذا البند بالفعل")
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("deduct_envelope_${env.id}")
                                ) {
                                    Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تخصيص من الخزينة", maxLines = 1)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TextButton(onClick = {
                                    activeEnvelope = env; envelopeAction = "income"; envelopeActionAmount = ""; envelopeActionDescription = ""
                                }) { Text("إضافة دخل") }
                                TextButton(onClick = {
                                    activeEnvelope = env; envelopeAction = "purchase"; envelopeActionAmount = ""; envelopeActionDescription = ""
                                }) { Text("شراء") }
                                TextButton(onClick = {
                                    activeEnvelope = env; envelopeAction = "withdraw"; envelopeActionAmount = ""; envelopeActionDescription = ""
                                }) { Text("سحب") }
                                TextButton(onClick = {
                                    activeEnvelope = env; envelopeAction = "transfer"; envelopeActionAmount = ""; envelopeActionDescription = ""; envelopeTargetId = null
                                }) { Text("تحويل") }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                val standardEnvelopeNames = listOf(
                    "الكراء", "المصروف", "خضر", "لحوم", "مواد غذائية",
                    "إنترنت", "إكسسوارات آلة خياطة", "كهرباء", "غاز", "ديون", "توفير"
                )
                val availableEnvelopeNames = standardEnvelopeNames.filter { candidate ->
                    state.settings.budgetEnvelopes.none { it.name.equals(candidate, ignoreCase = true) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExposedDropdownMenuBox(
                        expanded = envelopeNameMenuExpanded,
                        onExpandedChange = { envelopeNameMenuExpanded = !envelopeNameMenuExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = newEnvName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("اختر بند الميزانية") },
                            placeholder = { Text("اختر تسمية من القائمة") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = envelopeNameMenuExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth().testTag("new_envelope_name_input")
                        )
                        ExposedDropdownMenu(
                            expanded = envelopeNameMenuExpanded,
                            onDismissRequest = { envelopeNameMenuExpanded = false }
                        ) {
                            availableEnvelopeNames.forEach { name ->
                                DropdownMenuItem(
                                    text = { Text(name) },
                                    onClick = {
                                        newEnvName = name
                                        envelopeNameMenuExpanded = false
                                    }
                                )
                            }
                            if (availableEnvelopeNames.isEmpty()) {
                                DropdownMenuItem(text = { Text("كل البنود الافتراضية مضافة") }, onClick = { envelopeNameMenuExpanded = false }, enabled = false)
                            }
                        }
                    }
                    FilledTonalIconButton(
                        onClick = {
                            newEnvelopeLabelText = ""
                            showNewEnvelopeLabelDialog = true
                        },
                        modifier = Modifier.size(54.dp).testTag("add_custom_envelope_label_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "إضافة تسمية جديدة")
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newEnvAmt,
                    onValueChange = { newEnvAmt = it },
                    label = { Text("المبلغ (دج)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("new_envelope_amount_input")
                )
                Spacer(Modifier.height(8.dp))
                val availableExpenseCategories = (state.settings.quickExpenses.map { it.category } + state.transactions.map { it.expenseCategory }).filter { it.isNotBlank() && state.settings.budgetEnvelopes.none { env -> env.expenseCategory == it } }.distinct().sorted()
                var categoryMenuExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = categoryMenuExpanded, onExpandedChange = { categoryMenuExpanded = !categoryMenuExpanded }) {
                    OutlinedTextField(value = newEnvCategory.ifBlank { "بدون تصنيف" }, onValueChange = {}, readOnly = true, label = { Text("فئة المصروف") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded = categoryMenuExpanded, onDismissRequest = { categoryMenuExpanded = false }) {
                        DropdownMenuItem(text = { Text("بدون تصنيف") }, onClick = { newEnvCategory = ""; categoryMenuExpanded = false })
                        availableExpenseCategories.forEach { category -> DropdownMenuItem(text = { Text(category) }, onClick = { newEnvCategory = category; categoryMenuExpanded = false }) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = {
                        val c = MoneyFormat.parseToCents(newEnvAmt) ?: 0L
                        if (newEnvName.isNotBlank()) {
                            viewModel.addBudgetEnvelope(newEnvName, c, newEnvCategory)
                            newEnvName = ""
                            newEnvAmt = ""
                            newEnvCategory = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("add_envelope_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("إضافة تخصيص جديد")
                }
            }
        }

        // Financial Review Alerts Card
        if (openDebtsAlertCount > 0 || state.openHomeAndBillDebtsCents > 0L) {
            item {
                SandooqiCard(
                    containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Column {
                                Text(
                                    text = "تنبيهات مالية تستوجب المراجعة",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "ديون محلات مستحقة أو قريبة الاستحقاق ($openDebtsAlertCount)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(
                            onClick = { viewModel.selectTab(com.example.ui.viewmodel.MainNavTab.DEBTS) },
                            modifier = Modifier.testTag("budget_review_debts_button")
                        ) {
                            Text("عرض")
                        }
                    }
                }
            }
        }

        // Unified Budget Card
        item {
            SandooqiCard {
                SectionHeader(
                    title = "الميزانية الموحدة للعائلة",
                    subtitle = "سقف واحد مرتبط بالخزينة والمصاريف والتقارير",
                    icon = Icons.Rounded.Tune
                )
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = monthlyText,
                        onValueChange = { monthlyText = it },
                        label = { Text("السقف الشهري (دج)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("monthly_budget_input")
                    )
                    OutlinedTextField(
                        value = weeklyText,
                        onValueChange = { weeklyText = it },
                        label = { Text("السقف الأسبوعي (اختياري)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val m = MoneyFormat.parseToCents(monthlyText) ?: 0L
                        val w = MoneyFormat.parseToCents(weeklyText) ?: 0L
                        viewModel.saveBudgets(m, w)
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_budget_button")
                ) { Text("حفظ سقف الميزانية") }
            }
        }

        // Savings Goals
        item {
            SandooqiCard {
                SectionHeader(
                    title = "أهداف الادخار والحصّالة",
                    subtitle = "إجمالي المدخرات: ${MoneyFormat.formatDzd(state.totalSavingsCents, privacy)}",
                    icon = Icons.Rounded.Savings,
                    subtitleModifier = if (privacy) Modifier.blur(7.dp) else Modifier
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newGoalName, onValueChange = { newGoalName = it }, label = { Text("اسم الهدف") }, singleLine = true, modifier = Modifier.weight(1.2f))
                    OutlinedTextField(
                        value = newGoalTarget,
                        onValueChange = { newGoalTarget = it },
                        label = { Text("المطلوب (دج)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = {
                        val t = MoneyFormat.parseToCents(newGoalTarget) ?: 0L
                        viewModel.addSavingsGoal(newGoalName, t)
                        if (newGoalName.isNotBlank() && t > 0L) { newGoalName = ""; newGoalTarget = "" }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                ) { Text("إنشاء هدف ادخار جديد") }
            }
        }

        items(state.goals, key = { it.id }) { goal ->
            val pct = if (goal.targetCents > 0L) min(1f, goal.savedCents.toFloat() / goal.targetCents.toFloat()) else 0f
            val animatedGoalPct by animateFloatAsState(
                targetValue = pct,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                label = "goal_progress_${goal.id}"
            )
            val remaining = (goal.targetCents - goal.savedCents).coerceAtLeast(0L)
            SandooqiCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.shadow(4.dp, RoundedCornerShape(11.dp))
                        ) {
                            Icon(
                                Icons.Rounded.Savings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(9.dp).size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(goal.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2)
                            Text(
                                if (goal.deadlineYM.isNotBlank()) "الموعد: ${DateUtils.formatYM(goal.deadlineYM)}" else "هدف ادخار",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (pct >= 1f) MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                "${(pct * 100).toInt()}%",
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (pct >= 1f) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                            )
                        }
                        if (state.goals.size > 1 && goal.savedCents == 0L) {
                            RecordActionIconButton(
                                onClick = { viewModel.deleteGoal(goal) },
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = "حذف هدف الادخار",
                                destructive = true
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { animatedGoalPct },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                        color = if (pct >= 1f) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("المدخر حالياً", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    MoneyFormat.formatDzd(goal.savedCents, privacy),
                                    modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 2,
                                    softWrap = true
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("قيمة الهدف", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    MoneyFormat.formatDzd(goal.targetCents, privacy),
                                    modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    softWrap = true
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("المتبقي للهدف", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    MoneyFormat.formatDzd(remaining, privacy),
                                    modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (remaining == 0L) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                    maxLines = 2,
                                    softWrap = true
                                )
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            "إيداعات العائلة: ${MoneyFormat.formatDzd(goal.fromHomeCents, privacy)}",
                            modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "إيداعات الخياطة: ${MoneyFormat.formatDzd(goal.fromSewingCents, privacy)}",
                            modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "الإيداعات الخارجية: ${MoneyFormat.formatDzd(goal.fromExternalCents, privacy)}",
                            modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "هذه مبالغ تراكمية للإيداعات وليست الأرصدة الحالية لكل مصدر.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { actionGoal = goal; isWithdraw = false; goalAmtText = "" },
                            modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                        ) {
                            Icon(Icons.Rounded.AddCircleOutline, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("إيداع")
                        }
                        OutlinedButton(
                            onClick = { actionGoal = goal; isWithdraw = true; goalAmtText = "" },
                            modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                        ) {
                            Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("سحب")
                        }
                    }
                }
            }
        }

        // Seasonal Occasions Budgets
        item {
            SandooqiCard {
                SectionHeader(
                    title = "ميزانيات المواسم والأعياد",
                    subtitle = "خطط مسبقاً لرمضان، الأعياد والدخول المدرسي",
                    icon = Icons.Rounded.Celebration
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CatalogDefaults.seasonalOccasions.forEach { (name, emoji) ->
                        FilterChip(
                            selected = seasonName == name,
                            onClick = { seasonName = name; seasonEmoji = emoji },
                            label = {
                                Text(
                                    "$emoji $name",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            border = if (seasonName == name) {
                                BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
                                )
                            } else null
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = seasonTarget,
                        onValueChange = { seasonTarget = it },
                        label = { Text("المبلغ المستهدف (دج)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = seasonYm,
                        onValueChange = { seasonYm = it },
                        label = { Text("الشهر (YYYY-MM)") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val c = MoneyFormat.parseToCents(seasonTarget) ?: 0L
                        viewModel.addSeasonalBudget(seasonName, seasonEmoji, c, seasonYm)
                        if (c > 0L) seasonTarget = ""
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("إضافة ميزانية موسمية") }
            }
        }

        items(state.seasonalBudgets, key = { it.id }) { s ->
            val pct = if (s.targetCents > 0L) min(1f, s.savedCents.toFloat() / s.targetCents.toFloat()) else 0f
            val animatedSeasonPct by animateFloatAsState(
                targetValue = pct,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                label = "season_progress_${s.id}"
            )
            val seasonRemaining = (s.targetCents - s.savedCents).coerceAtLeast(0L)
            val seasonPercent = (pct * 100).toInt()
            SandooqiCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)),
                        modifier = Modifier.shadow(3.dp, RoundedCornerShape(13.dp))
                    ) {
                        Text(s.emoji, modifier = Modifier.padding(11.dp), style = MaterialTheme.typography.titleLarge)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("${s.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2)
                        Text("الموعد: ${DateUtils.formatYM(s.targetYM)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${MoneyFormat.formatDzd(s.savedCents, privacy)} من ${MoneyFormat.formatDzd(s.targetCents, privacy)}",
                            modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (pct >= 1f) MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
                        ) {
                            Text(
                                "${seasonPercent}%",
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (pct >= 1f) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Row {
                            FilledTonalButton(onClick = { fundingSeason = s; seasonFundAmt = "" }) { Text("تخصيص") }
                            IconButton(onClick = { viewModel.deleteSeasonalBudget(s.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(9.dp))
                LinearProgressIndicator(
                    progress = { animatedSeasonPct },
                    color = if (pct >= 1f) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(50))
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    if (seasonRemaining == 0L) "اكتمل هدف الموسم" else "المتبقي لتحقيق الهدف: ${MoneyFormat.formatDzd(seasonRemaining, privacy)}",
                    modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (seasonRemaining == 0L) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showNewEnvelopeLabelDialog) {
        AlertDialog(
            onDismissRequest = { showNewEnvelopeLabelDialog = false },
            title = { Text("إضافة تسمية جديدة") },
            text = {
                OutlinedTextField(
                    value = newEnvelopeLabelText,
                    onValueChange = { newEnvelopeLabelText = it },
                    label = { Text("اسم البند") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_envelope_label_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val label = newEnvelopeLabelText.trim()
                        if (label.isNotEmpty() && state.settings.budgetEnvelopes.none { it.name.equals(label, ignoreCase = true) }) {
                            newEnvName = label
                            showNewEnvelopeLabelDialog = false
                        } else if (label.isNotEmpty()) {
                            viewModel.showToast("هذا البند موجود بالفعل")
                        }
                    }
                ) { Text("إضافة") }
            },
            dismissButton = {
                TextButton(onClick = { showNewEnvelopeLabelDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (activeEnvelope != null && envelopeAction.isNotBlank()) {
        val envelope = activeEnvelope!!
        val actionTitle = when (envelopeAction) {
            "income" -> "إضافة دخل إلى ${envelope.name}"
            "purchase" -> "شراء من بند ${envelope.name}"
            "withdraw" -> "سحب غير مصروف من ${envelope.name}"
            else -> "تحويل من ${envelope.name}"
        }
        AlertDialog(
            onDismissRequest = { activeEnvelope = null; envelopeAction = "" },
            title = { Text(actionTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = envelopeActionAmount,
                        onValueChange = { envelopeActionAmount = it },
                        label = { Text("المبلغ (دج)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    if (envelopeAction == "income" || envelopeAction == "purchase" || envelopeAction == "withdraw") {
                        OutlinedTextField(
                            value = envelopeActionDescription,
                            onValueChange = { envelopeActionDescription = it },
                            label = { Text(if (envelopeAction == "income") "مصدر الدخل / البيان" else "البيان") },
                            singleLine = true
                        )
                    }
                    if (envelopeAction == "transfer") {
                        val targets = state.settings.budgetEnvelopes.filter { it.id != envelope.id }
                        ExposedDropdownMenuBox(
                            expanded = envelopeTargetMenuExpanded,
                            onExpandedChange = { envelopeTargetMenuExpanded = !envelopeTargetMenuExpanded }
                        ) {
                            OutlinedTextField(
                                value = targets.firstOrNull { it.id == envelopeTargetId }?.name ?: "اختر البند المستلم",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("التحويل إلى") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = envelopeTargetMenuExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = envelopeTargetMenuExpanded,
                                onDismissRequest = { envelopeTargetMenuExpanded = false }
                            ) {
                                targets.forEach { target ->
                                    DropdownMenuItem(
                                        text = { Text(target.name) },
                                        onClick = { envelopeTargetId = target.id; envelopeTargetMenuExpanded = false }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amount = MoneyFormat.parseToCents(envelopeActionAmount) ?: 0L
                    when (envelopeAction) {
                        "income" -> viewModel.addIncomeToBudgetEnvelope(envelope, amount, envelopeActionDescription)
                        "purchase" -> viewModel.spendBudgetEnvelope(envelope, amount, envelopeActionDescription)
                        "withdraw" -> viewModel.withdrawBudgetEnvelopeCash(envelope, amount, envelopeActionDescription)
                        "transfer" -> state.settings.budgetEnvelopes.firstOrNull { it.id == envelopeTargetId }?.let { target ->
                            viewModel.transferBetweenBudgetEnvelopes(envelope, target, amount)
                        } ?: viewModel.showToast("اختر البند المستلم أولاً")
                    }
                    activeEnvelope = null
                    envelopeAction = ""
                }) { Text("تأكيد") }
            },
            dismissButton = {
                TextButton(onClick = { activeEnvelope = null; envelopeAction = "" }) { Text("إلغاء") }
            }
        )
    }

    if (actionGoal != null) {
        val g = actionGoal!!
        AlertDialog(
            onDismissRequest = { actionGoal = null },
            title = { Text(if (isWithdraw) "سحب من ${g.name}" else "إيداع في ${g.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = goalAmtText,
                        onValueChange = { goalAmtText = it },
                        label = { Text("المبلغ (دج)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Text(if (isWithdraw) "إلى أين تريد نقل المبلغ؟" else "من أين يأتي مبلغ الإيداع؟", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val accountChoices = if (isWithdraw) {
                            listOf("family" to "العائلي", "sewing" to "الخياطة", "external" to "نقد خارجي")
                        } else {
                            listOf("family" to "العائلي", "sewing" to "الخياطة", "external" to "نقد خارجي")
                        }
                        accountChoices.forEach { (id, lbl) ->
                            FilterChip(selected = goalAccount == id, onClick = { goalAccount = id }, label = { Text(lbl) })
                        }
                    }
                    if (goalAccount == "external") {
                        Text(
                            if (isWithdraw) "سيُخصم المبلغ من الهدف ويُسجّل كنقد خارج الحسابات، دون إضافته إلى رصيد العائلة أو الخياطة."
                            else "سيُضاف المبلغ إلى الهدف فقط، دون خصمه من رصيد العائلة أو الخياطة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cents = MoneyFormat.parseToCents(goalAmtText) ?: 0L
                    if (isWithdraw) viewModel.withdrawFromGoal(g, cents, goalAccount)
                    else viewModel.depositToGoal(g, cents, goalAccount)
                    actionGoal = null
                }) { Text("تأكيد") }
            },
            dismissButton = { TextButton(onClick = { actionGoal = null }) { Text("إلغاء") } }
        )
    }

    if (fundingSeason != null) {
        val s = fundingSeason!!
        AlertDialog(
            onDismissRequest = { fundingSeason = null },
            title = { Text("تخصيص مبلغ لـ ${s.name}") },
            text = {
                OutlinedTextField(
                    value = seasonFundAmt,
                    onValueChange = { seasonFundAmt = it },
                    label = { Text("المبلغ المضاف (دج)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            },
            confirmButton = {
                Button(onClick = {
                    val cents = MoneyFormat.parseToCents(seasonFundAmt) ?: 0L
                    viewModel.fundSeasonalBudget(s, cents)
                    fundingSeason = null
                }) { Text("تخصيص") }
            },
            dismissButton = { TextButton(onClick = { fundingSeason = null }) { Text("إلغاء") } }
        )
    }

    if (showEditBudgetDialog) {
        AlertDialog(
            onDismissRequest = { showEditBudgetDialog = false },
            title = { Text("تعديل مبلغ الميزانية الشهرية") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "هذا سقف المصروف الشهري المستقل. أما ميزانية ملخص تنظيم الميزانية فتتغير تلقائياً مع إجمالي الثروة.", modifier = Modifier,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = budgetDialogText,
                        onValueChange = { budgetDialogText = it },
                        label = { Text("إجمالي الميزانية (دج)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("edit_budget_dialog_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val m = MoneyFormat.parseToCents(budgetDialogText) ?: 0L
                        viewModel.saveBudgets(m, state.settings.weeklyFamilyBudgetCents)
                        showEditBudgetDialog = false
                    },
                    modifier = Modifier.testTag("edit_budget_dialog_confirm")
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showEditBudgetDialog = false }) { Text("إلغاء") }
            }
        )
    }
}
