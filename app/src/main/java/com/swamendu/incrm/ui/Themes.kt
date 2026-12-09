package com.swamendu.incrm.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Ten palettes, each one a seed colour from which the light, dark and AMOLED
 * schemes are derived. One definition per theme, so they cannot drift apart.
 */
data class ThemePalette(
    val id: String,
    val label: String,
    val primary: Color,      // brand colour, used for the app bar and accents
    val accent: Color,       // secondary highlight
    val lightCanvas: Color,
    val darkCanvas: Color
)

object Themes {

    val all: List<ThemePalette> = listOf(
        ThemePalette("indigo", "Indigo", Color(0xFF4338CA), Color(0xFF0EA5E9),
            Color(0xFFF6F7FB), Color(0xFF0E1220)),
        ThemePalette("ocean", "Ocean", Color(0xFF0E7490), Color(0xFF22D3EE),
            Color(0xFFF4FAFC), Color(0xFF071820)),
        ThemePalette("forest", "Forest", Color(0xFF166534), Color(0xFF4ADE80),
            Color(0xFFF5FAF6), Color(0xFF08160E)),
        ThemePalette("maroon", "Maroon", Color(0xFF9F1239), Color(0xFFFB7185),
            Color(0xFFFDF6F7), Color(0xFF1A0A10)),
        ThemePalette("sunset", "Sunset", Color(0xFFB45309), Color(0xFFF59E0B),
            Color(0xFFFDFAF4), Color(0xFF1A1206)),
        ThemePalette("slate", "Slate", Color(0xFF334155), Color(0xFF94A3B8),
            Color(0xFFF7F8FA), Color(0xFF0B0F16)),
        ThemePalette("plum", "Plum", Color(0xFF6B21A8), Color(0xFFD8B4FE),
            Color(0xFFFBF7FE), Color(0xFF130A1A)),
        ThemePalette("teal", "Teal", Color(0xFF0F766E), Color(0xFF5EEAD4),
            Color(0xFFF4FBFA), Color(0xFF061716)),
        ThemePalette("sand", "Sand", Color(0xFF92400E), Color(0xFFD97706),
            Color(0xFFFDFAF3), Color(0xFF171208)),
        ThemePalette("mono", "Mono", Color(0xFF1F2937), Color(0xFF6B7280),
            Color(0xFFF7F7F8), Color(0xFF0A0A0B)),
        ThemePalette("rose", "Rose", Color(0xFF9D174D), Color(0xFFFB7185),
            Color(0xFFFDF5F7), Color(0xFF1A0A11)),
        ThemePalette("cyan", "Cyan", Color(0xFF155E75), Color(0xFF67E8F9),
            Color(0xFFF3FAFC), Color(0xFF061318)),
        ThemePalette("lime", "Lime", Color(0xFF3F6212), Color(0xFFA3E635),
            Color(0xFFF8FBF2), Color(0xFF0C1206)),
        ThemePalette("bronze", "Bronze", Color(0xFF78350F), Color(0xFFFBBF24),
            Color(0xFFFCF8F2), Color(0xFF16100A)),
        ThemePalette("navy", "Navy", Color(0xFF1E3A8A), Color(0xFF93C5FD),
            Color(0xFFF5F7FD), Color(0xFF080D1A)),
        ThemePalette("mint", "Mint", Color(0xFF065F46), Color(0xFF6EE7B7),
            Color(0xFFF3FBF7), Color(0xFF06140F)),
        ThemePalette("wine", "Wine", Color(0xFF7F1D1D), Color(0xFFFCA5A5),
            Color(0xFFFDF6F6), Color(0xFF180808)),
        ThemePalette("cocoa", "Cocoa", Color(0xFF5B3A29), Color(0xFFD6B08C),
            Color(0xFFFBF8F5), Color(0xFF130E0A)),
        ThemePalette("sky", "Sky", Color(0xFF0369A1), Color(0xFF7DD3FC),
            Color(0xFFF4FAFD), Color(0xFF07141C)),
        ThemePalette("charcoal", "Charcoal", Color(0xFF27272A), Color(0xFFA1A1AA),
            Color(0xFFF7F7F8), Color(0xFF0B0B0C))
    )

    fun byId(id: String): ThemePalette = all.firstOrNull { it.id == id } ?: all.first()

    private fun ink(dark: Boolean) = if (dark) Color(0xFFE8EAF2) else Color(0xFF14161F)
    private fun muted(dark: Boolean) = if (dark) Color(0xFFA3AABF) else Color(0xFF5A6072)

    fun scheme(p: ThemePalette, dark: Boolean, amoled: Boolean): ColorScheme {
        val canvas = if (amoled) Color.Black else if (dark) p.darkCanvas else p.lightCanvas
        val paper = if (amoled) Color(0xFF08080A) else if (dark) lift(p.darkCanvas) else Color.White
        return if (dark) {
            darkColorScheme(
                primary = if (amoled) deepen(p.primary) else p.primary,
                onPrimary = Color.White,
                primaryContainer = p.primary.copy(alpha = 0.30f),
                onPrimaryContainer = Color.White,
                secondary = p.accent,
                onSecondary = Color(0xFF06131A),
                background = canvas,
                onBackground = ink(true),
                surface = paper,
                onSurface = ink(true),
                surfaceVariant = lift(paper),
                onSurfaceVariant = muted(true),
                outline = Color(0xFF3A4152),
                outlineVariant = Color(0xFF232936),
                error = Color(0xFFFCA5A5)
            )
        } else {
            lightColorScheme(
                primary = p.primary,
                onPrimary = Color.White,
                primaryContainer = p.primary.copy(alpha = 0.12f),
                onPrimaryContainer = p.primary,
                secondary = p.accent,
                onSecondary = Color.White,
                background = canvas,
                onBackground = ink(false),
                surface = paper,
                onSurface = ink(false),
                surfaceVariant = Color(0xFFF0F1F5),
                onSurfaceVariant = muted(false),
                outline = Color(0xFFD7DAE3),
                outlineVariant = Color(0xFFE8EAF0),
                error = Color(0xFFB91C1C)
            )
        }
    }

    private fun lift(c: Color) = Color(
        (c.red + 0.05f).coerceAtMost(1f),
        (c.green + 0.05f).coerceAtMost(1f),
        (c.blue + 0.06f).coerceAtMost(1f),
        1f
    )

    private fun deepen(c: Color) = Color(c.red * 0.75f, c.green * 0.75f, c.blue * 0.85f, 1f)

    /* ---------------- contrast maths, used by the CI test ---------------- */

    fun luminance(c: Color): Double {
        fun ch(v: Float): Double {
            val s = v.toDouble()
            return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * ch(c.red) + 0.7152 * ch(c.green) + 0.0722 * ch(c.blue)
    }

    fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        val hi = maxOf(la, lb)
        val lo = minOf(la, lb)
        return (hi + 0.05) / (lo + 0.05)
    }
}
