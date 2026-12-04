package com.swamendu.incrm

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

/**
 * Table PDF export built on the platform's PdfDocument — no external library,
 * so it works offline and adds nothing to the APK.
 */
object Pdf {

    private const val PAGE_W = 842   // A4 landscape, points
    private const val PAGE_H = 595
    private const val MARGIN = 28f

    fun write(
        out: OutputStream,
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>,
        colWeights: List<Float>
    ) {
        val doc = PdfDocument()

        val titlePaint = Paint().apply {
            isAntiAlias = true
            color = Color.rgb(30, 64, 175)
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint().apply {
            isAntiAlias = true
            color = Color.rgb(100, 116, 139)
            textSize = 9f
        }
        val headPaint = Paint().apply {
            isAntiAlias = true
            color = Color.WHITE
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellPaint = Paint().apply {
            isAntiAlias = true
            color = Color.rgb(31, 41, 55)
            textSize = 8.5f
        }
        val boldCell = Paint().apply {
            isAntiAlias = true
            color = Color.rgb(17, 24, 39)
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 0.6f
        }
        val headBg = Paint().apply { color = Color.rgb(30, 64, 175) }
        val zebra = Paint().apply { color = Color.rgb(248, 250, 252) }

        val usableW = PAGE_W - MARGIN * 2
        val totalWeight = colWeights.sum().takeIf { it > 0f } ?: 1f
        val widths = colWeights.map { usableW * it / totalWeight }

        var pageNo = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create())
        var canvas = page.canvas
        var y = MARGIN

        fun drawHeader() {
            canvas.drawText(title, MARGIN, y + 12f, titlePaint)
            canvas.drawText(subtitle, MARGIN, y + 26f, subPaint)
            y += 40f

            canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 18f, headBg)
            var x = MARGIN
            for (i in headers.indices) {
                canvas.drawText(fit(headers[i], headPaint, widths[i] - 8f), x + 4f, y + 12.5f, headPaint)
                x += widths[i]
            }
            y += 18f
        }

        fun drawFooter() {
            val footer = Paint().apply {
                isAntiAlias = true
                color = Color.rgb(148, 163, 184)
                textSize = 8f
            }
            canvas.drawText("INC CRM  •  page $pageNo", MARGIN, PAGE_H - 14f, footer)
            doc.finishPage(page)
        }

        drawHeader()

        for ((index, row) in rows.withIndex()) {
            val rowH = 16f
            if (y + rowH > PAGE_H - 34f) {
                drawFooter()
                pageNo++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create())
                canvas = page.canvas
                y = MARGIN
                drawHeader()
            }
            if (index % 2 == 1) {
                canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + rowH, zebra)
            }
            var x = MARGIN
            for (i in headers.indices) {
                val text = row.getOrElse(i) { "" }
                val paint = if (i == 0) boldCell else cellPaint
                canvas.drawText(fit(text, paint, widths[i] - 8f), x + 4f, y + 11.5f, paint)
                x += widths[i]
            }
            y += rowH
            canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
        }

        drawFooter()
        doc.writeTo(out)
        doc.close()
    }

    private fun fit(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var t = text
        while (t.length > 1 && paint.measureText("$t…") > maxWidth) {
            t = t.substring(0, t.length - 1)
        }
        return "$t…"
    }
}
