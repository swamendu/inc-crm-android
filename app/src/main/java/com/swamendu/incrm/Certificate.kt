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

        var y = 108f

        // ---- INC CRM wordmark ----
        white.textSize = 34f
        white.letterSpacing = 0.28f
        white.typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
        white.textAlign = Paint.Align.CENTER
        c.drawText("INC CRM", W / 2f, y, white)
        white.letterSpacing = 0f
        white.typeface = Typeface.create("sans-serif", Typeface.NORMAL)

        y += 32f
        gold.textSize = 19f
        gold.letterSpacing = 0.16f
        c.drawText("FINANCIAL HEALTH CHECK-UP", W / 2f, y, gold)
        gold.letterSpacing = 0f
        white.textAlign = Paint.Align.LEFT

        // ---- medal avatar (no emoji, no face) ----
        drawMedal(c, W / 2f, 285f, 72f, accent, deep, score)

        // ---- score, clear of the medal ----
        y = 520f
        val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            textSize = 128f
            textAlign = Paint.Align.CENTER
        }
        c.drawText(String.format(Locale.ROOT, "%.1f", score), W / 2f, y, scorePaint)
        scorePaint.textAlign = Paint.Align.LEFT

        white.textSize = 25f
        white.textAlign = Paint.Align.CENTER
        c.drawText("out of 50  ·  $percent%", W / 2f, y + 42f, white)

        // ---- zone ribbon ----
        val ribbonText = when (zone) {
            FhcZone.GREEN -> "EXCELLENT FINANCIAL HEALTH"
            FhcZone.AMBER -> "NEEDS STRUCTURED PLANNING"
            else -> "NEEDS URGENT ATTENTION"
        }
        val ribbon = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            alpha = 40
        }
        val ribbonRect = RectF(W / 2f - 340f, y + 66f, W / 2f + 340f, y + 122f)
        c.drawRoundRect(ribbonRect, 28f, 28f, ribbon)
        gold.textSize = 26f
        gold.typeface = Typeface.create("sans-serif", Typeface.BOLD)
        gold.textAlign = Paint.Align.CENTER
        c.drawText(ribbonText, W / 2f, y + 104f, gold)
        gold.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        gold.textAlign = Paint.Align.LEFT

        // ---- who ----
        white.textSize = 46f
        white.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        c.drawText(customerName.ifBlank { "Customer" }.uppercase(), W / 2f, y + 172f, white)
        white.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        white.textAlign = Paint.Align.LEFT

        y += 214f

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
            val lines = wrap(q.fix[0], sub, W - 230f).take(2)
            for ((i, line) in lines.withIndex()) {
                val text = if (i == 1 && wrap(q.fix[0], sub, W - 230f).size > 2)
                    line.dropLast(1) + "…" else line
                c.drawText(text, 130f, y, sub)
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

    /** A medal rather than a face: ribbon, disc, ring and a star for the score. */
    private fun drawMedal(c: Canvas, cx: Float, cy: Float, r: Float, accent: Int, deep: Int, score: Double) {
        val t = (score / 50.0).coerceIn(0.0, 1.0).toFloat()

        // ribbon tails
        val ribbon = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; alpha = 120 }
        val left = Path().apply {
            moveTo(cx - r * 0.55f, cy + r * 0.55f)
            lineTo(cx - r * 0.95f, cy + r * 1.75f)
            lineTo(cx - r * 0.30f, cy + r * 1.45f)
            close()
        }
        val right = Path().apply {
            moveTo(cx + r * 0.55f, cy + r * 0.55f)
            lineTo(cx + r * 0.95f, cy + r * 1.75f)
            lineTo(cx + r * 0.30f, cy + r * 1.45f)
            close()
        }
        c.drawPath(left, ribbon)
        c.drawPath(right, ribbon)

        // disc
        c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blend(deep, accent, 0.20f) })
        c.drawCircle(
            cx, cy, r,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                style = Paint.Style.STROKE
                strokeWidth = r * 0.09f
            }
        )
        c.drawCircle(
            cx, cy, r * 0.78f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                style = Paint.Style.STROKE
                strokeWidth = r * 0.035f
                alpha = 150
            }
        )

        // star, filled in proportion to the score
        val star = starPath(cx, cy, r * 0.46f, r * 0.20f)
        c.drawPath(star, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; alpha = 70 })
        if (t > 0.02f) {
            c.save()
            c.clipRect(cx - r, cy + r * 0.5f - r * 1.0f * t - r * 0.0f, cx + r, cy + r)
            c.drawPath(star, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
            c.restore()
        }
    }

    private fun starPath(cx: Float, cy: Float, outer: Float, inner: Float): Path {
        val p = Path()
        val points = 5
        for (i in 0 until points * 2) {
            val radius = if (i % 2 == 0) outer else inner
            val angle = (-Math.PI / 2 + i * Math.PI / points).toFloat()
            val x = cx + radius * Math.cos(angle.toDouble()).toFloat()
            val y = cy + radius * Math.sin(angle.toDouble()).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        return p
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
