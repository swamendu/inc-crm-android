package com.swamendu.incrm.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Palette carried over from the browser CRM: blue-800 chrome, slate text,
// white cards on a grey canvas.
val BrandBlue = Color(0xFF1E40AF)
val BrandBlueDark = Color(0xFF1E3A8A)
val BrandBlueLight = Color(0xFF2563EB)
val BrandBlueSoft = Color(0xFFEFF6FF)
val Canvas = Color(0xFFF3F4F6)
val CardWhite = Color(0xFFFFFFFF)
val LineGrey = Color(0xFFE5E7EB)
val TextStrong = Color(0xFF111827)
val TextBody = Color(0xFF374151)
val TextMuted = Color(0xFF6B7280)
val GreenOk = Color(0xFF15803D)
val GreenSoft = Color(0xFFDCFCE7)
val RedHot = Color(0xFFB91C1C)
val RedSoft = Color(0xFFFEE2E2)
val AmberSoft = Color(0xFFFEF3C7)
val AmberText = Color(0xFF92400E)
val OrangeSoft = Color(0xFFFFEDD5)
val OrangeText = Color(0xFF9A3412)
val BlueSoft = Color(0xFFDBEAFE)
val BlueText = Color(0xFF1D4ED8)
val GreySoft = Color(0xFFF3F4F6)

private val LightScheme = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = BrandBlueSoft,
    onPrimaryContainer = BrandBlueDark,
    secondary = BrandBlueLight,
    onSecondary = Color.White,
    background = Canvas,
    onBackground = TextStrong,
    surface = CardWhite,
    onSurface = TextStrong,
    surfaceVariant = GreySoft,
    onSurfaceVariant = TextBody,
    outline = LineGrey,
    error = Color(0xFFDC2626)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF0B1220),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFFBFDBFE),
    background = Color(0xFF0F172A),
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF1E293B),
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = Color(0xFF334155),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF475569),
    error = Color(0xFFFCA5A5)
)

private val AppTypography = Typography(
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp),
    bodyMedium = TextStyle(fontSize = 13.sp),
    bodySmall = TextStyle(fontSize = 11.5.sp),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp)
)

@Composable
fun IncCrmTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        typography = AppTypography,
        content = content
    )
}
