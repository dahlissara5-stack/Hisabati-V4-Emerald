package com.example.ui.screens.tools

import com.example.BuildConfig

import com.example.data.backup.GoogleDriveBackupService
import coil.compose.AsyncImage
import java.io.File
import androidx.compose.ui.layout.ContentScale

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.CatalogDefaults
import com.example.domain.CatalogProduct
import com.example.domain.MoneyFormat
import com.example.ui.components.SandooqiCard
import com.example.ui.screens.tools.PrivateReleaseUpdaterCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SandooqiPalettes
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel

fun LazyListScope.toolsSettingsTab(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel,
    storageSummaryText: String,
    biometricAvailable: Boolean,
    profilePhotoPath: String?,
    onPickProfilePhoto: () -> Unit,
    onRemoveProfilePhoto: () -> Unit,
    newMember: String,
    onNewMemberChange: (String) -> Unit,
    selectedFamilyModeMember: String,
    onSelectedFamilyModeMemberChange: (String) -> Unit,
    meterRate: String,
    onMeterRateChange: (String) -> Unit,
    threadRate: String,
    onThreadRateChange: (String) -> Unit,
    prodCatKey: String,
    onProdCatKeyChange: (String) -> Unit,
    prodName: String,
    onProdNameChange: (String) -> Unit,
    prodEmoji: String,
    onProdEmojiChange: (String) -> Unit,
    prodImageUri: String,
    onProdImageUriChange: (String) -> Unit,
    prodPrice: String,
    onProdPriceChange: (String) -> Unit,
    prodUnit: String,
    onProdUnitChange: (String) -> Unit,
    editingProduct: CatalogProduct?,
    onEditingProductChange: (CatalogProduct?) -> Unit,
    onPickProductImage: () -> Unit,
    pinInput: String,
    onPinInputChange: (String) -> Unit,
    resetSalary: Boolean,
    onResetSalaryChange: (Boolean) -> Unit,
    resetFamilyMonth: Boolean,
    onResetFamilyMonthChange: (Boolean) -> Unit,
    resetSewingAccount: Boolean,
    onResetSewingAccountChange: (Boolean) -> Unit,
    resetHomeDebts: Boolean,
    onResetHomeDebtsChange: (Boolean) -> Unit,
    resetSewDebts: Boolean,
    onResetSewDebtsChange: (Boolean) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    googleDriveConnected: Boolean,
    googleDriveBusy: Boolean,
    googleDriveBackups: List<GoogleDriveBackupService.RemoteBackup>,
    onConnectGoogleDrive: () -> Unit,
    onUploadGoogleDriveBackup: () -> Unit,
    onRefreshGoogleDriveBackups: () -> Unit,
    onRestoreGoogleDriveBackup: (String) -> Unit,
    onExportGoogleDriveBackup: (GoogleDriveBackupService.RemoteBackup) -> Unit,
    onRequestSelectiveReset: () -> Unit,
    onRequestFullReset: () -> Unit
) {
    // Private GitHub release updater
    item { PrivateReleaseUpdaterCard() }

    // Flat settings control-center overview.
    item {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(10.dp).size(25.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            "مركز التحكم والتخصيص",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "إعدادات حساباتي وأمان بياناتك ومظهر التطبيق في مكان واحد",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            "V${BuildConfig.VERSION_NAME}",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SettingsOverviewPill(
                        icon = Icons.Rounded.Fingerprint,
                        label = if (biometricAvailable) "البصمة متاحة" else "البصمة غير متاحة",
                        accent = if (biometricAvailable) IncomeGreen else GoldAccent,
                        modifier = Modifier.weight(1f)
                    )
                    SettingsOverviewPill(
                        icon = Icons.Rounded.Language,
                        label = when (state.settings.language) { "fr" -> "Français"; "en" -> "English"; else -> "العربية" },
                        accent = ElectricBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            storageSummaryText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }


    // Private profile image: stored only in noBackupFilesDir on this device.
    item {
        SandooqiCard {
            SectionHeader(
                title = "الصورة الشخصية",
                subtitle = "تظهر أعلى الصفحة الرئيسية، وتبقى محفوظة على هذا الهاتف فقط.",
                icon = Icons.Rounded.AccountCircle
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .border(2.dp, Brush.linearGradient(listOf(com.example.ui.theme.EmeraldMain, ElectricBlue)), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (!profilePhotoPath.isNullOrBlank() && File(profilePhotoPath).isFile) {
                        AsyncImage(
                            model = File(profilePhotoPath),
                            contentDescription = "الصورة الشخصية",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    } else {
                        Icon(
                            Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(42.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        if (profilePhotoPath.isNullOrBlank()) "لم تختر صورة شخصية بعد" else "صورتك الشخصية محفوظة محلياً",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onPickProfilePhoto,
                            modifier = Modifier.weight(1f).testTag("settings_pick_profile_photo")
                        ) {
                            Icon(Icons.Rounded.AddAPhoto, contentDescription = null)
                            Spacer(Modifier.width(5.dp))
                            Text(if (profilePhotoPath.isNullOrBlank()) "اختيار صورة" else "تغيير")
                        }
                        OutlinedButton(
                            onClick = onRemoveProfilePhoto,
                            enabled = !profilePhotoPath.isNullOrBlank(),
                            modifier = Modifier.testTag("settings_remove_profile_photo")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                            Text("إزالة")
                        }
                    }
                }
            }
            Text(
                "لا تُرفع الصورة إلى GitHub أو Google Drive، ولا تدخل ضمن النسخ الاحتياطية. حذف التطبيق أو تغيير الهاتف لا ينقلها تلقائياً.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    // 1. Family Members & Restricted Entry Mode
    item {
        SandooqiCard {
            SectionHeader(
                title = settingsLanguageText(state.settings.language, "family_title"),
                subtitle = settingsLanguageText(state.settings.language, "family_subtitle"),
                icon = Icons.Rounded.Groups
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newMember,
                    onValueChange = onNewMemberChange,
                    label = { Text(settingsLanguageText(state.settings.language, "new_member_hint")) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp).testTag("new_family_member_input")
                )
                Button(
                    onClick = {
                        viewModel.addFamilyMember(newMember)
                        onNewMemberChange("")
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("add_family_member_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(settingsLanguageText(state.settings.language, "add"))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.settings.familyMembers.forEach { member ->
                    InputChip(
                        selected = selectedFamilyModeMember == member,
                        onClick = { onSelectedFamilyModeMemberChange(member) },
                        label = { Text(member) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = settingsLanguageText(state.settings.language, "remove_member") + " $member",
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { viewModel.removeFamilyMember(member) }
                            )
                        }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { viewModel.enableFamilyEntryMode(selectedFamilyModeMember) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("enable_family_mode_settings_button")
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(settingsLanguageText(state.settings.language, "enable_family_mode") + " $selectedFamilyModeMember")
            }
        }
    }

    // 2. Sewing Defaults & Custom Catalog Product Entry
    item {
        var categoryMenuExpanded by remember { mutableStateOf(false) }
        SandooqiCard {
            SectionHeader(
                title = settingsLanguageText(state.settings.language, "sewing_catalog_title"),
                icon = Icons.Rounded.ContentCut
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = meterRate,
                    onValueChange = onMeterRateChange,
                    label = { Text(settingsLanguageText(state.settings.language, "meter_rate")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                )
                OutlinedTextField(
                    value = threadRate,
                    onValueChange = onThreadRateChange,
                    label = { Text(settingsLanguageText(state.settings.language, "thread_rate")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                )
                Button(
                    onClick = {
                        viewModel.saveSewingRates(
                            MoneyFormat.parseToCents(meterRate) ?: 300_00L,
                            MoneyFormat.parseToCents(threadRate) ?: 100_00L
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(0.85f).heightIn(min = 48.dp)
                ) { Text(settingsLanguageText(state.settings.language, "save_rate"), maxLines = 1) }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            Text(settingsLanguageText(state.settings.language, "add_catalog_item"), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(0.88f)) {
                    OutlinedButton(
                        onClick = { categoryMenuExpanded = true },
                        shape = RoundedCornerShape(13.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(CatalogDefaults.categoryTabs.firstOrNull { it.first == prodCatKey }?.second ?: "الفئة", maxLines = 1)
                        Icon(Icons.Rounded.ExpandMore, contentDescription = settingsLanguageText(state.settings.language, "choose_category"))
                    }
                    DropdownMenu(
                        expanded = categoryMenuExpanded,
                        onDismissRequest = { categoryMenuExpanded = false }
                    ) {
                        CatalogDefaults.categoryTabs.forEach { (key, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = { onProdCatKeyChange(key); categoryMenuExpanded = false }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = prodName,
                    onValueChange = onProdNameChange,
                    label = { Text(settingsLanguageText(state.settings.language, "item_name")) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1.3f).heightIn(min = 52.dp).testTag("custom_product_name_input")
                )
                OutlinedTextField(
                    value = prodEmoji,
                    onValueChange = { if (it.length <= 4) onProdEmojiChange(it) },
                    label = { Text(settingsLanguageText(state.settings.language, "item_icon")) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(0.62f).heightIn(min = 52.dp)
                )
                FilledTonalButton(
                    onClick = {
                        if (editingProduct != null) {
                            viewModel.updateCustomProduct(editingProduct!!.name, editingProduct!!.categoryKey, prodName, prodEmoji, prodCatKey, prodUnit, prodImageUri, MoneyFormat.parseToCents(prodPrice) ?: 0L)
                        } else {
                            viewModel.addCustomProduct(prodName, prodEmoji, prodCatKey, prodUnit, prodImageUri, MoneyFormat.parseToCents(prodPrice) ?: 0L)
                        }
                        onProdNameChange(""); onProdEmojiChange("🛍️"); onProdImageUriChange(""); onProdPriceChange(""); onProdUnitChange("حبة"); onEditingProductChange(null); onProdCatKeyChange("veg")
                    },
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("add_custom_product_button")
                ) { Text(if (editingProduct != null) settingsLanguageText(state.settings.language, "save") else settingsLanguageText(state.settings.language, "add")) }
            }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(onClick = onPickProductImage) { Text(settingsLanguageText(state.settings.language, "pick_image")) }
                    if (prodImageUri.isNotBlank()) Text(settingsLanguageText(state.settings.language, "image_selected"), color = IncomeGreen)
    if (prodImageUri.isNotBlank()) AsyncImage(model = prodImageUri, contentDescription = settingsLanguageText(state.settings.language, "product_image"), modifier = Modifier.size(72.dp), contentScale = ContentScale.Crop)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = prodPrice, onValueChange = onProdPriceChange, label = { Text(settingsLanguageText(state.settings.language, "price_dzd")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = prodUnit, onValueChange = onProdUnitChange, label = { Text(settingsLanguageText(state.settings.language, "unit")) }, modifier = Modifier.weight(1f), singleLine = true)
                }
            if (state.settings.customProducts.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.settings.customProducts.forEach { prod ->
                        InputChip(
                            selected = false,
                            onClick = { onEditingProductChange(prod); onProdNameChange(prod.name); onProdEmojiChange(prod.emoji); onProdCatKeyChange(prod.categoryKey); onProdUnitChange(prod.defaultUnit); onProdImageUriChange(prod.imageUri); onProdPriceChange(if (prod.priceCents > 0L) MoneyFormat.fromCents(prod.priceCents).toString() else "") },
                            label = { Text("${prod.emoji} ${prod.name}") },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = settingsLanguageText(state.settings.language, "delete") + " ${prod.name}",
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { viewModel.deleteCustomProduct(prod.name, prod.categoryKey) }
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    // Dedicated visual customization section
    item {
        SandooqiCard {
            SectionHeader(
                title = settingsLanguageText(state.settings.language, "icon_custom_title"),
                subtitle = settingsLanguageText(state.settings.language, "icon_custom_subtitle"),
                icon = Icons.Rounded.Palette
            )
            Spacer(Modifier.height(10.dp))
            Text(settingsLanguageText(state.settings.language, "icon_style_label"), style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = state.settings.iconStyle == "dynamic",
                        onClick = { viewModel.setIconStyle("dynamic") },
                        label = { Text(settingsLanguageText(state.settings.language, "icon_dynamic")) },
                        leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = state.settings.iconStyle == "rounded",
                        onClick = { viewModel.setIconStyle("rounded") },
                        label = { Text(settingsLanguageText(state.settings.language, "icon_filled")) },
                        leadingIcon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = state.settings.iconStyle == "outlined",
                        onClick = { viewModel.setIconStyle("outlined") },
                        label = { Text(settingsLanguageText(state.settings.language, "icon_outlined")) },
                        leadingIcon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = state.settings.iconStyle == "modern",
                        onClick = { viewModel.setIconStyle("modern") },
                        label = { Text(settingsLanguageText(state.settings.language, "icon_modern")) },
                        leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) }
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.medium,
                    tonalElevation = 1.dp,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val modernPreview = state.settings.iconStyle == "modern"
                        val roundedPreview = state.settings.iconStyle == "rounded"
                        val outlinedPreview = state.settings.iconStyle == "outlined"
                        val previewIcons = when {
                            modernPreview -> listOf(Icons.Rounded.Dashboard, Icons.Rounded.AccountBalance, Icons.Rounded.ContentCut, Icons.Rounded.Insights, Icons.Rounded.Tune)
                            outlinedPreview -> listOf(Icons.Outlined.Home, Icons.Outlined.AccountBalanceWallet, Icons.Outlined.ContentCut, Icons.Outlined.BarChart, Icons.Outlined.Settings)
                            roundedPreview -> listOf(Icons.Rounded.Home, Icons.Rounded.AccountBalanceWallet, Icons.Rounded.ContentCut, Icons.Rounded.BarChart, Icons.Rounded.Settings)
                            else -> listOf(Icons.Rounded.Home, Icons.Outlined.AccountBalanceWallet, Icons.Rounded.ContentCut, Icons.Outlined.BarChart, Icons.Rounded.Settings)
                        }
                        val previewColors = listOf(ElectricBlue, IncomeGreen, ExpenseRed, GoldAccent, MaterialTheme.colorScheme.tertiary)
                        previewIcons.forEachIndexed { index, icon ->
                            Icon(icon, contentDescription = null, tint = previewColors[index], modifier = Modifier.size(27.dp))
                        }
                    }
                }
            }
            Text(
                settingsLanguageText(state.settings.language, "icon_style_help"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    // Home dashboard layout selector (independent from global component shapes).
    item {
        SandooqiCard {
            SectionHeader(
                title = "نمط الشاشة الرئيسية",
                subtitle = "اختر طريقة عرض الأقسام في الصفحة الرئيسية",
                icon = Icons.Rounded.Dashboard
            )
            Spacer(Modifier.height(8.dp))
            listOf(
                Triple("circular", "الشكل 1 — الدائري", "أيقونات دائرية موزعة حول إضافة سريعة"),
                Triple("modern", "الشكل 2 — الحديث", "بطاقة الرصيد والاختصارات والبطاقات المنظمة")
            ).forEach { (key, label, description) ->
                Surface(
                    onClick = { viewModel.setHomeLayoutStyle(key) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (state.settings.homeLayoutStyle == key)
                        MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                    border = if (state.settings.homeLayoutStyle == key)
                        androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    else null,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            if (key == "circular") Icons.Rounded.RadioButtonChecked else Icons.Rounded.DashboardCustomize,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (state.settings.homeLayoutStyle == key) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "النمط المحدد", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    // Whole-app layout shape presets
    item {
        SandooqiCard {
            SectionHeader(
                title = settingsLanguageText(state.settings.language, "appearance_style_title"),
                subtitle = settingsLanguageText(state.settings.language, "appearance_style_subtitle"),
                icon = Icons.Rounded.Widgets
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Triple("modern", settingsLanguageText(state.settings.language, "style_modern"), settingsLanguageText(state.settings.language, "style_modern_desc")),
                    Triple("soft", settingsLanguageText(state.settings.language, "style_soft"), settingsLanguageText(state.settings.language, "style_soft_desc")),
                    Triple("compact", settingsLanguageText(state.settings.language, "style_compact"), settingsLanguageText(state.settings.language, "style_compact_desc"))
                ).forEach { (key, label, description) ->
                    Surface(
                        onClick = { viewModel.setAppearanceStyle(key) },
                        shape = MaterialTheme.shapes.medium,
                        color = if (state.settings.appearanceStyle == key)
                            MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                        border = if (state.settings.appearanceStyle == key)
                            androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = when (key) {
                                    "soft" -> Icons.Rounded.CropFree
                                    "compact" -> Icons.Rounded.ViewCompact
                                    else -> Icons.Rounded.DashboardCustomize
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.titleSmall)
                                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (state.settings.appearanceStyle == key) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = settingsLanguageText(state.settings.language, "selected"), tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    // Language preference and layout direction (screen translations are being migrated in stages).
    item {
        var languageMenuExpanded by remember { mutableStateOf(false) }
        SandooqiCard {
            SectionHeader(
                title = settingsLanguageText(state.settings.language, "language_title"),
                subtitle = settingsLanguageText(state.settings.language, "language_subtitle"),
                icon = Icons.Rounded.Language
            )
            Box {
                OutlinedButton(
                    onClick = { languageMenuExpanded = true },
                    modifier = Modifier.fillMaxWidth().testTag("app_language_selector")
                ) {
                    Text(
                        when (state.settings.language) {
                            "fr" -> "Français"
                            "en" -> "English"
                            else -> "العربية"
                        }
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Rounded.ExpandMore, contentDescription = settingsLanguageText(state.settings.language, "choose_language"))
                }
                DropdownMenu(
                    expanded = languageMenuExpanded,
                    onDismissRequest = { languageMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("العربية") },
                        onClick = { viewModel.setLanguage("ar"); languageMenuExpanded = false }
                    )
                    DropdownMenuItem(
                        text = { Text("Français") },
                        onClick = { viewModel.setLanguage("fr"); languageMenuExpanded = false }
                    )
                    DropdownMenuItem(
                        text = { Text("English") },
                        onClick = { viewModel.setLanguage("en"); languageMenuExpanded = false }
                    )
                }
            }
        }
    }

    // 3. Appearance, Security, Storage & Backup
    item {
        SandooqiCard {
            SectionHeader(
                title = settingsLanguageText(state.settings.language, "appearance_security_title"),
                icon = Icons.Rounded.Storage
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "اختر هوية حساباتي",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "كل اختيار يغيّر هوية الواجهات كاملة: شكل البطاقات والأزرار والخلفيات والأيقونات وشريط التنقل.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SandooqiPalettes.all.forEachIndexed { index, palette ->
                    val selected = state.settings.themeStyle == palette.key
                    Surface(
                        onClick = { viewModel.setThemeStyle(palette.key) },
                        modifier = Modifier
                            .width(204.dp)
                            .height(if (index == 1 || index == 6) 154.dp else 142.dp)
                            .testTag("theme_palette_${palette.key}"),
                        shape = when (index) {
                            0 -> RoundedCornerShape(topStart = 8.dp, topEnd = 30.dp, bottomEnd = 8.dp, bottomStart = 30.dp)
                            1 -> RoundedCornerShape(28.dp)
                            2 -> RoundedCornerShape(10.dp)
                            3 -> RoundedCornerShape(topStart = 30.dp, topEnd = 6.dp, bottomEnd = 30.dp, bottomStart = 6.dp)
                            4 -> RoundedCornerShape(16.dp)
                            5 -> RoundedCornerShape(7.dp)
                            else -> RoundedCornerShape(34.dp)
                        },
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = androidx.compose.foundation.BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            if (selected) palette.lightPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        ),
                        tonalElevation = if (selected) 3.dp else 0.dp
                    ) {
                        Column(Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(palette.lightPrimary, palette.lightSecondary, palette.lightContainer)
                                        )
                                    )
                                    .padding(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "0${index + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Black,
                                            color = Color.White.copy(alpha = 0.88f)
                                        )
                                        if (selected) {
                                            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.92f)) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = settingsLanguageText(state.settings.language, "selected"),
                                                    tint = palette.lightPrimary,
                                                    modifier = Modifier.padding(4.dp).size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        shape = when (index) {
                                            0 -> RoundedCornerShape(5.dp)
                                            1 -> RoundedCornerShape(16.dp)
                                            2 -> RoundedCornerShape(4.dp)
                                            3 -> RoundedCornerShape(topStart = 15.dp, topEnd = 3.dp, bottomEnd = 15.dp, bottomStart = 3.dp)
                                            4 -> RoundedCornerShape(10.dp)
                                            5 -> RoundedCornerShape(3.dp)
                                            else -> RoundedCornerShape(20.dp)
                                        },
                                        color = Color.White.copy(alpha = if (index == 2 || index == 5) 0.30f else 0.20f)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(Modifier.size(22.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.82f)))
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Box(Modifier.fillMaxWidth(0.72f).height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.88f)))
                                                Box(Modifier.fillMaxWidth(0.46f).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.52f)))
                                            }
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    palette.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    listOf(palette.lightPrimary, palette.lightSecondary, palette.lightContainer).forEach { swatch ->
                                        Box(Modifier.size(10.dp).clip(CircleShape).background(swatch))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(settingsLanguageText(state.settings.language, "contrast_label"), style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = state.settings.themeStyle == "mono-white",
                    onClick = { viewModel.setThemeStyle("mono-white") },
                    label = { Text(settingsLanguageText(state.settings.language, "white_black")) },
                    leadingIcon = { Icon(Icons.Rounded.LightMode, contentDescription = null) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = state.settings.themeStyle == "mono-black",
                    onClick = { viewModel.setThemeStyle("mono-black") },
                    label = { Text(settingsLanguageText(state.settings.language, "black_white")) },
                    leadingIcon = { Icon(Icons.Rounded.DarkMode, contentDescription = null) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(settingsLanguageText(state.settings.language, "font_label"), style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "ibm_plex" to "IBM Plex Arabic",
                    "cairo" to "Cairo ✓",
                    "tajawal" to "Tajawal + Cairo",
                    "alexandria" to "Alexandria",
                    "andalus" to "أندلسي عريض"
                ).forEach { (fontKey, fontLabel) ->
                    FilterChip(
                        selected = state.settings.fontFamily == fontKey,
                        onClick = { viewModel.setFontFamily(fontKey) },
                        label = { Text(fontLabel) },
                        modifier = Modifier.testTag("font_family_$fontKey")
                    )
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(settingsLanguageText(state.settings.language, "font_preview"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(settingsLanguageText(state.settings.language, "app_tagline"), style = MaterialTheme.typography.titleMedium)
                    Text(settingsLanguageText(state.settings.language, "font_sample"), style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { viewModel.toggleSound() },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(settingsLanguageText(state.settings.language, if (state.settings.soundEnabled) "sound_on" else "sound_off"), maxLines = 1)
                }
                OutlinedButton(
                    onClick = { viewModel.toggleDarkMode() },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = if (state.settings.darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(settingsLanguageText(state.settings.language, if (state.settings.darkMode) "light_mode" else "dark_mode"), maxLines = 1)
                }
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                shape = RoundedCornerShape(14.dp),
                color = (if (biometricAvailable) IncomeGreen else ExpenseRed).copy(alpha = 0.10f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        tint = if (biometricAvailable) IncomeGreen else ExpenseRed,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "حماية البصمة",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            when {
                                !biometricAvailable -> "البصمة غير جاهزة: سجّل بصمة أو وسيلة حيوية من إعدادات الهاتف أولاً."
                                state.settings.appLockEnabled -> "متاحة ومهيأة. سيظهر زر «فتح بالبصمة» عند قفل التطبيق."
                                else -> "متاحة على هاتفك. فعّل قفل التطبيق بالرمز أدناه لتظهر حماية البصمة عند فتحه."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        if (biometricAvailable) settingsLanguageText(state.settings.language, "available") else settingsLanguageText(state.settings.language, "unavailable"),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (biometricAvailable) IncomeGreen else ExpenseRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(settingsLanguageText(state.settings.language, "app_lock_title"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            settingsLanguageText(state.settings.language, "app_lock_help"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = (if (state.settings.appLockEnabled) IncomeGreen else ExpenseRed).copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (state.settings.appLockEnabled) settingsLanguageText(state.settings.language, "enabled") else settingsLanguageText(state.settings.language, "disabled"),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.settings.appLockEnabled) IncomeGreen else ExpenseRed,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = pinInput,
                onValueChange = { value -> if (value.length <= 8 && value.all { it.isDigit() }) onPinInputChange(value) },
                label = { Text(settingsLanguageText(state.settings.language, "new_admin_pin")) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.configureAppLock(pinInput, true) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text(settingsLanguageText(state.settings.language, "save_enable_lock")) }
                OutlinedButton(
                    onClick = { viewModel.configureAppLock(pinInput, false) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text(settingsLanguageText(state.settings.language, "disable_lock")) }
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(settingsLanguageText(state.settings.language, "local_storage"), style = MaterialTheme.typography.bodySmall)
                    Text(storageSummaryText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onExportBackup,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_json_backup_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(settingsLanguageText(state.settings.language, "backup_export"), maxLines = 1)
                }
                OutlinedButton(
                    onClick = onImportBackup,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("import_json_backup_button")
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(settingsLanguageText(state.settings.language, "backup_import"), maxLines = 1)
                }
            }
        }
    }

    // Google Drive cloud backup
    item {
        SandooqiCard {
            SectionHeader(
                title = "النسخ السحابي عبر Google Drive",
                subtitle = "نسخ بيانات حساباتي واستعادتها بين أجهزتك",
                icon = Icons.Rounded.Cloud
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (googleDriveConnected) "تم منح إذن Google Drive لهذه الجلسة." else "اربط Google Drive عند أول استخدام. سيطلب التطبيق الإذن عند تنفيذ العملية.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "تُحفظ النسخ في مساحة خاصة بالتطبيق ولا تظهر في ملفات Drive العادية. الاستعادة تتطلب تأكيداً وتنشئ نسخة حماية من بياناتك الحالية.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onUploadGoogleDriveBackup,
                    enabled = !googleDriveBusy,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("رفع نسخة", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onRefreshGoogleDriveBackups,
                    enabled = !googleDriveBusy,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("عرض النسخ", maxLines = 1)
                }
            }
            if (googleDriveBusy) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text("جارٍ الاتصال بـ Google Drive...", style = MaterialTheme.typography.labelSmall)
            }
            Spacer(Modifier.height(8.dp))
            if (googleDriveBackups.isEmpty()) {
                Text(
                    "لا توجد نسخ معروضة حالياً. اضغط «عرض النسخ» للتحقق من حساب Drive.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                googleDriveBackups.forEach { backup ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(backup.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${backup.modifiedTime} • ${(backup.sizeBytes / 1024L).coerceAtLeast(1L)} KB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                TextButton(
                                    onClick = { onExportGoogleDriveBackup(backup) },
                                    enabled = !googleDriveBusy
                                ) { Text("تصدير إلى الهاتف") }
                                TextButton(
                                    onClick = { onRestoreGoogleDriveBackup(backup.id) },
                                    enabled = !googleDriveBusy
                                ) { Text("استعادة") }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }

    // About the app: reuse the same private profile photo without uploading or duplicating it.
    item {
        SandooqiCard {
            SectionHeader(
                title = "حول التطبيق",
                subtitle = "حساباتي V4 Emerald",
                icon = Icons.Rounded.Info
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .border(
                            2.dp,
                            Brush.linearGradient(listOf(com.example.ui.theme.EmeraldMain, ElectricBlue)),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (!profilePhotoPath.isNullOrBlank() && File(profilePhotoPath).isFile) {
                        AsyncImage(
                            model = File(profilePhotoPath),
                            contentDescription = "صورتك في حول التطبيق",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    } else {
                        Icon(
                            Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "حساباتي V4 Emerald",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "إدارة مالية وعملية واضحة لحساباتك ومشترياتك وورشتك.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "الإصدار ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    // 4. Selective & Full Reset Card
    item {
        val anyResetSelected = resetSalary || resetFamilyMonth || resetSewingAccount || resetHomeDebts || resetSewDebts
        SandooqiCard {
            SectionHeader(
                title = settingsLanguageText(state.settings.language, "reset_title"),
                subtitle = settingsLanguageText(state.settings.language, "reset_subtitle"),
                icon = Icons.Rounded.CleaningServices
            )
            Spacer(Modifier.height(8.dp))
            ResetCheckboxRow(settingsLanguageText(state.settings.language, "reset_salary"), resetSalary, onResetSalaryChange)
            ResetCheckboxRow(settingsLanguageText(state.settings.language, "reset_home_month"), resetFamilyMonth, onResetFamilyMonthChange)
            ResetCheckboxRow(settingsLanguageText(state.settings.language, "reset_sewing"), resetSewingAccount, onResetSewingAccountChange)
            ResetCheckboxRow(settingsLanguageText(state.settings.language, "reset_home_debts"), resetHomeDebts, onResetHomeDebtsChange)
            ResetCheckboxRow(settingsLanguageText(state.settings.language, "reset_sewing_debts"), resetSewDebts, onResetSewDebtsChange)
            Spacer(Modifier.height(8.dp))
            Button(
                enabled = anyResetSelected,
                onClick = onRequestSelectiveReset,
                colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("selective_reset_button")
            ) { Text(settingsLanguageText(state.settings.language, "reset_selected")) }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onRequestFullReset,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseRed),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("full_reset_button")
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(settingsLanguageText(state.settings.language, "reset_all"))
            }
        }
    }
}


@Composable
private fun SettingsOverviewPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.12f),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}


private fun settingsLanguageText(language: String, key: String): String {
    return when (language) {
        "fr" -> when (key) {
            "remove_member" -> "Supprimer"
            "enable_family_mode" -> "Activer le mode achats uniquement pour"
            "choose_category" -> "Choisir une catégorie"
            "item_name" -> "Nom de l’article"
            "item_icon" -> "Icône"
            "save" -> "Enregistrer"
            "pick_image" -> "Choisir une image"
            "image_selected" -> "Image sélectionnée"
            "product_image" -> "Image du produit"
            "price_dzd" -> "Prix (DZD)"
            "unit" -> "Unité"
            "delete" -> "Supprimer"
            "app_tagline" -> "Hisabati — gérez votre argent clairement"
            "app_lock_title" -> "Verrouiller l’application avec un code à l’ouverture"
            "app_lock_help" -> "Activez un code de 4 à 8 chiffres. Vous pouvez aussi utiliser l’empreinte du téléphone si disponible."
            "available" -> "Disponible"
            "unavailable" -> "Indisponible"
            "enabled" -> "Activé"
            "disabled" -> "Désactivé"
            "new_admin_pin" -> "Nouveau code administrateur (4 à 8 chiffres)"
            "save_enable_lock" -> "Enregistrer et activer le verrouillage"
            "disable_lock" -> "Désactiver le verrouillage"
            "local_storage" -> "Stockage local (Room DB)"
            "icon_custom_title" -> "Personnalisation des icônes"
            "icon_custom_subtitle" -> "Choisissez le style des icônes de la barre de navigation"
            "icon_style_label" -> "Style des icônes :"
            "icon_dynamic" -> "Dynamique"
            "icon_filled" -> "Plein"
            "icon_outlined" -> "Contour"
            "icon_modern" -> "Moderne"
            "icon_style_help" -> "Choisissez le style moderne, plein, contour ou dynamique."
            "appearance_style_title" -> "Apparence générale"
            "appearance_style_subtitle" -> "Modifiez les cartes, boutons et champs dans toute l’application"
            "style_modern" -> "Moderne équilibré"
            "style_modern_desc" -> "Angles élégants et espaces confortables"
            "style_soft" -> "Doux et arrondi"
            "style_soft_desc" -> "Angles plus arrondis et doux"
            "style_compact" -> "Pratique et compact"
            "style_compact_desc" -> "Angles réduits et présentation compacte"
            "selected" -> "Sélectionné"
            "backup_export" -> "Télécharger la sauvegarde JSON"
            "backup_import" -> "Importer une sauvegarde"
            "reset_title" -> "Réinitialisation sélective"
            "reset_subtitle" -> "Choisissez uniquement les sections à réinitialiser"
            "reset_salary" -> "Salaire actuel (mois en cours)"
            "reset_home_month" -> "Entrées et dépenses du compte familial (mois en cours)"
            "reset_sewing" -> "Comptes de couture (revenus, dépenses et transferts)"
            "reset_home_debts" -> "Dettes des magasins et du foyer"
            "reset_sewing_debts" -> "Dettes de l’atelier / couture"
            "reset_selected" -> "Réinitialiser les sections sélectionnées"
            "reset_all" -> "Réinitialiser toutes les données"

            "family_title" -> "Membres de la famille et accès restreint"
            "family_subtitle" -> "Gérez les membres et activez le mode achats uniquement"
            "new_member_hint" -> "Ajouter le nom d’un membre..."
            "add" -> "Ajouter"
            "sewing_catalog_title" -> "Tarifs de couture et catalogue de produits"
            "meter_rate" -> "Tarif du mètre (DZD)"
            "thread_rate" -> "Tarif du fil (DZD)"
            "save_rate" -> "Enregistrer le tarif"
            "add_catalog_item" -> "+ Ajouter un article au catalogue"
            "language_title" -> "Langue de l’application"
            "language_subtitle" -> "Choisissez la langue. Votre choix est enregistré et le sens de l’interface s’adapte automatiquement."
            "choose_language" -> "Choisir la langue"
            "appearance_security_title" -> "Couleurs, polices, sécurité et sauvegarde"
            "palette_label" -> "Couleur de l’interface et de l’en-tête :"
            "contrast_label" -> "Contraste noir et blanc :"
            "white_black" -> "Blanc / Noir"
            "black_white" -> "Noir / Blanc"
            "font_label" -> "Police du texte"
            "font_preview" -> "Aperçu de la police"
            "font_sample" -> "Revenus, dépenses et budget"
            "sound_on" -> "Effets sonores : activés"
            "sound_off" -> "Effets sonores : désactivés"
            "light_mode" -> "Mode clair"
            "dark_mode" -> "Mode sombre"
            else -> key
        }
        "en" -> when (key) {
            "remove_member" -> "Remove"
            "enable_family_mode" -> "Enable purchases-only mode for"
            "choose_category" -> "Choose category"
            "item_name" -> "Item name"
            "item_icon" -> "Icon"
            "save" -> "Save"
            "pick_image" -> "Choose image"
            "image_selected" -> "Image selected"
            "product_image" -> "Product image"
            "price_dzd" -> "Price (DZD)"
            "unit" -> "Unit"
            "delete" -> "Delete"
            "app_tagline" -> "Hisabati — manage your money clearly"
            "app_lock_title" -> "Lock the app with a passcode on launch"
            "app_lock_help" -> "Set a 4–8 digit passcode. You can also use your phone’s fingerprint when available."
            "available" -> "Available"
            "unavailable" -> "Unavailable"
            "enabled" -> "Enabled"
            "disabled" -> "Disabled"
            "new_admin_pin" -> "New administrator PIN (4 to 8 digits)"
            "save_enable_lock" -> "Save and enable lock"
            "disable_lock" -> "Disable lock"
            "local_storage" -> "Local storage (Room DB)"
            "icon_custom_title" -> "Icon customization"
            "icon_custom_subtitle" -> "Choose the icon style used in the navigation bar"
            "icon_style_label" -> "Icon style:"
            "icon_dynamic" -> "Dynamic"
            "icon_filled" -> "Filled"
            "icon_outlined" -> "Outlined"
            "icon_modern" -> "Modern"
            "icon_style_help" -> "Choose the modern, filled, outlined, or dynamic icon style."
            "appearance_style_title" -> "Overall app appearance"
            "appearance_style_subtitle" -> "Change cards, buttons, and input fields throughout the app"
            "style_modern" -> "Balanced modern"
            "style_modern_desc" -> "Elegant corners and comfortable spacing"
            "style_soft" -> "Soft and rounded"
            "style_soft_desc" -> "Softer, more rounded corners"
            "style_compact" -> "Practical and compact"
            "style_compact_desc" -> "Smaller corners and a tighter layout"
            "selected" -> "Selected"
            "backup_export" -> "Download JSON backup"
            "backup_import" -> "Import backup"
            "reset_title" -> "Selective reset"
            "reset_subtitle" -> "Choose only the sections you want to reset"
            "reset_salary" -> "Current salary (current month only)"
            "reset_home_month" -> "Home account income and expenses (current month)"
            "reset_sewing" -> "Sewing accounts (income, expenses, transfers)"
            "reset_home_debts" -> "Shop and household debt records"
            "reset_sewing_debts" -> "Workshop / sewing debt records"
            "reset_selected" -> "Reset selected sections only"
            "reset_all" -> "Reset all data"

            "family_title" -> "Family members and restricted access"
            "family_subtitle" -> "Manage family members and enable purchases-only mode"
            "new_member_hint" -> "Add a family member’s name..."
            "add" -> "Add"
            "sewing_catalog_title" -> "Sewing default rates and product catalog"
            "meter_rate" -> "Fabric meter rate (DZD)"
            "thread_rate" -> "Thread rate (DZD)"
            "save_rate" -> "Save rate"
            "add_catalog_item" -> "+ Add a new catalog item"
            "language_title" -> "App language"
            "language_subtitle" -> "Choose your language. Your choice is saved and the interface direction adjusts automatically."
            "choose_language" -> "Choose language"
            "appearance_security_title" -> "Colors, fonts, security & backup"
            "palette_label" -> "Interface and header color:"
            "contrast_label" -> "Black and white contrast:"
            "white_black" -> "White / Black"
            "black_white" -> "Black / White"
            "font_label" -> "Text font"
            "font_preview" -> "Selected font preview"
            "font_sample" -> "Income, expenses and budget"
            "sound_on" -> "Sound effects: on"
            "sound_off" -> "Sound effects: off"
            "light_mode" -> "Light mode"
            "dark_mode" -> "Dark mode"
            else -> key
        }
        else -> when (key) {
            "remove_member" -> "إزالة"
            "enable_family_mode" -> "تفعيل وضع تسجيل المشتريات فقط للفرد"
            "choose_category" -> "اختيار الفئة"
            "item_name" -> "اسم الصنف"
            "item_icon" -> "أيقونة"
            "save" -> "حفظ"
            "pick_image" -> "اختيار صورة"
            "image_selected" -> "تم اختيار الصورة"
            "product_image" -> "صورة المنتج"
            "price_dzd" -> "السعر (دج)"
            "unit" -> "الوحدة"
            "delete" -> "حذف"
            "app_tagline" -> "حساباتي — إدارة أموالك بوضوح"
            "app_lock_title" -> "قفل التطبيق بالرمز السري عند الفتح"
            "app_lock_help" -> "فعّل القفل برمز خاص من 4 إلى 8 أرقام. ويمكنك استخدام بصمة الهاتف بدلاً منه عند توفرها."
            "available" -> "متاحة"
            "unavailable" -> "غير متاحة"
            "enabled" -> "مفعّل"
            "disabled" -> "معطّل"
            "new_admin_pin" -> "رمز المدير الجديد (4 إلى 8 أرقام)"
            "save_enable_lock" -> "حفظ وتفعيل القفل"
            "disable_lock" -> "تعطيل القفل"
            "local_storage" -> "التخزين المحلي (Room DB)"
            "icon_custom_title" -> "تخصيص الشكل والأيقونات"
            "icon_custom_subtitle" -> "تحكم في أسلوب الأيقونات التي تظهر في شريط التنقل"
            "icon_style_label" -> "نمط الأيقونات:"
            "icon_dynamic" -> "ذكي متغير"
            "icon_filled" -> "ممتلئة"
            "icon_outlined" -> "محددة"
            "icon_modern" -> "عصرية"
            "icon_style_help" -> "اختر الأيقونات العصرية الجديدة أو النمط الممتلئ أو المحدد أو التبديل الذكي."
            "appearance_style_title" -> "الشكل العام للتطبيق"
            "appearance_style_subtitle" -> "غيّر هيئة البطاقات والأزرار وحقول الإدخال في مختلف الشاشات"
            "style_modern" -> "عصري متوازن"
            "style_modern_desc" -> "زوايا أنيقة ومساحات مريحة"
            "style_soft" -> "ناعم ومستدير"
            "style_soft_desc" -> "زوايا أكثر استدارة ونعومة"
            "style_compact" -> "عملي مدمج"
            "style_compact_desc" -> "زوايا أصغر ومظهر أكثر إحكاماً"
            "selected" -> "محدد"
            "backup_export" -> "تنزيل نسخة JSON"
            "backup_import" -> "استيراد نسخة"
            "reset_title" -> "التصفير الاختياري للأقسام"
            "reset_subtitle" -> "اختر القسم الذي تريد تصفيره فقط دون المساس ببقية البيانات"
            "reset_salary" -> "الراتب الحالي (الشهر الحالي فقط)"
            "reset_home_month" -> "مصاريف ومدخول الصندوق المنزلي للشهر الحالي"
            "reset_sewing" -> "حسابات الخياطة (المداخيل والمصاريف والتحويلات)"
            "reset_home_debts" -> "سجلات ديون المحلات والبيت"
            "reset_sewing_debts" -> "سجلات ديون الورشة / الخياطة"
            "reset_selected" -> "تصفير الأقسام المحددة فقط"
            "reset_all" -> "تصفير جميع البيانات بالكامل"

            "family_title" -> "أفراد العائلة ووضع التسجيل المقيد"
            "family_subtitle" -> "إدارة أفراد الأسرة وتفعيل وضع تسجيل المشتريات فقط"
            "new_member_hint" -> "إضافة اسم فرد جديد..."
            "add" -> "إضافة"
            "sewing_catalog_title" -> "الأسعار الافتراضية للخياطة وقائمة المنتجات"
            "meter_rate" -> "تسعيرة المتر (دج)"
            "thread_rate" -> "تسعيرة الخيط (دج)"
            "save_rate" -> "حفظ التسعيرة"
            "add_catalog_item" -> "+ إضافة صنف جديد لقائمة المنتجات"
            "language_title" -> "لغة التطبيق"
            "language_subtitle" -> "اختر اللغة؛ يتم حفظ اختيارك ويتغير اتجاه الواجهة تلقائياً."
            "choose_language" -> "اختيار اللغة"
            "appearance_security_title" -> "الألوان والخطوط والأمان والنسخ الاحتياطي"
            "palette_label" -> "لون الواجهة والخلفية العلوية:"
            "contrast_label" -> "تباين أبيض وأسود:"
            "white_black" -> "أبيض / أسود"
            "black_white" -> "أسود / أبيض"
            "font_label" -> "خط النصوص"
            "font_preview" -> "معاينة الخط المختار"
            "font_sample" -> "الإيرادات والمصروفات والميزانية"
            "sound_on" -> "المؤثرات: مفعّلة"
            "sound_off" -> "المؤثرات: معطّلة"
            "light_mode" -> "الوضع النهاري"
            "dark_mode" -> "الوضع الليلي"
            else -> key
        }
    }
}


@Composable
private fun ResetCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}
