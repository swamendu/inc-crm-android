package com.swamendu.incrm

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import java.io.File

/** What goes on the card. Kept on the device, never uploaded. */
data class CardProfile(
    val name: String = "",
    val title: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val photoPath: String = "",
    val templateId: Int = 0
)

data class CardTemplate(
    val id: Int,
    val name: String,
    val background: Int,
    val ink: Int,
    val accent: Int,
    val layout: Int
)

object CardTemplates {

    private val palettes = listOf(
        Triple("Indigo", 0xFF1B1E4A.toInt(), 0xFF9BA6FF.toInt()),
        Triple("Navy", 0xFF0F2A43.toInt(), 0xFF5EC8F5.toInt()),
        Triple("Forest", 0xFF14342B.toInt(), 0xFF6EE7B7.toInt()),
        Triple("Maroon", 0xFF3B1219.toInt(), 0xFFFCA5A5.toInt()),
        Triple("Slate", 0xFF1F2937.toInt(), 0xFFCBD5E1.toInt()),
        Triple("Gold", 0xFF2B2113.toInt(), 0xFFE9C46A.toInt()),
        Triple("Teal", 0xFF0B3B3C.toInt(), 0xFF5EEAD4.toInt()),
        Triple("Plum", 0xFF2E1065.toInt(), 0xFFC4B5FD.toInt()),
        Triple("Charcoal", 0xFF111111.toInt(), 0xFFD4D4D8.toInt())
    )

    private val layouts = listOf("Band", "Side panel", "Minimal", "Diagonal")

    /** 9 palettes x 4 layouts = 36 templates. */
    val all: List<CardTemplate> = buildList {
        var id = 0
        for (layout in layouts.indices) {
            for ((name, bg, accent) in palettes) {
                add(
                    CardTemplate(
                        id = id,
                        name = "$name ${layouts[layout]}",
                        background = bg,
                        ink = 0xFFFFFFFF.toInt(),
                        accent = accent,
                        layout = layout
                    )
                )
                id++
            }
        }
    }

    fun byId(id: Int): CardTemplate = all.firstOrNull { it.id == id } ?: all.first()
}

object CardRenderer {

    const val W = 1050
    const val H = 600

    fun render(profile: CardProfile, template: CardTemplate, photo: Bitmap?): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(template.background)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = template.accent }
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.ink
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        when (template.layout) {
            0 -> { // top band
                c.drawRect(0f, 0f, W.toFloat(), 14f, accent)
                drawPhoto(c, photo, RectF(W - 250f, 90f, W - 70f, 270f), 24f)
                drawText(c, ink, profile, 64f, 120f, W - 320f, accent)
            }
            1 -> { // side panel
                c.drawRect(W * 0.62f, 0f, W.toFloat(), H.toFloat(), accent)
                drawPhoto(c, photo, RectF(W * 0.62f + 60f, H / 2f - 90f, W * 0.62f + 250f, H / 2f + 100f), 0f, circle = true)
                drawText(c, ink, profile, 64f, 130f, W * 0.55f, accent)
            }
            2 -> { // minimal, centred rule
                c.drawRect(W / 2f - 40f, 96f, W / 2f + 40f, 102f, accent)
                drawText(c, ink, profile, 90f, 140f, W - 180f, accent, centered = true)
                drawPhoto(c, photo, RectF(W / 2f - 46f, H - 150f, W / 2f + 46f, H - 58f), 0f, circle = true)
            }
            else -> { // diagonal
                val p = Path().apply {
                    moveTo(W * 0.58f, 0f)
                    lineTo(W.toFloat(), 0f)
                    lineTo(W.toFloat(), H.toFloat())
                    lineTo(W * 0.38f, H.toFloat())
                    close()
                }
                c.drawPath(p, accent)
                drawPhoto(c, photo, RectF(W * 0.66f, H / 2f - 95f, W * 0.66f + 190f, H / 2f + 95f), 0f, circle = true)
                // 0.38W keeps every text line clear of the slanted edge at all heights
                drawText(c, ink, profile, 64f, 130f, W * 0.38f, accent)
            }
        }

        // thin footer
        val foot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.accent
            alpha = 140
            textSize = 18f
        }
        c.drawText("INC CRM", 64f, H - 26f, foot)
        return bmp
    }

    private fun drawPhoto(
        c: Canvas,
        photo: Bitmap?,
        box: RectF,
        radius: Float,
        circle: Boolean = false
    ) {
        val clip = Path()
        if (circle) clip.addCircle(box.centerX(), box.centerY(), minOf(box.width(), box.height()) / 2f, Path.Direction.CW)
        else clip.addRoundRect(box, radius, radius, Path.Direction.CW)

        c.save()
        c.clipPath(clip)
        if (photo != null) {
            val src = android.graphics.Rect(0, 0, photo.width, photo.height)
            // centre-crop
            val scale = maxOf(box.width() / src.width().toFloat(), box.height() / src.height().toFloat())
            val dw = src.width() * scale
            val dh = src.height() * scale
            val dst = RectF(
                box.centerX() - dw / 2f, box.centerY() - dh / 2f,
                box.centerX() + dw / 2f, box.centerY() + dh / 2f
            )
            c.drawBitmap(photo, src, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(40, 255, 255, 255) }
            c.drawRect(box, p)
        }
        c.restore()
    }

    private fun drawText(
        c: Canvas,
        ink: Paint,
        profile: CardProfile,
        x: Float,
        yStart: Float,
        maxWidth: Float,
        accent: Paint,
        centered: Boolean = false
    ) {
        var y = yStart
        val left = if (centered) x else x

        ink.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        ink.textSize = 46f
        ink.color = ink.color
        val namePaint = Paint(ink)
        drawFitted(c, profile.name.ifBlank { "Your name" }, left, y, maxWidth, namePaint, centered)
        y += 46f

        if (profile.title.isNotBlank()) {
            val t = Paint(accent).apply {
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            drawFitted(c, profile.title, left, y, maxWidth, t, centered)
            y += 34f
        }

        y += 14f
        val body = Paint(ink).apply {
            textSize = 23f
            alpha = 220
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        for (line in listOf(profile.phone, profile.email, profile.address)) {
            if (line.isBlank()) continue
            drawFitted(c, line, left, y, maxWidth, body, centered)
            y += 32f
        }
    }

    private fun drawFitted(
        c: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        paint: Paint,
        centered: Boolean
    ) {
        var t = text
        val ellipsis = "…"
        while (paint.measureText(t) > maxWidth && t.length > 4) {
            t = t.dropLast(2) + ellipsis
        }
        val drawX = if (centered) (W / 2f - paint.measureText(t) / 2f) else x
        c.drawText(t, drawX, y, paint)
    }

    fun loadPhoto(path: String): Bitmap? {
        if (path.isBlank()) return null
        return runCatching {
            val f = File(path)
            if (!f.exists()) return null
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeFile(f.absolutePath, opts)
        }.getOrNull()
    }
}
