package com.example.ui.screens

import com.example.ui.components.SectionPdfExportButton

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.biometric.BiometricManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.DateUtils
import com.example.domain.MoneyFormat
import com.example.domain.CatalogProduct
import com.example.ui.screens.tools.toolsAccountsWarrantiesTab
import com.example.ui.screens.tools.toolsAnalyticsTab
import com.example.ui.screens.tools.toolsSettingsTab
import com.example.ui.screens.tools.toolsSimulatorTab
import com.example.ui.theme.ExpenseRed
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel

@Composable
fun ToolsScreen(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    val context = LocalContext.current
    val privacy = state.settings.privacyMode
    val biometricAvailable = remember(context) {
        runCatching {
            BiometricManager.from(context).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_WEAK
            ) == BiometricManager.BIOMETRIC_SUCCESS
        }.getOrDefault(false)
    }
    var subTab by remember { mutableIntStateOf(1) } // 0=التحليلات, 1=المحاكى والسريع, 2=الإعدادات والأمان, 3=الحسابات والضمانات

    val toolsTabAccent = when (subTab) {
        0 -> MaterialTheme.colorScheme.tertiary
        1 -> MaterialTheme.colorScheme.primary
        2 -> com.example.ui.theme.IncomeGreen
        else -> ExpenseRed
    }

    // Simulator & Quick buttons state
    var simItem by remember { mutableStateOf("") }
    var simPrice by remember { mutableStateOf("") }
    var simAccount by remember { mutableStateOf("family") }
    var quickIcon by remember { mutableStateOf("🛍️") }
    var quickName by remember { mutableStateOf("") }
    var quickAmount by remember { mutableStateOf("") }

    // Price Check Form
    var pcProduct by remember { mutableStateOf("") }
    var pcStore by remember { mutableStateOf("") }
    var pcPrice by remember { mutableStateOf("") }

    // Accounts & Warranty Form
    var personalOpening by remember(state.settings.personalOpeningCents) {
        mutableStateOf(MoneyFormat.formatNumberOnly(state.settings.personalOpeningCents))
    }
    var sewingOpening by remember(state.settings.sewingOpeningCents) {
        mutableStateOf(MoneyFormat.formatNumberOnly(state.settings.sewingOpeningCents))
    }
    var wDevice by remember { mutableStateOf("") }
    var wStore by remember { mutableStateOf("") }
    var wExpiry by remember { mutableStateOf(DateUtils.shiftYM(state.currentYM, 12) + "-01") }
    var wPrice by remember { mutableStateOf("") }
    var wPhotoUri by remember { mutableStateOf("") }

    // Settings
    var newMember by remember { mutableStateOf("") }
    var selectedFamilyModeMember by remember(state.settings.familyMembers) {
        mutableStateOf(state.settings.familyMembers.firstOrNull() ?: "إسلام")
    }
    var meterRate by remember(state.settings.meterPriceCents) {
        mutableStateOf(MoneyFormat.formatNumberOnly(state.settings.meterPriceCents))
    }
    var threadRate by remember(state.settings.threadPriceCents) {
        mutableStateOf(MoneyFormat.formatNumberOnly(state.settings.threadPriceCents))
    }
    var prodCatKey by remember { mutableStateOf("veg") }
    var prodName by remember { mutableStateOf("") }
    var prodEmoji by remember { mutableStateOf("🛍️") }
    var prodImageUri by remember { mutableStateOf("") }
    var prodPrice by remember { mutableStateOf("") }
    var prodUnit by remember { mutableStateOf("حبة") }
    var editingProduct by remember { mutableStateOf<CatalogProduct?>(null) }
    var pinInput by remember { mutableStateOf("") }

    // Selective reset checkboxes
    var resetSalary by remember { mutableStateOf(false) }
    var resetFamilyMonth by remember { mutableStateOf(false) }
    var resetSewingAccount by remember { mutableStateOf(false) }
    var resetHomeDebts by remember { mutableStateOf(false) }
    var resetSewDebts by remember { mutableStateOf(false) }
    var showSelectiveResetConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showImportConfirm by remember { mutableStateOf(false) }
    var pendingBackupRaw by remember { mutableStateOf<String?>(null) }
    var importBackupSettings by remember { mutableStateOf(false) }

    val dbSizeBytes = remember(state.transactions.size, state.debts.size, state.orders.size) {
        runCatching { context.getDatabasePath("sandooqi_local.db").length() }.getOrDefault(0L)
    }
    val storageSummaryText = remember(dbSizeBytes) {
        if (dbSizeBytes >= 1024L * 1024L) {
            String.format("%.2f MB", dbSizeBytes / (1024.0 * 1024.0))
        } else {
            "${(dbSizeBytes / 1024L).coerceAtLeast(1L)} KB"
        }
    }

    val productPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) { runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }; prodImageUri = uri.toString() } }

    val warrantyPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) wPhotoUri = uri.toString() }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val json = viewModel.exportJsonBackup()
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                viewModel.showToast("تم حفظ النسخة الاحتياطية بنجاح")
            } catch (_: Exception) {
                viewModel.showToast("تعذر حفظ ملف النسخة الاحتياطية")
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                pendingBackupRaw = null
                if (viewModel.isValidJsonBackup(raw)) {
                    pendingBackupRaw = raw
                    showImportConfirm = true
                } else {
                    viewModel.showToast("ملف النسخة الاحتياطية غير صالح")
                }
            } catch (_: Exception) {
                viewModel.showToast("تعذر قراءة ملف النسخة الاحتياطية")
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionPdfExportButton(
                title = "الأدوات والتحليلات والضمانات",
                fileName = "Hisabati_Tools_${state.currentYM}.pdf",
                details = buildList {
                    add("تاريخ التقرير: ${DateUtils.todayISO()}")
                    add("عدد أفراد العائلة: ${state.settings.familyMembers.size}")
                    add("عدد المنتجات المخصصة: ${state.settings.customProducts.size}")
                    add("عدد القوالب السريعة: ${state.settings.quickExpenses.size}")
                    add("")
                    add("مقارنات الأسعار")
                    state.priceChecks.sortedBy { it.dateISO }.forEach { price ->
                        add("${price.dateISO} | ${price.product} | المتجر: ${price.store} | السعر: ${MoneyFormat.formatDzd(price.unitPriceCents, false)}")
                    }
                    add("")
                    add("الضمانات")
                    state.warranties.sortedBy { it.expiryDateISO }.forEach { warranty ->
                        add("${warranty.deviceName} | الفئة: ${warranty.category} | المتجر: ${warranty.store} | الشراء: ${warranty.purchaseDateISO} | نهاية الضمان: ${warranty.expiryDateISO} | السعر: ${MoneyFormat.formatDzd(warranty.priceCents, false)} | ${warranty.note}")
                    }
                    add("")
                    add("قياسات الزبائن")
                    state.measurements.forEach { measurement ->
                        add("${measurement.name} | الهاتف: ${measurement.phone} | نوع اللباس: ${measurement.garmentType} | الطول: ${measurement.len} | الكتف: ${measurement.shoulder} | الصدر: ${measurement.chest} | الخصر: ${measurement.waist} | الورك: ${measurement.hip} | الكم: ${measurement.sleeve} | ${measurement.note}")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.13f),
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.09f),
                                MaterialTheme.colorScheme.surface
                            )
                        ),
                        RoundedCornerShape(26.dp)
                    )
                    .padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 5.dp
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(13.dp).size(27.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            "مركز الأدوات",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "كل أدوات الإدارة والتحليل في واجهة واحدة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            "4 أدوات",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Card(
                        onClick = { subTab = 0 },
                        modifier = Modifier.weight(1f).height(88.dp).testTag("tools_subtab_0"),
                        shape = RoundedCornerShape(19.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (subTab == 0) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (subTab == 0) 5.dp else 1.dp)
                    ) {
                        Column(Modifier.fillMaxSize().padding(11.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Icon(Icons.Rounded.Insights, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(24.dp))
                            Text("التحليلات", style = MaterialTheme.typography.labelLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, maxLines = 1)
                        }
                    }
                    Card(
                        onClick = { subTab = 1 },
                        modifier = Modifier.weight(1f).height(88.dp).testTag("tools_subtab_1"),
                        shape = RoundedCornerShape(19.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (subTab == 1) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (subTab == 1) 5.dp else 1.dp)
                    ) {
                        Column(Modifier.fillMaxSize().padding(11.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Icon(Icons.Rounded.Bolt, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                            Text("المحاكي والسريع", style = MaterialTheme.typography.labelLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Card(
                        onClick = { subTab = 2 },
                        modifier = Modifier.weight(1f).height(88.dp).testTag("tools_subtab_2"),
                        shape = RoundedCornerShape(19.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (subTab == 2) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (subTab == 2) 5.dp else 1.dp)
                    ) {
                        Column(Modifier.fillMaxSize().padding(11.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Icon(Icons.Rounded.Security, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(24.dp))
                            Text("الإعدادات والأمان", style = MaterialTheme.typography.labelLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, maxLines = 1)
                        }
                    }
                    Card(
                        onClick = { subTab = 3 },
                        modifier = Modifier.weight(1f).height(88.dp).testTag("tools_subtab_3"),
                        shape = RoundedCornerShape(19.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (subTab == 3) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (subTab == 3) 5.dp else 1.dp)
                    ) {
                        Column(Modifier.fillMaxSize().padding(11.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Icon(Icons.Rounded.VerifiedUser, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(24.dp))
                            Text("الحسابات والضمانات", style = MaterialTheme.typography.labelLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        when (subTab) {
            0 -> toolsAnalyticsTab(
                state = state,
                viewModel = viewModel,
                privacy = privacy,
                pcProduct = pcProduct,
                onPcProductChange = { pcProduct = it },
                pcStore = pcStore,
                onPcStoreChange = { pcStore = it },
                pcPrice = pcPrice,
                onPcPriceChange = { pcPrice = it }
            )

            1 -> toolsSimulatorTab(
                state = state,
                viewModel = viewModel,
                privacy = privacy,
                simItem = simItem,
                onSimItemChange = { simItem = it },
                simPrice = simPrice,
                onSimPriceChange = { simPrice = it },
                simAccount = simAccount,
                onSimAccountChange = { simAccount = it },
                quickIcon = quickIcon,
                onQuickIconChange = { quickIcon = it },
                quickName = quickName,
                onQuickNameChange = { quickName = it },
                quickAmount = quickAmount,
                onQuickAmountChange = { quickAmount = it }
            )

            2 -> toolsSettingsTab(
                state = state,
                viewModel = viewModel,
                storageSummaryText = storageSummaryText,
                biometricAvailable = biometricAvailable,
                newMember = newMember,
                onNewMemberChange = { newMember = it },
                selectedFamilyModeMember = selectedFamilyModeMember,
                onSelectedFamilyModeMemberChange = { selectedFamilyModeMember = it },
                meterRate = meterRate,
                onMeterRateChange = { meterRate = it },
                threadRate = threadRate,
                onThreadRateChange = { threadRate = it },
                prodCatKey = prodCatKey,
                onProdCatKeyChange = { prodCatKey = it },
                prodName = prodName,
                onProdNameChange = { prodName = it },
                prodEmoji = prodEmoji,
                onProdEmojiChange = { prodEmoji = it },
                prodImageUri = prodImageUri,
                onProdImageUriChange = { prodImageUri = it },
                prodPrice = prodPrice,
                onProdPriceChange = { prodPrice = it },
                prodUnit = prodUnit,
                onProdUnitChange = { prodUnit = it },
                editingProduct = editingProduct,
                onEditingProductChange = { editingProduct = it },
                onPickProductImage = { productPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                pinInput = pinInput,
                onPinInputChange = { pinInput = it },
                resetSalary = resetSalary,
                onResetSalaryChange = { resetSalary = it },
                resetFamilyMonth = resetFamilyMonth,
                onResetFamilyMonthChange = { resetFamilyMonth = it },
                resetSewingAccount = resetSewingAccount,
                onResetSewingAccountChange = { resetSewingAccount = it },
                resetHomeDebts = resetHomeDebts,
                onResetHomeDebtsChange = { resetHomeDebts = it },
                resetSewDebts = resetSewDebts,
                onResetSewDebtsChange = { resetSewDebts = it },
                onExportBackup = { exportJsonLauncher.launch("Sandooqi_Backup_${DateUtils.todayISO()}.json") },
                onImportBackup = { importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                onRequestSelectiveReset = { showSelectiveResetConfirm = true },
                onRequestFullReset = { showResetConfirm = true }
            )

            else -> toolsAccountsWarrantiesTab(
                state = state,
                viewModel = viewModel,
                privacy = privacy,
                personalOpening = personalOpening,
                onPersonalOpeningChange = { personalOpening = it },
                sewingOpening = sewingOpening,
                onSewingOpeningChange = { sewingOpening = it },
                wDevice = wDevice,
                onWDeviceChange = { wDevice = it },
                wStore = wStore,
                onWStoreChange = { wStore = it },
                wExpiry = wExpiry,
                onWExpiryChange = { wExpiry = it },
                wPrice = wPrice,
                onWPriceChange = { wPrice = it },
                wPhotoUri = wPhotoUri,
                onPickWarrantyPhoto = {
                    warrantyPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onClearWarrantyPhoto = { wPhotoUri = "" }
            )
        }
    }

    if (showImportConfirm) {
        AlertDialog(
            onDismissRequest = { showImportConfirm = false; pendingBackupRaw = null; importBackupSettings = false },
            title = { Text("تأكيد استعادة النسخة؟") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "سيتم استبدال بيانات التطبيق الحالية ببيانات النسخة الاحتياطية. لا يمكن التراجع عن ذلك.",
                        color = ExpenseRed,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text(
                                if (importBackupSettings) {
                                    "سيتم استيراد البيانات والإعدادات معاً."
                                } else {
                                    "سيتم استيراد البيانات فقط، مع الحفاظ على إعداداتك الحالية."
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = importBackupSettings, onCheckedChange = { importBackupSettings = it })
                                Text("استيراد إعدادات النسخة أيضاً")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed),
                    onClick = {
                        pendingBackupRaw?.let { viewModel.importJsonBackup(it, importBackupSettings) }
                        pendingBackupRaw = null
                        importBackupSettings = false
                        showImportConfirm = false
                    }
                ) { Text("استبدال البيانات والاستعادة") }
            },
            dismissButton = {
                TextButton(onClick = { showImportConfirm = false; pendingBackupRaw = null; importBackupSettings = false }) { Text("إلغاء") }
            }
        )
    }

    if (showSelectiveResetConfirm) {
        AlertDialog(
            onDismissRequest = { showSelectiveResetConfirm = false },
            title = { Text("تصفير الأقسام المحددة؟") },
            text = { Text("سيتم تصفير الأقسام التي اخترتها فقط مع الحفاظ على باقي بيانات التطبيق.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed),
                    onClick = {
                        viewModel.selectiveReset(
                            resetSalary = resetSalary,
                            resetFamilyMonth = resetFamilyMonth,
                            resetSewingAccount = resetSewingAccount,
                            resetHomeDebts = resetHomeDebts,
                            resetSewDebts = resetSewDebts
                        )
                        resetSalary = false
                        resetFamilyMonth = false
                        resetSewingAccount = false
                        resetHomeDebts = false
                        resetSewDebts = false
                        showSelectiveResetConfirm = false
                    }
                ) { Text("نعم، صفّر المحدد") }
            },
            dismissButton = { TextButton(onClick = { showSelectiveResetConfirm = false }) { Text("إلغاء") } }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("تصفير جميع البيانات؟") },
            text = { Text("سيتم حذف جميع المعاملات والديون والطلبيات. يُنصح بتصدير نسخة احتياطية أولاً.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed),
                    onClick = {
                        viewModel.resetAllData()
                        showResetConfirm = false
                    }
                ) { Text("نعم، صفّر البيانات") }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("إلغاء") } }
        )
    }
}
