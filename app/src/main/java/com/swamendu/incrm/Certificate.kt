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
        priorities: List<Int>,
        style: Int = 0,
        variant: Int = 0
    ): Bitmap = when (style) {
        1 -> renderSplit(customerName, advisor, score, percent, zone, priorities, variant)
        2 -> renderMinimal(customerName, advisor, score, percent, zone, priorities, variant)
        3 -> renderBanner(customerName, advisor, score, percent, zone, priorities, variant)
        else -> renderClassic(customerName, advisor, score, percent, zone, priorities, variant)
    }

    private fun renderClassic(
        customerName: String,
        advisor: String,
        score: Double,
        percent: Int,
        zone: FhcZone,
        priorities: List<Int>,
        variant: Int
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

        decorate(c, deep, accent, variant, light = false)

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
        gold.textAlign = Paint.Align.CENTER
        c.drawText("FINANCIAL HEALTH CHECK-UP", W / 2f, y, gold)
        gold.letterSpacing = 0f
        gold.textAlign = Paint.Align.LEFT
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
        y += 40f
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

    /* ------------------------------------------------------------------
     *  Style 2 — split: dark score panel on the left, priorities on paper
     * ------------------------------------------------------------------ */
    private fun renderSplit(
        customerName: String, advisor: String, score: Double,
        percent: Int, zone: FhcZone, priorities: List<Int>, variant: Int
    ): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val (deep, accent) = palette(zone)
        val panelW = W * 0.40f

        c.drawColor(Color.parseColor("#F7F6F2"))
        c.drawRect(
            0f, 0f, panelW, H.toFloat(),
            Paint().apply {
                shader = LinearGradient(
                    0f, 0f, panelW, H.toFloat(),
                    intArrayOf(deep, blend(deep, accent, 0.22f), deep),
                    floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
                )
            }
        )

        c.save()
        c.clipRect(0f, 0f, panelW, H.toFloat())
        decorate(c, deep, accent, variant, light = false)
        c.restore()

        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        white.textSize = 26f
        white.letterSpacing = 0.22f
        c.drawText("INC CRM", panelW / 2f, 92f, white)
        white.letterSpacing = 0f
        white.textSize = 15f
        white.alpha = 170
        c.drawText("FINANCIAL HEALTH CHECK-UP", panelW / 2f, 122f, white)
        white.alpha = 255

        drawMedal(c, panelW / 2f, 300f, 74f, accent, deep, score)

        val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            textSize = 118f
            textAlign = Paint.Align.CENTER
        }
        c.drawText(String.format(Locale.ROOT, "%.1f", score), panelW / 2f, 540f, scorePaint)
        white.textSize = 22f
        c.drawText("out of 50  ·  $percent%", panelW / 2f, 578f, white)

        gold.textSize = 20f
        c.drawText(zoneLine(zone), panelW / 2f, 640f, gold)

        white.textSize = 34f
        white.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        val nameLines = wrap(customerName.ifBlank { "Customer" }.uppercase(), white, panelW - 60f)
        var ny = 760f
        for (line in nameLines.take(3)) {
            c.drawText(line, panelW / 2f, ny, white)
            ny += 40f
        }
        white.typeface = Typeface.create("sans-serif", Typeface.NORMAL)

        // right side on paper
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B1E2B")
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            textAlign = Paint.Align.LEFT
        }
        val paperAccent = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }

        val left = panelW + 56f
        val rightMax = W - 70f
        var y = 150f
        paperAccent.textSize = 18f
        paperAccent.letterSpacing = 0.14f
        c.drawText("TOP 3 PRIORITIES", left, y, paperAccent)
        paperAccent.letterSpacing = 0f
        y += 16f
        c.drawLine(left, y, rightMax, y, Paint().apply { color = accent; alpha = 110; strokeWidth = 2f })

        val body = Paint(ink).apply { textSize = 26f; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
        val sub = Paint(ink).apply { textSize = 21f; alpha = 190 }
        var row = 0
        for (n in priorities.take(3)) {
            val q = Fhc.questions.firstOrNull { it.n == n } ?: continue
            row++
            y += 62f
            paperAccent.textSize = 24f
            c.drawText("$row.", left, y, paperAccent)
            c.drawText(q.title[0], left + 44f, y, body)
            y += 30f
            for (line in wrap(q.fix[0], sub, rightMax - left - 44f).take(2)) {
                c.drawText(line, left + 44f, y, sub)
                y += 26f
            }
        }

        drawSplitFooter(c, advisor, accent)
        return bmp
    }

    /* ------------------------------------------------------------------
     *  Style 3 — minimal: paper, thin rules, one big numeral
     * ------------------------------------------------------------------ */
    private fun renderMinimal(
        customerName: String, advisor: String, score: Double,
        percent: Int, zone: FhcZone, priorities: List<Int>, variant: Int
    ): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val (deep, accent) = palette(zone)

        c.drawColor(Color.parseColor("#FCFBF7"))
        c.drawRect(0f, 0f, W.toFloat(), 10f, Paint().apply { color = accent })
        decorate(c, deep, accent, variant, light = true)

        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#14161F")
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        ink.textSize = 30f
        ink.letterSpacing = 0.26f
        c.drawText("INC CRM", W / 2f, 110f, ink)
        ink.letterSpacing = 0f
        ink.textSize = 17f
        ink.alpha = 140
        c.drawText("FINANCIAL HEALTH CHECK-UP", W / 2f, 142f, ink)
        ink.alpha = 255

        // thin circle around the numeral
        c.drawCircle(
            W / 2f, 400f, 190f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = accent
                alpha = 120
            }
        )
        val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = deep
            typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL)
            textSize = 150f
            textAlign = Paint.Align.CENTER
        }
        c.drawText(String.format(Locale.ROOT, "%.1f", score), W / 2f, 445f, scorePaint)
        ink.textSize = 20f
        ink.alpha = 160
        c.drawText("OUT OF 50", W / 2f, 500f, ink)
        ink.alpha = 255

        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        c.drawText(zoneLine(zone), W / 2f, 640f, accentPaint)

        ink.textSize = 44f
        ink.typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        c.drawText(customerName.ifBlank { "Customer" }.uppercase(), W / 2f, 700f, ink)
        ink.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        ink.textAlign = Paint.Align.LEFT

        var y = 800f
        accentPaint.textSize = 17f
        accentPaint.letterSpacing = 0.16f
        accentPaint.textAlign = Paint.Align.LEFT
        c.drawText("TOP 3 PRIORITIES", 90f, y, accentPaint)
        accentPaint.letterSpacing = 0f
        y += 16f
        c.drawLine(90f, y, W - 90f, y, Paint().apply { color = accent; alpha = 110; strokeWidth = 2f })

        val body = Paint(ink).apply { textSize = 27f; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
        val sub = Paint(ink).apply { textSize = 22f; alpha = 180 }
        var row = 0
        for (n in priorities.take(3)) {
            val q = Fhc.questions.firstOrNull { it.n == n } ?: continue
            row++
            y += 58f
            accentPaint.textSize = 22f
            c.drawText("$row.", 90f, y, accentPaint)
            c.drawText(q.title[0], 130f, y, body)
            y += 30f
            for (line in wrap(q.fix[0], sub, W - 230f).take(2)) {
                c.drawText(line, 130f, y, sub)
                y += 26f
            }
        }

        c.drawLine(90f, H - 120f, W - 90f, H - 120f, Paint().apply { color = accent; alpha = 110; strokeWidth = 2f })
        sub.textSize = 20f
        c.drawText(SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date()), 90f, H - 80f, sub)
        if (advisor.isNotBlank()) {
            accentPaint.textSize = 21f
            accentPaint.textAlign = Paint.Align.CENTER
            c.drawText(advisor, W / 2f, H - 80f, accentPaint)
            accentPaint.textAlign = Paint.Align.LEFT
        }
        sub.textAlign = Paint.Align.RIGHT
        c.drawText("INC CRM", W - 90f, H - 80f, sub)
        return bmp
    }

    /* ------------------------------------------------------------------
     *  Style 4 — banner: accent band across the top
     * ------------------------------------------------------------------ */
    private fun renderBanner(
        customerName: String, advisor: String, score: Double,
        percent: Int, zone: FhcZone, priorities: List<Int>, variant: Int
    ): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val (deep, accent) = palette(zone)

        c.drawColor(deep)
        c.drawRect(
            0f, 0f, W.toFloat(), 250f,
            Paint().apply {
                shader = LinearGradient(
                    0f, 0f, W.toFloat(), 250f,
                    intArrayOf(blend(deep, accent, 0.55f), blend(deep, accent, 0.20f)),
                    null, Shader.TileMode.CLAMP
                )
            }
        )

        c.save()
        c.clipRect(0f, 0f, W.toFloat(), 250f)
        decorate(c, deep, accent, variant, light = false)
        c.restore()

        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            textAlign = Paint.Align.LEFT
        }
        white.textSize = 30f
        white.letterSpacing = 0.24f
        c.drawText("INC CRM", 80f, 96f, white)
        white.letterSpacing = 0f
        white.textSize = 17f
        white.alpha = 190
        c.drawText("FINANCIAL HEALTH CHECK-UP", 80f, 128f, white)
        white.alpha = 255

        // score block on the right of the band
        val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            textSize = 110f
            textAlign = Paint.Align.RIGHT
        }
        c.drawText(String.format(Locale.ROOT, "%.1f", score), W - 80f, 150f, scorePaint)
        white.textAlign = Paint.Align.RIGHT
        white.textSize = 20f
        white.alpha = 200
        c.drawText("out of 50 · $percent%", W - 80f, 186f, white)
        white.alpha = 255
        white.textAlign = Paint.Align.LEFT

        white.textSize = 52f
        white.typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        c.drawText(customerName.ifBlank { "Customer" }.uppercase(), 80f, 340f, white)
        white.typeface = Typeface.create("sans-serif", Typeface.NORMAL)

        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            textSize = 26f
        }
        c.drawText(zoneLine(zone), 80f, 390f, gold)

        c.drawLine(80f, 440f, W - 80f, 440f, Paint().apply { color = accent; alpha = 110; strokeWidth = 2f })

        var y = 520f
        gold.textSize = 18f
        gold.letterSpacing = 0.14f
        c.drawText("TOP 3 PRIORITIES", 80f, y, gold)
        gold.letterSpacing = 0f

        val body = Paint(white).apply { textSize = 30f; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
        val sub = Paint(white).apply { textSize = 23f; alpha = 185 }
        var row = 0
        for (n in priorities.take(3)) {
            val q = Fhc.questions.firstOrNull { it.n == n } ?: continue
            row++
            y += 76f
            gold.textSize = 26f
            c.drawText("$row.", 80f, y, gold)
            c.drawText(q.title[0], 124f, y, body)
            y += 32f
            for (line in wrap(q.fix[0], sub, W - 210f).take(2)) {
                c.drawText(line, 124f, y, sub)
                y += 28f
            }
        }

        sub.textSize = 20f
        c.drawText(SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date()), 80f, H - 70f, sub)
        if (advisor.isNotBlank()) {
            gold.textSize = 21f
            gold.textAlign = Paint.Align.CENTER
            c.drawText(advisor, W / 2f, H - 70f, gold)
            gold.textAlign = Paint.Align.LEFT
        }
        sub.textAlign = Paint.Align.RIGHT
        c.drawText("INC CRM", W - 80f, H - 70f, sub)
        return bmp
    }

    /** variant 0 plain · 1 glow · 2 texture */
    private fun decorate(c: Canvas, deep: Int, accent: Int, variant: Int, light: Boolean) {
        when (variant) {
            1 -> {
                val glow = RadialGradient(
                    W * 0.5f, H * 0.18f, W * 0.85f,
                    blend(if (light) 0xFFFFFFFF.toInt() else deep, accent, if (light) 0.10f else 0.30f),
                    Color.TRANSPARENT, Shader.TileMode.CLAMP
                )
                c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), Paint().apply { shader = glow })
            }
            2 -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accent
                    alpha = if (light) 26 else 34
                    strokeWidth = 1.6f
                }
                var x = -H.toFloat()
                while (x < W) {
                    c.drawLine(x, 0f, x + H, H.toFloat(), p)
                    x += 46f
                }
            }
        }
    }

    private fun palette(zone: FhcZone): Pair<Int, Int> = when (zone) {
        FhcZone.GREEN -> 0xFF07281B.toInt() to 0xFF34D399.toInt()
        FhcZone.AMBER -> 0xFF2A1D06.toInt() to 0xFFF0B429.toInt()
        else -> 0xFF2B0B0B.toInt() to 0xFFF87171.toInt()
    }

    private fun zoneLine(zone: FhcZone): String = when (zone) {
        FhcZone.GREEN -> "EXCELLENT FINANCIAL HEALTH"
        FhcZone.AMBER -> "NEEDS STRUCTURED PLANNING"
        else -> "NEEDS URGENT ATTENTION"
    }

    private fun drawSplitFooter(c: Canvas, advisor: String, accent: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B1E2B")
            alpha = 150
            textSize = 20f
        }
        c.drawText(SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date()), W * 0.40f + 56f, H - 50f, p)
        if (advisor.isNotBlank()) {
            val a = Paint(p).apply { color = accent; alpha = 255; textAlign = Paint.Align.CENTER }
            c.drawText(advisor, W * 0.72f, H - 50f, a)
        }
        p.textAlign = Paint.Align.RIGHT
        c.drawText("INC CRM", W - 60f, H - 50f, p)
    }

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
