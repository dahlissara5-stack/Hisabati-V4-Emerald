package com.example.ui.screens

import com.example.ui.components.SectionPdfExportButton

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DateUtils
import com.example.domain.MoneyFormat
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
    val memberExpenses = state.settings.familyMembers.associateWith { member ->
        state.transactions
            .filter { it.ym == state.currentYM && it.category == "fam" && it.personName == member }
            .sumOf { it.amountCents }
    }

    val expenseGroups = state.transactions.filter { it.ym == state.currentYM && it.accountId == "family" && it.type == "out" && it.category != "debt_payment" }.groupBy { it.expenseCategory.ifBlank { "غير مصنف" } }.map { (name, items) -> name to items.sumOf { it.amountCents } }.sortedByDescending { it.second }
    val expenseBreakdown = if (expenseGroups.size > 6) expenseGroups.take(5) + ("أخرى" to expenseGroups.drop(5).sumOf { it.second }) else expenseGroups
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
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

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            Modifier.size(7.dp).clip(RoundedCornerShape(50))
                                .background(Color(0xFF00B8A9))
                        )
                        Text(
                            "لوحة التحكم المالية",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        "مرحباً بك",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "كل أموالك وأعمالك في نظرة واحدة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Surface(
                        shape = RoundedCornerShape(17.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                        shadowElevation = 7.dp
                    ) {
                        Icon(
                            Icons.Rounded.AccountBalanceWallet,
                            contentDescription = "حساباتي",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(11.dp).size(27.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                DateUtils.formatYM(state.currentYM),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Premium dimensional balance panel.
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(2.dp, RoundedCornerShape(24.dp), clip = false)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(Color(0xFF5420A8), Color(0xFF7028D9), Color(0xFF1264FF), Color(0xFF286FEA))
                        )
                    )
            ) {
                Box(
                    Modifier.align(Alignment.TopEnd).size(190.dp)
                        .offset(x = 58.dp, y = (-62).dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(Color.White.copy(alpha = 0.055f))
                )
                Box(
                    Modifier.align(Alignment.BottomStart).size(128.dp)
                        .offset(x = (-42).dp, y = 48.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(Color(0xFFFF4D9D).copy(alpha = 0.16f))
                )
                Column(modifier = Modifier.padding(21.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "حساباتي V4 Emerald",
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.13f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.88f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = DateUtils.formatYM(state.currentYM),
                                        color = Color.White.copy(alpha = 0.90f),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier.size(52.dp)
                                .shadow(1.dp, RoundedCornerShape(17.dp))
                                .clip(RoundedCornerShape(17.dp))
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                        listOf(Color(0xFFFFD76A), Color(0xFFFF8A35))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = "الخزينة",
                                tint = Color(0xFF51220B),
                                modifier = Modifier.size(31.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(25.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.AccountBalance,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = "إجمالي الرصيد",
                            color = Color.White.copy(alpha = 0.88f),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(7.dp))
                    MoneyText(
                        cents = totalBalanceCents,
                        privacyMode = privacy,
                        color = Color.White,
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        Modifier
                            .width(54.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFFFD76A).copy(alpha = 0.95f))
                    )
                    Spacer(Modifier.height(19.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        HeroMiniPill(
                            "الصافي المتوقع",
                            MoneyFormat.formatDzd(state.expectedFamilyNetCents, privacy),
                            Icons.Rounded.TrendingUp,
                            IncomeGreen,
                            Modifier.weight(1f)
                        )
                        HeroMiniPill(
                            "الديون المفتوحة",
                            MoneyFormat.formatDzd(state.openHomeAndBillDebtsCents + state.unpaidObligationsCents, privacy),
                            Icons.Rounded.ReceiptLong,
                            GoldAccent,
                            Modifier.weight(1f)
                        )
                    }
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
        } // Premium monthly overview
        // Quick Action Shortcuts + Customizable 1-Tap Quick Expenses
        item {
            SandooqiCard {
                SectionHeader(title = "اختصارات سريعة", icon = Icons.Rounded.Bolt)
                Spacer(Modifier.height(10.dp))
                  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                          ShortcutChip("مصروف", Icons.Rounded.ShoppingCart, ExpenseRed, Modifier.weight(1f), "shortcut_expense") { viewModel.selectTab(MainNavTab.EXPENSES) }
                          ShortcutChip("دين / فاتورة", Icons.Rounded.ReceiptLong, GoldAccent, Modifier.weight(1f), "shortcut_debt") { viewModel.selectTab(MainNavTab.DEBTS) }
                      }
                      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                          ShortcutChip("خياطة", Icons.Rounded.ContentCut, SewingViolet, Modifier.weight(1f), "shortcut_sewing") { viewModel.selectTab(MainNavTab.SEWING) }
                          ShortcutChip("صوت", Icons.Rounded.Mic, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f), "shortcut_voice") { viewModel.setVoiceDialog(true) }
                      }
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
                        modifier = Modifier.weight(1f),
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
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }

        // Smart Advisor & Alerts
        item {
            SandooqiCard {
                SectionHeader(
                    title = "المستشار والتنبيهات الذكية",
                    subtitle = "تحليل فوري لوضعك المالي والورشة",
                    icon = Icons.Rounded.Lightbulb
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    if (state.dueTodayOrdersCount > 0) {
                        AdvisorAlertRow(
                            text = "يوجد ${state.dueTodayOrdersCount} طلبيات خياطة موعد تسليمها اليوم.",
                            color = SewingViolet,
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
                    if (overdueCreditors == 0 && state.billSpikes.isEmpty() && state.dueTodayOrdersCount == 0 && state.lowStockMaterialsCount == 0) {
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeAccountTile(
                        label = "العائلي",
                        amount = rep.family.balanceCents,
                        privacy = privacy,
                        accent = VividViolet,
                        icon = Icons.Rounded.Groups,
                        modifier = Modifier.weight(1f)
                    ) { viewModel.selectTab(MainNavTab.TREASURY) }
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
                        accent = VividPink,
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
                                        maxLines = 1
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
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                        color = accent,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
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
                                    modifier = Modifier.weight(1f).clickable { viewModel.selectTab(MainNavTab.DEBTS) }
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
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
    Surface(
        modifier = modifier
            .heightIn(min = 116.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
        shadowElevation = 2.dp,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.17f), accent.copy(alpha = 0.035f), MaterialTheme.colorScheme.surface)
                    )
                )
                .padding(horizontal = 7.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            MoneyText(
                cents = amount,
                privacyMode = privacy,
                style = MaterialTheme.typography.labelSmall,
                color = accent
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
    Surface(
        modifier = modifier.heightIn(min = 112.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.24f)),
        shadowElevation = 2.dp,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                        listOf(accent.copy(alpha = 0.13f), MaterialTheme.colorScheme.surface)
                    )
                )
                .padding(horizontal = 12.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(accent, accent.copy(alpha = 0.78f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(23.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MoneyText(
                    cents = amount,
                    privacyMode = privacy,
                    style = MaterialTheme.typography.titleSmall,
                    color = accent
                )
            }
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
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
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
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AdvisorAlertRow(text: String, color: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, color.copy(alpha = 0.20f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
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
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.26f)),
        modifier = modifier
            .heightIn(min = 78.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                        listOf(accentColor.copy(alpha = 0.16f), accentColor.copy(alpha = 0.035f), MaterialTheme.colorScheme.surface)
                    )
                )
                .padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(accentColor, accentColor.copy(alpha = 0.72f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(23.dp)
                )
            }
            Text(
                label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Icon(
                Icons.Rounded.ChevronLeft,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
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
        ExpenseRed, SewingViolet, IncomeGreen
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
                                    maxLines = 1
                                )
                                Text(
                                    MoneyFormat.formatDzd(entry.second, privacy),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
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
