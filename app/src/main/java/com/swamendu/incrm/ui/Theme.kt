package com.swamendu.incrm.ui

import androidx.compose.foundation.isSystemInDarkTheme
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

/* ---------------- brand ---------------- */
val BrandBlue = Color(0xFF1E3A8A)      // deep navy, app chrome
val BrandBlueMid = Color(0xFF2563EB)   // interactive
val BrandBlueSoft = Color(0xFFEFF6FF)
val BrandTeal = Color(0xFF0F766E)
val BrandAmber = Color(0xFFB45309)
val BrandRed = Color(0xFFB91C1C)
val BrandGreen = Color(0xFF15803D)

val CanvasLight = Color(0xFFF6F7F9)
val SurfaceLight = Color(0xFFFFFFFF)
val LineLight = Color(0xFFE6E9EF)
val InkStrong = Color(0xFF0F172A)
val InkBody = Color(0xFF334155)
val InkMuted = Color(0xFF64748B)

private val LightScheme = lightColorScheme(
    primary = BrandBlueMid,
    onPrimary = Color.White,
    primaryContainer = BrandBlueSoft,
    onPrimaryContainer = BrandBlue,
    secondary = BrandTeal,
    onSecondary = Color.White,
    background = CanvasLight,
    onBackground = InkStrong,
    surface = SurfaceLight,
    onSurface = InkStrong,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = InkMuted,
    outline = LineLight,
    outlineVariant = Color(0xFFEEF1F6),
    error = Color(0xFFDC2626)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF7FA6FF),
    onPrimary = Color(0xFF0B1220),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF04211D),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFE8EDF6),
    surface = Color(0xFF141C2B),
    onSurface = Color(0xFFE8EDF6),
    surfaceVariant = Color(0xFF1E2839),
    onSurfaceVariant = Color(0xFFA7B4C9),
    outline = Color(0xFF2A3648),
    outlineVariant = Color(0xFF1E2839),
    error = Color(0xFFFCA5A5)
)

private val AppTypography = Typography(
    displaySmall = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 14.5.sp),
    bodyMedium = TextStyle(fontSize = 13.sp),
    bodySmall = TextStyle(fontSize = 11.5.sp),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
)

private val AppShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(6.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(9.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(13.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
)

@Composable
fun IncCrmTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
