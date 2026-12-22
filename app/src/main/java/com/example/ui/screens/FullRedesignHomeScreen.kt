package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BalanceSummaryCalculator
import com.example.domain.DateUtils
import com.example.ui.components.MoneyText
import com.example.ui.viewmodel.MainNavTab
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel

/**
 * A composition-level redesign of the home screen. It changes presentation only:
 * all values come from the existing UI state and every tile routes to an existing tab.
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
    val activeOrders = state.orders.count { !it.isCancelled && !it.isDone }
    val privacy = state.settings.privacyMode

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Color(0xFFF2F4FA)),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "مساحة أموالك",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF17213B)
                    )
                    Text(
                        DateUtils.formatYM(state.currentYM),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF65708A)
                    )
                }
                Box(
                    modifier = Modifier.size(48.dp).shadow(8.dp, CircleShape)
                        .background(Color(0xFF202D58), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.AccountBalanceWallet, null, tint = Color.White, modifier = Modifier.size(25.dp))
                }
            }
        }

        item {
            Box(
                modifier = Modifier.fillMaxWidth().heightIn(min = 190.dp)
                    .shadow(15.dp, RoundedCornerShape(30.dp))
                    .clip(RoundedCornerShape(30.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF4527A0), Color(0xFF3159D9), Color(0xFF087FC8))
                        )
                    )
            ) {
                Box(Modifier.align(Alignment.TopEnd).offset(x = 35.dp, y = (-48).dp).size(170.dp).background(Color.White.copy(alpha = 0.08f), CircleShape))
                Box(Modifier.align(Alignment.BottomEnd).offset(x = 18.dp, y = 62.dp).size(125.dp).background(Color(0xFF62E4D0).copy(alpha = 0.15f), CircleShape))
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Savings, null, tint = Color(0xFFFFD36A), modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("إجمالي الثروة", color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                            Text("ملخص مالي", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp))
                        }
                    }
                    MoneyText(
                        cents = wealth,
                        privacyMode = privacy,
                        color = Color.White,
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp, lineHeight = 36.sp)
                    )
                    Text("رصيد العائلة والورشة والمدخرات", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HomeHeroAction("الخزينة", Icons.Rounded.AccountBalanceWallet) { viewModel.selectTab(MainNavTab.TREASURY) }
                        HomeHeroAction("تنظيم الميزانية", Icons.Rounded.Savings) { viewModel.selectTab(MainNavTab.BUDGET) }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HomeMiniMetric(
                    modifier = Modifier.weight(1f),
                    label = "المتاح في الخزينة",
                    amount = available,
                    privacy = privacy,
                    accent = Color(0xFF087F72),
                    background = Color(0xFFDDF6EE)
                )
                HomeMiniMetric(
                    modifier = Modifier.weight(1f),
                    label = "المدخرات",
                    amount = state.totalSavingsCents,
                    privacy = privacy,
                    accent = Color(0xFF6B45B8),
                    background = Color(0xFFECE4FF)
                )
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("أقسام التطبيق", style = MaterialTheme.typography.titleLarge, color = Color(0xFF17213B), fontWeight = FontWeight.Black)
                Text("اختر القسم", style = MaterialTheme.typography.labelMedium, color = Color(0xFF75809A))
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(11.dp), modifier = Modifier.fillMaxWidth()) {
                    HomeModuleTile("المصروفات", "تسجيل ومتابعة", Icons.Rounded.TrendingDown, Color(0xFFE85B68), Color(0xFFFFE4E7), Modifier.weight(1f)) {
                        viewModel.selectTab(MainNavTab.EXPENSES)
                    }
                    HomeModuleTile("الديون", "المستحقات والالتزامات", Icons.Rounded.RequestQuote, Color(0xFFB87916), Color(0xFFFFF0D2), Modifier.weight(1f)) {
                        viewModel.selectTab(MainNavTab.DEBTS)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(11.dp), modifier = Modifier.fillMaxWidth()) {
                    HomeModuleTile("الورشة", "الطلبيات والخياطة", Icons.Rounded.ContentCut, Color(0xFF6A4BC3), Color(0xFFECE6FF), Modifier.weight(1f)) {
                        viewModel.selectTab(MainNavTab.SEWING)
                    }
                    HomeModuleTile("التقارير", "قراءة النتائج", Icons.Rounded.Assessment, Color(0xFF087F9B), Color(0xFFDDF5FA), Modifier.weight(1f)) {
                        viewModel.selectTab(MainNavTab.REPORTS)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(11.dp), modifier = Modifier.fillMaxWidth()) {
                    HomeModuleTile("السجل", "الحركة المالية", Icons.Rounded.ReceiptLong, Color(0xFF3159D9), Color(0xFFE3EAFF), Modifier.weight(1f)) {
                        viewModel.selectTab(MainNavTab.TREASURY)
                    }
                    HomeModuleTile("الأدوات", "الأدوات والإعدادات", Icons.Rounded.Tune, Color(0xFF397A52), Color(0xFFE2F4E7), Modifier.weight(1f)) {
                        viewModel.selectTab(MainNavTab.TOOLS)
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF202D58),
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 7.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 17.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.CalendarMonth, null, tint = Color(0xFFFFD36A), modifier = Modifier.size(25.dp))
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text("متابعة الورشة", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("$activeOrders طلبات قيد التنفيذ", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { viewModel.selectTab(MainNavTab.SEWING) }) {
                        Text("عرض", color = Color(0xFFFFD36A), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeroAction(label: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.18f),
        contentColor = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(icon, null, modifier = Modifier.size(17.dp))
            Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
    background: Color
) {
    Surface(
        modifier = modifier.heightIn(min = 112.dp),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 12.dp, bottomEnd = 24.dp, bottomStart = 12.dp),
        color = background,
        shadowElevation = 5.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.18f))
    ) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, color = accent.copy(alpha = 0.9f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            MoneyText(
                cents = amount,
                privacyMode = privacy,
                color = accent,
                style = MaterialTheme.typography.titleMedium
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
    background: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(126.dp),
        shape = RoundedCornerShape(topStart = 25.dp, topEnd = 12.dp, bottomEnd = 25.dp, bottomStart = 12.dp),
        color = background,
        contentColor = accent,
        shadowElevation = 6.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(13.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier.size(42.dp).shadow(5.dp, RoundedCornerShape(14.dp))
                    .background(accent, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(23.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = accent)
                Text(subtitle, fontSize = 10.sp, color = accent.copy(alpha = 0.78f), maxLines = 1)
            }
        }
    }
}
