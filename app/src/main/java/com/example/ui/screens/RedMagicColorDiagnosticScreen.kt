package com.example.ui.screens

import android.graphics.Typeface
import android.widget.TextView
import android.view.View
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
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.text.drawText
import androidx.compose.ui.graphics.nativeCanvas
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
        DiagnosticColorCard("2) نص Compose الأساسي (BasicText)") {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                BasicText(
                    "123456",
                    style = TextStyle(color = DiagnosticGreen, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                )
                BasicText(
                    "123456",
                    style = TextStyle(color = DiagnosticRed, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                )
                BasicText(
                    "123456",
                    style = TextStyle(color = DiagnosticBlue, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                )
            }
            Text(
                "اختبار Compose Foundation مباشرةً دون مكوّن Material3 Text.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
        DiagnosticColorCard("3) نص مرسوم بمحرك نص Compose على Canvas") {
            val textMeasurer = rememberTextMeasurer()
            Canvas(Modifier.fillMaxWidth().height(52.dp)) {
                drawText(
                    textMeasurer = textMeasurer,
                    text = "123456",
                    topLeft = Offset(8f, 0f),
                    style = TextStyle(color = DiagnosticGreen, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                )
                drawText(
                    textMeasurer = textMeasurer,
                    text = "123456",
                    topLeft = Offset(size.width / 3f + 8f, 0f),
                    style = TextStyle(color = DiagnosticRed, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                )
                drawText(
                    textMeasurer = textMeasurer,
                    text = "123456",
                    topLeft = Offset(size.width * 2f / 3f + 8f, 0f),
                    style = TextStyle(color = DiagnosticBlue, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                )
            }
            Text(
                "هذا يستخدم محرك قياس ورسم النص المدمج في Compose، وليس Android Canvas.drawText.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
        DiagnosticColorCard("4) ثلاثة TextView مستقلة بألوان صريحة") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    android.graphics.Color.rgb(16, 185, 129),
                    android.graphics.Color.rgb(239, 68, 68),
                    android.graphics.Color.rgb(0, 107, 255)
                ).forEach { argb ->
                    AndroidView(
                        factory = { context ->
                            TextView(context).apply {
                                text = "123456"
                                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 24f)
                                typeface = Typeface.create("sans-serif", Typeface.BOLD)
                                setTextColor(argb)
                                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                                includeFontPadding = false
                                isSingleLine = true
                            }
                        },
                        update = { view ->
                            view.setTextColor(argb)
                            view.text = "123456"
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Text(
                "كل رقم داخل TextView مستقل، مع لون مضبوط مباشرةً في الإنشاء والتحديث.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
        DiagnosticColorCard("3) نص مرسوم مباشرة على Canvas") {
            Canvas(Modifier.fillMaxWidth().height(52.dp)) {
                val nativeCanvas = drawContext.canvas.nativeCanvas
                val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 42f
                    typeface = Typeface.create("sans-serif", Typeface.BOLD)
                }
                paint.color = android.graphics.Color.rgb(16, 185, 129)
                nativeCanvas.drawText("123456", 8f, 43f, paint)
                paint.color = android.graphics.Color.rgb(239, 68, 68)
                nativeCanvas.drawText("123456", size.width / 3f + 8f, 43f, paint)
                paint.color = android.graphics.Color.rgb(0, 107, 255)
                nativeCanvas.drawText("123456", size.width * 2f / 3f + 8f, 43f, paint)
            }
            Text(
                "هذا يرسم الحروف مباشرة باستخدام Android Canvas، دون Text أو TextView.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
        DiagnosticColorCard("4) اختبار Android View — تسريع العتاد") {
            AndroidView(
                factory = { context ->
                    object : View(context) {
                        private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                        override fun onDraw(canvas: android.graphics.Canvas) {
                            super.onDraw(canvas)
                            val colors = intArrayOf(
                                android.graphics.Color.rgb(16, 185, 129),
                                android.graphics.Color.rgb(239, 68, 68),
                                android.graphics.Color.rgb(0, 107, 255)
                            )
                            val labels = arrayOf("GREEN", "RED", "BLUE")
                            val slot = width / 3f
                            for (i in colors.indices) {
                                paint.style = android.graphics.Paint.Style.FILL
                                paint.color = colors[i]
                                canvas.drawRect(i * slot + 8f, 4f, i * slot + 28f, 24f, paint)
                                paint.textSize = 25f
                                paint.typeface = Typeface.create("sans-serif", Typeface.BOLD)
                                canvas.drawText(labels[i], i * slot + 8f, 57f, paint)
                            }
                        }
                    }.apply { setLayerType(View.LAYER_TYPE_HARDWARE, null) }
                },
                modifier = Modifier.fillMaxWidth().height(68.dp)
            )
            Text("مربعات ونصوص مرسومة داخل Android View بتسريع العتاد.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        DiagnosticColorCard("5) اختبار Android View — الرسم البرمجي") {
            AndroidView(
                factory = { context ->
                    object : View(context) {
                        private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                        override fun onDraw(canvas: android.graphics.Canvas) {
                            super.onDraw(canvas)
                            val colors = intArrayOf(
                                android.graphics.Color.rgb(16, 185, 129),
                                android.graphics.Color.rgb(239, 68, 68),
                                android.graphics.Color.rgb(0, 107, 255)
                            )
                            val labels = arrayOf("GREEN", "RED", "BLUE")
                            val slot = width / 3f
                            for (i in colors.indices) {
                                paint.style = android.graphics.Paint.Style.FILL
                                paint.color = colors[i]
                                canvas.drawRect(i * slot + 8f, 4f, i * slot + 28f, 24f, paint)
                                paint.textSize = 25f
                                paint.typeface = Typeface.create("sans-serif", Typeface.BOLD)
                                canvas.drawText(labels[i], i * slot + 8f, 57f, paint)
                            }
                        }
                    }.apply { setLayerType(View.LAYER_TYPE_SOFTWARE, null) }
                },
                modifier = Modifier.fillMaxWidth().height(68.dp)
            )
            Text("نفس الرسم داخل Android View لكن دون تسريع العتاد.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        DiagnosticColorCard("اختبار إضافي: تبديل ترتيب الألوان داخل Android View") {
            AndroidView(
                factory = { context ->
                    object : View(context) {
                        private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                        override fun onDraw(canvas: android.graphics.Canvas) {
                            super.onDraw(canvas)
                            val colors = intArrayOf(
                                android.graphics.Color.rgb(0, 107, 255),
                                android.graphics.Color.rgb(239, 68, 68),
                                android.graphics.Color.rgb(16, 185, 129)
                            )
                            val slot = width / 3f
                            for (i in colors.indices) {
                                paint.style = android.graphics.Paint.Style.FILL
                                paint.clearShadowLayer()
                                paint.color = colors[i]
                                paint.textSize = 30f * resources.displayMetrics.scaledDensity
                                paint.typeface = Typeface.create("sans-serif", Typeface.BOLD)
                                canvas.drawText("123456", i * slot + 4f, 42f * resources.displayMetrics.scaledDensity, paint)
                            }
                        }
                    }.apply { setLayerType(View.LAYER_TYPE_SOFTWARE, null) }
                },
                modifier = Modifier.fillMaxWidth().height(58.dp)
            )
            Text(
                "نفس الأرقام وطريقة الرسم، لكن ترتيب الألوان معكوس: أزرق ثم أحمر ثم أخضر.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
        DiagnosticColorCard("6) مستطيلات Canvas") {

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
        DiagnosticColorCard("7) نص عادي بلون النظام") {
            Text(
                "123456     123456     123456",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 28.sp
            )
        }
        Spacer(Modifier.size(2.dp))
        Text(
            "قارن النصوص الثلاثة: Compose وTextView وCanvas النصي. إذا كان نص Canvas ملونًا بينما البقية بيضاء، فالمشكلة في مسار عرض عناصر النص؛ وإذا كان أبيض أيضًا فسنفحص طبقة رسم النص على مستوى النظام.",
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
