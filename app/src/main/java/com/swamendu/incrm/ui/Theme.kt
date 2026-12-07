package com.swamendu.incrm.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/* ---------------- indigo, hairline, data-dense ---------------- */
val Indigo = Color(0xFF4338CA)
val IndigoDeep = Color(0xFF312E81)
val IndigoSoft = Color(0xFFEEF0FF)
val Ink = Color(0xFF10131C)
val InkMuted = Color(0xFF6B7280)
val Hairline = Color(0xFFE8EAF0)
val Canvas = Color(0xFFF7F8FA)
val Paper = Color(0xFFFFFFFF)

val DarkCanvas = Color(0xFF0A0D16)
val DarkPaper = Color(0xFF131826)
val DarkHairline = Color(0xFF232A3B)
val DarkInk = Color(0xFFE9ECF4)
val DarkMuted = Color(0xFF8A94A6)

val Green = Color(0xFF15803D)
val Amber = Color(0xFFB45309)
val Red = Color(0xFFB91C1C)
val Teal = Color(0xFF0F766E)

private val Light = lightColorScheme(
    primary = Indigo,
    onPrimary = Color.White,
    primaryContainer = IndigoSoft,
    onPrimaryContainer = IndigoDeep,
    secondary = Teal,
    onSecondary = Color.White,
    background = Canvas,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF1F3F8),
    onSurfaceVariant = InkMuted,
    outline = Hairline,
    outlineVariant = Color(0xFFF0F2F6),
    error = Color(0xFFDC2626)
)

private val Dark = darkColorScheme(
    primary = Color(0xFF2E2A6B),
    onPrimary = Color(0xFF0B1020),
    primaryContainer = Color(0xFF272A6B),
    onPrimaryContainer = Color(0xFFE0E3FF),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF04211D),
    background = DarkCanvas,
    onBackground = DarkInk,
    surface = DarkPaper,
    onSurface = DarkInk,
    surfaceVariant = Color(0xFF1B2233),
    onSurfaceVariant = DarkMuted,
    outline = DarkHairline,
    outlineVariant = Color(0xFF1A2131),
    error = Color(0xFFFCA5A5)
)

private val Type = Typography(
    displaySmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 14.sp),
    bodyMedium = TextStyle(fontSize = 12.5.sp),
    bodySmall = TextStyle(fontSize = 11.sp),
    labelLarge = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp)
)

private val Shape = Shapes(
    extraSmall = RoundedCornerShape(5.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(11.dp),
    large = RoundedCornerShape(15.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

/** True-black palette for AMOLED panels: saves power and kills the grey haze. */
private val Amoled = darkColorScheme(
    primary = Color(0xFF231F52),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF1B1E4A),
    onPrimaryContainer = Color(0xFFE0E3FF),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFEDEFF5),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFEDEFF5),
    surfaceVariant = Color(0xFF141414),
    onSurfaceVariant = Color(0xFF9AA3B2),
    outline = Color(0xFF232323),
    outlineVariant = Color(0xFF151515),
    error = Color(0xFFFCA5A5)
)

@Composable
fun IncCrmTheme(
    dark: Boolean? = null,
    amoled: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = dark ?: isSystemInDarkTheme()
    val scheme = when {
        isDark && amoled -> Amoled
        isDark -> Dark
        else -> Light
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = Type,
        shapes = Shape
    ) {
        // Without this, any Text that does not set a colour falls back to black
        // and disappears on a dark background.
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides scheme.onBackground
        ) {
            content()
        }
    }
}
