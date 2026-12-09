package com.example.ui.screens.sewing
import com.example.domain.DateUtils
import com.example.domain.MoneyFormat
import com.example.domain.SewingMachineRuntimeCalculator

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import android.text.format.DateFormat
import java.util.Date
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import com.example.domain.SewingMachine
import com.example.domain.SewingMachineAccessory
import com.example.domain.SewingMaintenanceRecord
import com.example.ui.components.SandooqiCard
import com.example.ui.components.FintechScreenHeader
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel

fun LazyListScope.sewingMaintenanceItems(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    item {
        SewingMaintenanceSection(state, viewModel)
    }
}

@Composable
private fun SewingMaintenanceSection(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    val privacy = state.settings.privacyMode
    val machines = state.settings.sewingMachines
    val maintenanceTodayISO = DateUtils.todayISO()
    var timerNow by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(machines.any { it.isOperating }) {
        if (machines.any { it.isOperating }) {
            while (true) {
                timerNow = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }
    fun currentHours(machine: SewingMachine): Double =
        SewingMachineRuntimeCalculator.currentHours(
            machine.operatingHours,
            machine.operatingStartedAtEpochMillis,
            timerNow
        )
    val dueMaintenanceCount = machines.count { machine ->
        currentHours(machine) >= machine.nextMaintenanceHours ||
            (machine.nextMaintenanceDateISO.isNotBlank() &&
                DateUtils.daysBetweenISO(maintenanceTodayISO, machine.nextMaintenanceDateISO)?.let { it <= 0 } == true)
    }
    val soonMaintenanceCount = machines.count { machine ->
        val remaining = machine.nextMaintenanceHours - currentHours(machine)
        val warningLimit = (machine.maintenanceIntervalHours * 0.1).coerceAtMost(50.0)
        val daysLeft = if (machine.nextMaintenanceDateISO.isNotBlank()) DateUtils.daysBetweenISO(maintenanceTodayISO, machine.nextMaintenanceDateISO) else null
        val dueByHours = currentHours(machine) >= machine.nextMaintenanceHours
        val dueByDate = daysLeft?.let { it <= 0 } == true
        !dueByHours && !dueByDate && ((remaining > 0.0 && warningLimit > 0.0 && remaining <= warningLimit) || (daysLeft != null && daysLeft in 1..7))
    }
    val hoursDrafts = remember { mutableStateMapOf<Long, String>() }
    var showForm by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(SewingMachine(0L, "")) }
    var machineOperatingHoursInput by remember { mutableStateOf("0.0") }
    var machineMaintenanceIntervalInput by remember { mutableStateOf("500.0") }
    var deleteMachineId by remember { mutableStateOf<Long?>(null) }
    var serviceMachineId by remember { mutableStateOf<Long?>(null) }
    var serviceDate by remember { mutableStateOf("") }
    var serviceTitle by remember { mutableStateOf("تغيير الزيت") }
    var serviceDetails by remember { mutableStateOf("") }
    var serviceCost by remember { mutableStateOf("") }
    var serviceNextDate by remember { mutableStateOf("") }
    var serviceNextHours by remember { mutableStateOf("") }
    var accessoryMachineId by remember { mutableStateOf<Long?>(null) }
    var accessoryName by remember { mutableStateOf("") }
    var editingAccessoryId by remember { mutableStateOf<Long?>(null) }
    var deletingAccessory by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var editingServiceRecord by remember { mutableStateOf<Pair<Long, SewingMaintenanceRecord>?>(null) }
    var deletingServiceRecord by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var accessoryPrice by remember { mutableStateOf("") }
    var accessoryQuantity by remember { mutableStateOf("1") }
    var accessoryImageUri by remember { mutableStateOf("") }
    var accessoryNotes by remember { mutableStateOf("") }
    val context = LocalContext.current
    val accessoryPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) { }
            accessoryImageUri = uri.toString()
        }
    }
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) { }
            draft = draft.copy(imageUri = uri.toString())
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SandooqiCard {
            FintechScreenHeader(
                title = "إدارة ماكينات الخياطة",
                subtitle = "عدد الماكينات: ${machines.size} • متابعة التشغيل والصيانة",
                icon = Icons.Rounded.Build
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val healthyCount = (machines.size - dueMaintenanceCount - soonMaintenanceCount).coerceAtLeast(0)
                val isAurora = MaterialTheme.colorScheme.primary == androidx.compose.ui.graphics.Color(0xFF7C3AED) ||
                    MaterialTheme.colorScheme.primary == androidx.compose.ui.graphics.Color(0xFFD8B4FE)
                val summaries = listOf(
                    Triple("تحتاج صيانة", dueMaintenanceCount, if (isAurora) androidx.compose.ui.graphics.Color(0xFFFF6B7A) else MaterialTheme.colorScheme.errorContainer),
                    Triple("قريباً", soonMaintenanceCount, if (isAurora) androidx.compose.ui.graphics.Color(0xFFFFB84D) else MaterialTheme.colorScheme.tertiaryContainer),
                    Triple("ضمن الجدول", healthyCount, if (isAurora) androidx.compose.ui.graphics.Color(0xFF9B7BFF) else MaterialTheme.colorScheme.secondaryContainer)
                )
                summaries.forEach { summary ->
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.small,
                        color = if (isAurora) MaterialTheme.colorScheme.surfaceVariant else summary.third,
                        border = if (isAurora) androidx.compose.foundation.BorderStroke(1.dp, summary.third.copy(alpha = 0.52f)) else null,
                        tonalElevation = 1.dp,
                        shadowElevation = 2.dp
                    ) {
                        Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                summary.second.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isAurora) summary.third else MaterialTheme.colorScheme.onSurface
                            )
                            Text(summary.first, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    draft = SewingMachine(0L, "")
                    machineOperatingHoursInput = "0.0"
                    machineMaintenanceIntervalInput = "500.0"
                    showForm = true
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("إضافة ماكينة", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
        }

        if (machines.isEmpty()) {
            SandooqiCard {
                Text("لا توجد ماكينات مسجلة. اضغط إضافة ماكينة للبدء.")
            }
        }

        machines.forEach { machine ->
            SandooqiCard {
                val displayedHours = currentHours(machine)
                val elapsedSeconds = if (machine.isOperating) {
                    ((timerNow - machine.operatingStartedAtEpochMillis).coerceAtLeast(0L) / 1000L)
                } else 0L
                val sessionClock = "%02d:%02d:%02d".format(
                    elapsedSeconds / 3600L,
                    (elapsedSeconds % 3600L) / 60L,
                    elapsedSeconds % 60L
                )
                val dateDue = DateUtils.daysBetweenISO(DateUtils.todayISO(), machine.nextMaintenanceDateISO)?.let { it <= 0 } == true
                val remainingHours = machine.nextMaintenanceHours - displayedHours
                val warningLimit = (machine.maintenanceIntervalHours * 0.1).coerceAtMost(50.0)
                val daysUntilDue = if (machine.nextMaintenanceDateISO.isNotBlank()) DateUtils.daysBetweenISO(DateUtils.todayISO(), machine.nextMaintenanceDateISO) else null
                val maintenanceDue = displayedHours >= machine.nextMaintenanceHours || dateDue
                val maintenanceSoon = !maintenanceDue && (
                    (remainingHours > 0.0 && warningLimit > 0.0 && remainingHours <= warningLimit) ||
                    (daysUntilDue != null && daysUntilDue in 1..7)
                )
                val maintenanceLabel = when {
                    maintenanceDue -> "الصيانة مستحقة الآن"
                    maintenanceSoon -> "موعد الصيانة قريب"
                    else -> "الماكينة ضمن جدول الصيانة"
                }
                val maintenanceColor = when {
                    maintenanceDue -> MaterialTheme.colorScheme.errorContainer
                    maintenanceSoon -> MaterialTheme.colorScheme.tertiaryContainer
                    else -> MaterialTheme.colorScheme.secondaryContainer
                }
                val hoursProgress = if (machine.nextMaintenanceHours > 0.0) {
                    (displayedHours / machine.nextMaintenanceHours).toFloat().coerceIn(0f, 1f)
                } else 0f
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                    tonalElevation = 1.dp,
                    shadowElevation = 4.dp,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Text(
                                "استهلاك دورة الصيانة",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${displayedHours.toInt()} / ${machine.nextMaintenanceHours.toInt()} ساعة",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (maintenanceDue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(9.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(hoursProgress)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (maintenanceDue) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.primary
                                    )
                            )
                        }
                        Text(
                            when {
                                maintenanceDue -> "تجاوزت الماكينة حد ساعات الصيانة"
                                remainingHours > 0.0 -> "متبقي ${"%.1f".format(remainingHours)} ساعة للصيانة"
                                else -> "لم يُحدد حد ساعات الصيانة بعد"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (machine.imageUri.isNotBlank()) {
                    AsyncImage(
                        model = machine.imageUri,
                        contentDescription = "صورة ${machine.name}",
                        modifier = Modifier.fillMaxWidth().height(170.dp),
                        contentScale = ContentScale.Fit
                    )
                }
                Text(machine.name, style = MaterialTheme.typography.titleLarge)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = maintenanceColor,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        maintenanceLabel,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                }
                Text("الماركة: ${machine.brand.ifBlank { "غير محددة" }}")
                Text("الموديل: ${machine.model.ifBlank { "غير محدد" }}")
                Text("الرقم التسلسلي: ${machine.serialNumber.ifBlank { "غير مسجل" }}")
                Text("تاريخ الشراء: ${machine.purchaseDateISO.ifBlank { "غير مسجل" }}")
                Text(if (machine.condition == "new") "الحالة: جديدة" else "الحالة: قديمة")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(enabled = !machine.isOperating, onClick = {
                        draft = machine
                        machineOperatingHoursInput = machine.operatingHours.toString()
                        machineMaintenanceIntervalInput = machine.maintenanceIntervalHours.toString()
                        showForm = true
                    }) { Text("تعديل البيانات") }
                    OutlinedButton(enabled = !machine.isOperating, onClick = {
                        deleteMachineId = machine.id
                    }) { Text("حذف الماكينة") }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = if (machine.isOperating) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (machine.isOperating) "الماكينة قيد التشغيل" else "عداد التشغيل التلقائي",
                            fontWeight = FontWeight.Bold
                        )
                        if (machine.isOperating) {
                            Text("مدة الجلسة الحالية: $sessionClock", style = MaterialTheme.typography.titleMedium)
                            Text("إجمالي الساعات مع الجلسة: %.2f ساعة".format(displayedHours))
                            Button(
                                onClick = { viewModel.stopSewingMachine(machine.id) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) { Text("إيقاف التشغيل وحفظ الساعات") }
                        } else {
                            Text("ابدأ العداد عند تشغيل الماكينة، وسيتوقف عند الضغط على إيقاف")
                            Button(onClick = { viewModel.startSewingMachine(machine.id) }, modifier = Modifier.fillMaxWidth()) {
                                Text("بدء التشغيل")
                            }
                        }
                    }
                }
                if (machine.operatingSessions.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("سجل جلسات التشغيل", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        machine.operatingSessions.takeLast(5).asReversed().forEach { session ->
                            Text(
                                "من ${DateFormat.format("yyyy/MM/dd HH:mm", Date(session.startedAtEpochMillis))} إلى ${DateFormat.format("yyyy/MM/dd HH:mm", Date(session.stoppedAtEpochMillis))} • %.2f ساعة".format(session.durationHours),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (machine.operatingSessions.size > 5) {
                            Text("آخر 5 جلسات من أصل ${machine.operatingSessions.size}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                OutlinedTextField(
                    value = hoursDrafts[machine.id] ?: machine.operatingHours.toString(),
                    onValueChange = { hoursDrafts[machine.id] = it },
                    label = { Text("تعديل يدوي لتصحيح العداد") },
                    enabled = !machine.isOperating,
                    singleLine = true,
                    isError = hoursDrafts[machine.id]?.let { raw ->
                        raw.toDoubleOrNull()?.let { !it.isFinite() || it < 0.0 } ?: true
                    } ?: false,
                    supportingText = {
                        if (hoursDrafts[machine.id]?.let { raw ->
                                raw.toDoubleOrNull()?.let { !it.isFinite() || it < 0.0 } ?: true
                            } == true
                        ) Text("أدخل رقماً صالحاً غير سالب")
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(enabled = !machine.isOperating, onClick = {
                        val hours = hoursDrafts[machine.id]?.toDoubleOrNull()
                        if (hours != null && hours.isFinite() && hours >= 0.0) {
                            viewModel.updateSewingMachineHours(machine.id, hours)
                            hoursDrafts.remove(machine.id)
                        }
                    }) {
                        Text("حفظ الساعات")
                    }
                    OutlinedButton(enabled = !machine.isOperating, onClick = {
                        val currentHours = hoursDrafts[machine.id]?.toDoubleOrNull() ?: machine.operatingHours
                        if (currentHours.isFinite() && currentHours >= 0.0) {
                            val updatedHours = currentHours + 1.0
                            hoursDrafts[machine.id] = updatedHours.toString()
                            viewModel.updateSewingMachineHours(machine.id, updatedHours)
                            hoursDrafts.remove(machine.id)
                        }
                    }) {
                        Text("+ ساعة")
                    }
                    OutlinedButton(enabled = !machine.isOperating, onClick = {
                        val currentHours = hoursDrafts[machine.id]?.toDoubleOrNull() ?: machine.operatingHours
                        if (currentHours.isFinite() && currentHours >= 0.0) {
                            val updatedHours = currentHours + 5.0
                            hoursDrafts[machine.id] = updatedHours.toString()
                            viewModel.updateSewingMachineHours(machine.id, updatedHours)
                            hoursDrafts.remove(machine.id)
                        }
                    }) {
                        Text("+ 5 ساعات")
                    }
                }
                Text("ساعات التشغيل: %.2f".format(displayedHours))
                Text("الصيانة القادمة عند: ${machine.nextMaintenanceHours} ساعة")
                if (!dateDue && displayedHours < machine.nextMaintenanceHours && remainingHours > 0.0 && warningLimit > 0.0 && remainingHours <= warningLimit) {
                    Text("اقترب موعد الصيانة • متبقي ${remainingHours} ساعة", color = MaterialTheme.colorScheme.tertiary)
                }
                if (daysUntilDue != null && daysUntilDue in 1..7) {
                    Text("الصيانة قريبة • متبقي ${daysUntilDue} أيام", color = MaterialTheme.colorScheme.tertiary)
                }
                if (displayedHours >= machine.nextMaintenanceHours || dateDue) {
                    Text(
                        "حان موعد الصيانة",
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (machine.nextMaintenanceDateISO.isNotBlank()) {
                    Text("موعد الصيانة: ${machine.nextMaintenanceDateISO}")
                }
                OutlinedButton(onClick = {
                    editingServiceRecord = null
                    serviceMachineId = machine.id
                    serviceDate = ""
                    serviceTitle = "تغيير الزيت"
                    serviceDetails = ""
                    serviceCost = ""
                    serviceNextDate = ""
                    serviceNextHours = ""
                }) { Text("تسجيل صيانة لهذه الماكينة") }
                Text("إكسسوارات الماكينة", style = MaterialTheme.typography.titleSmall)
                OutlinedButton(onClick = {
                    accessoryMachineId = machine.id
                    editingAccessoryId = null
                    accessoryName = ""
                    accessoryPrice = ""
                    accessoryQuantity = "1"
                    accessoryImageUri = ""
                    accessoryNotes = ""
                }) { Text("+ إضافة إكسسوار") }
                machine.accessories.forEach { accessory ->
                    if (accessory.imageUri.isNotBlank()) {
                        AsyncImage(
                            model = accessory.imageUri,
                            contentDescription = accessory.name,
                            modifier = Modifier.fillMaxWidth().height(110.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                    Text("القطعة: ${accessory.name}")
                    Text("سعر الشراء: ${MoneyFormat.formatDzd(accessory.purchasePriceCents)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier)
                    Text("الكمية: ${accessory.quantity}")
                    if (accessory.notes.isNotBlank()) Text(accessory.notes)
                    OutlinedButton(onClick = {
                        accessoryMachineId = machine.id
                        editingAccessoryId = accessory.id
                        accessoryName = accessory.name
                        accessoryPrice = (accessory.purchasePriceCents / 100.0).toString()
                        accessoryQuantity = accessory.quantity.toString()
                        accessoryImageUri = accessory.imageUri
                        accessoryNotes = accessory.notes
                    }) { Text("تعديل القطعة") }
                    OutlinedButton(onClick = {
                        deletingAccessory = machine.id to accessory.id
                    }) { Text("حذف القطعة") }
                }
                if (machine.maintenanceRecords.isNotEmpty()) {
                    Text("سجل الصيانة", style = MaterialTheme.typography.titleSmall)
                    machine.maintenanceRecords.forEach { record ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            tonalElevation = 1.dp,
                            shadowElevation = 2.dp,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                ) {
                                    Text(record.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(record.dateISO, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                Text(
                                    "التكلفة: ${MoneyFormat.formatDzd(record.costCents)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (record.details.isNotBlank()) {
                                    Text(record.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    "ساعات التشغيل عند الصيانة: ${record.operatingHoursAtService}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = {
                                        editingServiceRecord = machine.id to record
                                        serviceMachineId = machine.id
                                        serviceDate = record.dateISO
                                        serviceTitle = record.title
                                        serviceDetails = record.details
                                        serviceCost = (record.costCents / 100.0).toString()
                                        serviceNextHours = record.nextDueHours.toString()
                                        serviceNextDate = record.nextDueDateISO
                                    }) { Text("تعديل") }
                                    OutlinedButton(onClick = { deletingServiceRecord = machine.id to record.id }) { Text("حذف") }
                                }
                            }
                        }
                    }
                }
                if (machine.notes.isNotBlank()) {
                    Text("ملاحظات: ${machine.notes}")
                }
            }
        }
    }

    if (accessoryMachineId != null) {
        AlertDialog(
            onDismissRequest = { accessoryMachineId = null },
            title = { Text(if (editingAccessoryId != null) "تعديل الإكسسوار" else "إضافة إكسسوار للماكينة") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (accessoryImageUri.isNotBlank()) {
                        AsyncImage(
                            model = accessoryImageUri,
                            contentDescription = "صورة الإكسسوار",
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                    OutlinedButton(
                        onClick = { accessoryPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    ) { Text("اختيار صورة القطعة") }
                    OutlinedTextField(
                        value = accessoryName,
                        onValueChange = { accessoryName = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("اسم القطعة") }
                    )
                    OutlinedTextField(
                        value = accessoryPrice,
                        onValueChange = { accessoryPrice = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("سعر الشراء بالدينار") }
                    )
                    OutlinedTextField(
                        value = accessoryQuantity,
                        onValueChange = { accessoryQuantity = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("الكمية") }
                    )
                    OutlinedTextField(
                        value = accessoryNotes,
                        onValueChange = { accessoryNotes = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("ملاحظات القطعة") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = accessoryMachineId
                    if (id != null && accessoryName.isNotBlank()) {
                        val savedAccessory = SewingMachineAccessory(
                            id = editingAccessoryId ?: 0L,
                            name = accessoryName,
                            imageUri = accessoryImageUri,
                            purchasePriceCents = MoneyFormat.parseToCents(accessoryPrice) ?: 0L,
                            quantity = accessoryQuantity.replace(",", ".").toDoubleOrNull() ?: 1.0,
                            notes = accessoryNotes
                        )
                        if (editingAccessoryId != null) {
                            viewModel.updateSewingMachineAccessory(id, savedAccessory)
                        } else {
                            viewModel.addSewingMachineAccessory(id, savedAccessory)
                        }
                        accessoryMachineId = null
                        editingAccessoryId = null
                    }
                }) { Text("حفظ القطعة") }
            },
            dismissButton = {
                TextButton(onClick = { accessoryMachineId = null; editingAccessoryId = null }) { Text("إلغاء") }
            })
    }
    if (serviceMachineId != null) {
        AlertDialog(
            onDismissRequest = { serviceMachineId = null; editingServiceRecord = null },
            title = { Text(if (editingServiceRecord != null) "تعديل سجل الصيانة" else "تسجيل صيانة الماكينة") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = serviceDate,
                        onValueChange = { serviceDate = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("تاريخ الصيانة YYYY-MM-DD") }
                    )
                    OutlinedTextField(
                        value = serviceTitle,
                        onValueChange = { serviceTitle = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("نوع الصيانة") }
                    )
                    OutlinedTextField(
                        value = serviceDetails,
                        onValueChange = { serviceDetails = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("تفاصيل الصيانة") }
                    )
                    OutlinedTextField(
                        value = serviceCost,
                        onValueChange = { serviceCost = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("التكلفة بالدينار") }
                    )
                    OutlinedTextField(
                        value = serviceNextHours,
                        onValueChange = { serviceNextHours = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("الصيانة القادمة عند ساعات") }
                    )
                    OutlinedTextField(
                        value = serviceNextDate,
                        onValueChange = { serviceNextDate = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("تاريخ الصيانة القادمة YYYY-MM-DD") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = serviceMachineId
                    if (id != null && serviceDate.isNotBlank() && serviceTitle.isNotBlank()) {
                        val machine = machines.firstOrNull { it.id == id }
                        val oldRecord = editingServiceRecord?.second
                        val record = SewingMaintenanceRecord(
                            id = oldRecord?.id ?: 0L,
                            dateISO = serviceDate,
                            title = serviceTitle,
                            details = serviceDetails,
                            costCents = (MoneyFormat.parseToCents(serviceCost) ?: 0L).coerceAtLeast(0L),
                            operatingHoursAtService = oldRecord?.operatingHoursAtService ?: machine?.operatingHours ?: 0.0,
                            nextDueHours = serviceNextHours.toDoubleOrNull() ?: 0.0,
                            nextDueDateISO = serviceNextDate
                        )
                        if (oldRecord != null) {
                            viewModel.updateSewingMaintenanceRecord(id, record)
                        } else {
                            viewModel.addSewingMaintenanceRecord(id, record)
                        }
                        editingServiceRecord = null
                        serviceMachineId = null
                    }
                }) { Text(if (editingServiceRecord != null) "حفظ التعديل" else "حفظ الصيانة") }
            },
            dismissButton = {
                TextButton(onClick = { serviceMachineId = null; editingServiceRecord = null }) { Text("إلغاء") }
            }
        )
    }
    if (deletingAccessory != null) {
        AlertDialog(
            onDismissRequest = { deletingAccessory = null },
            title = { Text("تأكيد حذف الإكسسوار") },
            text = { Text("هل تريد حذف هذه القطعة نهائياً؟") },
            confirmButton = {
                TextButton(onClick = {
                    deletingAccessory?.let { (machineId, accessoryId) ->
                        viewModel.deleteSewingMachineAccessory(machineId, accessoryId)
                    }
                    deletingAccessory = null
                }) { Text("نعم، احذف") }
            },
            dismissButton = {
                TextButton(onClick = { deletingAccessory = null }) { Text("إلغاء") }
            }
        )
    }
    if (deletingServiceRecord != null) {
        AlertDialog(
            onDismissRequest = { deletingServiceRecord = null },
            title = { Text("تأكيد حذف سجل الصيانة") },
            text = { Text("هل تريد حذف سجل الصيانة هذا نهائياً؟") },
            confirmButton = {
                TextButton(onClick = {
                    deletingServiceRecord?.let { (machineId, recordId) ->
                        viewModel.deleteSewingMaintenanceRecord(machineId, recordId)
                    }
                    deletingServiceRecord = null
                }) { Text("نعم، احذف") }
            },
            dismissButton = {
                TextButton(onClick = { deletingServiceRecord = null }) { Text("إلغاء") }
            }
        )
    }
    if (deleteMachineId != null) {
        AlertDialog(
            onDismissRequest = { deleteMachineId = null },
            title = { Text("تأكيد حذف الماكينة") },
            text = { Text("سيتم حذف الماكينة وسجل صيانتها وإكسسواراتها. هل تريد المتابعة؟") },
            confirmButton = {
                TextButton(onClick = {
                    deleteMachineId?.let { viewModel.deleteSewingMachine(it) }
                    deleteMachineId = null
                }) { Text("نعم، احذف") }
            },
            dismissButton = {
                TextButton(onClick = { deleteMachineId = null }) { Text("إلغاء") }
            }
        )
    }
    if (showForm) {
        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(if (draft.id > 0L) "تعديل بيانات الماكينة" else "إضافة ماكينة") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (draft.imageUri.isNotBlank()) {
                        AsyncImage(
                            model = draft.imageUri,
                            contentDescription = "صورة الماكينة",
                            modifier = Modifier.fillMaxWidth().height(150.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("اختيار صورة الماكينة")
                    }
                    OutlinedTextField(
                        value = draft.name,
                        onValueChange = { draft = draft.copy(name = it) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("اسم الماكينة") }
                    )
                    OutlinedTextField(
                        value = draft.brand,
                        onValueChange = { draft = draft.copy(brand = it) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("الماركة") }
                    )
                    OutlinedTextField(
                        value = draft.model,
                        onValueChange = { draft = draft.copy(model = it) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("الموديل") }
                    )
                    OutlinedTextField(
                        value = draft.serialNumber,
                        onValueChange = { draft = draft.copy(serialNumber = it) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("الرقم التسلسلي") }
                    )
                    OutlinedTextField(
                        value = draft.purchaseDateISO,
                        onValueChange = { draft = draft.copy(purchaseDateISO = it) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("تاريخ الشراء YYYY-MM-DD") }
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = draft.condition == "new",
                            onClick = { draft = draft.copy(condition = "new") },
                            label = { Text("جديدة", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary),
                            border = FilterChipDefaults.filterChipBorder(enabled = true, selected = draft.condition == "new", borderColor = MaterialTheme.colorScheme.outlineVariant, selectedBorderColor = MaterialTheme.colorScheme.primary, borderWidth = 1.dp, selectedBorderWidth = 1.5.dp)
                        )
                        FilterChip(
                            selected = draft.condition == "used",
                            onClick = { draft = draft.copy(condition = "used") },
                            label = { Text("قديمة", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary),
                            border = FilterChipDefaults.filterChipBorder(enabled = true, selected = draft.condition == "used", borderColor = MaterialTheme.colorScheme.outlineVariant, selectedBorderColor = MaterialTheme.colorScheme.primary, borderWidth = 1.dp, selectedBorderWidth = 1.5.dp)
                        )
                    }
                    OutlinedTextField(
                        value = machineOperatingHoursInput,
                        onValueChange = { machineOperatingHoursInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("ساعات التشغيل الحالية") },
                        isError = machineOperatingHoursInput.toDoubleOrNull()?.let { !it.isFinite() || it < 0.0 } ?: true,
                        supportingText = {
                            if (machineOperatingHoursInput.toDoubleOrNull()?.let { !it.isFinite() || it < 0.0 } != false) {
                                Text("أدخل رقماً صالحاً غير سالب")
                            }
                        }
                    )
                    OutlinedTextField(
                        value = machineMaintenanceIntervalInput,
                        onValueChange = { machineMaintenanceIntervalInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("فاصل الصيانة بالساعات") },
                        isError = machineMaintenanceIntervalInput.toDoubleOrNull()?.let { !it.isFinite() || it <= 0.0 } ?: true,
                        supportingText = {
                            if (machineMaintenanceIntervalInput.toDoubleOrNull()?.let { !it.isFinite() || it <= 0.0 } != false) {
                                Text("أدخل رقماً صالحاً غير سالب")
                            }
                        }
                    )
                    OutlinedTextField(
                        value = draft.nextMaintenanceDateISO,
                        onValueChange = {
                            draft = draft.copy(nextMaintenanceDateISO = it)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("موعد الصيانة القادمة YYYY-MM-DD") }
                    )
                    OutlinedTextField(
                        value = draft.notes,
                        onValueChange = { draft = draft.copy(notes = it) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("ملاحظات") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val operatingHours = machineOperatingHoursInput.toDoubleOrNull()
                    val maintenanceInterval = machineMaintenanceIntervalInput.toDoubleOrNull()
                    if (
                        draft.name.isNotBlank() &&
                        operatingHours != null && operatingHours.isFinite() && operatingHours >= 0.0 &&
                        maintenanceInterval != null && maintenanceInterval.isFinite() && maintenanceInterval > 0.0
                    ) {
                        val nextDueHours = operatingHours + maintenanceInterval
                        if (nextDueHours.isFinite()) {
                            val saved = draft.copy(
                                operatingHours = operatingHours,
                                maintenanceIntervalHours = maintenanceInterval,
                                nextMaintenanceHours = if (draft.nextMaintenanceHours > operatingHours) draft.nextMaintenanceHours else nextDueHours
                            )
                            if (draft.id > 0L) viewModel.updateSewingMachine(saved)
                            else viewModel.addSewingMachine(saved)
                            showForm = false
                        }
                    }
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showForm = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}
