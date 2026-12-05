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
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

/** Branded, multi-page Arabic PDF report. Export never mutates app data. */
@Composable
fun SectionPdfExportButton(
    title: String,
    fileName: String,
    details: List<String>,
    modifier: Modifier = Modifier,
    iconOnly: Boolean = true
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

    if (iconOnly) {
        IconButton(
            onClick = { launcher.launch(fileName) },
            modifier = modifier.size(40.dp)
        ) {
            Icon(
                Icons.Rounded.PictureAsPdf,
                contentDescription = "تصدير PDF",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    } else {
        Button(onClick = { launcher.launch(fileName) }, modifier = modifier) {
            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("تصدير PDF")
        }
    }
}

private enum class BlockType { METRIC, SECTION, ROW }

private data class PdfBlock(
    val text: String,
    val type: BlockType,
    val secondary: String = ""
)

private fun makeBlocks(details: List<String>): List<PdfBlock> {
    val clean = details.map { it.trim() }.filter { it.isNotBlank() }
    val metrics = clean.filter {
        it.startsWith("إجمالي الرصيد:") || it.startsWith("المداخيل:") ||
            it.startsWith("المصروف النقدي:") || it.startsWith("المصروف المسجل:") ||
            it.startsWith("صافي التدفق:")
    }
    val metricBlocks = metrics.map { line ->
        val parts = line.split(":", limit = 2)
        PdfBlock(parts.firstOrNull().orEmpty(), BlockType.METRIC, parts.getOrNull(1)?.trim().orEmpty())
    }
    val remaining = clean.filterNot { it in metrics }
    val blocks = mutableListOf<PdfBlock>()
    remaining.forEach { line ->
        val isSection = line in setOf(
            "توزيع المصاريف حسب الفئة",
            "تفاصيل الحركات الشهرية",
            "تقرير الخياطة",
            "مقارنة آخر ستة أشهر"
        )
        if (isSection) {
            blocks += PdfBlock(line, BlockType.SECTION)
        } else {
            val parts = line.split(" | ")
            val display = when {
                parts.size >= 3 -> parts.joinToString("     •     ")
                else -> line
            }
            blocks += PdfBlock(display, BlockType.ROW)
        }
    }
    return buildList {
        addAll(metricBlocks)
        addAll(blocks)
    }
}

private fun makeLayout(value: String, paint: TextPaint, width: Int): StaticLayout =
    StaticLayout.Builder.obtain(value, 0, value.length, paint, width)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setTextDirection(TextDirectionHeuristics.RTL)
        .setIncludePad(false)
        .setLineSpacing(2f, 1.05f)
        .build()

/** Keep unusually long transaction notes readable without letting a single card overflow a page. */
private fun splitOversizedRows(
    blocks: List<PdfBlock>,
    paint: TextPaint,
    width: Int
): List<PdfBlock> = blocks.flatMap { block ->
    if (block.type != BlockType.ROW) return@flatMap listOf(block)
    val layout = makeLayout(block.text, paint, width)
    val maxLinesPerCard = max(1, ((380f - 16f) / (paint.textSize * 1.2f)).toInt())
    if (layout.lineCount <= maxLinesPerCard) return@flatMap listOf(block)

    buildList {
        var firstLine = 0
        while (firstLine < layout.lineCount) {
            val lastLine = minOf(firstLine + maxLinesPerCard, layout.lineCount)
            val start = layout.getLineStart(firstLine)
            val end = layout.getLineEnd(lastLine - 1)
            val chunk = block.text.substring(start, end).trim()
            if (chunk.isNotBlank()) add(PdfBlock(chunk, BlockType.ROW))
            firstLine = lastLine
        }
    }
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
    val margin = 34f
    val contentWidth = (pageWidth - margin * 2).toInt()
    val contentTop = 154f
    val contentBottom = 780f
    val emerald = android.graphics.Color.rgb(7, 48, 41)
    val purple = android.graphics.Color.rgb(190, 145, 65)
    val blue = android.graphics.Color.rgb(0, 107, 255)
    val ink = android.graphics.Color.rgb(39, 43, 52)
    val muted = android.graphics.Color.rgb(112, 116, 126)
    val pale = android.graphics.Color.rgb(241, 247, 244)
    val line = android.graphics.Color.rgb(218, 229, 223)
    val green = android.graphics.Color.rgb(20, 145, 99)
    val red = android.graphics.Color.rgb(205, 69, 82)

    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emerald }
    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blue }
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pale }
    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = line; strokeWidth = 1f }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 23f
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
    }
    val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(220, 246, 239)
        textSize = 10.5f
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
    }
    val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = muted
        textSize = 8.5f
        textAlign = Paint.Align.RIGHT
    }
    val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = purple
        textSize = 12.5f
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
    }
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = muted
        textSize = 8f
        textAlign = Paint.Align.CENTER
    }
    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ink
        textSize = 9.8f
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    val metricLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = muted
        textSize = 8.2f
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }
    val metricValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = emerald
        textSize = 12f
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }

    val dateText = SimpleDateFormat("yyyy-MM-dd  HH:mm", Locale.ROOT).format(Date())
    val blocks = makeBlocks(details)
    val metrics = blocks.filter { it.type == BlockType.METRIC }
    val bodyBlocks = splitOversizedRows(
        blocks.filter { it.type != BlockType.METRIC },
        bodyPaint,
        contentWidth - 24
    )
    val metricRows = metrics.chunked(2)
    val metricHeight = 48f
    val metricGap = 8f
    val metricsHeight = if (metricRows.isEmpty()) 0f else metricRows.size * metricHeight + (metricRows.size - 1) * metricGap
    val firstPageTop = contentTop + metricsHeight + if (metrics.isNotEmpty()) 12f else 0f

    // Pre-measure and paginate content so no row is cut between pages.
    val pages = mutableListOf<MutableList<PdfBlock>>()
    var current = mutableListOf<PdfBlock>()
    var y = firstPageTop
    bodyBlocks.forEach { block ->
        val rowWidth = contentWidth - 24
        val layout = makeLayout(block.text, bodyPaint, rowWidth)
        val height = when (block.type) {
            BlockType.SECTION -> 34f
            BlockType.ROW -> max(30f, layout.height + 16f)
            BlockType.METRIC -> metricHeight
        }
        if (y + height > contentBottom && current.isNotEmpty()) {
            pages += current
            current = mutableListOf()
            y = contentTop
        }
        current += block
        y += height
    }
    if (current.isNotEmpty() || pages.isEmpty()) pages += current

    try {
        pages.forEachIndexed { pageIndex, pageBlocks ->
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            // Branded report masthead.
            canvas.drawRoundRect(0f, 0f, pageWidth.toFloat(), 132f, 0f, 0f, headerPaint)
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 5f, accentPaint)
            val goldRule = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = purple }
            canvas.drawRect(pageWidth - 8f, 5f, pageWidth.toFloat(), 132f, goldRule)
            canvas.drawText("حساباتي V5  •  EMERALD VISION", pageWidth - margin, 30f, brandPaint)
            val titleLayout = makeLayout(title, TextPaint(titlePaint), contentWidth)
            canvas.save()
            canvas.translate(margin, 43f)
            titleLayout.draw(canvas)
            canvas.restore()
            canvas.drawText("تقرير مالي وإداري  •  نسخة معتمدة من التطبيق", pageWidth - margin, 105f, brandPaint)
            canvas.drawText("تاريخ الإصدار: $dateText", margin, 105f, brandPaint.apply {
                textAlign = Paint.Align.LEFT
            })
            brandPaint.textAlign = Paint.Align.RIGHT

            var cursor = contentTop
            if (pageIndex == 0 && metrics.isNotEmpty()) {
                metricRows.forEach { pair ->
                    val cardW = (contentWidth - metricGap) / 2f
                    pair.forEachIndexed { index, metric ->
                        val left = if (index == 0) margin else margin + cardW + metricGap
                        val right = left + cardW
                        canvas.drawRoundRect(left, cursor, right, cursor + metricHeight, 10f, 10f, cardPaint)
                        val metricAccent = when {
                            metric.text.contains("المداخيل") -> green
                            metric.text.contains("المصروف") -> red
                            metric.text.contains("صافي التدفق") -> if (
                                metric.secondary.trim().startsWith("-") || metric.secondary.contains("−")
                            ) red else green
                            else -> blue
                        }
                        val metricAccentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = metricAccent }
                        canvas.drawRoundRect(left, cursor + 7f, left + 3f, cursor + metricHeight - 7f, 2f, 2f, metricAccentPaint)
                        canvas.drawText(metric.text, right - 10f, cursor + 17f, metricLabelPaint)
                        val valuePaint = TextPaint(metricValuePaint).apply { color = metricAccent }
                        val valueLayout = makeLayout(metric.secondary, valuePaint, (cardW - 20f).toInt())
                        canvas.save()
                        canvas.translate(left + 8f, cursor + 23f)
                        valueLayout.draw(canvas)
                        canvas.restore()
                    }
                    cursor += metricHeight + metricGap
                }
                cursor += 4f
            }

            var rowIndex = 0
            pageBlocks.forEach { block ->
                when (block.type) {
                    BlockType.SECTION -> {
                        canvas.drawRoundRect(margin, cursor, pageWidth - margin, cursor + 27f, 7f, 7f, cardPaint)
                        canvas.drawRect(margin, cursor + 5f, margin + 3f, cursor + 22f, accentPaint)
                        canvas.drawText(block.text, pageWidth - margin - 10f, cursor + 18f, sectionPaint)
                        cursor += 34f
                    }
                    BlockType.ROW -> {
                        val layout = makeLayout(block.text, bodyPaint, contentWidth - 24)
                        val rowHeight = max(30f, layout.height + 16f)
                        val rowBackground = if (rowIndex % 2 == 0) pale else android.graphics.Color.WHITE
                        val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = rowBackground }
                        canvas.drawRoundRect(
                            margin, cursor, pageWidth - margin, cursor + rowHeight - 3f,
                            6f, 6f, rowPaint
                        )
                        canvas.drawLine(
                            margin + 8f, cursor + rowHeight - 3f,
                            pageWidth - margin - 8f, cursor + rowHeight - 3f,
                            dividerPaint
                        )
                        rowIndex++
                        canvas.save()
                        canvas.translate(margin + 12f, cursor + 8f)
                        layout.draw(canvas)
                        canvas.restore()
                        cursor += rowHeight
                    }
                    BlockType.METRIC -> Unit
                }
            }

            canvas.drawLine(margin, 802f, pageWidth - margin, 802f, dividerPaint)
            canvas.drawText(
                "حساباتي V5 Emerald Vision     •     صفحة ${pageIndex + 1} من ${pages.size}",
                pageWidth / 2f,
                820f,
                footerPaint
            )
            canvas.drawText("تقرير مُنشأ من بيانات التطبيق", pageWidth - margin, 820f, metaPaint)
            document.finishPage(page)
        }

        context.contentResolver.openOutputStream(uri)?.use { document.writeTo(it) }
            ?: error("تعذر فتح ملف الوجهة")
    } finally {
        document.close()
    }
}
