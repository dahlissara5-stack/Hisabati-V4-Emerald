package com.example.ui.screens

import com.example.ui.components.LocalSandooqiThemeKey
import com.example.ui.components.SectionPdfExportButton
import com.example.ui.components.SandooqiActionButton

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.example.data.backup.GoogleDriveBackupService
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.biometric.BiometricManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.DateUtils
import com.example.ui.components.PhotographicScreenBanner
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
    viewModel: SandooqiViewModel,
    profilePhotoPath: String? = null,
    onPickProfilePhoto: () -> Unit = {},
    onRemoveProfilePhoto: () -> Unit = {}
) {
    val context = LocalContext.current
    val themeKey = LocalSandooqiThemeKey.current
    val privacy = state.settings.privacyMode
    val biometricAvailable = remember(context) {
        runCatching {
            BiometricManager.from(context).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_WEAK
            ) == BiometricManager.BIOMETRIC_SUCCESS
        }.getOrDefault(false)
    }
    var subTab by remember(state.selectedTab) {
        mutableIntStateOf(if (state.selectedTab == com.example.ui.viewmodel.MainNavTab.REPORTS) 4 else 1)
    } // 0=التحليلات, 1=المحاكى والسريع, 2=الإعدادات والأمان, 3=الحسابات والضمانات, 4=التقارير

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
    var pendingDriveExportRaw by remember { mutableStateOf<String?>(null) }
    var importBackupSettings by remember { mutableStateOf(false) }
    val backupScope = rememberCoroutineScope()
    val googleDriveService = remember { GoogleDriveBackupService() }
    var googleDriveConnected by remember { mutableStateOf(false) }
    var googleDriveBusy by remember { mutableStateOf(false) }
    var googleDriveBackups by remember { mutableStateOf<List<GoogleDriveBackupService.RemoteBackup>>(emptyList()) }
    var pendingDriveAction by remember { mutableStateOf<((String) -> Unit)?>(null) }

    val googleDriveAuthorizationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        try {
            val authorizationResult = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(activityResult.data)
            val token = authorizationResult.accessToken
            if (token.isNullOrBlank()) {
                googleDriveBusy = false
                viewModel.showToast("لم يمنح Google إذن الوصول إلى Drive")
            } else {
                googleDriveConnected = true
                pendingDriveAction?.invoke(token)
            }
        } catch (error: Exception) {
            googleDriveBusy = false
            viewModel.showToast("تعذر إكمال تفويض Google Drive: ${error.localizedMessage ?: "خطأ غير معروف"}")
        } finally {
            pendingDriveAction = null
        }
    }

    val requestGoogleDriveAccess: ((String) -> Unit) -> Unit = { action ->
        pendingDriveAction = action
        googleDriveBusy = true
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(
                listOf(Scope("https://www.googleapis.com/auth/drive.appdata"))
            )
            .build()
        Identity.getAuthorizationClient(context)
            .authorize(request)
            .addOnSuccessListener { authorizationResult ->
                if (authorizationResult.hasResolution()) {
                    val pendingIntent = authorizationResult.pendingIntent
                    if (pendingIntent == null) {
                        googleDriveBusy = false
                        pendingDriveAction = null
                        viewModel.showToast("تعذر فتح نافذة إذن Google Drive")
                    } else {
                        googleDriveAuthorizationLauncher.launch(
                            IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                        )
                    }
                } else {
                    val token = authorizationResult.accessToken
                    if (token.isNullOrBlank()) {
                        googleDriveBusy = false
                        pendingDriveAction = null
                        viewModel.showToast("لم يتم الحصول على إذن Google Drive")
                    } else {
                        googleDriveConnected = true
                        pendingDriveAction = null
                        action(token)
                    }
                }
            }
            .addOnFailureListener { error ->
                googleDriveBusy = false
                pendingDriveAction = null
                viewModel.showToast("فشل طلب إذن Google Drive: ${error.localizedMessage ?: "حاول مجدداً"}")
            }
    }

    val uploadBackupToGoogleDrive: () -> Unit = {
        requestGoogleDriveAccess { token ->
            backupScope.launch {
                try {
                    val json = withContext(Dispatchers.IO) { viewModel.exportJsonBackup() }
                    val uploaded = googleDriveService.uploadBackup(token, json)
                    viewModel.showToast("تم رفع النسخة إلى Google Drive بنجاح")
                    googleDriveBackups = googleDriveService.listBackups(token)
                } catch (error: Exception) {
                    viewModel.showToast("تعذر رفع النسخة: ${error.localizedMessage ?: "خطأ غير معروف"}")
                } finally {
                    googleDriveBusy = false
                }
            }
        }
    }

    val refreshGoogleDriveBackups: () -> Unit = {
        requestGoogleDriveAccess { token ->
            backupScope.launch {
                try {
                    googleDriveBackups = googleDriveService.listBackups(token)
                    viewModel.showToast("تم تحديث قائمة النسخ على Google Drive")
                } catch (error: Exception) {
                    viewModel.showToast("تعذر جلب النسخ: ${error.localizedMessage ?: "خطأ غير معروف"}")
                } finally {
                    googleDriveBusy = false
                }
            }
        }
    }

    val restoreGoogleDriveBackup: (String) -> Unit = { fileId ->
        requestGoogleDriveAccess { token ->
            backupScope.launch {
                try {
                    val raw = googleDriveService.downloadBackup(token, fileId)
                    if (viewModel.isValidJsonBackup(raw)) {
                        pendingBackupRaw = raw
                        importBackupSettings = false
                        showImportConfirm = true
                    } else {
                        viewModel.showToast("النسخة الموجودة على Google Drive غير صالحة")
                    }
                } catch (error: Exception) {
                    viewModel.showToast("تعذر تنزيل النسخة: ${error.localizedMessage ?: "خطأ غير معروف"}")
                } finally {
                    googleDriveBusy = false
                }
            }
        }
    }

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
            backupScope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val json = viewModel.exportJsonBackup()
                        context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                            ?: throw IllegalStateException("تعذر فتح ملف الحفظ")
                    }
                    viewModel.showToast("تم حفظ النسخة الاحتياطية بنجاح")
                } catch (_: Exception) {
                    viewModel.showToast("تعذر حفظ النسخة الاحتياطية أو أحد ملفات الباترونات")
                }
            }
        }
    }

    val exportGoogleDriveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val raw = pendingDriveExportRaw
        pendingDriveExportRaw = null
        if (uri != null && raw != null) {
            backupScope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use {
                            it.write(raw.toByteArray(Charsets.UTF_8))
                        } ?: throw IllegalStateException("تعذر فتح ملف الحفظ")
                    }
                    viewModel.showToast("تم تصدير النسخة السحابية إلى الهاتف بنجاح")
                } catch (error: Exception) {
                    viewModel.showToast("تعذر حفظ النسخة السحابية: ${error.localizedMessage ?: "خطأ غير معروف"}")
                }
            }
        }
    }

    val exportGoogleDriveBackup: (GoogleDriveBackupService.RemoteBackup) -> Unit = { backup ->
        requestGoogleDriveAccess { token ->
            backupScope.launch {
                try {
                    val raw = googleDriveService.downloadBackup(token, backup.id)
                    if (viewModel.isValidJsonBackup(raw)) {
                        pendingDriveExportRaw = raw
                        exportGoogleDriveBackupLauncher.launch(
                            backup.name.ifBlank { "Hisabati_V4_Backup.json" }
                        )
                    } else {
                        viewModel.showToast("النسخة الموجودة على Google Drive غير صالحة")
                    }
                } catch (error: Exception) {
                    viewModel.showToast("تعذر تنزيل النسخة: ${error.localizedMessage ?: "خطأ غير معروف"}")
                } finally {
                    googleDriveBusy = false
                }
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

    // ReportsScreen owns its scrolling list; keep it out of the tools LazyColumn.
    if (subTab == 4) {
        ReportsScreen(state = state, viewModel = viewModel)
        return
    }

    val toolsBackdrop = when (themeKey) {
        "emerald" -> Brush.verticalGradient(listOf(Color(0xFF061B13), MaterialTheme.colorScheme.background, Color(0xFF21180A)))
        "sapphire_cyan" -> Brush.verticalGradient(listOf(Color(0xFF071A35), MaterialTheme.colorScheme.background, Color(0xFF0C354E)))
        "royal_silver" -> Brush.verticalGradient(listOf(Color(0xFFE7EDF6), MaterialTheme.colorScheme.background, Color(0xFFD7E1EF)))
        "plum_pink" -> Brush.verticalGradient(listOf(Color(0xFF190821), MaterialTheme.colorScheme.background, Color(0xFF32123D)))
        "charcoal" -> Brush.verticalGradient(listOf(Color(0xFF080F1C), MaterialTheme.colorScheme.background, Color(0xFF101F32)))
        "teal" -> Brush.verticalGradient(listOf(Color(0xFFFFF0C9), MaterialTheme.colorScheme.background, Color(0xFFE9D7AA)))
        "turquoise_coral" -> Brush.verticalGradient(listOf(Color(0xFF062B34), MaterialTheme.colorScheme.background, Color(0xFF3B202B)))
        else -> Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surface))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(toolsBackdrop),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            com.example.ui.components.FintechScreenHeader(
                title = "الأدوات والإعدادات",
                subtitle = "التحليلات والمحاكي والاختصارات والحماية",
                icon = Icons.Rounded.Build
            )
        }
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
                        MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp)
                    )
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ToolsSectionTab(
                        title = "المحاكي والسريع",
                        subtitle = "اختبر الشراء وأنشئ اختصاراتك",
                        icon = Icons.Rounded.Calculate,
                        selected = subTab == 1,
                        modifier = Modifier.weight(1f).testTag("tools_subtab_1"),
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = { subTab = 1 }
                    )
                    ToolsSectionTab(
                        title = "التحليلات",
                        subtitle = "السيولة والادخار والالتزامات",
                        icon = Icons.Rounded.Analytics,
                        selected = subTab == 0,
                        modifier = Modifier.weight(1f).testTag("tools_subtab_0"),
                        accent = MaterialTheme.colorScheme.tertiary,
                        onClick = { subTab = 0 }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ToolsSectionTab(
                        title = "الإعدادات والأمان",
                        subtitle = "الحماية والنسخ والتخصيص",
                        icon = Icons.Rounded.Settings,
                        selected = subTab == 2,
                        modifier = Modifier.weight(1f).testTag("tools_subtab_2"),
                        accent = com.example.ui.theme.IncomeGreen,
                        onClick = { subTab = 2 }
                    )
                    ToolsSectionTab(
                        title = "الحسابات والضمانات",
                        subtitle = "الأرصدة والأجهزة",
                        icon = Icons.Rounded.Groups,
                        selected = subTab == 3,
                        modifier = Modifier.weight(1f).testTag("tools_subtab_3"),
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = { subTab = 3 }
                    )
                }
                ToolsSectionTab(
                    title = "التقارير والإحصائيات",
                    subtitle = "عرض التقارير المالية والتفصيلية",
                    icon = Icons.Rounded.Assessment,
                    selected = subTab == 4,
                    modifier = Modifier.fillMaxWidth().testTag("tools_subtab_reports"),
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = { subTab = 4 }
                )
            }
        }

        when (subTab) {
            4 -> Unit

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
                profilePhotoPath = profilePhotoPath,
                onPickProfilePhoto = onPickProfilePhoto,
                onRemoveProfilePhoto = onRemoveProfilePhoto,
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
                googleDriveConnected = googleDriveConnected,
                googleDriveBusy = googleDriveBusy,
                googleDriveBackups = googleDriveBackups,
                onConnectGoogleDrive = refreshGoogleDriveBackups,
                onUploadGoogleDriveBackup = uploadBackupToGoogleDrive,
                onRefreshGoogleDriveBackups = refreshGoogleDriveBackups,
                onRestoreGoogleDriveBackup = restoreGoogleDriveBackup,
                onExportGoogleDriveBackup = exportGoogleDriveBackup,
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
                        "سيتم استبدال بيانات التطبيق الحالية ببيانات النسخة الاحتياطية. سينشئ التطبيق نسخة حماية من بياناتك الحالية قبل الاستبدال، وستبقى إعداداتك كما هي ما لم تختر استيراد إعدادات النسخة أيضاً.",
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
                SandooqiActionButton(
                    destructive = true,
                    onClick = {
                        pendingBackupRaw?.let { viewModel.importJsonBackup(it, importBackupSettings) }
                        pendingBackupRaw = null
                        importBackupSettings = false
                        showImportConfirm = false
                    }
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("استبدال البيانات والاستعادة")
                }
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
                SandooqiActionButton(
                    destructive = true,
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
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("نعم، صفّر المحدد")
                }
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
                SandooqiActionButton(
                    destructive = true,
                    onClick = {
                        viewModel.resetAllData()
                        showResetConfirm = false
                    }
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("نعم، صفّر البيانات")
                }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun ToolsSectionTab(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(15.dp)
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 68.dp),
        shape = shape,
        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) accent else MaterialTheme.colorScheme.outlineVariant
        ),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "القسم المحدد",
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
