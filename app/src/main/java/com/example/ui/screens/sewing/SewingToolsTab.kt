package com.example.ui.screens.sewing

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.components.SandooqiCard
import com.example.ui.components.SectionHeader
import java.util.Locale

fun LazyListScope.sewingToolsItems() {
    item { SewingMeasurementAndUnitTools() }
}

@Composable
private fun SewingMeasurementAndUnitTools() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var unitMode by remember { mutableStateOf("سم ↔ بوصة") }
    var sourceValue by remember { mutableStateOf("") }
    val parsedValue = sourceValue.trim().replace(',', '.').toDoubleOrNull()
    val convertedValue = when (unitMode) {
        "سم ↔ بوصة" -> parsedValue?.times(when (selectedDirection) { true -> 1.0 / 2.54; false -> 2.54 })
        "متر ↔ ياردة" -> parsedValue?.times(when (selectedDirection) { true -> 1.0936133; false -> 1.0 / 1.0936133 })
        else -> parsedValue?.times(when (selectedDirection) { true -> 100.0; false -> 0.01 })
    }
    var selectedDirection by remember { mutableStateOf(true) }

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
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("سم ↔ بوصة", "متر ↔ ياردة", "متر ↔ سم").forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = unitMode == mode,
                        onClick = { unitMode = mode; sourceValue = ""; selectedDirection = true },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 3)
                    ) { Text(mode) }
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
}
