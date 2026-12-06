package com.example.ui.screens

import com.example.ui.components.SectionPdfExportButton
import com.example.ui.components.DimensionalGlyph
import coil.compose.AsyncImage

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DateUtils
import com.example.domain.MoneyFormat
import com.example.domain.LedgerCalculator
import com.example.ui.components.MoneyText
import com.example.ui.components.SandooqiCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTile
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainNavTab
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel
import kotlin.math.max
import kotlin.math.min

@Composable
fun HomeScreen(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    val privacy = state.settings.privacyMode
    val rep = state.currentReport
    val totalBalanceCents = rep.family.balanceCents + rep.personal.balanceCents + rep.sewing.balanceCents
    val dayOfMonth = max(1, DateUtils.dayOfMonth())
    val daysInMonth = DateUtils.daysInMonth(state.currentYM)
    val remainingDays = max(1, daysInMonth - dayOfMonth + 1)
    val spentSoFar = rep.family.recordedExpenseCents
    val dailyAvg = spentSoFar / dayOfMonth
    val runwayDays = if (dailyAvg > 0L && rep.family.balanceCents > 0L) {
        (rep.family.balanceCents / dailyAvg).toInt()
    } else if (rep.family.balanceCents > 0L) 30 else 0

    val overdueCreditors = state.creditorGroups.count { it.hasOverdue }
    val todayISO = DateUtils.todayISO()
    val overdueOrders = state.orders.count { !it.isCancelled && !it.isDone && it.dueDateISO.isNotBlank() && it.dueDateISO < todayISO }
    val forecastAtRisk = state.familyForecast7Days.projectedBalanceCents < 0L || state.familyForecast30Days.projectedBalanceCents < 0L
    val daysUntilMonthEnd = (daysInMonth - dayOfMonth).coerceAtLeast(0)
    val monthEndForecast = LedgerCalculator.computeFamilyCashForecast(
        rep.family.balanceCents, state.debts, state.obligations, todayISO = DateUtils.todayISO(), days = daysUntilMonthEnd
    )
    val memberExpenses = state.settings.familyMembers.associateWith { member ->
        state.transactions
            .filter { it.ym == state.currentYM && it.category == "fam" && it.personName == member }
            .sumOf { it.amountCents }
    }

    val expenseGroups = state.transactions.filter { it.ym == state.currentYM && it.accountId == "family" && it.type == "out" && it.category != "debt_payment" }.groupBy { it.expenseCategory.ifBlank { "غير مصنف" } }.map { (name, items) -> name to items.sumOf { it.amountCents } }.sortedByDescending { it.second }
    val expenseBreakdown = if (expenseGroups.size > 6) expenseGroups.take(5) + ("أخرى" to expenseGroups.drop(5).sumOf { it.second }) else expenseGroups
    val currentMonthParts = state.currentYM.split("-")
    val previousMonthKey = if (currentMonthParts.size == 2) {
        val year = currentMonthParts[0].toIntOrNull()
        val month = currentMonthParts[1].toIntOrNull()
        if (year != null && month != null && month in 1..12) {
            if (month == 1) "${year - 1}-12" else "${year}-${(month - 1).toString().padStart(2, '0')}"
        } else ""
    } else ""
    val currentPeriodExpenses = state.transactions.filter {
        it.ym == state.currentYM && it.accountId == "family" && it.type == "out" &&
            it.category != "debt_payment" && (it.dateISO.substringAfterLast("-", "").toIntOrNull() ?: 99) <= dayOfMonth
    }.sumOf { it.amountCents }
    val previousPeriodExpenses = state.transactions.filter {
        it.ym == previousMonthKey && it.accountId == "family" && it.type == "out" &&
            it.category != "debt_payment" && (it.dateISO.substringAfterLast("-", "").toIntOrNull() ?: 99) <= dayOfMonth
    }.sumOf { it.amountCents }
    val expenseChangePct = if (previousPeriodExpenses > 0L) {
        ((currentPeriodExpenses.toDouble() - previousPeriodExpenses.toDouble()) / previousPeriodExpenses.toDouble() * 100.0).toInt()
    } else null
    val currentCategorySpend = state.transactions.filter {
        it.ym == state.currentYM && it.accountId == "family" && it.type == "out" &&
            it.category != "debt_payment" && (it.dateISO.substringAfterLast("-", "").toIntOrNull() ?: 99) <= dayOfMonth
    }.groupBy { it.expenseCategory.ifBlank { "غير مصنف" } }.mapValues { (_, items) -> items.sumOf { it.amountCents } }
    val previousCategorySpend = state.transactions.filter {
        it.ym == previousMonthKey && it.accountId == "family" && it.type == "out" &&
            it.category != "debt_payment" && (it.dateISO.substringAfterLast("-", "").toIntOrNull() ?: 99) <= dayOfMonth
    }.groupBy { it.expenseCategory.ifBlank { "غير مصنف" } }.mapValues { (_, items) -> items.sumOf { it.amountCents } }
    val unusualCategoryIncreases = currentCategorySpend.mapNotNull { (name, amount) ->
        val previous = previousCategorySpend[name] ?: 0L
        val increase = amount - previous
        if (increase > 0L && (previous == 0L || increase.toDouble() / previous.toDouble() >= 0.25)) {
            Triple(name, amount, previous)
        } else null
    }.sortedByDescending { it.second - it.third }.take(3)
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Main balance receives a full-width hero tile; expenses and debts stay one tap away.
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeAccountTile(
                    label = "إجمالي الرصيد",
                    amount = totalBalanceCents,
                    privacy = privacy,
                    accent = IncomeGreen,
                    icon = Icons.Rounded.AccountBalanceWallet,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 174.dp)
                ) { viewModel.selectTab(MainNavTab.TREASURY) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HomeAccountTile(
                        label = "المصروفات",
                        amount = rep.combinedRecordedExpenseCents,
                        privacy = privacy,
                        accent = ExpenseRed,
                        icon = Icons.Rounded.TrendingDown,
                        modifier = Modifier.weight(1f).heightIn(min = 146.dp)
                    ) { viewModel.selectTab(MainNavTab.EXPENSES) }
                    HomeAccountTile(
                        label = "الديون",
                        amount = state.openHomeAndBillDebtsCents + state.unpaidObligationsCents,
                        privacy = privacy,
                        accent = GoldAccent,
                        icon = Icons.Rounded.ReceiptLong,
                        modifier = Modifier.weight(1f).heightIn(min = 146.dp)
                    ) { viewModel.selectTab(MainNavTab.DEBTS) }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionHeader(
                    title = "الأقسام الرئيسية",
                    subtitle = "وصول سريع بتصميم ثلاثي الأبعاد",
                    icon = Icons.Rounded.Apps
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HomeFeatureTile("الخياطة", Icons.Rounded.ContentCut, VividViolet, Modifier.weight(1f)) { viewModel.selectTab(MainNavTab.SEWING) }
                    HomeFeatureTile("الخزينة", Icons.Rounded.AccountBalanceWallet, EmeraldBright, Modifier.weight(1f)) { viewModel.selectTab(MainNavTab.TREASURY) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeFeatureTile("المعاملات", Icons.Rounded.SwapHoriz, HotBlue, Modifier.weight(1f)) { viewModel.selectTab(MainNavTab.EXPENSES) }
                    HomeFeatureTile("مصروف العائلة", Icons.Rounded.Groups, VividCoral, Modifier.weight(1f)) { viewModel.selectTab(MainNavTab.EXPENSES) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeFeatureTile("التقارير", Icons.Rounded.BarChart, VividGold, Modifier.weight(1f)) { viewModel.selectTab(MainNavTab.REPORTS) }
                    HomeFeatureTile("تنظيم الميزانية", Icons.Rounded.Savings, VividTeal, Modifier.weight(1f)) { viewModel.selectTab(MainNavTab.BUDGET) }
                }
            }
        }

        item {
            SectionHeader(
                title = "حركة العائلة هذا الشهر",
                subtitle = "ملخص الإيرادات والمصروفات المسجلة",
                icon = Icons.Rounded.Insights
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                HomeMetricCard(
                    label = "إيرادات العائلة",
                    amount = rep.family.externalIncomeCents,
                    privacy = privacy,
                    accent = IncomeGreen,
                    icon = Icons.Rounded.TrendingUp,
                    modifier = Modifier.weight(1f)
                )
                HomeMetricCard(
                    label = "مصروفات العائلة",
                    amount = rep.family.recordedExpenseCents,
                    privacy = privacy,
                    accent = ExpenseRed,
                    icon = Icons.Rounded.TrendingDown,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        // Premium monthly overview
        // Three compact dashboard actions replace the global bottom add button.
        item {
            SandooqiCard {
                SectionHeader(title = "إجراءات سريعة", icon = Icons.Outlined.Bolt)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    DashboardQuickAction("إضافة مصروف", Icons.Outlined.Add, Modifier.weight(1f)) { viewModel.setQuickAddSheet(true) }
                    DashboardQuickAction("إضافة طلبية", Icons.Outlined.ContentCut, Modifier.weight(1f)) { viewModel.selectTab(MainNavTab.SEWING) }
                    DashboardQuickAction("تصدير تقرير", Icons.Outlined.FileDownload, Modifier.weight(1f)) { viewModel.selectTab(MainNavTab.REPORTS) }
                }
                if (state.settings.quickExpenses.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "المصروف السريع بضغطة واحدة",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.settings.quickExpenses.forEach { preset ->
                            AssistChip(
                                onClick = { viewModel.runQuickExpense(preset) },
                                label = {
                                    Text("${preset.icon} ${preset.name} (${MoneyFormat.formatNumberOnly(preset.amountCents)} دج)")
                                },
                                modifier = Modifier.testTag("home_quick_expense_${preset.id}"),
                                shape = RoundedCornerShape(14.dp),
                                colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
                            )
                        }
                    }
                }
            }
        }

        item {
            val budget = state.settings.monthlyFamilyBudgetCents
            val budgetProgress = if (budget > 0L) min(1f, spentSoFar.toFloat() / budget.toFloat()) else 0f
            val budgetDifference = budget - spentSoFar
            val budgetStatusColor = if (budgetDifference < 0L) ExpenseRed else IncomeGreen
            val animatedBudgetProgress by animateFloatAsState(
                targetValue = budgetProgress,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                label = "home_runway_progress"
            )
            SandooqiCard {
                SectionHeader(
                    title = "تنظيم الميزانية",
                    subtitle = "المتبقي من الشهر: $remainingDays يوم • تكفي السيولة قرابة $runwayDays يوم",
                    icon = Icons.Rounded.AccountBalanceWallet
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (budget > 0L) "استهلاك الميزانية" else "لم يتم تحديد سقف شهري",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = (if (budgetDifference < 0L) ExpenseRed else if (budgetProgress >= 0.9f) GoldAccent else IncomeGreen).copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = when {
                                budget <= 0L -> "غير محدد"
                                budgetDifference < 0L -> "تجاوز السقف"
                                else -> "${(budgetProgress * 100).toInt()}%"
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (budgetDifference < 0L) ExpenseRed else if (budgetProgress >= 0.9f) GoldAccent else IncomeGreen
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { animatedBudgetProgress },
                    color = if (budgetProgress >= 0.9f || budgetDifference < 0L) ExpenseRed else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f).then(if (privacy) Modifier.blur(7.dp) else Modifier),
                        shape = RoundedCornerShape(16.dp),
                        color = ExpenseRed.copy(alpha = 0.075f),
                        border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.18f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "المصروف حتى الآن",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            MoneyText(
                                cents = spentSoFar,
                                privacyMode = privacy,
                                style = MaterialTheme.typography.titleSmall,
                                color = ExpenseRed
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = budgetStatusColor.copy(alpha = 0.075f),
                        border = BorderStroke(1.dp, budgetStatusColor.copy(alpha = 0.20f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = when {
                                    budget <= 0L -> "الميزانية الشهرية"
                                    budgetDifference < 0L -> "تجاوز الميزانية"
                                    else -> "المتبقي من الميزانية"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            MoneyText(
                                cents = when {
                                    budget <= 0L -> budget
                                    else -> kotlin.math.abs(budgetDifference)
                                },
                                privacyMode = privacy,
                                style = MaterialTheme.typography.titleSmall,
                                color = budgetStatusColor
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "السقف الشهري: ${MoneyFormat.formatDzd(budget, privacy)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End).then(if (privacy) Modifier.blur(7.dp) else Modifier)
                )
            }
        }

        // Smart Advisor & Alerts
        item {
            SandooqiCard {
                SectionHeader(
                    title = "العقل المالي – Sandooqi AI",
                    subtitle = "قراءة ذكية لمؤشراتك المالية والورشة",
                    icon = Icons.Rounded.Lightbulb
                )
                Spacer(Modifier.height(10.dp))
                val leadingInsight = when {
                    forecastAtRisk -> "الأولوية الآن: حماية السيولة؛ التوقعات تشير إلى احتمال دخول الرصيد العائلي في المنطقة السالبة."
                    overdueCreditors > 0 -> "لديك التزامات متأخرة. راجع مواعيد السداد قبل اعتماد مصروفات إضافية."
                    expenseGroups.isNotEmpty() -> "أعلى بند إنفاق هذا الشهر هو ${expenseGroups.first().first} بقيمة ${MoneyFormat.formatDzd(expenseGroups.first().second, privacy)}."
                    else -> "ابدأ بتسجيل العمليات بانتظام حتى تصبح التوقعات والتوصيات أكثر دقة."
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = HotBlue.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, HotBlue.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier.padding(13.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = HotBlue)
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = "التوصية الأهم الآن",
                                style = MaterialTheme.typography.labelLarge,
                                color = HotBlue,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = leadingInsight,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = if (privacy) Modifier.blur(7.dp) else Modifier
                        )
                        Text(
                            text = "توصية مبنية على البيانات المسجلة داخل التطبيق، وليست نصيحة مالية مضمونة.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier.padding(13.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "مقارنة المصروفات مع الشهر الماضي",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "مقارنة أول $dayOfMonth أيام من الشهر الحالي بالفترة نفسها من الشهر السابق",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("هذا الشهر", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                MoneyText(currentPeriodExpenses, privacy, style = MaterialTheme.typography.titleSmall, color = ExpenseRed)
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("الشهر السابق", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                MoneyText(previousPeriodExpenses, privacy, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        Text(
                            text = when {
                                previousPeriodExpenses <= 0L -> "لا توجد بيانات كافية للمقارنة عن الفترة السابقة."
                                expenseChangePct != null && expenseChangePct > 0 -> "المصروفات أعلى بنسبة $expenseChangePct% من الفترة نفسها الشهر الماضي."
                                expenseChangePct != null && expenseChangePct < 0 -> "المصروفات أقل بنسبة ${kotlin.math.abs(expenseChangePct)}% من الفترة نفسها الشهر الماضي."
                                else -> "المصروفات مساوية للفترة نفسها الشهر الماضي."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                previousPeriodExpenses <= 0L -> MaterialTheme.colorScheme.onSurfaceVariant
                                expenseChangePct != null && expenseChangePct > 0 -> ExpenseRed
                                expenseChangePct != null && expenseChangePct < 0 -> IncomeGreen
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
                if (unusualCategoryIncreases.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = GoldAccent.copy(alpha = 0.07f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier.padding(13.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.QueryStats, contentDescription = null, tint = GoldAccent)
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    "بنود تستحق الانتباه",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                "أعلى الزيادات مقارنة بالفترة نفسها من الشهر الماضي:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            unusualCategoryIncreases.forEach { (name, current, previous) ->
                                val pct = if (previous > 0L) ((current - previous).toDouble() / previous.toDouble() * 100).toInt() else null
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            if (pct == null) "إنفاق جديد خلال هذه الفترة" else "زيادة $pct% عن الفترة السابقة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ExpenseRed
                                        )
                                    }
                                    Text(
                                        MoneyFormat.formatDzd(current, false),
                                        modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = ExpenseRed
                                    )
                                }
                            }
                            Text(
                                "هذه مؤشرات للمراجعة وليست دليلاً على وجود خطأ في الإنفاق.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "توقع الخزينة العائلية بناءً على الديون والالتزامات ذات المواعيد المسجلة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AdvisorAlertRow(
                        text = "الرصيد المتوقع بعد 7 أيام: ${MoneyFormat.formatDzd(state.familyForecast7Days.projectedBalanceCents, privacy)}",
                        color = if (state.familyForecast7Days.projectedBalanceCents >= 0L) IncomeGreen else ExpenseRed,
                        onClick = { viewModel.selectTab(MainNavTab.DEBTS) },
                        privacy = privacy
                    )
                    AdvisorAlertRow(
                        text = "الرصيد المتوقع بعد 30 يوماً: ${MoneyFormat.formatDzd(state.familyForecast30Days.projectedBalanceCents, privacy)}",
                        color = if (state.familyForecast30Days.projectedBalanceCents >= 0L) IncomeGreen else ExpenseRed,
                        onClick = { viewModel.selectTab(MainNavTab.DEBTS) },
                        privacy = privacy
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = HotBlue.copy(alpha = 0.07f),
                        border = BorderStroke(1.dp, HotBlue.copy(alpha = 0.24f))
                    ) {
                        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("تقدير الرصيد حتى نهاية الشهر", style = MaterialTheme.typography.labelLarge, color = HotBlue, fontWeight = FontWeight.ExtraBold)
                            MoneyText(monthEndForecast.projectedBalanceCents, privacy, style = MaterialTheme.typography.headlineSmall, color = if (monthEndForecast.projectedBalanceCents >= 0L) IncomeGreen else ExpenseRed)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("التزامات وديون متوقعة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    MoneyText(monthEndForecast.scheduledOutflowsCents, privacy, style = MaterialTheme.typography.titleSmall, color = ExpenseRed)
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("تحصيلات مسجلة متوقعة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    MoneyText(monthEndForecast.scheduledInflowsCents, privacy, style = MaterialTheme.typography.titleSmall, color = IncomeGreen)
                                }
                            }
                            Text("يشمل الديون ذات تاريخ الاستحقاق والالتزامات الشهرية غير المسددة حتى نهاية الشهر. لا يفترض مصروفات أو إيرادات مستقبلية غير مسجلة، لذلك قد يختلف الرصيد الفعلي.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (forecastAtRisk) {
                        AdvisorAlertRow(
                            text = "تنبيه: قد يصبح الرصيد العائلي سالباً خلال فترة التوقع؛ راجع الديون والالتزامات قبل إضافة مصروفات جديدة.",
                            color = ExpenseRed,
                            onClick = { viewModel.selectTab(MainNavTab.DEBTS) }
                        )
                    }
                    if (overdueCreditors > 0) {
                        AdvisorAlertRow(
                            text = "لديك $overdueCreditors ديون متأخرة السداد تستحق المراجعة.",
                            color = ExpenseRed,
                            onClick = { viewModel.selectTab(MainNavTab.DEBTS) }
                        )
                    }
                    state.billSpikes.take(2).forEach { spike ->
                        AdvisorAlertRow(
                            text = "ارتفاع غير معتاد في ${spike.name} بنسبة +${spike.increasePct}%.",
                            color = GoldAccent,
                            onClick = { viewModel.selectTab(MainNavTab.DEBTS) }
                        )
                    }
                    if (overdueOrders > 0) {
                        AdvisorAlertRow(
                            text = "هناك $overdueOrders طلبيات تجاوزت موعد التسليم؛ حدّث مواعيدها أو سجّل إنجازها.",
                            color = ExpenseRed,
                            onClick = { viewModel.selectTab(MainNavTab.SEWING) }
                        )
                    }
                    if (state.dueTodayOrdersCount > 0) {
                        AdvisorAlertRow(
                            text = "يوجد ${state.dueTodayOrdersCount} طلبيات خياطة موعد تسليمها اليوم.",
                            color = SewingAccent,
                            onClick = { viewModel.selectTab(MainNavTab.SEWING) }
                        )
                    }
                    if (state.lowStockMaterialsCount > 0) {
                        AdvisorAlertRow(
                            text = "${state.lowStockMaterialsCount} مواد في مخزون الخياطة وصلت للحد الأدنى.",
                            color = GoldAccent,
                            onClick = { viewModel.selectTab(MainNavTab.SEWING) }
                        )
                    }
                    if (overdueCreditors == 0 && !forecastAtRisk && state.billSpikes.isEmpty() && overdueOrders == 0 && state.dueTodayOrdersCount == 0 && state.lowStockMaterialsCount == 0) {
                        AdvisorAlertRow(
                            text = "الوضع المالي مستقر! استمر في تخصيص نسبة من الفائض للادخار.",
                            color = IncomeGreen,
                            onClick = { viewModel.selectTab(MainNavTab.BUDGET) }
                        )
                    }
                }
            }
        }

        item {
            ExpenseDonutCard(expenseBreakdown, spentSoFar, privacy)
        }
        // Three account balances with distinct, accessible visual identities.
        item {
            SandooqiCard {
                SectionHeader(
                    title = "أرصدة الحسابات الثلاثة",
                    subtitle = "اضغط على الحساب لفتح تفاصيله",
                    icon = Icons.Rounded.AccountBalanceWallet
                )
                Spacer(Modifier.height(12.dp))
                // Give the family account clear visual priority, with the other two accounts beneath it.
                HomeAccountTile(
                    label = "العائلي",
                    amount = rep.family.balanceCents,
                    privacy = privacy,
                    accent = VividBlue,
                    icon = Icons.Rounded.Groups,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 176.dp)
                ) { viewModel.selectTab(MainNavTab.TREASURY) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeAccountTile(
                        label = "الشخصي",
                        amount = rep.personal.balanceCents,
                        privacy = privacy,
                        accent = VividTeal,
                        icon = Icons.Rounded.Person,
                        modifier = Modifier.weight(1f)
                    ) { viewModel.selectTab(MainNavTab.TREASURY) }
                    HomeAccountTile(
                        label = "الخياطة",
                        amount = rep.sewing.balanceCents,
                        privacy = privacy,
                        accent = VividCoral,
                        icon = Icons.Rounded.ContentCut,
                        modifier = Modifier.weight(1f)
                    ) { viewModel.selectTab(MainNavTab.SEWING) }
                }
            }
        }

        // Latest activity: newest transactions first.
        item {
            val latestTransactions = state.transactions
                .sortedByDescending { it.createdAt }
                .take(5)
            SandooqiCard {
                SectionHeader(
                    title = "آخر العمليات",
                    subtitle = "أحدث خمس حركات مسجلة",
                    icon = Icons.Rounded.History
                )
                Spacer(Modifier.height(8.dp))
                if (latestTransactions.isEmpty()) {
                    Text(
                        text = "لا توجد عمليات مسجلة بعد",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        latestTransactions.forEachIndexed { index, transaction ->
                            val isIncome = transaction.type == "in"
                            val isTransfer = transaction.type == "transfer"
                            val accent = when {
                                isIncome -> IncomeGreen
                                isTransfer -> MaterialTheme.colorScheme.tertiary
                                else -> ExpenseRed
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                                            listOf(
                                                accent.copy(alpha = 0.075f),
                                                MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)
                                            )
                                        )
                                    )
                                    .padding(horizontal = 9.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = accent.copy(alpha = 0.12f)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isIncome -> Icons.Rounded.TrendingUp
                                            isTransfer -> Icons.Rounded.SwapHoriz
                                            else -> Icons.Rounded.TrendingDown
                                        },
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.padding(9.dp).size(20.dp)
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = transaction.name.ifBlank { "عملية مالية" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        softWrap = true
                                    )
                                    Text(
                                        text = "${transaction.dateISO} • " + when {
                                            isIncome -> "إيراد"
                                            isTransfer -> "تحويل"
                                            else -> "مصروف"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(11.dp),
                                    color = accent.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.16f))
                                ) {
                                    Text(
                                        text = (if (isIncome) "+" else if (isTransfer) "" else "−") +
                                            MoneyFormat.formatDzd(transaction.amountCents, privacy),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp).then(if (privacy) Modifier.blur(7.dp) else Modifier),
                                        color = accent,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 2,
                                        softWrap = true
                                    )
                                }
                            }
                            if (index < latestTransactions.lastIndex) {
                                Spacer(Modifier.height(1.dp))
                            }
                        }
                    }
                }
            }
        }

        // Family Members Summary
        item {
            SandooqiCard {
                SectionHeader(
                    title = "مصاريف أفراد العائلة",
                    subtitle = "مجموع مصاريف الشهر لكل فرد",
                    icon = Icons.Rounded.Groups
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    memberExpenses.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEachIndexed { index, (name, total) ->
                                val memberAccent = if (index == 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.tertiary
                                }
                                StatTile(
                                    label = name,
                                    value = MoneyFormat.formatDzd(total, privacy),
                                    accentColor = memberAccent,
                                    containerColor = memberAccent.copy(alpha = 0.12f),
                                    modifier = Modifier.weight(1f).clickable { viewModel.selectTab(MainNavTab.DEBTS) },
                                    privacyMode = privacy
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        item {
            SectionPdfExportButton(
                title = "الرئيسية",
                fileName = "Hisabati_Home_${state.currentYM}.pdf",
                details = buildList {
                    val report = state.currentReport
                    add("الفترة: ${DateUtils.formatYM(state.currentYM)}")
                    add("إجمالي الرصيد: ${MoneyFormat.formatDzd(report.combinedBalanceCents, false)}")
                    add("إجمالي المداخيل: ${MoneyFormat.formatDzd(report.combinedIncomeCents, false)}")
                    add("المصروف النقدي: ${MoneyFormat.formatDzd(report.combinedOutCashCents, false)}")
                    add("المصروف المسجل: ${MoneyFormat.formatDzd(report.combinedRecordedExpenseCents, false)}")
                    add("صافي التدفق: ${MoneyFormat.formatDzd(report.combinedNetFlowCents, false)}")
                    listOf(report.family, report.personal, report.sewing).forEach { account ->
                        add("")
                        add(account.title)
                        add("الرصيد الافتتاحي: ${MoneyFormat.formatDzd(account.openingCents, false)}")
                        add("المداخيل: ${MoneyFormat.formatDzd(account.externalIncomeCents, false)}")
                        add("المصروف النقدي: ${MoneyFormat.formatDzd(account.cashOutCents, false)}")
                        add("التحويلات الواردة: ${MoneyFormat.formatDzd(account.transferInCents, false)}")
                        add("التحويلات الصادرة: ${MoneyFormat.formatDzd(account.transferOutCents, false)}")
                        add("الرصيد النهائي: ${MoneyFormat.formatDzd(account.balanceCents, false)}")
                    }
                    add("")
                    add("تفاصيل الحركات المالية")
                    state.transactions.filter { it.ym == state.currentYM }.sortedBy { it.dateISO }.forEach { tx ->
                        add("${tx.dateISO} | ${tx.name} | ${tx.category} | ${if (tx.type == "in") "وارد" else if (tx.type == "out") "صادر" else "تحويل"} | ${MoneyFormat.formatDzd(tx.amountCents, false)}")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}



@Composable
fun FamilyBalanceAuditCard(
    report: com.example.domain.MonthlyCashReport,
    history: List<Pair<String, Long>>,
    privacy: Boolean
) {
    val family = report.family
    val salary = report.salary1Cents + report.salary2Cents
    val otherIncome = (family.externalIncomeCents - salary).coerceAtLeast(0L)
    SandooqiCard {
        SectionHeader(
            title = "كشف تكوين الرصيد العائلي",
            subtitle = "اعرف كيف تكوّن الرصيد الحالي ومن أين جاء المرحّل",
            icon = Icons.Rounded.AccountBalance
        )
        Spacer(Modifier.height(10.dp))
        FamilyAuditLine("الرصيد المرحّل من الفترات السابقة", family.openingCents, privacy)
        FamilyAuditLine("الراتب المسجل هذا الشهر", salary, privacy, IncomeGreen)
        FamilyAuditLine("مداخيل أخرى هذا الشهر", otherIncome, privacy, IncomeGreen)
        FamilyAuditLine("تحويلات واردة", family.transferInCents, privacy, IncomeGreen)
        FamilyAuditLine("المصروفات والسحوبات النقدية", family.cashOutCents, privacy, ExpenseRed)
        FamilyAuditLine("تحويلات صادرة", family.transferOutCents, privacy, ExpenseRed)
        Spacer(Modifier.height(8.dp))
        Divider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("الرصيد العائلي الحالي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            MoneyText(family.balanceCents, privacy, style = MaterialTheme.typography.titleMedium, color = IncomeGreen)
        }
        if (history.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                "تطور الرصيد في الأشهر السابقة",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            history.forEach { (month, balance) ->
                FamilyAuditLine("نهاية ${DateUtils.formatYM(month)}", balance, privacy)
            }
        } else {
            Spacer(Modifier.height(8.dp))
            Text(
                "لا توجد سجلات مالية عائلية قبل هذا الشهر.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FamilyAuditLine(
    label: String,
    amount: Long,
    privacy: Boolean,
    accent: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            softWrap = true
        )
        MoneyText(
            cents = amount,
            privacyMode = privacy,
            modifier = Modifier.widthIn(max = 148.dp),
            style = MaterialTheme.typography.labelSmall,
            color = accent
        )
    }
}

@Composable
private fun HomeAccountTile(
    label: String,
    amount: Long,
    privacy: Boolean,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val formattedAmountLength = if (privacy) "••••• دج".length else MoneyFormat.formatDzd(amount, false).length
    val heroAmountFontSize = when {
        formattedAmountLength > 16 -> 22.sp
        formattedAmountLength > 13 -> 25.sp
        formattedAmountLength > 10 -> 29.sp
        else -> 34.sp
    }
    val compactAmountFontSize = when {
        formattedAmountLength > 16 -> 15.sp
        formattedAmountLength > 13 -> 17.sp
        formattedAmountLength > 10 -> 19.sp
        else -> if (label == "العائلي") 29.sp else 22.sp
    }
    if (label == "إجمالي الرصيد") {
        Surface(
            modifier = modifier
                .heightIn(min = 202.dp)
                .shadow(22.dp, RoundedCornerShape(30.dp), clip = false)
                .clip(RoundedCornerShape(30.dp))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(30.dp),
            color = Color(0xFF0F172A),
            border = BorderStroke(1.dp, Color(0xFFF8FAFC).copy(alpha = 0.12f)),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            Box {
                Box(
                    Modifier.fillMaxSize().background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            colors = listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF172554)),
                            start = Offset(0f, 0f),
                            end = Offset(1000f, 900f)
                        )
                    )
                )
                Box(
                    Modifier.align(Alignment.TopEnd).offset(x = 30.dp, y = (-28).dp).size(170.dp)
                        .clip(RoundedCornerShape(85.dp))
                        .background(Color(0xFF36E6B0).copy(alpha = 0.09f))
                )
                Box(
                    Modifier.align(Alignment.BottomStart).offset(x = (-22).dp, y = 35.dp).size(126.dp)
                        .clip(RoundedCornerShape(63.dp))
                        .background(Color(0xFF4B8DFF).copy(alpha = 0.10f))
                )
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(17.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "الثروة الإجمالية",
                                color = Color(0xFFB7DCD1),
                                fontFamily = AlexandriaDisplayFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            Text(
                                "EMERALD  •  TOTAL BALANCE",
                                color = Color(0xFF71BFA6),
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp,
                                letterSpacing = 1.15.sp
                            )
                        }
                        Box(
                            Modifier.size(54.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                        listOf(Color(0xFFB6F7DE).copy(alpha = 0.25f), Color(0xFF3DAB91).copy(alpha = 0.12f))
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = Color(0xFFFFD783),
                                modifier = Modifier.size(29.dp)
                            )
                        }
                    }
                    MoneyText(
                        cents = amount,
                        privacyMode = privacy,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = AlexandriaDisplayFontFamily,
                            fontSize = heroAmountFontSize,
                            lineHeight = heroAmountFontSize * 1.22f,
                            fontWeight = FontWeight.ExtraBold,
                            shadow = Shadow(Color(0xFFA7F3D0).copy(alpha = 0.42f), Offset(0f, 0f), 12f)
                        ),
                        color = Color(0xFFF8FAFC)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color.White.copy(alpha = 0.075f))
                            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(13.dp))
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(Color(0xFF56E6B1)))
                            Text("الرصيد عبر حساباتك", color = Color(0xFFD7EAE4), fontSize = 10.sp, fontWeight = FontWeight.Medium)
                        }
                        Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = null, tint = Color(0xFF9BCDBD), modifier = Modifier.size(13.dp))
                    }
                }
            }
        }
        return
    }

    val isFamilyAccount = label == "العائلي"
    val tileGradient = when {
        label == "المصروفات" -> listOf(Color(0xFFFBCFE8), Color(0xFFF9A8D4))
        isFamilyAccount -> listOf(Color(0xFFA7F3D0), Color(0xFF6EE7B7))
        else -> listOf(Color(0xFFFED7AA), Color(0xFFFDBA74))
    }
    val tileTextColor = Color(0xFF1E293B)
    val deepAccent = tileGradient.last()
    Surface(
        modifier = modifier
            .heightIn(min = if (isFamilyAccount) 176.dp else 146.dp)
            .shadow(if (isFamilyAccount) 12.dp else 8.dp, RoundedCornerShape(if (isFamilyAccount) 28.dp else 24.dp), clip = false)
            .clip(RoundedCornerShape(if (isFamilyAccount) 28.dp else 24.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(if (isFamilyAccount) 28.dp else 24.dp),
        color = deepAccent,
        border = BorderStroke(1.dp, Color(0xFF1E293B).copy(alpha = 0.12f)),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Box {
            Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.linearGradient(tileGradient)))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = if (isFamilyAccount) 20.dp else 14.dp, vertical = if (isFamilyAccount) 20.dp else 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isFamilyAccount) 10.dp else 8.dp)
            ) {
                Box(
                    Modifier
                        .size(if (isFamilyAccount) 68.dp else 56.dp)
                        .shadow(8.dp, RoundedCornerShape(20.dp), clip = false)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.20f))
                        .border(1.dp, Color.White.copy(alpha = 0.52f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    DimensionalGlyph(
                        icon = icon,
                        contentDescription = label,
                        tint = tileTextColor,
                        modifier = Modifier.size(if (isFamilyAccount) 62.dp else 50.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = AlexandriaDisplayFontFamily, fontSize = if (isFamilyAccount) 21.sp else 17.sp),
                    color = tileTextColor,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                MoneyText(
                    cents = amount,
                    privacyMode = privacy,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = compactAmountFontSize, lineHeight = compactAmountFontSize * 1.28f),
                    color = tileTextColor
                )
            }
        }
    }
}

@Composable
private fun HomeFeatureTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tileShape = RoundedCornerShape(25.dp)
    val paperAccent = when (label) {
        "الخياطة" -> Color(0xFFDDD6FE)
        "الخزينة" -> Color(0xFFA7F3D0)
        "المعاملات" -> Color(0xFFBAE6FD)
        "مصروف العائلة" -> Color(0xFFFBCFE8)
        "التقارير" -> Color(0xFFFDE68A)
        "تنظيم الميزانية" -> Color(0xFFC4B5FD)
        else -> Color(0xFFE2E8F0)
    }
    val deepAccent = Color(0xFF1E293B)
    val photoTextOnDark = label == "الخياطة" || label == "مصروف العائلة"
    val subtitle = when (label) {
        "الخياطة" -> "إدارة الورشة والطلبات"
        "الخزينة" -> "الأرصدة والحسابات"
        "المعاملات" -> "حركة الأموال اليومية"
        "مصروف العائلة" -> "النفقات والمشتريات"
        "التقارير" -> "تحليل الأداء المالي"
        "تنظيم الميزانية" -> "خططك وأهدافك المالية"
        else -> "إدارة ومتابعة"
    }
    val photoUrl = when (label) {
        "الخياطة" -> "https://images.unsplash.com/photo-1590736969955-71cc94901144?auto=format&fit=crop&w=900&q=85"
        "الخزينة" -> "https://images.unsplash.com/photo-1633107939557-d4cb1703cb19?auto=format&fit=crop&w=900&q=85"
        "المعاملات" -> "https://images.unsplash.com/photo-1554224155-6726b3ff858f?auto=format&fit=crop&w=900&q=85"
        "مصروف العائلة" -> "https://images.unsplash.com/photo-1721219178064-7758ebc5580d?auto=format&fit=crop&w=900&q=85"
        "التقارير" -> "https://images.unsplash.com/photo-1460925895917-afdab827c52f?auto=format&fit=crop&w=900&q=85"
        "تنظيم الميزانية" -> "https://images.unsplash.com/photo-1554224154-22dec7ec8818?auto=format&fit=crop&w=900&q=85"
        else -> ""
    }
    Surface(
        modifier = modifier
            .height(122.dp)
            .shadow(13.dp, tileShape, clip = false)
            .clip(tileShape)
            .clickable(onClick = onClick),
        shape = tileShape,
        color = paperAccent,
        border = BorderStroke(1.dp, Color(0xFF1E293B).copy(alpha = 0.12f)),
        shadowElevation = 0.dp
    ) {
        Box {
            if (photoUrl.isNotBlank()) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                Modifier.fillMaxSize().background(
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        // Keep the real photograph visible while retaining a readable text-safe gradient.
                        colors = if (photoTextOnDark) listOf(
                            Color(0x800F172A),
                            Color(0x800F172A),
                            Color(0x800F172A)
                        ) else listOf(
                            paperAccent.copy(alpha = 0.50f),
                            paperAccent.copy(alpha = 0.60f),
                            paperAccent.copy(alpha = 0.72f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(800f, 700f)
                    )
                )
            )
            // Layered light creates a sculpted, dimensional backdrop.
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 22.dp, y = 5.dp)
                    .size(118.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.075f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            )
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 8.dp, y = 5.dp)
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(deepAccent.copy(alpha = 0.48f))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
            )
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(start = 13.dp, end = 11.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        label,
                        color = if (photoTextOnDark) Color.White else Color(0xFF1E293B),
                        fontFamily = AlexandriaDisplayFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        maxLines = 2
                    )
                    Text(
                        subtitle,
                        color = if (photoTextOnDark) Color(0xFFE2E8F0) else Color(0xFF334155),
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2
                    )
                    Box(
                        Modifier
                            .width(32.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (photoTextOnDark) Color.White.copy(alpha = 0.78f) else Color(0xFF475569).copy(alpha = 0.48f))
                    )
                }
                Box(
                    Modifier
                        .size(76.dp)
                        .shadow(9.dp, RoundedCornerShape(24.dp), clip = false)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.72f),
                                    paperAccent.copy(alpha = 0.78f),
                                    paperAccent.copy(alpha = 0.92f)
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(180f, 190f)
                            )
                        )
                        .border(1.dp, Color(0xFF1E293B).copy(alpha = 0.12f), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    DimensionalGlyph(
                        icon = icon,
                        contentDescription = label,
                        tint = if (photoTextOnDark) Color(0xFFA7F3D0) else Color(0xFF334155),
                        modifier = Modifier.size(62.dp)
                    )
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.TopCenter)
                    .background(Color(0xFF1E293B).copy(alpha = 0.10f))
            )
        }
    }
}

@Composable
private fun HomeMetricCard(
    label: String,
    amount: Long,
    privacy: Boolean,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    // Keep long balances readable on compact phones without clipping the currency.
    val formattedAmountLength = if (privacy) "••••• دج".length else MoneyFormat.formatDzd(amount, false).length
    val amountFontSize = when {
        formattedAmountLength > 17 -> 14.sp
        formattedAmountLength > 14 -> 16.sp
        formattedAmountLength > 11 -> 18.sp
        else -> 22.sp
    }
    val cardShape = MaterialTheme.shapes.large
    Surface(
        modifier = modifier
            .heightIn(min = 142.dp)
            .shadow(7.dp, cardShape, clip = false),
        shape = cardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.48f)),
        shadowElevation = 0.dp,
        tonalElevation = 2.dp
    ) {
        Box {
            Box(
                Modifier.fillMaxSize().background(
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.17f),
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(520f, 620f)
                    )
                )
            )
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 18.dp, y = (-22).dp)
                    .size(94.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.075f))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 13.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    Modifier
                        .size(50.dp)
                        .shadow(5.dp, RoundedCornerShape(17.dp), clip = false)
                        .clip(RoundedCornerShape(17.dp))
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(accent, accent.copy(alpha = 0.68f), accent.copy(alpha = 0.88f))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.58f), RoundedCornerShape(17.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = Color.White,
                        modifier = Modifier.size(31.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontFamily = AlexandriaDisplayFontFamily
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                MoneyText(
                    cents = amount,
                    privacyMode = privacy,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = amountFontSize,
                        lineHeight = amountFontSize * 1.24f,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = accent
                )
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.TopCenter)
                    .background(Color.White.copy(alpha = 0.62f))
            )
        }
    }
}

@Composable
private fun HeroMiniPill(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(31.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    label,
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
                Text(
                    value,
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    softWrap = true
                )
            }
        }
    }
}

@Composable
private fun AdvisorAlertRow(text: String, color: Color, onClick: () -> Unit, privacy: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.075f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.34f)),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 62.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
            Icon(
                Icons.Rounded.ChevronLeft,
                contentDescription = "عرض التفاصيل",
                tint = color,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun ShortcutChip(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    val tileShape = MaterialTheme.shapes.large
    Surface(
        shape = tileShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.34f)),
        modifier = modifier
            .heightIn(min = 86.dp)
            .clip(tileShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.19f),
                                MaterialTheme.colorScheme.surface,
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(900f, 700f)
                        )
                    )
            )
            // Soft top reflection gives the shortcut a raised, glass-like finish.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.TopCenter)
                    .background(Color.White.copy(alpha = 0.58f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .shadow(7.dp, RoundedCornerShape(17.dp), clip = false)
                        .clip(RoundedCornerShape(17.dp))
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.98f),
                                    accentColor.copy(alpha = 0.70f),
                                    accentColor.copy(alpha = 0.88f)
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(150f, 170f)
                            )
                        )
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.48f),
                            RoundedCornerShape(17.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(5.dp)
                            .size(15.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                    )
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = Color.White,
                        modifier = Modifier.size(27.dp)
                    )
                }
                Text(
                    label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                Icon(
                    Icons.Rounded.ChevronLeft,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
private fun ExpenseDonutCard(
    breakdown: List<Pair<String, Long>>,
    totalCents: Long,
    privacy: Boolean
) {
    val colors = listOf(
        MaterialTheme.colorScheme.primary, GoldAccent, MaterialTheme.colorScheme.tertiary,
        ExpenseRed, SewingAccent, IncomeGreen
    )
    SandooqiCard {
        SectionHeader(
            title = "توزيع مصروفات الشهر",
            subtitle = "حسب فئات المصروفات العائلية",
            icon = Icons.Rounded.PieChart
        )
        Spacer(Modifier.height(14.dp))
        if (breakdown.isEmpty() || totalCents <= 0L) {
            Text(
                "لا توجد مصروفات مسجلة لهذا الشهر",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.size(142.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        var angle = -90f
                        breakdown.forEachIndexed { i, entry ->
                            val sweep = entry.second.toFloat() / totalCents.toFloat() * 360f
                            if (sweep > 0f) {
                                drawArc(
                                    color = colors[i % colors.size],
                                    startAngle = angle,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    style = Stroke(width = 17.dp.toPx())
                                )
                            }
                            angle += sweep
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            "إجمالي المصروف",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MoneyText(
                            cents = totalCents,
                            privacyMode = privacy,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    breakdown.forEachIndexed { i, entry ->
                        val percentage = (entry.second * 100L / totalCents).coerceIn(0L, 100L)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(colors[i % colors.size])
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    entry.first,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    softWrap = true
                                )
                                Text(
                                    MoneyFormat.formatDzd(entry.second, false),
                                    modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    softWrap = true
                                )
                            }
                            Text(
                                "$percentage%",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors[i % colors.size],
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }


    }
}
@Composable
private fun DashboardQuickAction(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(54.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(23.dp))
            }
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
    }
}
