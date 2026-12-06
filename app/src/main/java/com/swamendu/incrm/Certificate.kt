package com.swamendu.incrm

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The check-up result as a certificate image rather than a wall of text.
 * Portrait 1080x1350 — readable as a WhatsApp image and printable.
 */
object Certificate {

    const val W = 1080
    const val H = 1350

    fun render(
        customerName: String,
        advisor: String,
        score: Double,
        percent: Int,
        zone: FhcZone,
        priorities: List<Int>
    ): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val (deep, accent) = when (zone) {
            FhcZone.GREEN -> 0xFF07281B.toInt() to 0xFF34D399.toInt()
            FhcZone.AMBER -> 0xFF2A1D06.toInt() to 0xFFF0B429.toInt()
            else -> 0xFF2B0B0B.toInt() to 0xFFF87171.toInt()
        }

        // background
        c.drawColor(deep)
        c.drawRect(
            0f, 0f, W.toFloat(), H.toFloat(),
            Paint().apply {
                shader = LinearGradient(
                    0f, 0f, W.toFloat(), H.toFloat(),
                    intArrayOf(deep, blend(deep, accent, 0.18f), deep),
                    floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                )
            }
        )
        c.drawRect(
            0f, 0f, W.toFloat(), H.toFloat(),
            Paint().apply {
                shader = RadialGradient(
                    W * 0.5f, H * 0.30f, W * 0.8f,
                    blend(deep, accent, 0.20f), Color.TRANSPARENT, Shader.TileMode.CLAMP
                )
            }
        )

        // frame
        c.drawRoundRect(
            RectF(30f, 30f, W - 30f, H - 30f), 26f, 26f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = accent
                alpha = 150
            }
        )

        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }
        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }

        var y = 128f

        // header
        white.textSize = 30f
        white.letterSpacing = 0.18f
        white.textAlign = Paint.Align.CENTER
        c.drawText("FINANCIAL HEALTH CERTIFICATE", W / 2f, y, white)
        white.textAlign = Paint.Align.LEFT
        white.letterSpacing = 0f

        y += 34f
        gold.textSize = 20f
        c.drawText("INC CRM · 10 questions · 50 points", 90f, y, gold)

        // face
        drawFace(c, W / 2f, 330f, 92f, score, accent, deep)

        // score
        y = 520f
        val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            textSize = 150f
            textAlign = Paint.Align.CENTER
        }
        c.drawText(String.format(Locale.ROOT, "%.1f", score), W / 2f, y, scorePaint)
        scorePaint.textAlign = Paint.Align.LEFT

        white.textSize = 26f
        white.textAlign = Paint.Align.CENTER
        c.drawText("out of 50  ·  $percent%", W / 2f, y + 44f, white)

        val zoneText = when (zone) {
            FhcZone.GREEN -> "EXCELLENT FINANCIAL HEALTH"
            FhcZone.AMBER -> "NEEDS STRUCTURED PLANNING"
            else -> "NEEDS URGENT ATTENTION"
        }
        gold.textSize = 32f
        gold.typeface = Typeface.create("sans-serif", Typeface.BOLD)
        c.drawText(zoneText, W / 2f, y + 104f, gold)

        // who
        white.textAlign = Paint.Align.CENTER
        white.textSize = 44f
        white.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        c.drawText(customerName.ifBlank { "Customer" }.uppercase(), W / 2f, y + 180f, white)
        white.textAlign = Paint.Align.LEFT
        white.typeface = Typeface.create("sans-serif", Typeface.NORMAL)

        // priorities
        y += 250f
        gold.textSize = 19f
        gold.letterSpacing = 0.12f
        c.drawText("TOP 3 PRIORITIES", 90f, y, gold)
        gold.letterSpacing = 0f

        y += 22f
        c.drawLine(90f, y, W - 90f, y, Paint().apply {
            color = accent
            alpha = 90
            strokeWidth = 2f
        })

        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            textSize = 27f
            alpha = 235
        }
        val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            textSize = 22f
            alpha = 160
        }

        var row = 0
        for (n in priorities.take(3)) {
            val q = Fhc.questions.firstOrNull { it.n == n } ?: continue
            row++
            y += 52f
            gold.textSize = 24f
            gold.typeface = Typeface.create("sans-serif", Typeface.BOLD)
            c.drawText("$row.", 90f, y, gold)
            gold.typeface = Typeface.create("sans-serif", Typeface.NORMAL)

            body.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            c.drawText(q.title[0], 130f, y, body)
            body.typeface = Typeface.create("sans-serif", Typeface.NORMAL)

            y += 30f
            for (line in wrap(q.fix[0], sub, W - 230f)) {
                c.drawText(line, 130f, y, sub)
                y += 27f
            }
        }

        if (priorities.isEmpty()) {
            y += 52f
            c.drawText("No gaps found in the answered questions.", 90f, y, body)
        }

        // footer
        val footY = H - 96f
        c.drawLine(90f, footY - 34f, W - 90f, footY - 34f, Paint().apply {
            color = accent
            alpha = 90
            strokeWidth = 2f
        })
        sub.textSize = 21f
        c.drawText(
            SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date()),
            90f, footY, sub
        )
        if (advisor.isNotBlank()) {
            gold.textSize = 23f
            gold.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            c.drawText(advisor, W / 2f, footY, gold)
            gold.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }
        sub.textAlign = Paint.Align.RIGHT
        c.drawText("Financial health check-up", W - 90f, footY, sub)
        sub.textAlign = Paint.Align.LEFT

        return bmp
    }

    private fun drawFace(c: Canvas, cx: Float, cy: Float, r: Float, score: Double, accent: Int, deep: Int) {
        val t = (score / 50.0).coerceIn(0.0, 1.0).toFloat()
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blend(deep, accent, 0.22f) }
        c.drawCircle(cx, cy, r, fill)

        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.STROKE
            strokeWidth = r * 0.07f
            strokeCap = Paint.Cap.ROUND
        }
        c.drawCircle(cx, cy, r, ink)

        val eyeY = cy - r * 0.30f
        val eyeDx = r * 0.34f
        if (t > 0.85f) {
            for (dx in listOf(-eyeDx, eyeDx)) {
                val p = Path().apply {
                    moveTo(cx + dx - r * 0.16f, eyeY)
                    quadTo(cx + dx, eyeY - r * 0.16f, cx + dx + r * 0.16f, eyeY)
                }
                c.drawPath(p, ink)
            }
        } else {
            val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
            c.drawCircle(cx - eyeDx, eyeY, r * 0.085f, dot)
            c.drawCircle(cx + eyeDx, eyeY, r * 0.085f, dot)
        }

        val mouthY = cy + r * 0.18f
        val half = r * 0.42f
        val curve = (t - 0.5f) * r * 1.05f
        val mouth = Path().apply {
            moveTo(cx - half, mouthY)
            quadTo(cx, mouthY + curve * 2.1f, cx + half, mouthY)
        }
        c.drawPath(mouth, ink)
    }

    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(' ')
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (w in words) {
            val candidate = if (current.isEmpty()) w else "$current $w"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(w)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    private fun blend(base: Int, accent: Int, amount: Float): Int {
        fun ch(shift: Int): Int {
            val b = (base shr shift) and 0xFF
            val a = (accent shr shift) and 0xFF
            return (b + (a - b) * amount).toInt().coerceIn(0, 255)
        }
        return Color.argb(255, ch(16), ch(8), ch(0))
    }
}
