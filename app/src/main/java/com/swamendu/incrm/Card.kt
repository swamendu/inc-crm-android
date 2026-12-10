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
    val logoPath: String = "",
    val templateId: Int = 0,
    val photoScale: Float = 1f,
    val nameScale: Float = 1f,
    val bodyScale: Float = 1f,
    val bodyFont: Int = 0,
    val logoScale: Float = 1f,
    val logoOffsetX: Float = 0f,
    val logoOffsetY: Float = 0f,
    val textOffsetX: Float = 0f,
    val textOffsetY: Float = 0f,
    val titleScale: Float = 1f,
    val phoneScale: Float = 1f,
    val addressScale: Float = 1f,
    val wallpaperPath: String = "",
    val wallpaperOverlay: Float = 0.55f,
    val photoPanX: Float = 0f,
    val photoPanY: Float = 0f,
    val photoZoom: Float = 1f,
    val nameBold: Boolean = true,
    val nameItalic: Boolean = false,
    val fontFamily: Int = 0
)

data class CardTemplate(
    val id: Int,
    val name: String,
    val background: Int,
    val ink: Int,
    val accent: Int,
    val layout: Int,
    val style: Int = 0   // 0 solid · 1 gradient · 2 grid · 3 dots · 4 aurora
)

object CardTemplates {

    private val palettes = listOf(
        Triple("Indigo", 0xFF1B1E4A.toInt(), 0xFF9BA6FF.toInt()),
        Triple("Navy", 0xFF0F2A43.toInt(), 0xFF5EC8F5.toInt()),
        Triple("Forest", 0xFF14342B.toInt(), 0xFF6EE7B7.toInt()),
        Triple("Maroon", 0xFF3B1219.toInt(), 0xFFFCA5A5.toInt()),
        Triple("Gold", 0xFF2B2113.toInt(), 0xFFE9C46A.toInt()),
        Triple("Charcoal", 0xFF111111.toInt(), 0xFFD4D4D8.toInt()),
        Triple("Midnight", 0xFF0B1020.toInt(), 0xFF8FA2FF.toInt()),
        Triple("Emerald", 0xFF06301F.toInt(), 0xFF4ADE80.toInt()),
        Triple("Burgundy", 0xFF2A0A14.toInt(), 0xFFFB7185.toInt()),
        Triple("Copper", 0xFF2A1608.toInt(), 0xFFF0A868.toInt()),
        Triple("Slate", 0xFF1F2937.toInt(), 0xFFCBD5E1.toInt()),
        Triple("Ivory", 0xFFF5F1E8.toInt(), 0xFF8A6D3B.toInt()),
        Triple("Sandstone", 0xFF3A2A1A.toInt(), 0xFFE8C39E.toInt()),
        Triple("Teal", 0xFF0B3B3C.toInt(), 0xFF5EEAD4.toInt()),
        Triple("Plum", 0xFF2E1065.toInt(), 0xFFC4B5FD.toInt()),
        Triple("Graphite", 0xFF1A1A1C.toInt(), 0xFFBFC3CC.toInt()),
        Triple("Rust", 0xFF3A1608.toInt(), 0xFFFF9E6D.toInt()),
        Triple("Olive", 0xFF232B10.toInt(), 0xFFC4D97F.toInt()),
        Triple("Sapphire", 0xFF0B1F4B.toInt(), 0xFF7FA8FF.toInt()),
        Triple("Rosewood", 0xFF3B0F14.toInt(), 0xFFFFA3B1.toInt()),
        Triple("Moss", 0xFF1C2A16.toInt(), 0xFFA3D977.toInt()),
        Triple("Steel", 0xFF243040.toInt(), 0xFFA9BBD1.toInt()),
        Triple("Amber", 0xFF3A2606.toInt(), 0xFFFFC861.toInt()),
        Triple("Cobalt", 0xFF0A2472.toInt(), 0xFF7FA9FF.toInt()),
        Triple("Terracotta", 0xFF3A1B12.toInt(), 0xFFF49A7B.toInt()),
        Triple("Jade", 0xFF0B3327.toInt(), 0xFF7FE3C0.toInt()),
        Triple("Wine", 0xFF2E0A1A.toInt(), 0xFFE58AA6.toInt()),
        Triple("Cocoa", 0xFF2B1B12.toInt(), 0xFFD9B08C.toInt()),
        Triple("Arctic", 0xFFE8F1F5.toInt(), 0xFF2C6E8F.toInt()),
        Triple("Dusk", 0xFF1B1638.toInt(), 0xFFA99BFF.toInt()),
        Triple("Sunrise", 0xFF3A1E08.toInt(), 0xFFFFB86B.toInt()),
        Triple("Sea", 0xFF0A2F35.toInt(), 0xFF6FD9E8.toInt()),
        Triple("Clay", 0xFF33231B.toInt(), 0xFFE0B49A.toInt()),
        Triple("Velvet", 0xFF241033.toInt(), 0xFFC9A0FF.toInt()),
        Triple("Pine", 0xFF0E2A1B.toInt(), 0xFF7ADFA0.toInt()),
        Triple("Bronze", 0xFF2E2011.toInt(), 0xFFD9A85C.toInt()),
        Triple("Storm", 0xFF1B2028.toInt(), 0xFF9FB0C4.toInt()),
        Triple("Blush", 0xFFF7E9E9.toInt(), 0xFFA34A5B.toInt()),
        Triple("Mint", 0xFFEAF7F0.toInt(), 0xFF2E7D5B.toInt()),
        Triple("Ink", 0xFF0A0A0F.toInt(), 0xFFC9CEDA.toInt())
    )

    /** Eight genuinely different arrangements, not just colours. */
    private val layouts = listOf(
        "Band", "Side", "Minimal", "Diagonal",
        "Photo left", "Bottom band", "Banner", "Footer bar",
        "Duotone", "Strip", "Corner",
        "Split", "Spine", "Block"
    )

    /** 8 layouts x 6 palettes = 48 templates, each a different arrangement. */
    val all: List<CardTemplate> = buildList {
        var id = 0
        for (layout in layouts.indices) {
            for ((index, p) in palettes.withIndex()) {
                val (name, bg, accent) = p
                add(
                    CardTemplate(
                        id = id,
                        name = "$name ${layouts[layout]}",
                        background = bg,
                        ink = if (isLight(bg)) 0xFF14161F.toInt() else 0xFFFFFFFF.toInt(),
                        accent = accent,
                        layout = layout,
                        style = when (index) {
                            1 -> 1   // Navy   -> gradient
                            2 -> 2   // Forest -> grid
                            4 -> 4   // Gold   -> aurora glow
                            else -> 0
                        }
                    )
                )
                id++
            }
        }
    }

    /** Exposed so the builder can show layouts and colours as separate choices. */
    val layoutNames: List<String> = layouts
    val paletteCount: Int = palettes.size

    /** Relative luminance, so a light card gets dark text instead of white. */
    fun isLight(argb: Int): Boolean {
        fun ch(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
        }
        val r = ch((argb shr 16) and 0xFF)
        val g = ch((argb shr 8) and 0xFF)
        val b = ch(argb and 0xFF)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b > 0.45
    }

    fun byId(id: Int): CardTemplate = all.firstOrNull { it.id == id } ?: all.first()
}

object CardRenderer {

    /** Set at the start of render() so every layout can honour the crop. */
    private var activeProfile: CardProfile? = null


    const val W = 1050
    const val H = 600

    fun render(
        profile: CardProfile,
        template: CardTemplate,
        photo: Bitmap?,
        cardTypeface: Typeface? = null
    ): Bitmap {
        activeProfile = profile
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(template.background)
        drawBackdrop(c, template)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = template.accent }
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.ink
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        // a chosen wallpaper replaces the flat colour, under a scrim so text stays readable
        val wallpaper = loadPhoto(profile.wallpaperPath)
        if (wallpaper != null) {
            val src = android.graphics.Rect(0, 0, wallpaper.width, wallpaper.height)
            c.drawBitmap(wallpaper, src, RectF(0f, 0f, W.toFloat(), H.toFloat()),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            val scrim = Paint().apply { color = android.graphics.Color.BLACK }
            scrim.alpha = (profile.wallpaperOverlay.coerceIn(0f, 0.92f) * 255).toInt()
            c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), scrim)
        }

        val logo = loadPhoto(profile.logoPath)
        when (template.layout) {
            0 -> { // band across the top, photo right
                c.drawRect(0f, 0f, W.toFloat(), 14f, accent)
                drawPhoto(c, photo, RectF(W - 250f, 90f, W - 70f, 270f), 24f, scale = profile.photoScale)
                drawText(c, ink, profile, 64f, 120f, W - 320f, accent, cardTypeface = cardTypeface)
            }
            1 -> { // accent panel down the right
                c.drawRect(W * 0.62f, 0f, W.toFloat(), H.toFloat(), accent)
                drawPhoto(c, photo, RectF(W * 0.62f + 60f, H / 2f - 90f, W * 0.62f + 250f, H / 2f + 100f), 0f, circle = true, scale = profile.photoScale)
                drawText(c, ink, profile, 64f, 130f, W * 0.55f, accent, cardTypeface = cardTypeface)
            }
            2 -> { // minimal: centred rule, small portrait
                c.drawRect(W / 2f - 40f, 96f, W / 2f + 40f, 102f, accent)
                drawText(c, ink, profile, 90f, 140f, W - 180f, accent, centered = true, cardTypeface = cardTypeface)
                drawPhoto(c, photo, RectF(W / 2f - 46f, H - 150f, W / 2f + 46f, H - 58f), 0f, circle = true, scale = profile.photoScale)
            }
            3 -> { // diagonal
                val p = Path().apply {
                    moveTo(W * 0.58f, 0f)
                    lineTo(W.toFloat(), 0f)
                    lineTo(W.toFloat(), H.toFloat())
                    lineTo(W * 0.38f, H.toFloat())
                    close()
                }
                c.drawPath(p, accent)
                drawPhoto(c, photo, RectF(W * 0.66f, H / 2f - 95f, W * 0.66f + 190f, H / 2f + 95f), 0f, circle = true, scale = profile.photoScale)
                drawText(c, ink, profile, 64f, 130f, W * 0.38f, accent, cardTypeface = cardTypeface)
            }
            4 -> { // photo on the left, text on the right
                val box = RectF(0f, 0f, W * 0.42f, H.toFloat())
                drawPhoto(c, photo, box, 0f, scale = profile.photoScale)
                c.drawRect(W * 0.42f, 0f, W * 0.42f + 6f, H.toFloat(), accent)
                drawText(c, ink, profile, W * 0.42f + 46f, 140f, W * 0.53f, accent, cardTypeface = cardTypeface)
            }
            5 -> { // bottom band: portrait above, a solid band of colour below
                val bandTop = H * 0.58f
                fillPhoto(c, photo, RectF(0f, 0f, W.toFloat(), bandTop), profile.photoPanX, profile.photoPanY, profile.photoZoom)
                c.drawRect(0f, bandTop, W.toFloat(), H.toFloat(), accent)
                // text on the band, in ink that contrasts with it
                val bandInk = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (CardTemplates.isLight(template.accent)) 0xFF14161F.toInt()
                    else 0xFFFFFFFF.toInt()
                    typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                }
                val bandAccent = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (CardTemplates.isLight(template.accent)) 0xFF3A3F52.toInt()
                    else 0xFFDDE3FF.toInt()
                }
                drawText(
                    c, bandInk, profile, 64f, bandTop + 76f, W - 128f,
                    bandAccent, cardTypeface = cardTypeface
                )
            }
            6 -> { // banner: a solid band of colour across the top, portrait below it
                val bandH = H * 0.26f
                c.drawRect(0f, 0f, W.toFloat(), bandH, accent)
                val bandInk = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (CardTemplates.isLight(template.accent)) 0xFF14161F.toInt()
                    else 0xFFFFFFFF.toInt()
                    typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
                    textSize = 34f
                    letterSpacing = 0.18f
                }
                c.drawText("INC CRM", 64f, bandH / 2f + 12f, bandInk)
                drawText(c, ink, profile, 64f, bandH + 92f, W - 330f, accent, cardTypeface = cardTypeface)
                drawPhoto(c, photo, RectF(W - 300f, bandH + 40f, W - 60f, H - 40f), 18f, scale = profile.photoScale)
            }
            8 -> { // duotone: tinted portrait on the left half, words on the right
                val half = W * 0.46f
                if (photo != null) {
                    c.save()
                    c.clipRect(0f, 0f, half, H.toFloat())
                    fillPhoto(c, photo, RectF(0f, 0f, half, H.toFloat()), profile.photoPanX, profile.photoPanY, profile.photoZoom)
                    c.drawRect(0f, 0f, half, H.toFloat(),
                        Paint().apply { color = template.accent; alpha = 110 })
                    c.restore()
                }
                drawText(c, ink, profile, half + 44f, 150f, W - half - 90f, accent, cardTypeface = cardTypeface)
            }
            9 -> { // strip: a narrow portrait down the right edge
                val stripW = W * 0.26f
                if (photo != null) {
                    fillPhoto(c, photo, RectF(W - stripW, 0f, W.toFloat(), H.toFloat()), profile.photoPanX, profile.photoPanY, profile.photoZoom)
                }
                c.drawRect(W - stripW - 8f, 0f, W - stripW, H.toFloat(), accent)
                drawText(c, ink, profile, 64f, 140f, W - stripW - 130f, accent, cardTypeface = cardTypeface)
            }
            10 -> { // corner: a rounded portrait in the top right
                drawPhoto(
                    c, photo,
                    RectF(W - 300f, 70f, W - 70f, 300f), 22f,
                    scale = profile.photoScale
                )
                drawText(c, ink, profile, 64f, 150f, W - 380f, accent, cardTypeface = cardTypeface)
            }
            11 -> { // split: portrait on the left, words on the right
                val half = W * 0.44f
                fillPhoto(c, photo, RectF(0f, 0f, half, H.toFloat()), profile.photoPanX, profile.photoPanY, profile.photoZoom)
                c.drawRect(half, 0f, half + 6f, H.toFloat(), accent)
                drawText(c, ink, profile, half + 44f, 150f, W - half - 90f, accent, cardTypeface = cardTypeface)
            }
            12 -> { // spine: a colour spine down the left edge
                c.drawRect(0f, 0f, 18f, H.toFloat(), accent)
                drawText(c, ink, profile, 62f, 140f, W - 340f, accent, cardTypeface = cardTypeface)
                drawPhoto(c, photo, RectF(W - 280f, H - 250f, W - 50f, H - 40f), 16f, scale = profile.photoScale)
            }
            13 -> { // block: a solid square of colour behind the portrait
                c.drawRect(W - 330f, 60f, W - 50f, 340f, accent)
                drawPhoto(c, photo, RectF(W - 300f, 90f, W - 80f, 310f), 0f, scale = profile.photoScale)
                drawText(c, ink, profile, 64f, 150f, W - 400f, accent, cardTypeface = cardTypeface)
            }
            else -> { // accent bar along the bottom
                c.drawRect(0f, H - 18f, W.toFloat(), H.toFloat(), accent)
                drawText(c, ink, profile, 64f, 120f, W - 300f, accent, cardTypeface = cardTypeface)
                drawPhoto(c, photo, RectF(W - 250f, 90f, W - 80f, 260f), 20f, scale = profile.photoScale)
            }
        }

        // small company logo, bottom-right, always clear of the text block
        if (logo != null) {
            // one function decides where the logo is, so the drawing and the
            // touch handler can never disagree about it
            val box = logoBox(profile, template.layout, W.toFloat(), H.toFloat())
            c.save()
            val clip = Path().apply { addRoundRect(box, 10f, 10f, Path.Direction.CW) }
            c.clipPath(clip)
            val src = android.graphics.Rect(0, 0, logo.width, logo.height)
            c.drawBitmap(logo, src, box, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            c.restore()
        }

        // thin footer
        val foot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.accent
            alpha = 140
            textSize = 18f
        }
        val footX = when (template.layout) {
            4 -> W * 0.42f + 46f      // photo left: wordmark on the right
            11 -> W * 0.44f + 46f     // split: photo left
            8 -> W * 0.46f + 46f      // duotone: photo left
            else -> 64f
        }
        c.drawText("INC CRM", footX, H - 26f, foot)
        return bmp
    }

    private fun drawBackdrop(c: Canvas, t: CardTemplate) {
        val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = t.accent }
        when (t.style) {
            1 -> {
                val grad = android.graphics.LinearGradient(
                    0f, 0f, W.toFloat(), H.toFloat(),
                    intArrayOf(t.background, blend(t.background, t.accent, 0.28f), t.background),
                    floatArrayOf(0f, 0.5f, 1f), android.graphics.Shader.TileMode.CLAMP
                )
                c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), Paint().apply { this.shader = grad })
            }
            2 -> {
                accent.alpha = 22
                accent.strokeWidth = 1.5f
                var x = 0f
                while (x < W) { c.drawLine(x, 0f, x, H.toFloat(), accent); x += 42f }
                var y = 0f
                while (y < H) { c.drawLine(0f, y, W.toFloat(), y, accent); y += 42f }
            }
            3 -> {
                accent.alpha = 26
                var y = 24f
                while (y < H) {
                    var x = 24f
                    while (x < W) { c.drawCircle(x, y, 2.6f, accent); x += 40f }
                    y += 40f
                }
            }
            else -> {
                val glow = android.graphics.RadialGradient(
                    W * 0.78f, H * 0.18f, W * 0.75f,
                    blend(t.background, t.accent, 0.45f), t.background,
                    android.graphics.Shader.TileMode.CLAMP
                )
                c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), Paint().apply { this.shader = glow })
            }
        }
    }

    private fun blend(base: Int, accent: Int, amount: Float): Int {
        fun ch(shift: Int): Int {
            val b = (base shr shift) and 0xFF
            val a = (accent shr shift) and 0xFF
            return (b + (a - b) * amount).toInt().coerceIn(0, 255)
        }
        return android.graphics.Color.argb(255, ch(16), ch(8), ch(0))
    }

    /** Fills [dst] with the photo, centre-cropped so it is never stretched. */
    private fun fillPhoto(c: Canvas, photo: Bitmap?, rawDst: RectF, panX: Float = 0f, panY: Float = 0f, zoom: Float = 1f) {
        if (photo == null) return
        // a portrait must never touch the card edge: the rounded corner would
        // slice into it. Inset whichever sides reach the boundary.
        val margin = 1050f * 0.03f
        val dst = RectF(rawDst)
        if (dst.left <= 1f) dst.left += margin
        if (dst.top <= 1f) dst.top += margin
        if (dst.right >= 1049f) dst.right -= margin
        if (dst.bottom >= 599f) dst.bottom -= margin
        val srcW = photo.width.toFloat()
        val srcH = photo.height.toFloat()
        val scale = maxOf(dst.width() / srcW, dst.height() / srcH) * zoom
        val cropW = (dst.width() / scale).coerceAtMost(srcW)
        val cropH = (dst.height() / scale).coerceAtMost(srcH)
        val maxDx = (srcW - cropW) / 2f
        val maxDy = (srcH - cropH) / 2f
        val cx = srcW / 2f + (panX.coerceIn(-1f, 1f) * maxDx)
        // head-and-shoulders: a face sits in the upper third, so a centred crop
        // takes the forehead off. Start at 30% down the picture instead of 50%.
        val cy = srcH * 0.30f + (panY.coerceIn(-1f, 1f) * maxDy)
        val left = (cx - cropW / 2f).coerceIn(0f, srcW - cropW)
        val top = (cy - cropH / 2f).coerceIn(0f, srcH - cropH)
        val src = android.graphics.Rect(
            left.toInt(), top.toInt(), (left + cropW).toInt(), (top + cropH).toInt()
        )
        c.drawBitmap(photo, src, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    }

    private fun drawPhoto(
        c: Canvas,
        photo: Bitmap?,
        rawBox: RectF,
        radius: Float,
        circle: Boolean = false,
        scale: Float = 1f
    ) {
        val crop = activeProfile
        val zoom = crop?.photoZoom ?: 1f
        // the frame never changes size: zoom enlarges the picture inside it
        val box = RectF(rawBox)
        if (scale != 1f) {
            val cx = box.centerX(); val cy = box.centerY()
            val halfW = box.width() / 2f * scale
            val halfH = box.height() / 2f * scale
            box.set(cx - halfW, cy - halfH, cx + halfW, cy + halfH)
        }
        val clip = Path()
        if (circle) clip.addCircle(box.centerX(), box.centerY(), minOf(box.width(), box.height()) / 2f, Path.Direction.CW)
        else clip.addRoundRect(box, radius, radius, Path.Direction.CW)

        c.save()
        c.clipPath(clip)
        if (photo != null) {
            val src = android.graphics.Rect(0, 0, photo.width, photo.height)
            // centre-crop
            val fit = maxOf(box.width() / src.width().toFloat(), box.height() / src.height().toFloat())
            val scale = fit * zoom
            val dw = src.width() * scale
            val dh = src.height() * scale
            val panX = (crop?.photoPanX ?: 0f) * box.width() * 0.5f
            val panY = (crop?.photoPanY ?: 0f) * box.height() * 0.5f
            val dst = RectF(
                box.centerX() - dw / 2f + panX, box.centerY() - dh / 2f + panY,
                box.centerX() + dw / 2f + panX, box.centerY() + dh / 2f + panY
            )
            c.drawBitmap(photo, src, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(40, 255, 255, 255) }
            c.drawRect(box, p)
        }
        c.restore()
    }

    /** Where the portrait sits, per layout, in card coordinates. */
    fun photoBox(layout: Int, w: Float, h: Float): RectF = when (layout) {
        4, 8 -> RectF(0f, 0f, w * 0.46f, h)                 // portrait on the left
        11 -> RectF(0f, 0f, w * 0.44f, h)                   // split
        2 -> RectF(w * 0.62f, 0f, w, h * 0.45f)             // minimal: small, top right
        5 -> RectF(w * 0.60f, h * 0.15f, w, h * 0.85f)      // bottom band
        12 -> RectF(w * 0.55f, h * 0.45f, w, h)             // spine: bottom right
        else -> RectF(w * 0.58f, 0f, w, h)                  // everything else: right
    }

    /** Which element a touch at (x, y) should move. */
    fun hitTest(profile: CardProfile, layout: Int, x: Float, y: Float, w: Float, h: Float): String {
        if (profile.logoPath.isNotBlank()) {
            val lb = logoBox(profile, layout, w, h)
            val pad = 16f * (w / 1050f)
            if (x >= lb.left - pad && x <= lb.right + pad &&
                y >= lb.top - pad && y <= lb.bottom + pad
            ) return "logo"
        }
        val pb = photoBox(layout, w, h)
        if (pb.contains(x, y)) return "photo"
        return "words"
    }

    /** The logo's rectangle, in card coordinates. Shared by the renderer and the editor. */
    fun logoBox(profile: CardProfile, layout: Int, w: Float, h: Float): RectF {
        val side = (w * 0.14f * profile.logoScale).coerceIn(w * 0.07f, w * 0.30f)
        val onRight = layout !in listOf(1, 8, 9, 12, 13)
        val margin = 70f
        val x0 = if (onRight) w - side - margin else margin
        val y0 = when {
            layout == 5 -> h - side - 52f
            !onRight -> h - side - 74f
            else -> h - side - 40f
        }
        val left = (x0 + profile.logoOffsetX * w).coerceIn(8f, w - side - 8f)
        val top = (y0 + profile.logoOffsetY * h).coerceIn(8f, h - side - 8f)
        return RectF(left, top, left + side, top + side)
    }

    private fun drawText(
        c: Canvas,
        ink: Paint,
        profile: CardProfile,
        x: Float,
        yStart: Float,
        maxWidth: Float,
        accent: Paint,
        centered: Boolean = false,
        cardTypeface: Typeface? = null
    ) {
        val shiftX = profile.textOffsetX * W
        val shiftY = profile.textOffsetY * H
        var y = yStart + shiftY
        val left = x + shiftX

        val style = when {
            profile.nameBold && profile.nameItalic -> Typeface.BOLD_ITALIC
            profile.nameBold -> Typeface.BOLD
            profile.nameItalic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        ink.typeface = cardTypeface ?: Typeface.create(CardFonts.family(profile.fontFamily), style)
        val requested = 46f * profile.nameScale
        val nameText = profile.name.ifBlank { "Your name" }

        // shrink to fit before ever truncating: a cut-off name is worse than a smaller one
        var size = requested
        ink.textSize = size
        while (size > 18f && ink.measureText(nameText) > maxWidth) {
            size -= 1f
            ink.textSize = size
        }
        ink.color = ink.color
        val namePaint = Paint(ink)
        drawFitted(c, nameText, left, y, maxWidth, namePaint, centered)
        y += size + 6f

        if (profile.title.isNotBlank()) {
            val t = Paint(accent).apply {
                textSize = 24f * profile.bodyScale * profile.titleScale
                typeface = Typeface.create(CardFonts.family(profile.bodyFont), Typeface.NORMAL)
            }
            drawFitted(c, profile.title, left, y, maxWidth, t, centered)
            y += 24f * profile.bodyScale * profile.titleScale + 10f
        }

        y += 14f
        val body = Paint(ink).apply {
            textSize = 23f * profile.bodyScale
            alpha = 220
            typeface = Typeface.create(CardFonts.family(profile.bodyFont), Typeface.NORMAL)
        }
        for ((line, mult) in listOf(
            profile.phone to profile.phoneScale,
            profile.email to 1f,
            profile.address to profile.addressScale
        )) {
            if (line.isBlank()) continue
            val base = 23f * profile.bodyScale * mult
            var size = base
            body.textSize = size
            // shrink before truncating: a cut-off address loses information
            while (size > 12f && body.measureText(line) > maxWidth) {
                size -= 1f
                body.textSize = size
            }
            drawFitted(c, line, left, y, maxWidth, body, centered)
            y += size + 9f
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

/** The typeface families Android actually ships, plus their style variants. */
object CardFonts {

    data class Family(val label: String, val name: String)

    val families: List<Family> = listOf(
        Family("Sans", "sans-serif"),
        Family("Condensed", "sans-serif-condensed"),
        Family("Light", "sans-serif-light"),
        Family("Thin", "sans-serif-thin"),
        Family("Medium", "sans-serif-medium"),
        Family("Black", "sans-serif-black"),
        Family("Smallcaps", "sans-serif-smallcaps"),
        Family("Serif", "serif"),
        Family("Serif Mono", "serif-monospace"),
        Family("Mono", "monospace"),
        Family("Casual", "casual"),
        Family("Cursive", "cursive")
    )

    val styles = listOf("Regular" to 0, "Bold" to 1, "Italic" to 2, "Bold Italic" to 3)

    /** Real typefaces shipped inside the app (all SIL Open Font Licence). */
    data class Bundled(val label: String, val file: String)

    val bundled: List<Bundled> = listOf(
        Bundled("Poppins", "poppins_regular.ttf"),
        Bundled("Montserrat", "montserrat.ttf"),
        Bundled("Playfair", "playfair.ttf"),
        Bundled("Lora", "lora.ttf"),
        Bundled("Oswald", "oswald.ttf"),
        Bundled("Cinzel", "cinzel.ttf"),
        Bundled("Dancing", "dancing.ttf"),
        Bundled("Rubik", "rubik.ttf"),
        Bundled("Space Mono", "spacemono_regular.ttf"),
        Bundled("Bebas", "bebas.ttf"),
        Bundled("Abril", "abril.ttf"),
        Bundled("Righteous", "righteous.ttf"),
        Bundled("Archivo", "archivo.ttf")
    )

    /** System families first, then the bundled ones. */
    val totalCount: Int get() = families.size + bundled.size

    fun labelFor(index: Int): String =
        if (index < families.size) families[index].label
        else bundled.getOrNull(index - families.size)?.label ?: "Sans"

    private val cache = HashMap<Int, Typeface>()

    fun typefaceFor(ctx: android.content.Context, index: Int, bold: Boolean, italic: Boolean): Typeface {
        val style = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        if (index < families.size) return Typeface.create(family(index), style)

        val b = bundled.getOrNull(index - families.size) ?: return Typeface.create("sans-serif", style)
        val base = cache.getOrPut(b.label.hashCode()) {
            runCatching {
                Typeface.createFromAsset(ctx.assets, "fonts/${b.file}")
            }.getOrDefault(Typeface.create("sans-serif", Typeface.NORMAL))
        }
        return Typeface.create(base, style)
    }

    fun family(index: Int): String =
        families.getOrNull(index)?.name ?: "sans-serif"

    fun typeface(familyIndex: Int, bold: Boolean, italic: Boolean): Typeface {
        val style = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        return Typeface.create(family(familyIndex), style)
    }
}
