package com.example.ui.components

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

/** Multi-page Arabic PDF export for a section's actual data. Export never mutates app data. */
@Composable
fun SectionPdfExportButton(
    title: String,
    fileName: String,
    details: List<String>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            val result = runCatching { writeSectionPdf(context, uri, title, details) }
            Toast.makeText(
                context,
                if (result.isSuccess) "تم تصدير ملف PDF بنجاح" else "تعذر إنشاء ملف PDF",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    Button(onClick = { launcher.launch(fileName) }, modifier = modifier) {
        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("تصدير PDF")
    }
}

private fun drawRtlText(
    canvas: Canvas,
    value: String,
    paint: Paint,
    width: Int,
    x: Float,
    y: Float
) {
    val textPaint = TextPaint(paint)
    val layout = StaticLayout.Builder.obtain(value, 0, value.length, textPaint, width)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setTextDirection(TextDirectionHeuristics.RTL)
        .setIncludePad(false)
        .build()
    canvas.save()
    canvas.translate(x, y)
    layout.draw(canvas)
    canvas.restore()
}

private fun writeSectionPdf(
    context: android.content.Context,
    uri: Uri,
    title: String,
    details: List<String>
) {
    val document = PdfDocument()
    val pageWidth = 595
    val pageHeight = 842
    val margin = 38f
    val contentWidth = (pageWidth - margin * 2).toInt()
    val bodyTop = 104f
    val bodyHeight = 680f
    val bodyText = details.filter { it.isNotBlank() }.joinToString("\n") { it.trim() }
        .ifBlank { "لا توجد سجلات مسجلة في هذا القسم خلال الفترة المحددة." }

    val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(42, 39, 49)
        textSize = 10.5f
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    val bodyLayout = StaticLayout.Builder.obtain(bodyText, 0, bodyText.length, textPaint, contentWidth)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setTextDirection(TextDirectionHeuristics.RTL)
        .setIncludePad(true)
        .setLineSpacing(3f, 1.08f)
        .build()
    val pages = maxOf(1, ceil(bodyLayout.height / bodyHeight).toInt())

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(77, 38, 145)
        textSize = 20f
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
    }
    val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(105, 99, 113)
        textSize = 9f
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(220, 211, 232)
        strokeWidth = 1f
    }
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(110, 104, 118)
        textSize = 8f
        textAlign = Paint.Align.CENTER
    }
    val dateText = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).format(Date())

    try {
        for (pageIndex in 0 until pages) {
            val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
            val page = document.startPage(info)
            val canvas: Canvas = page.canvas
            canvas.drawText("حساباتي V4 Emerald", pageWidth - margin, 38f, subtitlePaint.apply {
                textSize = 10f
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
            })
            drawRtlText(canvas, title, titlePaint, contentWidth, margin, 48f)
            drawRtlText(
                canvas,
                "تاريخ التصدير: $dateText",
                subtitlePaint,
                contentWidth,
                margin,
                73f
            )
            canvas.drawLine(margin, 96f, pageWidth - margin, 96f, rulePaint)

            canvas.save()
            canvas.clipRect(margin, bodyTop, pageWidth - margin, bodyTop + bodyHeight)
            canvas.translate(margin, bodyTop - pageIndex * bodyHeight)
            bodyLayout.draw(canvas)
            canvas.restore()

            canvas.drawLine(margin, 802f, pageWidth - margin, 802f, rulePaint)
            val footer = "صفحة ${pageIndex + 1} من $pages"
            val footerLayout = StaticLayout.Builder.obtain(
                footer, 0, footer.length, TextPaint(footerPaint), contentWidth
            )
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setIncludePad(false)
                .build()
            canvas.save()
            canvas.translate(margin, 808f)
            footerLayout.draw(canvas)
            canvas.restore()
            document.finishPage(page)
        }
        context.contentResolver.openOutputStream(uri)?.use { document.writeTo(it) }
            ?: error("تعذر فتح ملف الوجهة")
    } finally {
        document.close()
    }
}
