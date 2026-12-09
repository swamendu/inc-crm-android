package com.swamendu.incrm

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders the real drawing code to PNGs so a human can look at them.
 * Not an assertion suite — a pair of eyes, run in CI.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class RenderTest {

    private val outDir: File by lazy { File("build/render-check").apply { mkdirs() } }

    private fun save(bitmap: Bitmap, name: String) {
        File(outDir, "$name.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        println("rendered $name  ${bitmap.width}x${bitmap.height}")
    }

    /** A stand-in portrait so photo placements are visible. */
    private fun fakePhoto(): Bitmap {
        val bmp = Bitmap.createBitmap(600, 800, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#2B2F45"))
        c.drawCircle(300f, 300f, 150f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#C9A227") })
        c.drawRoundRect(
            120f, 480f, 480f, 800f, 60f, 60f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#8E7CC3") }
        )
        return bmp
    }

    /** A stand-in company logo, written to a file so the renderer loads it. */
    private fun fakeLogoFile(): String {
        val bmp = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawRoundRect(
            0f, 0f, 240f, 240f, 40f, 40f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#16A34A") }
        )
        val f = File.createTempFile("logo", ".png")
        java.io.FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return f.absolutePath
    }

    @Test
    fun renderCertificates() {
        val priorities = listOf(2, 3, 7)
        for ((score, zone, name) in listOf(
            Triple(45.0, FhcZone.GREEN, "certificate_green_45"),
            Triple(28.0, FhcZone.AMBER, "certificate_amber_28"),
            Triple(20.0, FhcZone.RED, "certificate_red_20")
        )) {
            save(
                Certificate.render(
                    customerName = "MD AFSAR",
                    advisor = "Swamendu Roy",
                    score = score,
                    percent = (score / 50 * 100).toInt(),
                    zone = zone,
                    priorities = priorities
                ),
                name
            )
        }
    }

    @Test
    fun renderCertificateStyles() {
        for ((i, label) in listOf(
            "classic_plain", "split_plain", "minimal_plain", "banner_plain",
            "classic_glow", "split_glow", "minimal_glow", "banner_glow",
            "classic_lines", "split_lines", "minimal_lines", "banner_lines"
        ).withIndex()) {
            save(
                Certificate.render(
                    customerName = "MD AFSAR",
                    advisor = "Swamendu Roy",
                    score = 42.0,
                    percent = 84,
                    zone = FhcZone.GREEN,
                    priorities = listOf(3, 5, 6),
                    style = i % 4,
                    variant = i / 4
                ),
                "cert_variant_${i}_$label"
            )
        }
    }

    /**
     * A small mock of the customers screen drawn with each palette, so the
     * colours can be looked at rather than only measured.
     */
    @Test
    fun contrastForEveryCardPalette() {
        val bad = mutableListOf<String>()
        for (t in CardTemplates.all) {
            val bg = androidx.compose.ui.graphics.Color(t.background)
            val ink = androidx.compose.ui.graphics.Color(t.ink)
            val accent = androidx.compose.ui.graphics.Color(t.accent)
            val nameRatio = com.swamendu.incrm.ui.Themes.contrast(ink, bg)
            val accentRatio = com.swamendu.incrm.ui.Themes.contrast(accent, bg)
            if (nameRatio < 4.5) bad += "${t.name} name ${"%.2f".format(nameRatio)}"
            if (accentRatio < 3.0) bad += "${t.name} accent ${"%.2f".format(accentRatio)}"
        }
        println("card palettes checked: ${CardTemplates.all.size}")
        if (bad.isEmpty()) println("ALL CARD PALETTES PASS") else {
            println("FAILING PALETTES (${bad.size}):")
            bad.distinct().forEach { println("  $it") }
        }
    }

    @Test
    fun renderThemeScreens() {
        for (t in com.swamendu.incrm.ui.Themes.all) {
            for (dark in listOf(false, true)) {
                val sc = com.swamendu.incrm.ui.Themes.scheme(t, dark, false)
                val w = 540
                val h = 760
                val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
                val c = android.graphics.Canvas(bmp)
                fun col(color: androidx.compose.ui.graphics.Color) =
                    android.graphics.Color.argb(
                        (color.alpha * 255).toInt(), (color.red * 255).toInt(),
                        (color.green * 255).toInt(), (color.blue * 255).toInt()
                    )

                c.drawColor(col(sc.background))
                c.drawRect(0f, 0f, w.toFloat(), 96f, android.graphics.Paint().apply { color = col(sc.primary) })

                val onBar = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = col(sc.onPrimary); textSize = 30f
                    typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
                }
                c.drawText("Customers", 20f, 60f, onBar)

                val name = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = col(sc.onSurface); textSize = 26f
                    typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
                }
                val sub = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = col(sc.onSurfaceVariant); textSize = 20f
                }
                val accent = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = col(sc.primary); textSize = 24f
                    typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
                }

                var y = 140f
                for (i in 0 until 5) {
                    c.drawRect(0f, y - 40f, w.toFloat(), y + 46f, android.graphics.Paint().apply { color = col(sc.surface) })
                    c.drawText("BHABESH KUMAR BAL", 20f, y, name)
                    c.drawText("70083 21311", 20f, y + 26f, sub)
                    c.drawText("gap ₹30.0 L", w - 150f, y, accent)
                    val pill = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = col(sc.primaryContainer)
                    }
                    c.drawRoundRect(
                        android.graphics.RectF(w - 90f, y - 26f, w - 20f, y + 6f), 8f, 8f, pill
                    )
                    y += 96f
                }
                save(bmp, "theme_${t.id}_${if (dark) "dark" else "light"}")
            }
        }
    }

    @Test
    fun contrastForEveryTheme() {
        val problems = mutableListOf<String>()
        for (t in com.swamendu.incrm.ui.Themes.all) {
            for (dark in listOf(false, true)) {
                for (amoled in listOf(false, true)) {
                    if (!dark && amoled) continue
                    val sc = com.swamendu.incrm.ui.Themes.scheme(t, dark, amoled)
                    val tag = "${t.id} dark=$dark amoled=$amoled"
                    val body = com.swamendu.incrm.ui.Themes.contrast(sc.onSurface, sc.surface)
                    val muted = com.swamendu.incrm.ui.Themes.contrast(sc.onSurfaceVariant, sc.surface)
                    val bar = com.swamendu.incrm.ui.Themes.contrast(sc.onPrimary, sc.primary)
                    if (body < 4.5) problems += "$tag body ${"%.2f".format(body)}"
                    if (muted < 3.0) problems += "$tag muted ${"%.2f".format(muted)}"
                    if (bar < 4.5) problems += "$tag bar ${"%.2f".format(bar)}"
                    println("%-34s body=%.2f muted=%.2f bar=%.2f".format(tag, body, muted, bar))
                }
            }
        }
        println()
        if (problems.isNotEmpty()) {
            println("CONTRAST PROBLEMS:")
            problems.forEach { println("  $it") }
        } else {
            println("ALL THEMES PASS CONTRAST")
        }
    }

    @Test
    fun renderBundledFonts() {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        val photo = fakePhoto()
        val profile = CardProfile(
            name = "SWAMENDU ROY", title = "LIFE ADVISOR",
            phone = "9439911523", email = "rswamendu@gmail.com", address = "CUTTACK"
        )
        val template = CardTemplates.all.first { it.layout == 0 }
        for (label in listOf("Poppins", "Playfair", "Bebas", "Cinzel")) {
            val i = com.swamendu.incrm.CardFonts.bundled.indexOfFirst { it.label == label }
            if (i < 0) continue
            val index = com.swamendu.incrm.CardFonts.families.size + i
            val tf = com.swamendu.incrm.CardFonts.typefaceFor(ctx, index, true, false)
            save(CardRenderer.render(profile, template, photo, tf), "card_font_${label.lowercase()}")
        }
    }

    @Test
    fun renderEveryCardLayout() {
        val photo = fakePhoto()
        val profile = CardProfile(
            name = "SWAMENDU ROY",
            title = "LIFE ADVISOR",
            phone = "9439911523",
            email = "rswamendu@gmail.com",
            address = "CUTTACK"
        )
        for (layout in 0..13) {
            val template = CardTemplates.all.first { it.layout == layout }
            val withLogo = profile.copy(logoPath = fakeLogoFile())
            // real-world text: a long designation and a full Cuttack address
            val stressed = withLogo.copy(
                name = "SWAMENDU ROY CHOUDHURY",
                title = "SENIOR LIFE ADVISOR, CUTTACK BRANCH",
                address = "PLOT 42, LINK ROAD, NEAR SISHU BHAVAN, CUTTACK 753012"
            )
            save(
                CardRenderer.render(withLogo, template, photo),
                "card_layout_${layout}_${template.name.replace(' ', '_')}"
            )
            save(
                CardRenderer.render(stressed, template, photo),
                "card_long_${layout}_${template.name.replace(' ', '_')}"
            )
        }
        val diag = CardTemplates.all.first { it.layout == 3 }
        save(CardRenderer.render(profile.copy(nameScale = 1.4f, bodyScale = 1.45f), diag, photo), "card_xl_text")
        save(CardRenderer.render(profile.copy(photoScale = 1.55f), diag, photo), "card_xl_photo")
    }
}
