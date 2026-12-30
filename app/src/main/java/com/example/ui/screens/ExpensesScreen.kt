package com.example.ui.screens

import com.example.ui.components.SectionPdfExportButton
import com.example.ui.components.RecordActionIconButton
import com.example.ui.components.SandooqiActionButton

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import android.net.Uri
import android.content.Intent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.TransactionEntity
import com.example.data.local.MarketItemEntity
import com.example.domain.CatalogDefaults
import com.example.domain.CatalogProduct
import com.example.domain.DateUtils
import com.example.domain.MoneyFormat
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SandooqiCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.PhotographicScreenBanner
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalSandooqiThemeKey
import com.example.ui.theme.SandooqiPalettes
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesScreen(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    val privacy = state.settings.privacyMode
    val darkFinance = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val expenseThemeKey = LocalSandooqiThemeKey.current
    val expensePalette = SandooqiPalettes.resolve(expenseThemeKey)
    val expenseCategoryTileShape = when (expenseThemeKey) {
        "sapphire_cyan" -> RoundedCornerShape(topStart = 22.dp, topEnd = 8.dp, bottomEnd = 22.dp, bottomStart = 8.dp)
        "royal_silver" -> RoundedCornerShape(11.dp)
        "plum_pink" -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 8.dp, bottomStart = 24.dp)
        "charcoal" -> RoundedCornerShape(7.dp)
        "teal" -> RoundedCornerShape(16.dp)
        "turquoise_coral" -> RoundedCornerShape(topStart = 22.dp, topEnd = 8.dp, bottomEnd = 22.dp, bottomStart = 8.dp)
        else -> RoundedCornerShape(18.dp)
    }
    val appContext = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Expenses, 1 = Market List
    var selectedCatKey by remember { mutableStateOf("veg") }
    var searchProd by remember { mutableStateOf("") }

    var itemName by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var selectedUnit by remember { mutableStateOf("كغ") }
    var unitMenuExpanded by remember { mutableStateOf(false) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var unitPriceText by remember { mutableStateOf("") }
    var expenseCategory by remember { mutableStateOf("خضر وفواكه") }
    var isCredit by remember { mutableStateOf(false) }
    var shopName by remember { mutableStateOf("") }
    var creditorMenuExpanded by remember { mutableStateOf(false) }
    var receiptUri by remember { mutableStateOf("") }
    var selectedExpensePerson by remember { mutableStateOf("") }
    var expensePersonMenuExpanded by remember { mutableStateOf(false) }
    val familyExpensePeople = state.settings.familyMembers

    // Names already registered in the Debts screen; keep them live as debt records change.
    val registeredCreditors = remember(state.debts) {
        state.debts.map { it.creditor.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
    }

    var marketName by remember { mutableStateOf("") }
    var selectedMarketProduct by remember { mutableStateOf<CatalogProduct?>(null) }
    var marketSuggestionsExpanded by remember { mutableStateOf(false) }
    var marketQty by remember { mutableStateOf("1") }
    var marketUnit by remember { mutableStateOf("حبة") }
    var marketPrice by remember { mutableStateOf("") }
    var marketBudgetText by remember(state.settings.marketBudgetCents) {
        mutableStateOf(MoneyFormat.formatNumberOnly(state.settings.marketBudgetCents))
    }
    var recentSearch by remember { mutableStateOf("") }
    var currentDayISO by remember { mutableStateOf(DateUtils.todayISO()) }
    LaunchedEffect(Unit) {
        while (true) {
            val latestDay = DateUtils.todayISO()
            if (latestDay != currentDayISO) currentDayISO = latestDay
            delay(60_000)
        }
    }
    var selectedExpenseYM by remember(state.currentYM) { mutableStateOf(state.currentYM) }
    // Each expense source has its own monthly archive view.
    var selectedExpenseKind by remember { mutableStateOf("all") }
    var expenseMonthMenuExpanded by remember { mutableStateOf(false) }
    var showMarketArchive by remember { mutableStateOf(false) }

    var pinExitText by remember { mutableStateOf("") }
    var showExitFamilyDialog by remember { mutableStateOf(false) }
    var editingExpenseTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var editExpenseName by remember { mutableStateOf("") }
    var editExpenseAmount by remember { mutableStateOf("") }
    var editExpenseAccount by remember { mutableStateOf("family") }
    var pendingDeleteTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var pendingDeleteMarketItem by remember { mutableStateOf<MarketItemEntity?>(null) }
    var previewReceiptUri by remember { mutableStateOf<String?>(null) }
    var selectedFamilyExpenseMember by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Keep the URI returned by the Photo Picker; temporary access may still work.
            }
            receiptUri = uri.toString()
        }
    }

    var pendingCatalogPhotoProduct by remember { mutableStateOf<CatalogProduct?>(null) }
    val catalogPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val product = pendingCatalogPhotoProduct
        if (uri != null && product != null) {
            try {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // The platform photo picker may already grant durable access.
            }
            viewModel.setCatalogProductImage(product.name, product.categoryKey, uri.toString())
        }
        pendingCatalogPhotoProduct = null
    }

    val allProducts = remember(state.settings.customProducts) {
        // Keep custom prices and photos, but retain a built-in product photo
        // when a matching custom entry has no photo of its own.
        val builtInsByKey = CatalogDefaults.products.associateBy {
            "${it.name.trim().lowercase()}|${it.categoryKey.trim().lowercase()}"
        }
        val customKeys = state.settings.customProducts.map {
            "${it.name.trim().lowercase()}|${it.categoryKey.trim().lowercase()}"
        }.toSet()
        val customWithFallbackPhotos = state.settings.customProducts.map { custom ->
            val key = "${custom.name.trim().lowercase()}|${custom.categoryKey.trim().lowercase()}"
            val builtInPhoto = builtInsByKey[key]?.imageUri.orEmpty()
            if (custom.imageUri.isBlank() && builtInPhoto.isNotBlank()) {
                custom.copy(imageUri = builtInPhoto)
            } else {
                custom
            }
        }
        customWithFallbackPhotos + CatalogDefaults.products.filterNot {
            "${it.name.trim().lowercase()}|${it.categoryKey.trim().lowercase()}" in customKeys
        }
    }

    // A photo assigned to multiple distinct catalog products is ambiguous.
    // Hide it rather than making unrelated products look identical.
    val duplicateCatalogImageUris = remember(allProducts) {
        allProducts
            .filter { it.imageUri.isNotBlank() }
            .groupBy { it.imageUri.trim() }
            .filterValues { products ->
                products.map { "${it.name.trim().lowercase()}|${it.categoryKey.trim().lowercase()}" }.distinct().size > 1
            }
            .keys
    }
    // Older market-list rows may still contain a duplicated photo saved before
    // the catalog fix. Detect collisions without deleting or rewriting user data.
    val duplicateMarketImageUris = remember(state.marketItems) {
        state.marketItems
            .filter { it.imageUri.isNotBlank() }
            .groupBy { it.imageUri.trim() }
            .filterValues { items ->
                // Product identity includes its category: the same display name can
                // legitimately refer to different catalog entries in separate categories.
                items.map {
                    "${it.name.trim().lowercase()}|${it.categoryKey.trim().lowercase()}"
                }.distinct().size > 1
            }
            .keys
    }

    val filteredProducts = remember(selectedCatKey, searchProd, allProducts) {
        val q = searchProd.trim()
        allProducts.filter {
            (q.isNotEmpty() && it.name.contains(q)) || (q.isEmpty() && it.categoryKey == selectedCatKey)
        }
    }

    val todayISO = currentDayISO
    val todayMarketItems = remember(state.marketItems, todayISO) {
        state.marketItems.filter { it.dateISO.isBlank() || it.dateISO == todayISO }
    }
    val archivedMarketItems = remember(state.marketItems, todayISO) {
        state.marketItems.filter { it.dateISO.isNotBlank() && it.dateISO < todayISO }
    }
    // Include only genuine outgoing expense entries. The "extra" category also
    // contains incoming collections, so those must never appear in this archive.
    fun isExpenseArchiveEntry(tx: TransactionEntity): Boolean =
        tx.category in setOf("shop", "fam", "bill") ||
            (tx.category == "extra" && tx.type == "out")

    fun matchesExpenseArchiveKind(tx: TransactionEntity, kind: String): Boolean =
        when (kind) {
            "all" -> isExpenseArchiveEntry(tx)
            "extra" -> tx.category == "extra" && tx.type == "out"
            else -> tx.category == kind && tx.category in setOf("shop", "fam", "bill")
        }

    val availableExpenseMonths = remember(state.transactions, state.currentYM, selectedExpenseKind) {
        (state.transactions
            .filter { tx -> matchesExpenseArchiveKind(tx, selectedExpenseKind) }
            .map { it.ym } + state.currentYM)
            .distinct()
            .sortedDescending()
    }

    val recentExpenses = remember(state.transactions, selectedExpenseYM, recentSearch, selectedExpenseKind) {
        val q = recentSearch.trim().lowercase()
        state.transactions.filter { tx ->
            tx.ym == selectedExpenseYM &&
                matchesExpenseArchiveKind(tx, selectedExpenseKind) &&
                (q.isEmpty() || tx.name.lowercase().contains(q) || tx.creditor.lowercase().contains(q) || tx.expenseCategory.lowercase().contains(q))
        }.sortedByDescending { it.createdAt }
    }

    // Monthly family breakdown is independent from the archive category filter.
    // It uses the personName already stored on transactions, preserving history.
    val monthlyFamilyExpenses = remember(state.transactions, selectedExpenseYM) {
        state.transactions.filter { tx ->
            tx.ym == selectedExpenseYM &&
                tx.type == "out" &&
                matchesExpenseArchiveKind(tx, "all")
        }
    }
    val trackedFamilyExpensePeople = remember(familyExpensePeople, monthlyFamilyExpenses) {
        (familyExpensePeople + monthlyFamilyExpenses.map { it.personName.trim() }
            .filter { it.isNotEmpty() }).distinct()
    }
    val monthlyFamilyExpenseTotal = monthlyFamilyExpenses.sumOf { it.amountCents }
    val sharedFamilyExpenseTotal = monthlyFamilyExpenses
        .filter { it.personName.isBlank() }
        .sumOf { it.amountCents }

    val monthSpent = state.currentReport.family.recordedExpenseCents
    // The unified family account already includes its carried opening balance,
    // current income, transfers, and every real cash outflow (including old-debt
    // settlements). Use its ledger balance as the actual available cash.
    val monthBudget = state.currentReport.family.externalIncomeCents
    // Keep the percentage aligned with the displayed live cash balance:
    // include opening carryover and incoming transfers in available resources,
    // and count every real cash outflow (including debt payments and transfers out).
    val monthCashResources = state.currentReport.family.openingCents +
        monthBudget + state.currentReport.family.transferInCents
    val monthCashConsumed = state.currentReport.family.cashOutCents +
        state.currentReport.family.transferOutCents
    val monthAvailable = state.currentReport.family.balanceCents
    // Progress measures the share of total cash resources already consumed,
    // so it agrees with the remaining family cash shown in this card.
    val progress = if (monthCashResources > 0L) {
        (monthCashConsumed.toDouble() / monthCashResources.toDouble()).toFloat().coerceIn(0f, 1f)
    } else if (monthAvailable <= 0L && monthCashConsumed > 0L) 1f else 0f
    val debtsById = remember(state.debts) { state.debts.associateBy { it.id } }

    Column(modifier = Modifier.fillMaxSize()) {
        if (state.settings.familyEntryOnlyMode) {
            Box(modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp)) {
                SandooqiCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("وضع إدخال العائلة (${state.settings.activeFamilyMember})", style = MaterialTheme.typography.titleSmall)
                            Text("يمكنك تسجيل المشتريات اليومية فقط.", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { showExitFamilyDialog = true }) {
                            Text("خروج")
                        }
                    }
                }
            }
        }

        com.example.ui.components.FintechScreenHeader(
            title = "المصروفات والمشتريات",
            subtitle = "سجّل نفقاتك وتابع قائمة السوق وميزانيتك",
            icon = Icons.Rounded.ShoppingBasket,
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 16.dp)
        )
        Spacer(Modifier.height(4.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 4.dp)
        ) {
            FilterChip(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                label = { Text("تسجيل المصاريف", fontWeight = FontWeight.Bold) },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.AddCard,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                border = BorderStroke(1.dp, if (subTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("expenses_subtab_record")
            )
            FilterChip(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                label = { Text("قائمة السوق (${todayMarketItems.count { !it.isDone }})", fontWeight = FontWeight.Bold) },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Checklist,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                border = BorderStroke(1.dp, if (subTab == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("expenses_subtab_market")
            )
        }

        AnimatedContent(
            targetState = subTab,
            transitionSpec = {
                (fadeIn(tween(durationMillis = 400, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(durationMillis = 400, easing = FastOutSlowInEasing)) { it / 20 })
                    .togetherWith(fadeOut(tween(durationMillis = 240, easing = FastOutSlowInEasing)))
            },
            modifier = Modifier.weight(1f),
            label = "expenses_subtab_transition"
        ) { targetSubTab ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().background(Brush.linearGradient(
                    if (darkFinance) listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.colorScheme.surfaceContainer)
                    else listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.colorScheme.surfaceContainer)
                )),
                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 136.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
        item {
            SectionPdfExportButton(
                title = "المصاريف وقائمة السوق",
                fileName = "Hisabati_Expenses_${selectedExpenseYM}.pdf",
                details = buildList {
                        add("الفترة: ${DateUtils.formatYM(selectedExpenseYM)}")
                        val expenses = state.transactions.filter { it.ym == selectedExpenseYM && it.type == "out" && !it.isCreditPurchase }
                        val creditPurchases = state.transactions.filter { it.ym == selectedExpenseYM && it.isCreditPurchase }
                        add("عدد المصروفات النقدية: ${expenses.size}")
                        add("إجمالي المصروفات النقدية: ${MoneyFormat.formatDzd(expenses.sumOf { it.amountCents }, false)}")
                        add("عدد المشتريات الآجلة: ${creditPurchases.size}")
                        add("إجمالي المشتريات الآجلة: ${MoneyFormat.formatDzd(creditPurchases.sumOf { it.amountCents }, false)}")
                        add("")
                        add("تفاصيل المصروفات")
                        expenses.sortedBy { it.dateISO }.forEach { tx ->
                            add("${tx.dateISO} | ${tx.name} | ${tx.expenseCategory.ifBlank { tx.category }} | ${tx.accountId} | ${MoneyFormat.formatDzd(tx.amountCents, false)} | ${tx.note}")
                        }
                        add("")
                        add("قائمة مشتريات اليوم")
                        add("عدد العناصر: ${todayMarketItems.size} | المكتمل: ${todayMarketItems.count { it.isDone }} | المتبقي: ${todayMarketItems.count { !it.isDone }}")
                        todayMarketItems.forEach { item ->
                            add("${if (item.isDone) "مكتمل" else "متبقي"} | ${item.name} | الكمية: ${item.quantity} ${item.unit} | سعر الوحدة: ${MoneyFormat.formatDzd(item.unitPriceCents, false)} | الفئة: ${item.category}")
                        }
                    },
                modifier = Modifier.fillMaxWidth()
            )
        }


                if (targetSubTab == 0) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.extraLarge,
                            color = Color.Transparent,
                            shadowElevation = 10.dp,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primary,
                                                MaterialTheme.colorScheme.secondary,
                                                MaterialTheme.colorScheme.tertiary
                                            )
                                        )
                                    )
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(13.dp)
                            ) {
                                val heroContentColor = MaterialTheme.colorScheme.onPrimary
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "ملخص الحركة النقدية",
                                            color = heroContentColor,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            DateUtils.formatYM(state.currentYM),
                                            color = heroContentColor.copy(alpha = 0.82f),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    Icon(
                                        Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = heroContentColor,
                                        modifier = Modifier.size(29.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ExpenseOverviewMetric(
                                        label = "المتاح حالياً",
                                        value = monthAvailable,
                                        privacy = privacy,
                                        contentColor = heroContentColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ExpenseOverviewMetric(
                                        label = "المصروف النقدي",
                                        value = state.currentReport.family.cashOutCents,
                                        privacy = privacy,
                                        contentColor = heroContentColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ExpenseOverviewMetric(
                                        label = "إيرادات الشهر",
                                        value = state.currentReport.family.externalIncomeCents,
                                        privacy = privacy,
                                        contentColor = heroContentColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                if (targetSubTab == 0) {
                    // Compact, readable monthly budget summary
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.tertiary)
                                )
                            ),
                            tonalElevation = 2.dp,
                            shadowElevation = 9.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "ميزانية العائلة الموحدة",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            if (progress >= 0.9f) "اقتربت من الحد الشهري" else "متابعة المصروف الشهري",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        "${(progress * 100).toInt()}%",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (progress >= 0.9f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("المصروف", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        MoneyFormat.formatDzd(monthSpent, privacy),
                                        modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("المتاح", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        MoneyFormat.formatDzd(monthAvailable, privacy),
                                        modifier = (if (privacy) Modifier.blur(7.dp) else Modifier).testTag("family_budget_available_amount"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (monthAvailable < 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("الموارد", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        MoneyFormat.formatDzd(monthCashResources, privacy),
                                        modifier = (if (privacy) Modifier.blur(7.dp) else Modifier).testTag("family_budget_original_income_amount"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }


                            }
                        }
                    }

            // Quick 1-Tap Expense Chips
            item {
                SectionHeader(title = "مصروف سريع بضغطة واحدة", icon = Icons.Rounded.FlashOn)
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
                            modifier = Modifier.testTag("quick_expense_${preset.id}")
                        )
                    }
                }
            }

            // Visual Photo Catalog Grid (with Spices)
            item {
                SandooqiCard {
                    SectionHeader(
                        title = "كتالوج المشتريات بالصور الحقيقية",
                        subtitle = "خضر، فواكه، لحوم، أسماك، توابل، مواد غذائية ومواد النظافة",
                        icon = Icons.Rounded.Category
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = searchProd,
                        onValueChange = { searchProd = it },
                        label = { Text("بحث سريع في المنتجات والتوابل...") },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (searchProd.isNotEmpty()) {
                                IconButton(onClick = { searchProd = "" }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "مسح البحث",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("catalog_search_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CatalogDefaults.categoryTabs.forEach { (key, label) ->
                            val displayLabel = catalogCategoryLabel(key, state.settings.language, label)
                            val isSelected = selectedCatKey == key && searchProd.isBlank()
                            val catDrawable = categoryKeyToDrawable(key)
                            val categoryPhoto = when (key) {
                                "veg" -> "https://images.unsplash.com/photo-1771659753573-e8498a262168?auto=format&fit=crop&fm=jpg&q=80&w=1400"
                                "gasdrinks", "stilldrinks", "menwear", "womenwear", "kidswear", "grains", "flour" -> CatalogDefaults.products.firstOrNull {
                                    it.categoryKey == key && it.imageUri.isNotBlank()
                                }?.imageUri.orEmpty()
                                else -> ""
                            }
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                tonalElevation = 1.dp,
                                shadowElevation = if (isSelected) 9.dp else 3.dp,
                                border = if (isSelected) BorderStroke(
                                    2.dp,
                                    Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.tertiary))
                                ) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .width(106.dp)
                                    .height(74.dp)
                                    .clip(expenseCategoryTileShape)
                                    .clickable {
                                        searchProd = ""
                                        selectedCatKey = key
                                    }
                                    .testTag("catalog_cat_$key")
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    if (categoryPhoto.isNotBlank()) {
                                        AsyncImage(
                                            model = categoryPhoto,
                                            contentDescription = displayLabel,
                                            error = painterResource(id = catDrawable),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else if (key == "cleaning") {
                                        AsyncImage(
                                            model = "https://tawreedpro.com/cdn/shop/collections/Households.png?v=1743552797&width=600",
                                            contentDescription = displayLabel,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(id = catDrawable),
                                            contentDescription = label,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        expensePalette.darkHeaderEnd.copy(alpha = 0.20f),
                                                        expensePalette.darkHeaderStart.copy(alpha = 0.88f)
                                                    )
                                                )
                                            )
                                    )
                                    if (isSelected) {
                                        Surface(
                                            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primary,
                                            shadowElevation = 5.dp
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = "القسم المحدد",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(4.dp).size(12.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = displayLabel,
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                                        fontWeight = FontWeight.Bold,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        maxLines = 2,
                                        softWrap = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .align(Alignment.BottomCenter)
                                            .padding(horizontal = 5.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (searchProd.isBlank()) {
                        Spacer(Modifier.height(10.dp))
                        val activeCatLabel = catalogCategoryLabel(
                            selectedCatKey,
                            state.settings.language,
                            CatalogDefaults.categoryTabs.firstOrNull { it.first == selectedCatKey }?.second ?: ""
                        )
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            tonalElevation = 1.dp,
                            shadowElevation = 8.dp,
                            border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.tertiary))),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                val selectedCategoryPhoto = if (selectedCatKey in setOf("gasdrinks", "stilldrinks", "grains", "flour")) {
                                    CatalogDefaults.products.firstOrNull {
                                        it.categoryKey == selectedCatKey && it.imageUri.isNotBlank()
                                    }?.imageUri.orEmpty()
                                } else {
                                    ""
                                }
                                if (selectedCategoryPhoto.isNotBlank()) {
                                    AsyncImage(
                                        model = selectedCategoryPhoto,
                                        contentDescription = activeCatLabel,
                                        error = painterResource(id = categoryKeyToDrawable(selectedCatKey)),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else if (selectedCatKey == "veg") {
                                    // Use a real market photograph for the vegetables category,
                                    // not the old 3D illustrative category artwork.
                                    AsyncImage(
                                        model = "https://images.unsplash.com/photo-1771659753573-e8498a262168?auto=format&fit=crop&fm=jpg&q=80&w=1400",
                                        contentDescription = activeCatLabel,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else if (selectedCatKey == "cleaning") {
                                    AsyncImage(
                                        model = "https://tawreedpro.com/cdn/shop/collections/Households.png?v=1743552797&width=600",
                                        contentDescription = activeCatLabel,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = categoryKeyToDrawable(selectedCatKey)),
                                        contentDescription = activeCatLabel,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    expensePalette.darkHeaderStart.copy(alpha = 0.90f),
                                                    expensePalette.darkHeaderEnd.copy(alpha = 0.34f)
                                                )
                                            )
                                        )
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Column {
                                        Text(
                                            text = activeCatLabel,
                                            color = Color.White,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "اختر الصنف لتعبئة تفاصيل الشراء تلقائياً",
                                            color = Color.White.copy(alpha = 0.85f),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "${filteredProducts.size} صنف",
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    filteredProducts.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { prod ->
                                val isChosen = itemName == prod.name
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isChosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    shadowElevation = if (isChosen) 9.dp else 2.dp,
                                    border = if (isChosen) BorderStroke(
                                        2.dp,
                                        Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.tertiary))
                                    ) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            itemName = prod.name
                                            selectedUnit = prod.defaultUnit
                                            unitPriceText = if (prod.priceCents > 0L) MoneyFormat.fromCents(prod.priceCents).toString() else ""
                                            expenseCategory = mapProductCategoryToExpenseCategory(prod.categoryKey, prod.categoryLabel)
                                        }
                                        .testTag("catalog_prod_${prod.name}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(52.dp)
                                                .background(
                                                    Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.tertiary)),
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .padding(1.5.dp)
                                        ) {
                                            val context = LocalContext.current
                                            val productImage = prod.imageUri.takeIf {
                                                it.isNotBlank() && it.trim() !in duplicateCatalogImageUris
                                            }.orEmpty()
                                            // Android drawable URIs are not consistently decoded by Coil
                                            // on every device. Resolve bundled product photos as resources.
                                            val localProductDrawable = remember(productImage, context) {
                                                if (productImage.startsWith("android.resource://")) {
                                                    val resourceName = Uri.parse(productImage).lastPathSegment.orEmpty()
                                                    context.resources.getIdentifier(
                                                        resourceName,
                                                        "drawable",
                                                        context.packageName
                                                    ).takeIf { it != 0 }
                                                } else null
                                            }
                                            when {
                                                localProductDrawable != null -> Image(
                                                    painter = painterResource(localProductDrawable),
                                                    contentDescription = prod.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                                                )
                                                productImage.isNotBlank() -> AsyncImage(
                                                    model = productImage,
                                                    contentDescription = prod.name,
                                                    // Do not substitute a category-wide image on load failure:
                                                    // it makes different products appear to share the same photo.
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                                                )
                                                else -> {
                                                    // Keep an explicit neutral fallback; never borrow another product's photo.
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Inventory2,
                                                            contentDescription = prod.name,
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(26.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .size(28.dp)
                                                    .clickable {
                                                        pendingCatalogPhotoProduct = prod
                                                        catalogPhotoPicker.launch(
                                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                        )
                                                    },
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.primary,
                                                shadowElevation = 3.dp
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Add,
                                                        contentDescription = "إضافة صورة للمنتج ${prod.name}",
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = catalogProductLabel(prod.name, state.settings.language),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = catalogUnitLabel(prod.defaultUnit, state.settings.language),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // Expense / Credit Entry Form
            item {
                SandooqiCard {
                    SectionHeader(title = "تفاصيل الشراء", icon = Icons.Rounded.ShoppingBag)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = itemName,
                        onValueChange = { itemName = it },
                        label = { Text("اسم السلعة أو المصروف") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("expense_item_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = { qtyText = it },
                            label = { Text("الكمية") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unitPriceText,
                            onValueChange = { unitPriceText = it },
                            label = { Text("سعر الوحدة (دج)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f).testTag("expense_price_input")
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = unitMenuExpanded,
                            onExpandedChange = { unitMenuExpanded = !unitMenuExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = selectedUnit,
                                onValueChange = {},
                                readOnly = true,
                                singleLine = true,
                                label = { Text("الوحدة") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitMenuExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = unitMenuExpanded,
                                onDismissRequest = { unitMenuExpanded = false }
                            ) {
                                CatalogDefaults.units.forEach { unit ->
                                    DropdownMenuItem(
                                        text = { Text(unit) },
                                        onClick = { selectedUnit = unit; unitMenuExpanded = false }
                                    )
                                }
                            }
                        }
                        ExposedDropdownMenuBox(
                            expanded = categoryMenuExpanded,
                            onExpandedChange = { categoryMenuExpanded = !categoryMenuExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = expenseCategory,
                                onValueChange = {},
                                readOnly = true,
                                singleLine = true,
                                label = { Text("التصنيف") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = categoryMenuExpanded,
                                onDismissRequest = { categoryMenuExpanded = false }
                            ) {
                                CatalogDefaults.expenseCategories.forEach { category ->
                                    DropdownMenuItem(
                                        text = { Text(category) },
                                        onClick = { expenseCategory = category; categoryMenuExpanded = false }
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    ExposedDropdownMenuBox(
                        expanded = expensePersonMenuExpanded,
                        onExpandedChange = { expensePersonMenuExpanded = !expensePersonMenuExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedExpensePerson.ifBlank { "عام / مشترك" },
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            label = { Text("صاحب المصروف (اختياري)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expensePersonMenuExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = expensePersonMenuExpanded,
                            onDismissRequest = { expensePersonMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("عام / مشترك") },
                                onClick = { selectedExpensePerson = ""; expensePersonMenuExpanded = false }
                            )
                            familyExpensePeople.forEach { person ->
                                DropdownMenuItem(
                                    text = { Text(person) },
                                    onClick = { selectedExpensePerson = person; expensePersonMenuExpanded = false }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !isCredit,
                            onClick = { isCredit = false },
                            label = { Text("نقداً (من الخزينة)", fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            border = if (!isCredit) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)) else null,
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                        )
                        FilterChip(
                            selected = isCredit,
                            onClick = { isCredit = true; creditorMenuExpanded = true },
                            label = { Text("بالدين (كريدي)", fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            border = if (isCredit) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)) else null,
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = shopName,
                            onValueChange = { shopName = it },
                            label = {
                                Text(
                                    if (isCredit) "اسم الدائن / المحل (اختر من الديون أو اكتب اسماً)"
                                    else "المحل (اختياري لمقارنة الأسعار)"
                                )
                            },
                            singleLine = true,
                            trailingIcon = {
                                if (isCredit) {
                                    IconButton(onClick = { creditorMenuExpanded = true }) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDropDown,
                                            contentDescription = "اختيار اسم الدائن المسجل"
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(
                            expanded = isCredit && creditorMenuExpanded,
                            onDismissRequest = { creditorMenuExpanded = false },
                            modifier = Modifier.heightIn(max = 280.dp)
                        ) {
                            if (registeredCreditors.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("لا توجد أسماء مسجلة في قسم الديون") },
                                    onClick = { creditorMenuExpanded = false },
                                    enabled = false
                                )
                            } else {
                                registeredCreditors.forEach { creditorName ->
                                    DropdownMenuItem(
                                        text = { Text(creditorName) },
                                        onClick = {
                                            shopName = creditorName
                                            creditorMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (receiptUri.isBlank()) "إرفاق صورة الوصل" else "تغيير الصورة")
                        }
                        if (receiptUri.isNotBlank()) {
                            AsyncImage(
                                model = receiptUri,
                                contentDescription = "صورة الوصل",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                    }
                    val previewQty = MoneyFormat.normalizeDigits(qtyText).replace(",", ".").toDoubleOrNull() ?: 1.0
                    val previewUnitCents = MoneyFormat.parseToCents(unitPriceText) ?: 0L
                    val previewTotalCents = if (previewUnitCents > 0L) max(1L, (previewQty * previewUnitCents).roundToLong()) else 0L
                    if (previewTotalCents > 0L) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = (if (isCredit) GoldAccent else MaterialTheme.colorScheme.secondary).copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isCredit) "سيُسجّل في الديون:" else "سيُخصم من الخزينة:",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = MoneyFormat.formatDzd(previewTotalCents, privacy), modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isCredit) GoldAccent else MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    SandooqiActionButton(
                        onClick = {
                            val qty = MoneyFormat.normalizeDigits(qtyText).replace(",", ".").toDoubleOrNull()
                            val unitCents = MoneyFormat.parseToCents(unitPriceText) ?: 0L
                            if (itemName.isBlank() || qty == null || !qty.isFinite() || qty <= 0.0 || unitCents <= 0L) {
                                viewModel.showToast("أدخل اسم السلعة والكمية والسعر بشكل صحيح")
                            } else if (isCredit && shopName.isBlank()) {
                                viewModel.showToast("اختر الدائن أو أدخل اسمه أولاً")
                                creditorMenuExpanded = true
                            } else {
                                viewModel.addGroceryExpense(
                                    name = itemName.trim(),
                                    qty = qty,
                                    unit = selectedUnit,
                                    unitPriceCents = unitCents,
                                    category = expenseCategory,
                                    dateISO = DateUtils.todayISO(),
                                    isCredit = isCredit,
                                    shopOrCreditor = shopName,
                                    photoUri = receiptUri,
                                    personName = selectedExpensePerson,
                                    onSaved = {
                                        itemName = ""
                                        qtyText = "1"
                                        unitPriceText = ""
                                        receiptUri = ""
                                        creditorMenuExpanded = false
                                    }
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("save_expense_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isCredit) "تسجيل في الديون والميزانية" else "خصم وتسجيل المصروف")
                    }
                }
            }

            // Separate expense streams keep their own archive filters.
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "all" to "الكل",
                        "shop" to "المشتريات اليومية",
                        "fam" to "مصاريف العائلة",
                        "bill" to "الفواتير",
                        "extra" to "مصروفات أخرى"
                    ).forEach { (kind, label) ->
                        FilterChip(
                            selected = selectedExpenseKind == kind,
                            onClick = {
                                selectedExpenseKind = kind
                                selectedExpenseYM = state.currentYM
                            },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier
                        )
                    }
                }
            }

            // Recent Purchases grouped by day
            item {
                SectionHeader(
                    title = if (selectedExpenseYM == state.currentYM) {
                        when (selectedExpenseKind) {
                            "shop" -> "المشتريات اليومية"
                            "fam" -> "مصاريف العائلة"
                            "bill" -> "الفواتير"
                            "extra" -> "مصروفات أخرى"
                            else -> "مشتريات ومصاريف الشهر"
                        }
                    } else {
                        when (selectedExpenseKind) {
                            "shop" -> "أرشيف المشتريات اليومية"
                            "fam" -> "أرشيف مصاريف العائلة"
                            "bill" -> "أرشيف الفواتير"
                            "extra" -> "أرشيف المصروفات الأخرى"
                            else -> "أرشيف المصاريف الشهرية"
                        }
                    },
                    icon = Icons.Rounded.Receipt
                )
                Spacer(Modifier.height(6.dp))
                Box {
                    OutlinedButton(
                        onClick = { expenseMonthMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (selectedExpenseYM == state.currentYM) "الشهر الحالي: ${DateUtils.formatYM(selectedExpenseYM)}" else "أرشيف: ${DateUtils.formatYM(selectedExpenseYM)}")
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = expenseMonthMenuExpanded,
                        onDismissRequest = { expenseMonthMenuExpanded = false }
                    ) {
                        availableExpenseMonths.forEach { ym ->
                            DropdownMenuItem(
                                text = { Text(if (ym == state.currentYM) "الشهر الحالي • ${DateUtils.formatYM(ym)}" else DateUtils.formatYM(ym)) },
                                onClick = {
                                    selectedExpenseYM = ym
                                    expenseMonthMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = recentSearch,
                    onValueChange = { recentSearch = it },
                    label = { Text("بحث في المشتريات أو المحل...") },
                    trailingIcon = {
                        if (recentSearch.isNotEmpty()) {
                            IconButton(onClick = { recentSearch = "" }) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "مسح البحث",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item(key = "family_expense_breakdown_$selectedExpenseYM") {
                SandooqiCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Icon(
                                    Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(9.dp).size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "مصاريف العائلة لكل فرد",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    DateUtils.formatYM(selectedExpenseYM),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "إجمالي العائلة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    MoneyFormat.formatDzd(monthlyFamilyExpenseTotal, privacy),
                                    modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        trackedFamilyExpensePeople.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { member ->
                                    val memberTransactions = monthlyFamilyExpenses
                                        .filter { it.personName.trim() == member }
                                    val memberTotal = memberTransactions.sumOf { it.amountCents }
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { selectedFamilyExpenseMember = member }
                                            .testTag("family_expense_member_${member.hashCode()}"),
                                        shape = RoundedCornerShape(13.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f),
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    member,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Icon(
                                                    Icons.Rounded.ChevronLeft,
                                                    contentDescription = "تفاصيل المصاريف",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            Text(
                                                MoneyFormat.formatDzd(memberTotal, privacy),
                                                modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.error,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Text(
                                                "${memberTransactions.size} عملية • عرض التفاصيل",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "عام / مشترك غير منسوب لفرد",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    MoneyFormat.formatDzd(sharedFamilyExpenseTotal, privacy),
                                    modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        Text(
                            "يشمل مصاريف الشهر المحدد، بما فيها المشتريات المسجلة بالدين. تبقى السجلات القديمة محفوظة.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (recentExpenses.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = if (selectedExpenseYM == state.currentYM) "لم تسجل أي مصاريف هذا الشهر" else "لا توجد مصاريف محفوظة لهذا الشهر",
                        description = if (selectedExpenseYM == state.currentYM) "استخدم الأزرار السريعة أو الكتالوج لتسجيل مشترياتك." else "يمكنك اختيار شهر آخر من القائمة لعرض أرشيفه.",
                        icon = Icons.Rounded.ShoppingBasket
                    )
                }
            } else {
                item(key = "expense_archive_summary_${selectedExpenseYM}_${selectedExpenseKind}") {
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
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Icon(
                                        Icons.Rounded.Assessment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(9.dp).size(21.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "ملخص ${DateUtils.formatYM(selectedExpenseYM)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "إجمالي السجل حسب التصنيف المحدد",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                                ) {
                                    Text(
                                        "${recentExpenses.size} عملية",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "إجمالي المبالغ",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    MoneyFormat.formatDzd(recentExpenses.sumOf { it.amountCents }, privacy),
                                    modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(13.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            "أيام بها مصروفات",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "${recentExpenses.map { it.dateISO }.distinct().size} يوم",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(13.dp),
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.07f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.16f))
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            "متوسط العملية",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            MoneyFormat.formatDzd(
                                                recentExpenses.sumOf { it.amountCents } / recentExpenses.size,
                                                privacy
                                            ),
                                            modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.error,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                val grouped = recentExpenses.groupBy { it.dateISO }
                grouped.forEach { (dateIso, dayList) ->
                    item(key = "day_$dateIso") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CalendarToday,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = DateUtils.formatDayHeader(dateIso),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        )
                                    ) {
                                        Text(
                                            "${dayList.size} عملية",
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.16f))
                            ) {
                                Text(
                                    MoneyFormat.formatDzd(dayList.sumOf { it.amountCents }, privacy),
                                    modifier = (if (privacy) Modifier.blur(7.dp) else Modifier)
                                        .padding(horizontal = 9.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    val hourlyGroups = dayList
                        .groupBy { SimpleDateFormat("HH", Locale.getDefault()).format(Date(it.createdAt)) }
                        .toList()
                        .sortedByDescending { it.first }
                    hourlyGroups.forEach { (hour, hourList) ->
                        item(key = "hour_${dateIso}_$hour") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(
                                            Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Text(
                                            "مشتريات الساعة $hour:00",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                            )
                                        ) {
                                            Text(
                                                "${hourList.size} عملية",
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            "المجموع",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                        )
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                            shape = RoundedCornerShape(9.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                            )
                                        ) {
                                            Text(
                                                MoneyFormat.formatDzd(hourList.sumOf { it.amountCents }, privacy),
                                                modifier = (if (privacy) Modifier.blur(7.dp) else Modifier)
                                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        items(hourList.sortedByDescending { it.createdAt }, key = { it.id }) { tx ->
                        val linkedPhoto = tx.receiptUri.ifBlank { tx.homeDebtId?.let { debtsById[it]?.photoUri }.orEmpty() }
                        val fallbackCatDrawable = expenseCategoryToDrawable(tx.expenseCategory, tx.name)
                        val expenseSwipeState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { dismissValue ->
                                if (dismissValue != SwipeToDismissBoxValue.Settled) {
                                    pendingDeleteTransaction = tx
                                    false
                                } else {
                                    true
                                }
                            }
                        )
                        SwipeToDismissBox(
                            state = expenseSwipeState,
                            enableDismissFromStartToEnd = true,
                            enableDismissFromEndToStart = true,
                            backgroundContent = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(MaterialTheme.colorScheme.errorContainer)
                                        .padding(horizontal = 24.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "تأكيد حذف المصروف",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        ) {
                        SandooqiCard {
                            Column(
                                modifier = Modifier.fillMaxWidth()
                                    .shadow(5.dp, RoundedCornerShape(16.dp))
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .border(
                                        1.dp,
                                        Brush.horizontalGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.22f)
                                            )
                                        ),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    if (linkedPhoto.isNotBlank()) {
                                        AsyncImage(
                                            model = linkedPhoto,
                                            contentDescription = tx.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(40.dp)
                                                .shadow(3.dp, RoundedCornerShape(12.dp))
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { previewReceiptUri = linkedPhoto }
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(id = fallbackCatDrawable),
                                            contentDescription = tx.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(40.dp)
                                                .shadow(3.dp, RoundedCornerShape(12.dp))
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            tx.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            (tx.expenseCategory.ifBlank { tx.category }) +
                                                if (tx.isCreditPurchase) " • دين" else " • نقداً",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (tx.isCreditPurchase) GoldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.09f),
                                        contentColor = MaterialTheme.colorScheme.error,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.16f))
                                    ) {
                                        Text(
                                            "− ${MoneyFormat.formatDzd(tx.amountCents, privacy)}",
                                            modifier = (if (privacy) Modifier.blur(7.dp) else Modifier)
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.error,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    val canEditExpense = !tx.isCreditPurchase && tx.transferId == null &&
                                        tx.orderId == null && tx.homeDebtId == null &&
                                        tx.sewServiceId == null && tx.sewProjectId == null &&
                                        tx.idempotencyKey == null &&
                                        tx.category !in setOf("sav", "sav_sew", "order_fabric_purchase", "order_refund", "loan_disbursement") &&
                                        !tx.name.startsWith("شراء مخزون خياطة:") &&
                                        !tx.name.startsWith("التزام شهري:") &&
                                        !tx.name.startsWith("قسط خدمات:") &&
                                        !tx.name.startsWith("قسط فاسيليتي:")
                                    if (canEditExpense) {
                                        RecordActionIconButton(
                                            onClick = {
                                                editingExpenseTransaction = tx
                                                editExpenseName = tx.name
                                                editExpenseAmount = MoneyFormat.formatNumberOnly(tx.amountCents)
                                                editExpenseAccount = if (tx.accountId == "sewing") "sewing" else "family"
                                            },
                                            icon = Icons.Rounded.Edit,
                                            contentDescription = "تعديل المصروف"
                                        )
                                    }
                                    RecordActionIconButton(
                                        onClick = { pendingDeleteTransaction = tx },
                                        icon = Icons.Rounded.DeleteOutline,
                                        contentDescription = "حذف المصروف",
                                        destructive = true
                                    )
                                }


                            }
                        }
                        }
                        }
                    }
                }
            }
        } else {
            // Market Shopping List Sub-tab
            val estimatedTotal = todayMarketItems.filter { !it.isDone }.sumOf {
                Math.round(it.quantity * it.unitPriceCents)
            }
            val totalMarketCost = todayMarketItems.sumOf {
                Math.round(it.quantity * it.unitPriceCents)
            }
            val completedMarketCost = todayMarketItems.filter { it.isDone }.sumOf {
                Math.round(it.quantity * it.unitPriceCents)
            }
            val completedMarketCount = todayMarketItems.count { it.isDone }
            val pendingMarketCount = todayMarketItems.size - completedMarketCount
            val marketCompletion = if (todayMarketItems.isEmpty()) 0f
                else completedMarketCount.toFloat() / todayMarketItems.size.toFloat()
            item {
                SandooqiCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "تقدم قائمة السوق",
                                    modifier = Modifier.fillMaxWidth(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    maxLines = 2,
                                    softWrap = true
                                )
                                Text(
                                    if (todayMarketItems.isEmpty()) "أضف مشترياتك وابدأ المتابعة"
                                    else "أُنجز ${completedMarketCount} من ${todayMarketItems.size} أغراض",
                                    modifier = Modifier.fillMaxWidth(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    maxLines = 2,
                                    softWrap = true
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Checklist, contentDescription = null, tint = Color.White)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(marketCompletion)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.primary)
                                        )
                                    )
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "متبقي: ${pendingMarketCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "مكتمل: ${completedMarketCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            item {
                SandooqiCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "إجمالي تكلفة قائمة السوق",
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 2,
                            softWrap = true
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f),
                            border = BorderStroke(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.tertiary)
                                )
                            ),
                            shadowElevation = 6.dp
                        ) {
                            Text(
                                MoneyFormat.formatDzd(totalMarketCost, privacy),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp).then(if (privacy) Modifier.blur(7.dp) else Modifier),
                                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "المتبقي للشراء",
                                    modifier = Modifier.weight(1f),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Text(
                                    MoneyFormat.formatDzd(estimatedTotal, privacy),
                                    modifier = Modifier.weight(1f).then(if (privacy) Modifier.blur(7.dp) else Modifier),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "تم شراؤه",
                                    modifier = Modifier.weight(1f),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Text(
                                    MoneyFormat.formatDzd(completedMarketCost, privacy),
                                    modifier = Modifier.weight(1f).then(if (privacy) Modifier.blur(7.dp) else Modifier),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
            item {
                SandooqiCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "قائمة السوق والمقاضي",
                                modifier = Modifier.fillMaxWidth(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 2,
                                softWrap = true
                            )
                            Text(
                                "التكلفة المقدرة للمتبقي: ${MoneyFormat.formatDzd(estimatedTotal, privacy)}",
                                modifier = Modifier.fillMaxWidth().then(if (privacy) Modifier.blur(7.dp) else Modifier),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                softWrap = true
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                            shadowElevation = 6.dp
                        ) {
                            Icon(
                                Icons.Rounded.Checklist,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(10.dp).size(28.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val marketProductSuggestions = remember(marketName, allProducts) {
                        if (marketName.isBlank()) emptyList()
                        else allProducts.filter {
                            it.name.contains(marketName.trim(), ignoreCase = true)
                        }.distinctBy { "${it.name.trim().lowercase()}|${it.categoryKey.trim().lowercase()}" }
                            .take(8)
                    }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = marketName,
                            onValueChange = {
                                marketName = it
                                selectedMarketProduct = null
                                marketSuggestionsExpanded = it.isNotBlank()
                            },
                            label = {
                                Text(
                                    "غرض للشراء",
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            supportingText = {
                                Text(if (selectedMarketProduct != null) "تم اختيار المنتج من الكتالوج وستُستخدم صورته الخاصة" else "اكتب اسم المنتج واختره من الاقتراحات لربط صورته الصحيحة")
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                if (selectedMarketProduct != null) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "منتج محدد", tint = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        )
                        DropdownMenu(
                            expanded = marketSuggestionsExpanded && marketProductSuggestions.isNotEmpty() && selectedMarketProduct == null,
                            onDismissRequest = { marketSuggestionsExpanded = false },
                            modifier = Modifier.heightIn(max = 280.dp)
                        ) {
                            marketProductSuggestions.forEach { product ->
                                val suggestionImage = product.imageUri.takeIf {
                                    it.isNotBlank() && it.trim() !in duplicateCatalogImageUris
                                }.orEmpty()
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(product.name, fontWeight = FontWeight.Bold)
                                            Text(product.categoryLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (suggestionImage.isNotBlank()) {
                                                AsyncImage(
                                                    model = suggestionImage,
                                                    contentDescription = product.name,
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            } else {
                                                Icon(
                                                    Icons.Rounded.Inventory2,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        selectedMarketProduct = product
                                        marketName = product.name
                                        marketUnit = product.defaultUnit
                                        marketSuggestionsExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = marketQty,
                            onValueChange = { marketQty = it },
                            label = { Text("الكمية") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = marketPrice,
                            onValueChange = { marketPrice = it },
                            label = { Text("سعر تقديري (دج)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    val previewQuantity = MoneyFormat.normalizeDigits(marketQty).replace(",", ".").toDoubleOrNull() ?: 0.0
                    val previewUnitPrice = MoneyFormat.parseToCents(marketPrice) ?: 0L
                    val previewTotal = Math.round(previewQuantity * previewUnitPrice)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("المجموع: الكمية × سعر الحبة/الوحدة", style = MaterialTheme.typography.bodySmall)
                            Text(
                                if (previewQuantity > 0.0 && previewUnitPrice > 0L)
                                    "${marketQty} × ${MoneyFormat.formatDzd(previewUnitPrice, false)} = ${MoneyFormat.formatDzd(previewTotal, false)}"
                                else "—", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CatalogDefaults.units.forEach { u ->
                            FilterChip(selected = marketUnit == u, onClick = { marketUnit = u }, label = { Text(u) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SandooqiActionButton(
                            onClick = {
                                val q = MoneyFormat.normalizeDigits(marketQty).replace(",", ".").toDoubleOrNull() ?: 1.0
                                val p = MoneyFormat.parseToCents(marketPrice) ?: 0L
                                val chosenProduct = selectedMarketProduct?.takeIf {
                                    it.name.trim().equals(marketName.trim(), ignoreCase = true)
                                }
                                viewModel.addMarketItem(
                                    marketName,
                                    q,
                                    marketUnit,
                                    p,
                                    chosenProduct?.imageUri.orEmpty(),
                                    chosenProduct?.categoryKey.orEmpty()
                                )
                                marketName = ""
                                selectedMarketProduct = null
                                marketSuggestionsExpanded = false
                                marketPrice = ""
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("إضافة للقائمة") }
                        OutlinedButton(
                            onClick = { showMarketArchive = !showMarketArchive },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (showMarketArchive) "إخفاء الأرشيف" else "أرشيف المشتريات") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = marketBudgetText,
                            onValueChange = { marketBudgetText = it },
                            label = { Text("سقف السوق (دج)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(onClick = {
                            val b = MoneyFormat.parseToCents(marketBudgetText) ?: 0L
                            viewModel.setMarketBudget(b)
                            viewModel.showToast("تم تحديث سقف قائمة السوق")
                        }) { Text("حفظ السقف") }
                    }
                }
            }
            if (showMarketArchive) {
                if (archivedMarketItems.isNotEmpty()) {
                    item(key = "market_archive_overview") {
                        val archivedDaysCount = archivedMarketItems.map { it.dateISO }.distinct().size
                        val archivedDoneCount = archivedMarketItems.count { it.isDone }
                        val archivedPendingCount = archivedMarketItems.size - archivedDoneCount
                        val archivedCompletion = if (archivedMarketItems.isEmpty()) 0f
                            else archivedDoneCount.toFloat() / archivedMarketItems.size.toFloat()
                        val archivedTotalCents = archivedMarketItems.sumOf {
                            Math.round(it.quantity * it.unitPriceCents)
                        }
                        SandooqiCard {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Inventory2,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        "ملخص أرشيف المشتريات",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(11.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    ) {
                                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text("الأيام المؤرشفة", style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("$archivedDaysCount يوم", style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(11.dp),
                                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f)
                                    ) {
                                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text("مشتريات مكتملة", style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("$archivedDoneCount / ${archivedMarketItems.size}", style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "المتبقي: $archivedPendingCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "نسبة الإنجاز ${(archivedCompletion * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = archivedCompletion,
                                    modifier = Modifier.fillMaxWidth().height(7.dp),
                                    color = MaterialTheme.colorScheme.secondary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("إجمالي قيمة الأرشيف", style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        MoneyFormat.formatDzd(archivedTotalCents, privacy),
                                        modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    "${archivedMarketItems.size} عنصر محفوظ عبر ${archivedDaysCount} يوم",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                val archivedGroups = archivedMarketItems.groupBy { it.dateISO }.toSortedMap(compareByDescending { it })
                if (archivedGroups.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "لا توجد قوائم مشتريات مؤرشفة بعد",
                            description = "ستظهر هنا قائمة كل يوم سابق تلقائياً عند الانتقال إلى يوم جديد.",
                            icon = Icons.Rounded.Inventory2
                        )
                    }
                } else {
                    archivedGroups.forEach { (archiveDate, archivedDayItems) ->
                        item(key = "market_archive_$archiveDate") {
                            val archivedCompletedCount = archivedDayItems.count { it.isDone }
                            val archivedPendingCount = archivedDayItems.size - archivedCompletedCount
                            val archivedCompletion = if (archivedDayItems.isEmpty()) 0f
                                else archivedCompletedCount.toFloat() / archivedDayItems.size.toFloat()
                            val archivedDayTotalCents = archivedDayItems.sumOf {
                                Math.round(it.quantity * it.unitPriceCents)
                            }
                            SandooqiCard {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.CalendarMonth,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(19.dp)
                                            )
                                            Text(
                                                "قائمة يوم ${DateUtils.formatDayHeader(archiveDate)}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                            shape = RoundedCornerShape(9.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                            )
                                        ) {
                                            Text(
                                                "${archivedDayItems.size} عناصر",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(9.dp)
                                        ) {
                                            Text(
                                                "مكتمل: $archivedCompletedCount",
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        Surface(
                                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(9.dp)
                                        ) {
                                            Text(
                                                "متبقٍ: $archivedPendingCount",
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                        Spacer(Modifier.weight(1f))
                                        Text(
                                            "${(archivedCompletion * 100).toInt()}% مكتمل",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(archivedCompletion)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.primary)
                                                    )
                                                )
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "إجمالي قيمة القائمة",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            MoneyFormat.formatDzd(archivedDayTotalCents, privacy),
                                            modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    archivedDayItems.forEach { archivedItem ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(archivedItem.name, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    "${archivedItem.quantity} ${archivedItem.unit} • ${archivedItem.category} • ${if (archivedItem.isDone) "تم الشراء" else "لم يُشترَ"}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                MoneyFormat.formatDzd(Math.round(archivedItem.quantity * archivedItem.unitPriceCents), privacy),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                modifier = if (privacy) Modifier.blur(7.dp) else Modifier
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            items(todayMarketItems, key = { it.id }) { item ->
                val normalizedMarketName = item.name.trim()
                val matchingMarketProducts = allProducts.filter {
                    it.name.trim().equals(normalizedMarketName, ignoreCase = true)
                }
                // Resolve by saved category first. If duplicate catalog rows exist,
                // use a photo only when all usable candidates agree on one image URI.
                val marketProduct = if (item.categoryKey.isNotBlank()) {
                    val categoryMatches = matchingMarketProducts.filter { it.categoryKey == item.categoryKey }
                    val photographedMatches = categoryMatches.filter {
                        it.imageUri.isNotBlank() && it.imageUri.trim() !in duplicateCatalogImageUris
                    }
                    when {
                        photographedMatches.map { it.imageUri.trim() }.distinct().size == 1 -> photographedMatches.first()
                        categoryMatches.size == 1 -> categoryMatches.first()
                        else -> null
                    }
                } else {
                    // Legacy market rows may not have a category saved. Recover a
                    // photo only when the product-name match is unambiguous.
                    val photographedMatches = matchingMarketProducts.filter {
                        it.imageUri.isNotBlank() &&
                            it.imageUri.trim() !in duplicateCatalogImageUris
                    }
                    when {
                        photographedMatches.map { it.imageUri.trim() }.distinct().size == 1 -> photographedMatches.first()
                        matchingMarketProducts.size == 1 -> matchingMarketProducts.single()
                        else -> null
                    }
                }
                // Prefer a valid image saved with this market row. If an older row
                // contains a duplicated/obsolete URI, fall back to the unambiguous
                // matching catalog photo instead of discarding both candidates.
                val blockedMarketImages = remember(duplicateCatalogImageUris, duplicateMarketImageUris) {
                    (duplicateCatalogImageUris + duplicateMarketImageUris)
                        .map { it.trim().lowercase() }
                        .toSet()
                }
                val savedMarketImage = listOf(item.imageUri, marketProduct?.imageUri.orEmpty())
                    .firstOrNull { image ->
                        val normalizedImage = image.trim().lowercase()
                        image.isNotBlank() &&
                            !normalizedImage.startsWith("file:///android_asset/") &&
                            normalizedImage !in blockedMarketImages
                    }.orEmpty()
                val itemEstimate = Math.round(item.quantity * item.unitPriceCents)
                val marketSwipeState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { dismissValue ->
                        if (dismissValue != SwipeToDismissBoxValue.Settled) {
                            pendingDeleteMarketItem = item
                            false
                        } else {
                            true
                        }
                    }
                )
                SwipeToDismissBox(
                    state = marketSwipeState,
                    enableDismissFromStartToEnd = true,
                    enableDismissFromEndToStart = true,
                    backgroundContent = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.errorContainer)
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "تأكيد حذف عنصر السوق",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                ) {
                SandooqiCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(
                                checked = item.isDone,
                                onCheckedChange = { viewModel.toggleMarketItem(item) }
                            )
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .shadow(6.dp, RoundedCornerShape(14.dp))
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        1.dp,
                                        Brush.linearGradient(
                                            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f))
                                        ),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                val context = LocalContext.current
                                // Built-in catalog photos are Android drawable resources.
                                // Resolve them directly instead of relying on Coil to interpret
                                // a hard-coded android.resource URI (which may fail on some devices).
                                val localDrawableId = remember(savedMarketImage, context) {
                                    if (savedMarketImage.startsWith("android.resource://")) {
                                        val resourceName = Uri.parse(savedMarketImage).lastPathSegment.orEmpty()
                                        context.resources.getIdentifier(
                                            resourceName,
                                            "drawable",
                                            context.packageName
                                        ).takeIf { it != 0 }
                                    } else null
                                }
                                when {
                                    localDrawableId != null -> Image(
                                        painter = painterResource(localDrawableId),
                                        contentDescription = item.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    savedMarketImage.isNotBlank() -> AsyncImage(
                                        model = savedMarketImage,
                                        contentDescription = item.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    else -> {
                                        // Keep product emoji and 3D illustrations out of the market list.
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Inventory2,
                                                contentDescription = item.name,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.toggleMarketItem(item) },
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    item.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (item.isDone) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        if (item.isDone) "تم الشراء" else "قيد الشراء",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (item.isDone) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    "الكمية: ${item.quantity} ${item.unit}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "سعر الوحدة: ${MoneyFormat.formatDzd(item.unitPriceCents, privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    "الإجمالي",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    MoneyFormat.formatDzd(itemEstimate, privacy), modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { pendingDeleteMarketItem = item }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "حذف",
                                    tint = MaterialTheme.colorScheme.error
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
    }

    selectedFamilyExpenseMember?.let { member ->
        val memberTransactions = monthlyFamilyExpenses
            .filter { it.personName.trim() == member }
            .sortedByDescending { it.createdAt }
        AlertDialog(
            onDismissRequest = { selectedFamilyExpenseMember = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("مصاريف $member")
                    Text(
                        DateUtils.formatYM(selectedExpenseYM),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                if (memberTransactions.isEmpty()) {
                    Text("لا توجد مصاريف مسجلة لهذا الفرد في الشهر المحدد.")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 390.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(memberTransactions, key = { it.id }) { tx ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            tx.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(tx.createdAt)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (tx.expenseCategory.isNotBlank()) {
                                            Text(
                                                tx.expenseCategory,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        MoneyFormat.formatDzd(tx.amountCents, privacy),
                                        modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedFamilyExpenseMember = null }) { Text("إغلاق") }
            }
        )
    }

    previewReceiptUri?.let { receiptUriToPreview ->
        AlertDialog(
            onDismissRequest = { previewReceiptUri = null },
            title = { Text("صورة وصل المصروف") },
            text = {
                AsyncImage(
                    model = receiptUriToPreview,
                    contentDescription = "صورة وصل المصروف",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).clip(RoundedCornerShape(12.dp))
                )
            },
            confirmButton = { TextButton(onClick = { previewReceiptUri = null }) { Text("إغلاق") } }
        )
    }

    editingExpenseTransaction?.let { transaction ->
        AlertDialog(
            onDismissRequest = { editingExpenseTransaction = null },
            title = { Text("تعديل المصروف") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = editExpenseName, onValueChange = { editExpenseName = it },
                        label = { Text("البيان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editExpenseAmount, onValueChange = { editExpenseAmount = it },
                        label = { Text("المبلغ بالدينار") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth())
                    Text("الحساب", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = editExpenseAccount == "family", onClick = { editExpenseAccount = "family" }, label = { Text("الخزينة") })
                        FilterChip(selected = editExpenseAccount == "sewing", onClick = { editExpenseAccount = "sewing" }, label = { Text("الخياطة") })
                    }
                    Text("سيُعاد احتساب الرصيد تلقائياً بعد الحفظ.", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateStandaloneTransaction(
                        transaction.id, editExpenseName, MoneyFormat.parseToCents(editExpenseAmount) ?: 0L,
                        editExpenseAccount
                    )
                    editingExpenseTransaction = null
                }) { Text("حفظ التعديل") }
            },
            dismissButton = { TextButton(onClick = { editingExpenseTransaction = null }) { Text("إلغاء") } }
        )
    }

    pendingDeleteTransaction?.let { transaction ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTransaction = null },
            title = { Text("تأكيد حذف المصروف") },
            text = {
                Text(
                    "هل تريد حذف «${transaction.name}» بقيمة ${MoneyFormat.formatDzd(transaction.amountCents, privacy)}؟ لن يتم الحذف قبل تأكيدك.",
                    modifier = if (privacy) Modifier.blur(7.dp) else Modifier
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteTransaction(transaction)
                        pendingDeleteTransaction = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_expense_button")
                ) { Text("حذف المصروف") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTransaction = null }) { Text("إلغاء") }
            }
        )
    }

    pendingDeleteMarketItem?.let { marketItem ->
        AlertDialog(
            onDismissRequest = { pendingDeleteMarketItem = null },
            title = { Text("تأكيد حذف عنصر السوق") },
            text = {
                Text("هل تريد حذف «${marketItem.name}» من قائمة السوق؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteMarketItem(marketItem.id)
                        pendingDeleteMarketItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_market_item_button")
                ) { Text("حذف العنصر") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteMarketItem = null }) { Text("إلغاء") }
            }
        )
    }

    if (showExitFamilyDialog) {
        AlertDialog(
            onDismissRequest = { showExitFamilyDialog = false },
            title = { Text("الخروج من وضع إدخال العائلة") },
            text = {
                OutlinedTextField(
                    value = pinExitText,
                    onValueChange = { pinExitText = it },
                    label = { Text("أدخل الرمز السري") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (viewModel.exitFamilyEntryMode(pinExitText)) {
                        showExitFamilyDialog = false
                        pinExitText = ""
                    }
                }) { Text("تأكيد") }
            },
            dismissButton = { TextButton(onClick = { showExitFamilyDialog = false }) { Text("إلغاء") } }
        )
    }
}


@DrawableRes
private fun categoryKeyToDrawable(categoryKey: String): Int = when (categoryKey) {
    "veg" -> R.drawable.img_cat_veg
    "fruit" -> R.drawable.img_cat_fruit
    "wmeat", "rmeat" -> R.drawable.img_cat_meat
    "fish" -> R.drawable.img_cat_fish
    "spices" -> R.drawable.img_cat_spices
    else -> R.drawable.img_cat_food
}

@DrawableRes
private fun expenseCategoryToDrawable(expenseCategory: String, itemName: String): Int {
    val matchedProd = CatalogDefaults.products.firstOrNull { itemName.contains(it.name) }
    if (matchedProd != null) return categoryKeyToDrawable(matchedProd.categoryKey)
    return when {
        expenseCategory.contains("توابل") -> R.drawable.img_cat_spices
        expenseCategory.contains("خضر") -> R.drawable.img_cat_veg
        expenseCategory.contains("فواكه") -> R.drawable.img_cat_fruit
        expenseCategory.contains("أسماك") -> R.drawable.img_cat_fish
        expenseCategory.contains("لحوم") -> R.drawable.img_cat_meat
        else -> R.drawable.img_cat_food
    }
}

private fun mapProductCategoryToExpenseCategory(categoryKey: String, categoryLabel: String): String = when (categoryKey) {
    "veg", "fruit" -> "خضر وفواكه"
    "wmeat", "rmeat", "fish" -> "لحوم وأسماك"
    "spices" -> "توابل وبهارات"
    "menwear", "womenwear", "kidswear" -> "ملابس"
    "food", "grains", "flour" -> "مواد غذائية"
    else -> categoryLabel
}


/** UI-only translations: original catalog names, keys and saved values remain unchanged. */
private fun catalogCategoryLabel(key: String, language: String, fallback: String): String {
    if (language == "ar") return fallback
    val labels = if (language == "fr") mapOf(
        "veg" to "Légumes", "fruit" to "Fruits", "wmeat" to "Viandes blanches",
        "rmeat" to "Viandes rouges", "fish" to "Poissons", "spices" to "Épices",
        "food" to "Produits alimentaires", "gasdrinks" to "Boissons gazeuses",
        "stilldrinks" to "Boissons non gazeuses", "grains" to "Céréales et légumineuses", "flour" to "Farine et semoule", "cleaning" to "Produits d’entretien", "menwear" to "Vêtements hommes",
        "womenwear" to "Vêtements femmes", "kidswear" to "Vêtements enfants"
    ) else mapOf(
        "veg" to "Vegetables", "fruit" to "Fruits", "wmeat" to "White meat",
        "rmeat" to "Red meat", "fish" to "Fish", "spices" to "Spices",
        "food" to "Groceries", "gasdrinks" to "Soft drinks",
        "stilldrinks" to "Non-carbonated drinks", "grains" to "Grains & legumes", "flour" to "Flour & semolina", "cleaning" to "Cleaning products", "menwear" to "Men’s clothing",
        "womenwear" to "Women’s clothing", "kidswear" to "Children’s clothing"
    )
    return labels[key] ?: fallback
}

private fun catalogUnitLabel(unit: String, language: String): String {
    if (language == "ar") return "الوحدة: $unit"
    val translated = when (unit) {
        "حبة" -> if (language == "fr") "pièce" else "piece"
        "كغ" -> "kg"
        "غ" -> "g"
        "لتر" -> if (language == "fr") "litre" else "liter"
        "مل" -> "ml"
        "علبة" -> if (language == "fr") "boîte" else "pack"
        "حزمة" -> if (language == "fr") "botte" else "bundle"
        "كيس" -> if (language == "fr") "sachet" else "bag"
        "زوج" -> if (language == "fr") "paire" else "pair"
        "قارورة" -> if (language == "fr") "bouteille" else "bottle"
        else -> unit
    }
    return if (language == "fr") "Unité : $translated" else "Unit: $translated"
}

private fun catalogProductLabel(name: String, language: String): String {
    if (language == "ar") return name
    val fr = mapOf(
        "بطاطا" to "Pommes de terre", "طماطم" to "Tomates", "بصل" to "Oignons",
        "ثوم" to "Ail", "جزر" to "Carottes", "قرعة (كوسة)" to "Courgettes",
        "فلفل حلو" to "Poivron doux", "فلفل حار" to "Piment", "باذنجان" to "Aubergines",
        "خيار" to "Concombres", "خس (سلاطة)" to "Laitue", "شفلور / بروكلي" to "Chou-fleur / brocoli",
        "ملفوف (كرنب)" to "Chou", "جلبانة" to "Petits pois", "معدنوس وقزبر" to "Persil et coriandre",
        "تفاح" to "Pommes", "موز" to "Bananes", "برتقال" to "Oranges", "فراولة" to "Fraises",
        "رمان" to "Grenades", "ليمون (قارص)" to "Citron", "تمر" to "Dattes", "عنب" to "Raisins",
        "دلاع (بطيخ)" to "Pastèque", "دجاج كامل" to "Poulet entier", "صدر دجاج" to "Blanc de poulet",
        "أفخاذ دجاج" to "Cuisses de poulet", "كبد دجاج" to "Foie de poulet",
        "ديك رومي (داند)" to "Dinde", "لحم بقري" to "Bœuf", "لحم هبرة" to "Viande maigre",
        "لحم غنمي" to "Agneau", "مرقاز / نقانق" to "Merguez / saucisses", "سردين" to "Sardines",
        "جمبري (كروفيت)" to "Crevettes", "خبز" to "Pain", "حليب" to "Lait", "بيض" to "Œufs",
        "سميد" to "Semoule", "فرينة" to "Farine", "زيت المائدة" to "Huile de table",
        "زيت زيتون" to "Huile d’olive", "سكر" to "Sucre", "قهوة" to "Café",
        "جبن (فرماج)" to "Fromage", "زبدة" to "Beurre", "كسكس" to "Couscous",
        "أرز" to "Riz", "سباغيتي / مقرونة" to "Spaghetti / pâtes", "عدس" to "Lentilles",
        "لوبيا يابسة" to "Haricots secs", "طماطم مصبرة" to "Concentré de tomate",
        "حمص يابس" to "Pois chiches secs", "تونة معلبة" to "Thon en boîte",
        "زيتون" to "Olives", "مايونيز" to "Mayonnaise", "شوفان" to "Avoine",
        "خل" to "Vinaigre", "عسل" to "Miel", "مربى" to "Confiture", "شاي" to "Thé",
        "سائل غسل الأواني" to "Liquide vaisselle", "ماء جافيل" to "Eau de Javel",
        "منظف الأرضيات" to "Nettoyant sols", "منظف المرحاض" to "Nettoyant WC",
        "منظف الزجاج" to "Nettoyant vitres", "قفازات التنظيف" to "Gants de ménage"
    )
    val en = mapOf(
        "بطاطا" to "Potatoes", "طماطم" to "Tomatoes", "بصل" to "Onions", "ثوم" to "Garlic",
        "جزر" to "Carrots", "قرعة (كوسة)" to "Zucchini", "فلفل حلو" to "Sweet pepper",
        "فلفل حار" to "Hot pepper", "باذنجان" to "Eggplant", "خيار" to "Cucumber",
        "خس (سلاطة)" to "Lettuce", "شفلور / بروكلي" to "Cauliflower / broccoli",
        "ملفوف (كرنب)" to "Cabbage", "جلبانة" to "Peas", "معدنوس وقزبر" to "Parsley and coriander",
        "تفاح" to "Apples", "موز" to "Bananas", "برتقال" to "Oranges", "فراولة" to "Strawberries",
        "رمان" to "Pomegranates", "ليمون (قارص)" to "Lemon", "تمر" to "Dates", "عنب" to "Grapes",
        "دلاع (بطيخ)" to "Watermelon", "دجاج كامل" to "Whole chicken", "صدر دجاج" to "Chicken breast",
        "أفخاذ دجاج" to "Chicken thighs", "كبد دجاج" to "Chicken liver", "ديك رومي (داند)" to "Turkey",
        "لحم بقري" to "Beef", "لحم هبرة" to "Lean meat", "لحم غنمي" to "Lamb",
        "مرقاز / نقانق" to "Merguez / sausages", "سردين" to "Sardines", "جمبري (كروفيت)" to "Shrimp",
        "خبز" to "Bread", "حليب" to "Milk", "بيض" to "Eggs", "سميد" to "Semolina",
        "فرينة" to "Flour", "زيت المائدة" to "Cooking oil", "زيت زيتون" to "Olive oil",
        "سكر" to "Sugar", "قهوة" to "Coffee", "جبن (فرماج)" to "Cheese", "زبدة" to "Butter",
        "كسكس" to "Couscous", "أرز" to "Rice", "سباغيتي / مقرونة" to "Spaghetti / pasta",
        "عدس" to "Lentils", "لوبيا يابسة" to "Dried beans", "طماطم مصبرة" to "Tomato paste",
        "حمص يابس" to "Dried chickpeas", "تونة معلبة" to "Canned tuna", "زيتون" to "Olives",
        "مايونيز" to "Mayonnaise", "شوفان" to "Oats", "خل" to "Vinegar", "عسل" to "Honey",
        "مربى" to "Jam", "شاي" to "Tea", "سائل غسل الأواني" to "Dish soap",
        "ماء جافيل" to "Bleach", "منظف الأرضيات" to "Floor cleaner",
        "منظف المرحاض" to "Toilet cleaner", "منظف الزجاج" to "Glass cleaner",
        "قفازات التنظيف" to "Cleaning gloves"
    )
    return (if (language == "fr") fr else en)[name] ?: name
}

@Composable
private fun ExpenseOverviewMetric(
    label: String,
    value: Long,
    privacy: Boolean,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(contentColor.copy(alpha = 0.14f))
            .padding(horizontal = 9.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            label,
            color = contentColor.copy(alpha = 0.88f),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            MoneyFormat.formatDzd(value, privacy),
            color = contentColor,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
