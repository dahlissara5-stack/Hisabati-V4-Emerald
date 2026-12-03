package com.example.ui.screens.sewing

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.activity.result.IntentSenderRequest
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions.RESULT_FORMAT_PDF
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions.SCANNER_MODE_FULL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomerMeasurementEntity
import com.example.ui.components.SandooqiCard
import com.example.ui.components.SectionHeader
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel
import java.util.Locale

fun LazyListScope.sewingToolsItems(state: SandooqiUiState, viewModel: SandooqiViewModel) {
    item { SewingMeasurementAndUnitTools() }
    item { CustomerMeasurementArchiveCard(state = state, viewModel = viewModel) }
    item { SewingScannedPatternArchive(state = state, viewModel = viewModel) }
}

@Composable
private fun SewingMeasurementAndUnitTools() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var unitMode by remember { mutableStateOf("سم ↔ بوصة") }
    var sourceValue by remember { mutableStateOf("") }
    var selectedDirection by remember { mutableStateOf(true) }
    val parsedValue = sourceValue.trim().replace(',', '.').toDoubleOrNull()
    val convertedValue = when (unitMode) {
        "سم ↔ بوصة" -> parsedValue?.times(if (selectedDirection) 1.0 / 2.54 else 2.54)
        "متر ↔ ياردة" -> parsedValue?.times(if (selectedDirection) 1.0936133 else 1.0 / 1.0936133)
        else -> parsedValue?.times(if (selectedDirection) 100.0 else 0.01)
    }

    val measurementFields = listOf(
        "الطول" to remember { mutableStateOf("") },
        "عرض الكتفين" to remember { mutableStateOf("") },
        "محيط الصدر" to remember { mutableStateOf("") },
        "محيط الخصر" to remember { mutableStateOf("") },
        "محيط الورك" to remember { mutableStateOf("") },
        "طول الكم" to remember { mutableStateOf("") }
    )

    SandooqiCard {
        SectionHeader(
            title = "حاسبة المقاسات وتحويل الوحدات",
            subtitle = "أدوات مساعدة للتفصيل • النتائج بالمقاس الذي تدخله",
            icon = Icons.Rounded.Straighten
        )
        Spacer(Modifier.height(8.dp))
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("المقاسات") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("تحويل الوحدات") })
        }
        Spacer(Modifier.height(10.dp))
        if (selectedTab == 0) {
            Text(
                "أدخل القياسات بالسنتيمتر لتجميعها في ورقة مرجعية مؤقتة. لا يتم حفظها تلقائياً في ملف الزبون.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            measurementFields.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { (label, value) ->
                        OutlinedTextField(
                            value = value.value,
                            onValueChange = { value.value = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                            label = { Text(label) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            val completed = measurementFields.count { it.second.value.isNotBlank() }
            Text(
                "قياسات مدخلة: $completed من ${measurementFields.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(onClick = { measurementFields.forEach { it.second.value = "" } }) {
                Text("مسح الحقول")
            }
        } else {
            Text("اختر نوع التحويل ثم أدخل القيمة. يمكنك عكس الاتجاه بضغطة واحدة.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("سم ↔ بوصة", "متر ↔ ياردة", "متر ↔ سم").forEach { mode ->
                    FilterChip(
                        selected = unitMode == mode,
                        onClick = { unitMode = mode; sourceValue = ""; selectedDirection = true },
                        label = { Text(mode) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(if (selectedDirection) unitMode.substringBefore(" ↔ ") else unitMode.substringAfter(" ↔ "), style = MaterialTheme.typography.titleSmall)
                IconButton(onClick = { selectedDirection = !selectedDirection }) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = "عكس اتجاه التحويل")
                }
                Text(if (selectedDirection) unitMode.substringAfter(" ↔ ") else unitMode.substringBefore(" ↔ "), style = MaterialTheme.typography.titleSmall)
            }
            OutlinedTextField(
                value = sourceValue,
                onValueChange = { sourceValue = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                label = { Text("القيمة المراد تحويلها") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("النتيجة", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        convertedValue?.let { String.format(Locale.US, "%.3f", it) } ?: "—",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text("التحويلات تقريبية إلى 3 منازل عشرية، ويمكنك إدخال الفواصل العشرية بالنقطة أو الفاصلة.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    SewingReferenceGuideCard()
    SewingPatternLibraryCard()
}


@Composable
private fun CustomerMeasurementArchiveCard(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    var clientName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var garmentType by remember { mutableStateOf("عام") }
    var length by remember { mutableStateOf("") }
    var width by remember { mutableStateOf("") }
    var shoulder by remember { mutableStateOf("") }
    var chest by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf("") }
    var hip by remember { mutableStateOf("") }
    var sleeve by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedMeasurement by remember { mutableStateOf<CustomerMeasurementEntity?>(null) }
    var editingMeasurement by remember { mutableStateOf(false) }
    var pendingDeleteMeasurement by remember { mutableStateOf<CustomerMeasurementEntity?>(null) }

    SandooqiCard {
        SectionHeader(
            title = "ملفات مقاسات الزبائن",
            subtitle = "حفظ القياسات والرجوع إليها وتحديثها عند الطلبات القادمة",
            icon = Icons.Rounded.Person
        )
        OutlinedTextField(value = clientName, onValueChange = { clientName = it }, label = { Text("اسم الزبون أو الزبونة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = garmentType, onValueChange = { garmentType = it }, label = { Text("نوع اللباس أو ملف القياس") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        val fields = listOf("الطول" to length, "العرض" to width, "عرض الكتفين" to shoulder, "محيط الصدر" to chest, "محيط الخصر" to waist, "محيط الورك" to hip, "طول الكم" to sleeve)
        fields.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { (label, value) ->
                    OutlinedTextField(
                        value = value,
                        onValueChange = { next ->
                            val safe = next.filter { it.isDigit() || it == '.' || it == ',' }
                            when (label) {
                                "الطول" -> length = safe
                                "العرض" -> width = safe
                                "عرض الكتفين" -> shoulder = safe
                                "محيط الصدر" -> chest = safe
                                "محيط الخصر" -> waist = safe
                                "محيط الورك" -> hip = safe
                                "طول الكم" -> sleeve = safe
                            }
                        },
                        label = { Text(label) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("ملاحظات إضافية (اختياري)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
        Button(
            onClick = {
                if (clientName.isBlank()) viewModel.showToast("أدخل اسم الزبون أولاً")
                else if (listOf(length, width, shoulder, chest, waist, hip, sleeve).all { it.isBlank() }) viewModel.showToast("أدخل قياساً واحداً على الأقل")
                else {
                    viewModel.addMeasurement(CustomerMeasurementEntity(
                        name = clientName.trim(), phone = phone.trim(),
                        garmentType = garmentType.trim().ifBlank { "عام" },
                        len = length, width = width, shoulder = shoulder, chest = chest,
                        waist = waist, hip = hip, sleeve = sleeve, note = note.trim()
                    ))
                    clientName = ""; phone = ""; garmentType = "عام"
                    length = ""; width = ""; shoulder = ""; chest = ""; waist = ""; hip = ""; sleeve = ""; note = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Save, contentDescription = null)
            Spacer(Modifier.width(7.dp))
            Text("حفظ ملف المقاسات")
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text("الملفات المحفوظة: \${state.measurements.size}", style = MaterialTheme.typography.titleSmall)
        if (state.measurements.isEmpty()) {
            Text("لا توجد ملفات مقاسات محفوظة بعد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            state.measurements.forEach { measurement ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(measurement.name, style = MaterialTheme.typography.titleSmall)
                        Text("\${measurement.garmentType} • \${listOf(measurement.len, measurement.width, measurement.shoulder, measurement.chest, measurement.waist, measurement.hip, measurement.sleeve).count { it.isNotBlank() }} قياسات", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (measurement.phone.isNotBlank()) Text(measurement.phone, style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(onClick = { selectedMeasurement = measurement; editingMeasurement = false }) { Text("التفاصيل") }
                    IconButton(onClick = { selectedMeasurement = measurement; editingMeasurement = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "تعديل ملف المقاسات")
                    }
                    IconButton(onClick = { pendingDeleteMeasurement = measurement }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف ملف المقاسات")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        Text("تُحفظ الملفات في قاعدة بيانات التطبيق وتبقى بعد إغلاقه. يمكنك عرض التفاصيل وتعديلها لاحقاً.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    selectedMeasurement?.let { original ->
        var draft by remember(original.id) { mutableStateOf(original) }
        AlertDialog(
            onDismissRequest = { selectedMeasurement = null },
            title = { Text(if (editingMeasurement) "تعديل مقاسات \${original.name}" else "تفاصيل مقاسات \${original.name}") },
            text = {
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    if (editingMeasurement) {
                        OutlinedTextField(value = draft.name, onValueChange = { draft = draft.copy(name = it) }, label = { Text("اسم الزبون") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = draft.phone, onValueChange = { draft = draft.copy(phone = it) }, label = { Text("رقم الهاتف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = draft.garmentType, onValueChange = { draft = draft.copy(garmentType = it) }, label = { Text("نوع اللباس") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        listOf("الطول" to draft.len, "العرض" to draft.width, "عرض الكتفين" to draft.shoulder, "محيط الصدر" to draft.chest, "محيط الخصر" to draft.waist, "محيط الورك" to draft.hip, "طول الكم" to draft.sleeve).forEach { (label, value) ->
                            OutlinedTextField(
                                value = value,
                                onValueChange = { next ->
                                    val safe = next.filter { it.isDigit() || it == '.' || it == ',' }
                                    draft = when (label) {
                                        "الطول" -> draft.copy(len = safe)
                                        "العرض" -> draft.copy(width = safe)
                                        "عرض الكتفين" -> draft.copy(shoulder = safe)
                                        "محيط الصدر" -> draft.copy(chest = safe)
                                        "محيط الخصر" -> draft.copy(waist = safe)
                                        "محيط الورك" -> draft.copy(hip = safe)
                                        else -> draft.copy(sleeve = safe)
                                    }
                                },
                                label = { Text(label) }, singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedTextField(value = draft.note, onValueChange = { draft = draft.copy(note = it) }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    } else {
                        Text("نوع اللباس: \${original.garmentType}")
                        if (original.phone.isNotBlank()) Text("الهاتف: \${original.phone}")
                        listOf("الطول" to original.len, "العرض" to original.width, "عرض الكتفين" to original.shoulder, "محيط الصدر" to original.chest, "محيط الخصر" to original.waist, "محيط الورك" to original.hip, "طول الكم" to original.sleeve).forEach { (label, value) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(value.ifBlank { "—" }, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                        if (original.note.isNotBlank()) {
                            HorizontalDivider()
                            Text("ملاحظات", style = MaterialTheme.typography.titleSmall)
                            Text(original.note)
                        }
                    }
                }
            },
            confirmButton = {
                if (editingMeasurement) {
                    TextButton(onClick = {
                        if (draft.name.isBlank()) viewModel.showToast("اسم الزبون مطلوب")
                        else {
                            viewModel.updateMeasurement(draft)
                            selectedMeasurement = null
                        }
                    }) { Text("حفظ التعديل") }
                } else {
                    TextButton(onClick = { editingMeasurement = true }) { Text("تعديل") }
                }
            },
            dismissButton = { TextButton(onClick = { selectedMeasurement = null }) { Text("إغلاق") } }
        )
    }

    pendingDeleteMeasurement?.let { pending ->
        AlertDialog(
            onDismissRequest = { pendingDeleteMeasurement = null },
            title = { Text("حذف ملف المقاسات؟") },
            text = { Text("هل تريد حذف ملف مقاسات «${pending.name}» (${pending.garmentType}) نهائياً؟") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteMeasurement(pending.id)
                    pendingDeleteMeasurement = null
                }) { Text("حذف نهائياً") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteMeasurement = null }) { Text("إلغاء") }
            }
        )
    }
}
@Composable
private fun SewingReferenceGuideCard() {
    var guideType by remember { mutableStateOf("الأقمشة") }
    var selectedItem by remember { mutableStateOf("قطن") }
    val fabricGuide = listOf(
        "قطن" to "مريح ويمتص الرطوبة، مناسب للقمصان والملابس اليومية. قد ينكمش؛ يُفضّل غسل العينة قبل القص.",
        "كتان" to "قماش طبيعي جيد التهوية، مناسب للصيف. يتجعد بسهولة ويحتاج تثبيتاً دقيقاً أثناء القص.",
        "صوف" to "دافئ وله أنواع وأوزان متعددة. استخدم إبرة مناسبة واختبر الغرزة على قصاصة أولاً.",
        "حرير" to "ناعم وانسيابي وحساس للشد والثقب. استخدم إبرة رفيعة ودبابيس دقيقة.",
        "جينز" to "متين وثقيل نسبياً. يحتاج إبرة قوية وغرزة مناسبة للسماكة، خصوصاً عند تقاطع الطبقات.",
        "بوليستر" to "متين وقليل التجعد وسريع الجفاف. اضبط حرارة الكي بحذر لتجنب تلف الألياف."
    )
    val stitchGuide = listOf(
        "غرزة مستقيمة" to "الغرزة الأساسية لخياطة الوصلات العادية. اضبط طولها حسب سماكة القماش واختبر الشد.",
        "غرزة متعرجة" to "تساعد على إنهاء الحواف والحد من تنسل الأقمشة، وتفيد أيضاً في الأقمشة المرنة.",
        "غرزة مخفية" to "تستخدم لثنيات الحاشية عندما تريد أن تكون الغرز قليلة الظهور على الوجه.",
        "غرزة أوفرلوك" to "تغلف حافة القماش وتجمع الطبقات، وتناسب إنهاء الحواف بكفاءة.",
        "غرزة تثبيت" to "تُنفذ في بداية الخياطة ونهايتها لمنع تفكك الخيط.",
        "غرزة كشكشة" to "تُستخدم لتجميع القماش؛ تُترك أطراف الخيط ثم تُسحب بالتساوي للوصول إلى التجميع المطلوب."
    )
    val items = if (guideType == "الأقمشة") fabricGuide else stitchGuide
    val selectedDescription = items.firstOrNull { it.first == selectedItem }?.second ?: items.first().second

    SandooqiCard {
        SectionHeader(
            title = "دليل الأقمشة والغُرز",
            subtitle = "معلومات سريعة تساعدك على اختيار القماش وطريقة الخياطة",
            icon = Icons.Rounded.Straighten
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("الأقمشة", "الغُرز").forEach { type ->
                FilterChip(
                    selected = guideType == type,
                    onClick = { guideType = type; selectedItem = if (type == "الأقمشة") fabricGuide.first().first else stitchGuide.first().first },
                    label = { Text(type) }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        items.forEach { (name, _) ->
            FilterChip(
                selected = selectedItem == name,
                onClick = { selectedItem = name },
                label = { Text(name) }
            )
        }
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(selectedItem, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text(selectedDescription, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Text(
            "ملاحظة: خصائص القماش تختلف حسب تركيبته ووزنه وتشطيبه؛ جرّب الغرزة والإبرة على قصاصة قبل تنفيذ القطعة.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SewingPatternLibraryCard() {
    val context = LocalContext.current
    val sources = listOf(
        Triple("FreeSewing", "باترونات تُنشأ حسب القياسات ويمكن تصديرها بصيغة PDF.", "https://freesewing.eu/"),
        Triple("Mood Fabrics", "مكتبة كبيرة من باترونات PDF المجانية مصنفة حسب نوع القطعة.", "https://blog.moodfabrics.com/free-sewing-patterns/"),
        Triple("Peppermint", "صفحة الباترونات المجانية المتاحة حالياً؛ بعض التصاميم الأخرى مدفوعة.", "https://peppermintmag.com/sewing-pattern-category/free/")
    )
    SandooqiCard {
        SectionHeader(
            title = "مكتبة الباترونات القابلة للتحميل",
            subtitle = "مصادر موثوقة لفتح الباترونات وتنزيل ملفاتها من مواقعها الأصلية",
            icon = Icons.Rounded.AttachFile
        )
        Spacer(Modifier.height(8.dp))
        sources.forEach { (name, description, url) ->
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(
                    onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("فتح الباترونات") }
            }
            Spacer(Modifier.height(8.dp))
        }
        Text(
            "تختلف شروط الاستخدام من باترون لآخر؛ راجع الترخيص قبل الطباعة أو الاستخدام التجاري.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}


@Composable
private fun SewingScannedPatternArchive(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var patternName by remember { mutableStateOf("") }
    var pendingDeletePattern by remember { mutableStateOf<Triple<Long, String, String>?>(null) }

    val saveDocument: (Uri, String, String) -> Unit = { sourceUri, name, mimeType ->
        scope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                copyPatternIntoAppStorage(context, sourceUri, name, mimeType)
            }
            if (savedPath != null) {
                viewModel.addSewingPattern(name, savedPath, mimeType)
                patternName = ""
            } else {
                viewModel.showToast("تعذر نسخ الملف إلى أرشيف التطبيق")
            }
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val displayName = context.contentResolver.query(
                uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }.orEmpty()
            val savedName = patternName.trim().ifBlank {
                displayName.substringBeforeLast('.').ifBlank { "باترون ورقي" }
            }
            val mimeType = context.contentResolver.getType(uri)
                ?: if (displayName.endsWith(".pdf", ignoreCase = true)) "application/pdf" else "image/jpeg"
            saveDocument(uri, savedName, mimeType)
        }
    }

    val scannerOptions = remember {
        GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(20)
            .setResultFormats(RESULT_FORMAT_PDF)
            .setScannerMode(SCANNER_MODE_FULL)
            .build()
    }
    val scanner = remember { GmsDocumentScanning.getClient(scannerOptions) }
    val scannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val pdfUri = scanResult?.getPdf()?.getUri()
            if (pdfUri != null) {
                saveDocument(pdfUri, patternName.trim().ifBlank { "باترون ممسوح" }, "application/pdf")
            } else {
                viewModel.showToast("لم يُنتج الماسح ملف PDF صالحاً")
            }
        }
    }

    SandooqiCard {
        SectionHeader(
            title = "أرشيف الباترونات الورقية",
            subtitle = "${state.sewingPatterns.size} ملف محفوظ داخل التطبيق",
            icon = Icons.Rounded.DocumentScanner
        )
        Text(
            "امسح الباترون مباشرة بالكاميرا، صحّح الحواف والقصّ داخل الماسح، ثم احفظه PDF في أرشيف التطبيق. ويمكنك أيضاً استيراد صورة أو PDF موجود.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = patternName,
            onValueChange = { patternName = it },
            label = { Text("اسم الباترون (اختياري)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                val activity = context.findActivity()
                if (activity == null) {
                    viewModel.showToast("تعذر فتح الماسح من هذه الشاشة")
                } else {
                    scanner.getStartScanIntent(activity)
                        .addOnSuccessListener { sender ->
                            scannerLauncher.launch(IntentSenderRequest.Builder(sender).build())
                        }
                        .addOnFailureListener {
                            viewModel.showToast("تعذر تشغيل الماسح؛ تحقق من خدمات Google Play أو استورد ملفاً جاهزاً")
                        }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.DocumentScanner, contentDescription = null)
            Spacer(Modifier.width(7.dp))
            Text("مسح باترون بالكاميرا")
        }
        OutlinedButton(
            onClick = { documentPicker.launch(arrayOf("application/pdf", "image/*")) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.AttachFile, contentDescription = null)
            Spacer(Modifier.width(7.dp))
            Text("استيراد صورة أو PDF موجود")
        }
        if (state.sewingPatterns.isEmpty()) {
            Text(
                "لا توجد باترونات محفوظة بعد.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            state.sewingPatterns.forEach { pattern ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pattern.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (pattern.mimeType == "application/pdf") "ملف PDF محفوظ محلياً" else "صورة محفوظة محلياً",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = {
                        try {
                            val file = File(pattern.uri)
                            if (!file.exists()) {
                                viewModel.showToast("ملف الباترون غير موجود في أرشيف التطبيق")
                            } else {
                                val contentUri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file
                                )
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW)
                                        .setDataAndType(contentUri, pattern.mimeType)
                                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                )
                            }
                        } catch (_: Exception) {
                            viewModel.showToast("لا يوجد تطبيق مناسب لفتح هذا الملف")
                        }
                    }) { Text("فتح") }
                    IconButton(onClick = {
                        pendingDeletePattern = Triple(pattern.id, pattern.uri, pattern.name)
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف سجل الباترون")
                    }
                }
            }
        }
        Text(
            "تُنسخ الملفات إلى مساحة التطبيق الخاصة؛ لذلك تبقى محفوظة حتى لو حُذف الملف الأصلي من مجلد التنزيلات.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    pendingDeletePattern?.let { pending ->
        AlertDialog(
            onDismissRequest = { pendingDeletePattern = null },
            title = { Text("حذف الباترون؟") },
            text = { Text("سيُحذف الملف «${pending.third}» من أرشيف التطبيق نهائياً.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        val fileDeleted = withContext(Dispatchers.IO) {
                            val file = File(pending.second)
                            !file.exists() || file.delete()
                        }
                        if (fileDeleted) viewModel.deleteSewingPattern(pending.first)
                        else viewModel.showToast("تعذر حذف الملف؛ لم يُحذف سجل الباترون")
                        pendingDeletePattern = null
                    }
                }) { Text("حذف نهائياً") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePattern = null }) { Text("إلغاء") }
            }
        )
    }
}

private fun copyPatternIntoAppStorage(
    context: Context,
    sourceUri: Uri,
    suggestedName: String,
    mimeType: String
): String? {
    var target: File? = null
    return try {
        val directory = File(context.filesDir, "sewing_patterns")
        if (!directory.exists() && !directory.mkdirs()) return null
        val safeName = suggestedName.trim()
            .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
            .take(48)
            .ifBlank { "pattern" }
        val extension = when {
            mimeType == "application/pdf" -> "pdf"
            mimeType.contains("png", ignoreCase = true) -> "png"
            mimeType.contains("webp", ignoreCase = true) -> "webp"
            else -> "jpg"
        }
        target = File(directory, "${safeName}_${System.currentTimeMillis()}.$extension")
        val input = context.contentResolver.openInputStream(sourceUri) ?: return null
        input.use { source ->
            target.outputStream().use { output -> source.copyTo(output) }
        }
        if (target.length() <= 0L) {
            target.delete()
            null
        } else {
            target.absolutePath
        }
    } catch (_: Exception) {
        target?.delete()
        null
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
