package com.example.ui.screens

import android.graphics.Typeface
import android.widget.TextView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

private val DiagnosticGreen = Color(0xFF10B981)
private val DiagnosticRed = Color(0xFFEF4444)
private val DiagnosticBlue = Color(0xFF006BFF)

@Composable
fun RedMagicColorDiagnosticScreen() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "اختبار تشخيص الألوان",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            "قارن لون الأرقام في كل طريقة. لا تغيّر هذه الشاشة أي إعداد أو بيانات.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        DiagnosticColorCard("1) نص Jetpack Compose") {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Text("123456", color = DiagnosticGreen, fontSize = 30.sp)
                Text("123456", color = DiagnosticRed, fontSize = 30.sp)
                Text("123456", color = DiagnosticBlue, fontSize = 30.sp)
            }
        }
        DiagnosticColorCard("2) نص Android الأصلي (TextView)") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AndroidView(
                    factory = { context ->
                        TextView(context).apply {
                            text = "123456     123456     123456"
                            textSize = 28f
                            typeface = Typeface.create("sans-serif", Typeface.BOLD)
                            setTextColor(android.graphics.Color.rgb(16, 185, 129))
                            includeFontPadding = false
                        }
                    },
                    update = { view ->
                        view.text = "123456     123456     123456"
                        view.setTextColor(android.graphics.Color.rgb(16, 185, 129))
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "السطر الأصلي أخضر؛ نقارن ظهوره مع السطر الأول.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        DiagnosticColorCard("3) رسم مباشر على Canvas") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Canvas(Modifier.weight(1f).height(34.dp)) {
                    drawRect(DiagnosticGreen, style = Fill)
                }
                Canvas(Modifier.weight(1f).height(34.dp)) {
                    drawRect(DiagnosticRed, style = Fill)
                }
                Canvas(Modifier.weight(1f).height(34.dp)) {
                    drawRect(DiagnosticBlue, style = Fill)
                }
            }
        }
        DiagnosticColorCard("4) نص عادي بلون النظام") {
            Text(
                "123456     123456     123456",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 28.sp
            )
        }
        Spacer(Modifier.size(2.dp))
        Text(
            "عند الاختبار، لاحظ هل الأرقام في القسم الأول ملونة أم بيضاء، وهل نص Android الأصلي أخضر، وهل المستطيلات تحتفظ بألوانها.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DiagnosticColorCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            content()
        }
    }
}
