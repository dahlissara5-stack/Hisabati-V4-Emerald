package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BalanceSummaryCalculator
import com.example.domain.DateUtils
import com.example.domain.MoneyFormat
import com.example.ui.components.MoneyText
import com.example.ui.theme.SandooqiPalettes
import com.example.ui.theme.LocalSandooqiThemeKey
import com.example.ui.theme.SandooqiDesignProfiles
import com.example.ui.viewmodel.MainNavTab
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel
import java.time.LocalDate

/**
 * Unified Obsidian-Emerald Bento Home dashboard supporting both Light & Dark modes
 * and all user-selectable palettes, while keeping every metric and quick workflow accessible.
 */
@Composable
fun FullRedesignHomeScreen(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    val report = state.currentReport
    val wealth = BalanceSummaryCalculator.totalWealthCents(
        report.family.balanceCents,
        report.sewing.balanceCents,
        state.totalSavingsCents
    )
    val available = BalanceSummaryCalculator.availableMainBalanceCents(
        report.family.balanceCents,
        state.budgetEnvelopeBalances.values
    )
    val openOrders = state.orders.filter { !it.isCancelled }
    val activeOrders = openOrders.count { !it.isDone }
    val overdueOrders = openOrders.count {
        !it.isDone && it.dueDateISO.isNotBlank() && it.dueDateISO < DateUtils.todayISO()
    }
    val overdueDebtGroups = state.creditorGroups.count { it.hasOverdue && it.remainingCents > 0L }
    val alertsCount = overdueOrders + overdueDebtGroups + state.overdueCustomerCount + state.lowStockMaterialsCount + state.dueTodayOrdersCount
    val privacy = state.settings.privacyMode
    val darkMode = state.settings.darkMode
    val scheme = MaterialTheme.colorScheme
    val activePalette = SandooqiPalettes.resolve(state.settings.themeStyle)
    val designProfile = SandooqiDesignProfiles.resolve(state.settings.themeStyle)
    val royalGold = state.settings.themeStyle in setOf("emerald", "royal_gold")
    val heroColors = if (darkMode && royalGold) {
        listOf(Color(0xFF10100F), Color(0xFF3B2B18))
    } else if (darkMode) {
        listOf(activePalette.darkHeaderStart, activePalette.darkHeaderEnd)
    } else if (royalGold) {
        listOf(Color(0xFF4A3820), Color(0xFF9A783F))
    } else {
        listOf(activePalette.headerStart, activePalette.headerEnd)
    }
    val lightSurface = scheme.background.luminance() > 0.5f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Luxury Hero Wealth Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = designProfile.cardShape,
                color = Color.Transparent,
                shadowElevation = if (darkMode) 4.dp else 10.dp,
                border = BorderStroke(1.dp, if (darkMode) Color(0xFFD8B56A).copy(alpha = 0.62f) else Color.White.copy(alpha = 0.22f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(heroColors))
                ) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 34.dp, y = (-42).dp)
                            .size(160.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.065f))
                    )
                    Box(
                        Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = (-24).dp, y = 42.dp)
                            .size(130.dp)
                            .clip(CircleShape)
                            .background(scheme.tertiary.copy(alpha = 0.09f))
                    )
                    if (royalGold && darkMode) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val arcColor = Color(0xFFD8B56A).copy(alpha = 0.12f)
                            val arcWidth = 1.dp.toPx()
                            repeat(3) { index ->
                                val inset = index * 24.dp.toPx()
                                drawArc(
                                    color = arcColor,
                                    startAngle = 190f,
                                    sweepAngle = 115f,
                                    useCenter = false,
                                    topLeft = Offset(-size.width * 0.18f + inset, size.height * 0.36f + inset),
                                    size = Size(size.width * 1.12f, size.height * 1.08f),
                                    style = Stroke(width = arcWidth)
                                )
                            }
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Savings, null, tint = scheme.tertiary, modifier = Modifier.size(21.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(
                                "إجمالي الثروة",
                                color = Color.White.copy(alpha = 0.92f),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.weight(1f))
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f))
                            ) {
                                Text(
                                    DateUtils.formatYM(state.currentYM),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                )
                            }
                        }

                        MoneyText(
                            cents = wealth,
                            privacyMode = privacy,
                            color = Color.White,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 31.sp,
                                lineHeight = 38.sp
                            )
                        )

                        HomeSevenDayExpenseChart(
                            transactions = state.transactions,
                            privacy = privacy
                        )

                        // Salary & Sewing quick split inside Hero
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroAccountChip(
                                title = "الراتب",
                                cents = report.family.balanceCents,
                                privacy = privacy,
                                icon = Icons.Rounded.AccountBalanceWallet,
                                tint = scheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            HeroAccountChip(
                                title = "الخياطة",
                                cents = report.sewing.balanceCents,
                                privacy = privacy,
                                icon = Icons.Rounded.ContentCut,
                                tint = scheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HomeHeroAction("إضافة سريعة", Icons.Rounded.Add, Modifier.weight(1f)) {
                                viewModel.setQuickAddSheet(true)
                            }
                            HomeHeroAction("صوت", Icons.Rounded.Mic, Modifier.weight(0.75f)) {
                                viewModel.setVoiceDialog(true)
                            }
                            HomeHeroAction("الخزينة", Icons.Rounded.AccountBalance, Modifier.weight(0.85f)) {
                                viewModel.selectTab(MainNavTab.TREASURY)
                            }
                        }
                    }
                }
            }
        }

        // 2. Monthly summary heading
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "ملخص الشهر",
                    color = scheme.onSurface,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    DateUtils.formatYM(state.currentYM),
                    color = Color(0xFFE4C477),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 3. Live Financial Metrics Row (Available + Savings, Income + Expense)
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HomeMiniMetric(
                    modifier = Modifier.weight(1f),
                    label = "المتاح في الخزينة",
                    amount = available,
                    privacy = privacy,
                    accent = scheme.primary,
                    surface = scheme.surface,
                    border = scheme.outline,
                    lightSurface = lightSurface,
                    onClick = { viewModel.selectTab(MainNavTab.BUDGET) }
                )
                HomeMiniMetric(
                    modifier = Modifier.weight(1f),
                    label = "المدخرات",
                    amount = state.totalSavingsCents,
                    privacy = privacy,
                    accent = MaterialTheme.colorScheme.tertiary,
                    surface = scheme.surface,
                    border = scheme.outline,
                    lightSurface = lightSurface,
                    onClick = { viewModel.selectTab(MainNavTab.BUDGET) }
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HomeMiniMetric(
                    modifier = Modifier.weight(1f),
                    label = "إيرادات الشهر",
                    amount = report.combinedIncomeCents,
                    privacy = privacy,
                    accent = MaterialTheme.colorScheme.secondary,
                    surface = scheme.surface,
                    border = scheme.outline,
                    lightSurface = lightSurface,
                    onClick = { viewModel.selectTab(MainNavTab.TREASURY) }
                )
                HomeMiniMetric(
                    modifier = Modifier.weight(1f),
                    label = "مصروفات الشهر",
                    amount = report.combinedRecordedExpenseCents,
                    privacy = privacy,
                    accent = MaterialTheme.colorScheme.error,
                    surface = scheme.surface,
                    border = scheme.outline,
                    lightSurface = lightSurface,
                    onClick = { viewModel.selectTab(MainNavTab.EXPENSES) }
                )
            }
        }

        // 3. Alerts Banner (when actionable alerts exist)
        if (alertsCount > 0) {
            item {
                Surface(
                    onClick = {
                        viewModel.selectTab(
                            if (overdueOrders > 0 || state.dueTodayOrdersCount > 0 || state.lowStockMaterialsCount > 0) {
                                MainNavTab.SEWING
                            } else {
                                MainNavTab.DEBTS
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = designProfile.cardShape,
                    color = scheme.errorContainer.copy(alpha = if (darkMode) 0.55f else 0.72f),
                    border = BorderStroke(1.dp, scheme.error.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(SandooqiDesignProfiles.resolve(LocalSandooqiThemeKey.current).navIconShape)
                                .background(scheme.error.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, null, tint = scheme.error, modifier = Modifier.size(20.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "لديك $alertsCount تنبيهات تحتاج متابعة",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onErrorContainer
                            )
                            Text(
                                buildList {
                                    if (overdueOrders > 0) add("$overdueOrders متأخرة")
                                    if (state.dueTodayOrdersCount > 0) add("${state.dueTodayOrdersCount} تسليم اليوم")
                                    if (overdueDebtGroups + state.overdueCustomerCount > 0) add("ديون مستحقة")
                                    if (state.lowStockMaterialsCount > 0) add("نقص مخزون")
                                }.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onErrorContainer.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, null, tint = scheme.onErrorContainer)
                    }
                }
            }
        }

        // 4. Bento Modules Grid (Theme-Aware for Light & Dark Modes)
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "أقسام التطبيق",
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "وصول سريع",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    HomeModuleTile(
                        title = "المصروفات",
                        subtitle = "تسجيل ومتابعة",
                        icon = Icons.Rounded.TrendingDown,
                        accent = MaterialTheme.colorScheme.error,
                        surface = scheme.surface,
                        lightSurface = lightSurface,
                        modifier = Modifier.weight(1f)
                    ) { viewModel.selectTab(MainNavTab.EXPENSES) }
                    HomeModuleTile(
                        title = "الديون",
                        subtitle = "المستحقات والالتزامات",
                        icon = Icons.Rounded.RequestQuote,
                        accent = MaterialTheme.colorScheme.tertiary,
                        surface = scheme.surface,
                        lightSurface = lightSurface,
                        modifier = Modifier.weight(1f)
                    ) { viewModel.selectTab(MainNavTab.DEBTS) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    HomeModuleTile(
                        title = "الورشة",
                        subtitle = "الطلبيات والخياطة",
                        icon = Icons.Rounded.ContentCut,
                        accent = MaterialTheme.colorScheme.secondary,
                        surface = scheme.surface,
                        lightSurface = lightSurface,
                        modifier = Modifier.weight(1f)
                    ) { viewModel.selectTab(MainNavTab.SEWING) }
                    HomeModuleTile(
                        title = "التقارير",
                        subtitle = "قراءة النتائج",
                        icon = Icons.Rounded.Assessment,
                        accent = scheme.secondary,
                        surface = scheme.surface,
                        lightSurface = lightSurface,
                        modifier = Modifier.weight(1f)
                    ) { viewModel.selectTab(MainNavTab.REPORTS) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    HomeModuleTile(
                        title = "السجل والميزانية",
                        subtitle = "الخزينة والادخار",
                        icon = Icons.Rounded.ReceiptLong,
                        accent = MaterialTheme.colorScheme.primary,
                        surface = scheme.surface,
                        lightSurface = lightSurface,
                        modifier = Modifier.weight(1f)
                    ) { viewModel.selectTab(MainNavTab.TREASURY) }
                    HomeModuleTile(
                        title = "الأدوات",
                        subtitle = "الأدوات والإعدادات",
                        icon = Icons.Rounded.Tune,
                        accent = scheme.primary,
                        surface = scheme.surface,
                        lightSurface = lightSurface,
                        modifier = Modifier.weight(1f)
                    ) { viewModel.selectTab(MainNavTab.TOOLS) }
                }
            }
        }

        // 5. Workshop Status Strip
        item {
            Surface(
                onClick = { viewModel.selectTab(MainNavTab.SEWING) },
                modifier = Modifier.fillMaxWidth(),
                color = if (darkMode) activePalette.darkHeaderStart else activePalette.headerStart,
                shape = designProfile.cardShape,
                shadowElevation = if (darkMode) 2.dp else 6.dp,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 17.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(SandooqiDesignProfiles.resolve(LocalSandooqiThemeKey.current).navIconShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, null, tint = scheme.tertiary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("متابعة الورشة", color = Color.White, fontWeight = FontWeight.Bold)
                        Text(
                            "$activeOrders قيد التنفيذ • ${state.dueTodayOrdersCount} تسليم اليوم",
                            color = Color.White.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    TextButton(onClick = { viewModel.selectTab(MainNavTab.SEWING) }) {
                        Text("عرض", color = scheme.tertiary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 6. Recent Transactions Compact Card
        item {
            val latest = state.transactions.sortedByDescending { it.dateISO }.take(3)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = designProfile.cardShape,
                color = scheme.surface,
                border = BorderStroke(1.dp, scheme.outline),
                shadowElevation = if (lightSurface) 2.dp else 0.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "آخر العمليات",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface
                        )
                        TextButton(onClick = { viewModel.selectTab(MainNavTab.REPORTS) }) {
                            Text("عرض الكل")
                        }
                    }
                    if (latest.isEmpty()) {
                        Text(
                            "لا توجد عمليات مسجلة بعد",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    } else {
                        latest.forEachIndexed { idx, tx ->
                            val tint = when (tx.type) {
                                "in" -> MaterialTheme.colorScheme.secondary
                                "out" -> scheme.error
                                else -> scheme.primary
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(SandooqiDesignProfiles.resolve(LocalSandooqiThemeKey.current).navIconShape)
                                        .background(tint.copy(alpha = 0.13f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when (tx.type) {
                                            "in" -> Icons.Rounded.TrendingUp
                                            "out" -> Icons.Rounded.TrendingDown
                                            else -> Icons.Rounded.SwapHoriz
                                        },
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        tx.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        tx.dateISO,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = (if (tx.type == "in") "+" else if (tx.type == "out") "−" else "") +
                                        MoneyFormat.formatDzd(tx.amountCents, false),
                                    modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = tint,
                                    maxLines = 1
                                )
                            }
                            if (idx < latest.lastIndex) {
                                HorizontalDivider(color = scheme.outline.copy(alpha = 0.65f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSevenDayExpenseChart(
    transactions: List<com.example.data.local.TransactionEntity>,
    privacy: Boolean
) {
    val today = runCatching { LocalDate.parse(DateUtils.todayISO()) }.getOrElse { LocalDate.now() }
    val days = (6 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        val total = transactions.asSequence()
            .filter { it.type == "out" && it.dateISO == date.toString() }
            .sumOf { it.amountCents }
        date to total
    }
    val total = days.sumOf { it.second }
    val maxValue = (days.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(1L)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.Black.copy(alpha = 0.22f))
            .border(0.8.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(22.dp))
            .padding(horizontal = 13.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("مصروفات آخر 7 أيام", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(
                MoneyFormat.formatDzd(total, false),
                modifier = if (privacy) Modifier.blur(6.dp) else Modifier,
                color = Color(0xFFFFD978),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(67.dp)) {
            val barWidth = size.width / 18f
            val gap = (size.width - barWidth * 7f) / 6f
            days.forEachIndexed { index, item ->
                val ratio = item.second.toFloat() / maxValue.toFloat()
                val barHeight = (size.height * ratio).coerceAtLeast(2.5.dp.toPx())
                val x = index * (barWidth + gap) + (barWidth * 0.08f)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFFFE8A3), Color(0xFF9B7938))
                    ),
                    topLeft = Offset(x, size.height - barHeight),
                    size = Size(barWidth * 0.84f, barHeight),
                    cornerRadius = CornerRadius(barWidth * 0.42f)
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            days.forEach { (date, _) ->
                Text(
                    date.dayOfMonth.toString().padStart(2, '0'),
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun HeroAccountChip(
    title: String,
    cents: Long,
    privacy: Boolean,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(SandooqiDesignProfiles.resolve(LocalSandooqiThemeKey.current).cardShape)
            .background(Color.Black.copy(alpha = 0.18f))
            .border(0.8.dp, Color.White.copy(alpha = 0.14f), SandooqiDesignProfiles.resolve(LocalSandooqiThemeKey.current).cardShape)
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(15.dp))
            Text(title, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
        Text(
            text = MoneyFormat.formatDzd(cents, false),
            modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeHeroAction(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = SandooqiDesignProfiles.resolve(LocalSandooqiThemeKey.current).navItemShape,
        color = Color.White.copy(alpha = 0.16f),
        contentColor = Color.White,
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun HomeMiniMetric(
    modifier: Modifier,
    label: String,
    amount: Long,
    privacy: Boolean,
    accent: Color,
    surface: Color,
    border: Color,
    lightSurface: Boolean,
    onClick: () -> Unit
) {
    val royalCard = LocalSandooqiThemeKey.current in setOf("emerald", "royal_gold")
    val royalDark = royalCard && !lightSurface
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 124.dp),
        shape = SandooqiDesignProfiles.resolve(LocalSandooqiThemeKey.current).cardShape,
        color = if (royalDark) Color(0xFF191713) else surface,
        shadowElevation = if (lightSurface) 2.dp else 0.dp,
        border = BorderStroke(
            if (royalCard) 1.dp else 0.8.dp,
            if (royalCard) Color(0xFFB99A58).copy(alpha = if (royalDark) 0.68f else 0.52f) else border
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp),
            horizontalAlignment = Alignment.End
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = label,
                    color = if (royalDark) Color(0xFFD5C49A) else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
            MoneyText(
                cents = amount,
                privacyMode = privacy,
                color = if (royalDark) Color(0xFFFFF8E8) else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
            )
        }
    }
}

@Composable
private fun HomeModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    surface: Color,
    lightSurface: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val royalCard = LocalSandooqiThemeKey.current in setOf("emerald", "royal_gold")
    val royalDark = royalCard && !lightSurface
    Surface(
        onClick = onClick,
        modifier = modifier.height(114.dp),
        shape = SandooqiDesignProfiles.resolve(LocalSandooqiThemeKey.current).cardShape,
        color = if (royalDark) Color(0xFF191713) else surface,
        contentColor = if (royalDark) Color(0xFFFFF8E8) else MaterialTheme.colorScheme.onSurface,
        shadowElevation = if (lightSurface) 2.dp else 0.dp,
        border = BorderStroke(1.dp, accent.copy(alpha = if (lightSurface) 0.24f else 0.34f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(accent.copy(alpha = if (lightSurface) 0.055f else 0.09f))
                .padding(13.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(SandooqiDesignProfiles.resolve(LocalSandooqiThemeKey.current).navIconShape)
                        .background(accent.copy(alpha = if (lightSurface) 0.14f else 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
