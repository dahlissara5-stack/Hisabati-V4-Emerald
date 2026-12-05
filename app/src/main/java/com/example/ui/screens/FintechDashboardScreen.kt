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
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.theme.FintechRed
import com.example.ui.theme.FintechGreen
import com.example.ui.theme.FintechBlue

@Composable
fun FintechDashboardScreen(state: SandooqiUiState, viewModel: SandooqiViewModel) {
    val report = state.currentReport
    val totalWealth = report.family.balanceCents + report.personal.balanceCents + report.sewing.balanceCents
    val openOrders = state.orders.filter { !it.isCancelled }
    val activeOrders = openOrders.count { !it.isDone }
    val completedOrders = openOrders.count { it.isDone }
    val overdueOrders = openOrders.count {
        !it.isDone && it.dueDateISO.isNotBlank() && it.dueDateISO < DateUtils.todayISO()
    }
    val progress = if (openOrders.isEmpty()) 0f else completedOrders.toFloat() / openOrders.size.toFloat()

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.Transparent,
                shape = RoundedCornerShape(20.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                onClick = { viewModel.selectTab(MainNavTab.TREASURY) }
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF047857),
                                    Color(0xFF00A884),
                                    Color(0xFF087CCB),
                                    Color(0xFF3156C8)
                                )
                            )
                        )
                ) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 19.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("إجمالي الثروة", color = Color.White.copy(alpha = 0.92f), style = MaterialTheme.typography.titleSmall)
                            Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(21.dp))
                        }
                        Text(
                            MoneyFormat.formatDzd(totalWealth, state.settings.privacyMode),
                            color = Color.White,
                            fontSize = 34.sp,
                            lineHeight = 42.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier
                                .background(Color(0x330B1728), RoundedCornerShape(50))
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text("بناءً على 3 حسابات", color = Color.White, style = MaterialTheme.typography.bodySmall)
                            Icon(Icons.Outlined.ArrowBack, contentDescription = "تفاصيل الخزينة", tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("إجراءات سريعة", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashboardAction("إضافة مصروف", Icons.Outlined.Add, FintechRed, Modifier.weight(1f)) { viewModel.setQuickAddSheet(true) }
                    DashboardAction("إضافة طلبية", Icons.Outlined.ContentCut, FintechGreen, Modifier.weight(1f)) { viewModel.selectTab(MainNavTab.SEWING) }
                    DashboardAction("تصدير تقرير", Icons.Outlined.FileDownload, FintechBlue, Modifier.weight(1f)) { viewModel.selectTab(MainNavTab.REPORTS) }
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
                    privacy = state.settings.privacyMode,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.selectTab(MainNavTab.TREASURY) }
                )
                DashboardStat(
                    label = "المصاريف",
                    amount = report.combinedRecordedExpenseCents,
                    icon = Icons.Outlined.TrendingDown,
                    accent = MaterialTheme.colorScheme.error,
                    privacy = state.settings.privacyMode,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.selectTab(MainNavTab.EXPENSES) }
                )
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("حالة الطلبيات", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(
                        progress = progress,
                        modifier = Modifier.fillMaxWidth().height(7.dp),
                        color = MaterialTheme.colorScheme.primary,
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
private fun DashboardAction(label: String, icon: ImageVector, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(56.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(23.dp))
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
    privacy: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
