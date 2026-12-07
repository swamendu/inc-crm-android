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
        for (layout in 0..7) {
            val template = CardTemplates.all.first { it.layout == layout }
            save(
                CardRenderer.render(profile, template, photo),
                "card_layout_${layout}_${template.name.replace(' ', '_')}"
            )
        }
        val diag = CardTemplates.all.first { it.layout == 3 }
        save(CardRenderer.render(profile.copy(nameScale = 1.4f, bodyScale = 1.45f), diag, photo), "card_xl_text")
        save(CardRenderer.render(profile.copy(photoScale = 1.55f), diag, photo), "card_xl_photo")
    }
}
