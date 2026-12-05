package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DateUtils
import com.example.domain.MoneyFormat
import com.example.ui.viewmodel.MainNavTab
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel
import com.example.ui.theme.FintechGreen

@Composable
fun FintechDashboardScreen(state: SandooqiUiState, viewModel: SandooqiViewModel) {
    val report = state.currentReport
    val isDarkDashboard = MaterialTheme.colorScheme.background == Color(0xFF0B0F19)
    val dashboardBackground = if (isDarkDashboard) Color(0xFF121212) else MaterialTheme.colorScheme.background
    val dashboardSurface = if (isDarkDashboard) Color(0xFF1E1E1E) else MaterialTheme.colorScheme.surface
    val dashboardBorder = if (isDarkDashboard) Color(0xFF333333) else MaterialTheme.colorScheme.outline
    val dashboardAccent = if (isDarkDashboard) Color(0xFF6366F1) else MaterialTheme.colorScheme.primary
    val totalWealth = report.family.balanceCents + report.personal.balanceCents + report.sewing.balanceCents
    val openOrders = state.orders.filter { !it.isCancelled }
    val activeOrders = openOrders.count { !it.isDone }
    val completedOrders = openOrders.count { it.isDone }
    val overdueOrders = openOrders.count {
        !it.isDone && it.dueDateISO.isNotBlank() && it.dueDateISO < DateUtils.todayISO()
    }
    val progress = if (openOrders.isEmpty()) 0f else completedOrders.toFloat() / openOrders.size.toFloat()

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(dashboardBackground),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = dashboardSurface,
                shape = RoundedCornerShape(20.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, dashboardBorder),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                onClick = { viewModel.selectTab(MainNavTab.TREASURY) }
            ) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 19.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("إجمالي الثروة", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall)
                            Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = dashboardAccent, modifier = Modifier.size(21.dp))
                        }
                        Text(
                            MoneyFormat.formatDzd(totalWealth, state.settings.privacyMode),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 34.sp,
                            lineHeight = 42.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(50))
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text("بناءً على 3 حسابات", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            Icon(Icons.Outlined.ArrowBack, contentDescription = "تفاصيل الخزينة", tint = dashboardAccent, modifier = Modifier.size(15.dp))
                        }
                    }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("إجراءات سريعة", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashboardAction("إضافة مصروف", Icons.Outlined.Add, Modifier.weight(1f), dashboardSurface, dashboardBorder, dashboardAccent) { viewModel.setQuickAddSheet(true) }
                    DashboardAction("إضافة طلبية", Icons.Outlined.ContentCut, Modifier.weight(1f), dashboardSurface, dashboardBorder, dashboardAccent) { viewModel.selectTab(MainNavTab.SEWING) }
                    DashboardAction("تصدير تقرير", Icons.Outlined.FileDownload, Modifier.weight(1f), dashboardSurface, dashboardBorder, dashboardAccent) { viewModel.selectTab(MainNavTab.REPORTS) }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardStat(
                    label = "الإيرادات",
                    amount = report.combinedIncomeCents,
                    icon = Icons.Outlined.TrendingUp,
                    accent = com.example.ui.theme.FintechGreen,
                    surface = dashboardSurface,
                    border = dashboardBorder,
                    privacy = state.settings.privacyMode,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.selectTab(MainNavTab.TREASURY) }
                )
                DashboardStat(
                    label = "المصاريف",
                    amount = report.combinedRecordedExpenseCents,
                    icon = Icons.Outlined.TrendingDown,
                    accent = MaterialTheme.colorScheme.error,
                    surface = dashboardSurface,
                    border = dashboardBorder,
                    privacy = state.settings.privacyMode,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.selectTab(MainNavTab.EXPENSES) }
                )
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = dashboardSurface,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, dashboardBorder),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("حالة الطلبيات", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(
                        progress = progress,
                        modifier = Modifier.fillMaxWidth().height(7.dp),
                        color = dashboardAccent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Text(
                        text = if (openOrders.isEmpty()) "لا توجد طلبيات غير ملغاة" else "اكتمل ${completedOrders * 100 / openOrders.size}% من الطلبيات غير الملغاة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        WorkshopMetric("جارية", activeOrders)
                        WorkshopMetric("تسليم اليوم", state.dueTodayOrdersCount)
                        WorkshopMetric("متأخرة", overdueOrders)
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardAction(label: String, icon: ImageVector, modifier: Modifier = Modifier, surface: Color, border: Color, accent: Color, onClick: () -> Unit) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(56.dp),
            shape = CircleShape,
            color = surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, border),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(23.dp))
            }
        }
        Text(label, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun DashboardStat(
    label: String,
    amount: Long,
    icon: ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    surface: Color,
    border: Color,
    privacy: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        color = surface,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Text(MoneyFormat.formatDzd(amount, privacy), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge, maxLines = 1)
        }
    }
}

@Composable
private fun WorkshopMetric(label: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(value.toString(), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleLarge)
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
    }
}
