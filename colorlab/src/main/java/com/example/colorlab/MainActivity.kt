package com.example.colorlab
import android.graphics.Paint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

private val Green = Color(0xFF00C853)
private val Red = Color(0xFFFF1744)
private val Blue = Color(0xFF2979FF)
private val Yellow = Color(0xFFFFD600)
private val Palette = listOf(Green, Red, Blue, Yellow)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(17, 20, 29)
        window.navigationBarColor = android.graphics.Color.rgb(17, 20, 29)
        setContent { ColorLabScreen() }
    }
}

@Composable
private fun ColorLabScreen() {
    var dark by remember { mutableStateOf(false) }
    var software by remember { mutableStateOf(false) }
    val page = if (dark) Color(0xFF11141D) else Color(0xFFF4F5FA)
    val ink = if (dark) Color.White else Color(0xFF151927)
    val panel = if (dark) Color(0xFF202635) else Color.White
    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = page) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("COLOR LAB", color = ink, fontSize = 28.sp, fontWeight = FontWeight.Black)
                Text("مختبر تشخيص ألوان النصوص • REDMAGIC", color = ink, fontSize = 16.sp)
                Card(colors = CardDefaults.cardColors(containerColor = panel)) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text("خلفية داكنة", color = ink, modifier = Modifier.weight(1f))
                            Switch(dark, { dark = it })
                        }
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text("Android Canvas: Software layer", color = ink, modifier = Modifier.weight(1f))
                            Switch(software, { software = it })
                        }
                    }
                }
                Section("1) Compose Text", panel, ink) {
                    Text("نص أخضر 1234567890", color = Green, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("نص أحمر 1234567890", color = Red, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("نص أزرق 1234567890", color = Blue, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("نص أصفر 1234567890", color = Yellow, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                Section("2) Android TextView", panel, ink) {
                    val labels = listOf("TextView GREEN 123456", "TextView RED 123456", "TextView BLUE 123456", "TextView YELLOW 123456")
                    Palette.forEachIndexed { index, color ->
                        AndroidView(factory = { context ->
                            TextView(context).apply {
                                textSize = 21f
                                setTypeface(typeface, android.graphics.Typeface.BOLD)
                                setTextColor(color.toArgb())
                                text = labels[index]
                                setPadding(0, 5, 0, 5)
                                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                            }
                        }, modifier = Modifier.fillMaxWidth(), update = { view -> view.setTextColor(color.toArgb()) })
                    }
                }
                Section("3) Compose Canvas drawText", panel, ink) {
                    Canvas(Modifier.fillMaxWidth().height(132.dp)) {
                        drawIntoCanvas { canvas ->
                            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                textSize = 42f
                                typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
                            }
                            val names = listOf("GREEN", "RED", "BLUE", "YELLOW")
                            Palette.forEachIndexed { i, color ->
                                paint.color = color.toArgb()
                                canvas.nativeCanvas.drawText(names[i] + " 123456", 8f, 34f + i * 31f, paint)
                            }
                        }
                    }
                }
                Section("4) Android View Canvas", panel, ink) {
                    AndroidView(factory = { context -> CanvasProbeView(context) }, modifier = Modifier.fillMaxWidth().height(150.dp), update = { view ->
                        view.setLayerType(if (software) View.LAYER_TYPE_SOFTWARE else View.LAYER_TYPE_HARDWARE, null)
                        view.invalidate()
                    })
                    Text(if (software) "Layer: SOFTWARE" else "Layer: HARDWARE", color = ink, fontSize = 12.sp)
                }
                Section("5) أرقام مالية", panel, ink) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("+ 12,500.00", color = Green, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("- 3,250.00", color = Red, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("1,234,567.89", color = Blue, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("98.76", color = Yellow, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Section("6) مربعات مرجعية للألوان", panel, ink) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Palette.forEach { color -> Spacer(Modifier.weight(1f).height(34.dp).background(color, RoundedCornerShape(8.dp))) }
                    }
                    Text("إذا كانت المربعات ملونة والنصوص بيضاء، فالمشكلة تخص مسار عرض النصوص.", color = ink, fontSize = 13.sp)
                }
                Section("7) نص مرسوم داخل Bitmap ثم معروض كصورة", panel, ink) {
                    AndroidView(factory = { context -> BitmapTextProbeView(context) }, modifier = Modifier.fillMaxWidth().height(150.dp))
                    Text("هذا الاختبار يرسم الحروف أولاً داخل صورة Bitmap برمجياً، ثم يعرض الصورة؛ لا يرسم النص مباشرة على الشاشة.", color = ink, fontSize = 13.sp)
                }
                Section("8) صورة Bitmap بخلفية معتمة", panel, ink) {
                    AndroidView(factory = { context -> BitmapImageViewProbe(context) }, modifier = Modifier.fillMaxWidth().height(170.dp))
                    Text("الأشرطة والنصوص هنا مرسومة داخل صورة واحدة بخلفية معتمة، ثم تعرض عبر ImageView. قارن لون الأشرطة بلون الكلمات.", color = ink, fontSize = 13.sp)
                }
                Section("9) PNG ثابت مُجهّز مسبقًا", panel, ink) {
                    AndroidView(factory = { context -> StaticPngProbeView(context) }, modifier = Modifier.fillMaxWidth().height(150.dp))
                    Text("هذه صورة PNG ثابتة تحتوي النصوص والمربعات نفسها. لم يرسم التطبيق الحروف عند التشغيل.", color = ink, fontSize = 13.sp)
                }
                Section("10) مقارنة طبقة رسم النص: Hardware مقابل Software", panel, ink) {
                    Text("TextView — HARDWARE", color = ink, fontSize = 12.sp)
                    AndroidView(factory = { context ->
                        TextView(context).apply {
                            text = "HARDWARE GREEN 123456"
                            textSize = 22f
                            setTypeface(typeface, android.graphics.Typeface.BOLD)
                            setTextColor(android.graphics.Color.rgb(0, 200, 83))
                            setLayerType(View.LAYER_TYPE_HARDWARE, null)
                        }
                    }, modifier = Modifier.fillMaxWidth())
                    Text("TextView — SOFTWARE", color = ink, fontSize = 12.sp)
                    AndroidView(factory = { context ->
                        TextView(context).apply {
                            text = "SOFTWARE GREEN 123456"
                            textSize = 22f
                            setTypeface(typeface, android.graphics.Typeface.BOLD)
                            setTextColor(android.graphics.Color.rgb(0, 200, 83))
                            setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                        }
                    }, modifier = Modifier.fillMaxWidth())
                    Text("قارن السطرين: إذا اختلف لونهما فالمشكلة مرتبطة بمسار التسريع الرسومي. إذا بقيا أبيضين فسنفحص مرحلة رسم النص نفسها.", color = ink, fontSize = 13.sp)
                }
                Section("11) فحص لون البكسل داخل Bitmap وقت التشغيل", panel, ink) {
                    AndroidView(factory = { context -> RuntimeBitmapPixelProbeView(context) }, modifier = Modifier.fillMaxWidth().height(190.dp))
                    Text("المربع الصغير لا يعتمد على رسم نص جديد؛ لونه مأخوذ مباشرة من بكسل حرف داخل الصورة التي أنشأها التطبيق. قارن لون النص الكبير بالمربع الصغير.", color = ink, fontSize = 13.sp)
                }
                Text("أرسل لنا نتيجة كل قسم: هل النص ملون أم أبيض؟", color = ink, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun Section(title: String, panel: Color, ink: Color, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = panel), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            content()
        }
    }
}

private class CanvasProbeView(context: android.content.Context) : View(context) {
    private val colors = intArrayOf(
        android.graphics.Color.rgb(0, 200, 83),
        android.graphics.Color.rgb(255, 23, 68),
        android.graphics.Color.rgb(41, 121, 255),
        android.graphics.Color.rgb(255, 214, 0)
    )
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 36f
        typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
    }
    override fun onDraw(canvas: android.graphics.Canvas) {
        super.onDraw(canvas)
        colors.forEachIndexed { index, color ->
            paint.color = color
            canvas.drawText("Canvas 123456 " + (index + 1), 8f, 35f + index * 34f, paint)
        }
    }
}

private class BitmapTextProbeView(context: android.content.Context) : View(context) {
    private val bitmap = Bitmap.createBitmap(900, 180, Bitmap.Config.ARGB_8888)
    private val bitmapCanvas = android.graphics.Canvas(bitmap)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 38f
        typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
    }
    private val colors = intArrayOf(
        android.graphics.Color.rgb(0, 200, 83),
        android.graphics.Color.rgb(255, 23, 68),
        android.graphics.Color.rgb(41, 121, 255),
        android.graphics.Color.rgb(255, 214, 0)
    )
    init {
        bitmapCanvas.drawColor(android.graphics.Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
        colors.forEachIndexed { index, color ->
            textPaint.color = color
            bitmapCanvas.drawText("BITMAP TEXT 123456 " + (index + 1), 8f, 40f + index * 43f, textPaint)
        }
    }
    override fun onDraw(canvas: android.graphics.Canvas) {
        super.onDraw(canvas)
        val destination = android.graphics.Rect(0, 0, width, height)
        canvas.drawBitmap(bitmap, null, destination, Paint(Paint.FILTER_BITMAP_FLAG))
    }
}


private class BitmapImageViewProbe(context: android.content.Context) : ImageView(context) {
    init {
        val bitmap = Bitmap.createBitmap(900, 240, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.rgb(32, 38, 53))
        val colors = intArrayOf(
            android.graphics.Color.rgb(0, 200, 83),
            android.graphics.Color.rgb(255, 23, 68),
            android.graphics.Color.rgb(41, 121, 255),
            android.graphics.Color.rgb(255, 214, 0)
        )
        val blockPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 38f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        colors.forEachIndexed { index, color ->
            val top = index * 58f
            blockPaint.color = color
            canvas.drawRect(8f, top + 7f, 100f, top + 48f, blockPaint)
            textPaint.color = color
            canvas.drawText("IMAGEVIEW TEXT 123456", 120f, top + 40f, textPaint)
        }
        setImageBitmap(bitmap)
        scaleType = ScaleType.FIT_XY
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
    }
}


private class StaticPngProbeView(context: android.content.Context) : ImageView(context) {
    init {
        val encoded = context.resources.openRawResource(R.raw.static_probe_png_b64)
            .bufferedReader().use { it.readText() }
        val bytes = android.util.Base64.decode(encoded, android.util.Base64.DEFAULT)
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        setImageBitmap(bitmap)
        scaleType = ScaleType.FIT_XY
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
    }
}


/**
 * Draws colored glyphs into an opaque runtime bitmap, samples an actual glyph pixel,
 * then displays that exact pixel as a solid swatch beside the bitmap.
 */
private class RuntimeBitmapPixelProbeView(context: android.content.Context) : android.widget.LinearLayout(context) {
    init {
        orientation = VERTICAL
        val bitmap = Bitmap.createBitmap(900, 160, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val background = android.graphics.Color.rgb(32, 38, 53)
        val green = android.graphics.Color.rgb(0, 200, 83)
        canvas.drawColor(background)

        // Draw a solid green control and green glyphs on the SAME bitmap/canvas.
        val blockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = green }
        canvas.drawRect(20f, 18f, 72f, 70f, blockPaint)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = green
            textSize = 58f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val requestedColor = textPaint.color
        canvas.drawText("GLYPH GREEN 123456", 95f, 112f, textPaint)

        // Read the solid control directly and search the glyph area for the strongest green pixel.
        val blockSample = bitmap.getPixel(40, 40)
        var glyphSample = background
        var bestScore = Int.MIN_VALUE
        var glyphPixels = 0
        var greenPixels = 0
        var whitePixels = 0
        var blackPixels = 0
        for (y in 55 until 145) {
            for (x in 95 until 850) {
                val pixel = bitmap.getPixel(x, y)
                if (pixel != background) {
                    glyphPixels++
                    val red = android.graphics.Color.red(pixel)
                    val g = android.graphics.Color.green(pixel)
                    val blue = android.graphics.Color.blue(pixel)
                    if (g > red + 30 && g > blue + 15) greenPixels++
                    if (red > 220 && g > 220 && blue > 220) whitePixels++
                    if (red < 20 && g < 20 && blue < 20) blackPixels++
                    val score = g - red - blue
                    if (score > bestScore) {
                        bestScore = score
                        glyphSample = pixel
                    }
                }
            }
        }

        val image = ImageView(context).apply {
            setImageBitmap(bitmap)
            scaleType = ImageView.ScaleType.FIT_XY
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }
        addView(image)

        val resultRow = android.widget.LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(0, 10, 0, 0)
        }
        fun addSwatch(color: Int, caption: String) {
            val item = android.widget.LinearLayout(context).apply {
                orientation = VERTICAL
                gravity = android.view.Gravity.CENTER_HORIZONTAL
                layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
            }
            item.addView(View(context).apply {
                setBackgroundColor(color)
                layoutParams = LayoutParams(48, 42)
            })
            item.addView(TextView(context).apply {
                text = caption
                textSize = 11f
                gravity = android.view.Gravity.CENTER
            })
            resultRow.addView(item)
        }
        addSwatch(blockSample, "المربع: " + String.format("#%08X", blockSample))
        addSwatch(glyphSample, "الحرف: " + String.format("#%08X", glyphSample))
        addView(resultRow)

        addView(TextView(context).apply {
            text = "Paint طلب: " + String.format("#%08X", requestedColor) +
                " | بكسلات الحروف: $glyphPixels" +
                " | خضراء: $greenPixels | بيضاء: $whitePixels | سوداء: $blackPixels"
            textSize = 12f
            setPadding(4, 8, 4, 0)
        })
    }
}
