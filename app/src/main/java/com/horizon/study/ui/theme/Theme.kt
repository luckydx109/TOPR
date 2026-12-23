package com.horizon.study.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.horizon.study.data.BlurIntensity
import com.horizon.study.data.ThemeMode

object HorizonAccents {
    val palette: List<Color> = listOf(
        Color(0xFF0A84FF), // Glacier Blue
        Color(0xFF6366F1), // Soft Indigo
        Color(0xFF14B8A6), // Cool Teal
        Color(0xFF64748B), // Graphite
        Color(0xFFE05D7C), // Rose Quartz
        Color(0xFFD9822B)  // Warm Amber
    )

    val names: List<String> = listOf("Blue", "Indigo", "Teal", "Graphite", "Rose", "Amber")

    fun forIndex(index: Int): Color = palette[index.coerceIn(0, palette.lastIndex)]
}

@Immutable
data class HorizonGlassPalette(
    val isDark: Boolean,
    val accent: Color,
    val accentSoft: Color,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val surfaceGlass: Color,
    val surfaceGlassStrong: Color,
    val surfaceGlassSubtle: Color,
    val borderHighlight: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val divider: Color,
    val sheetBackground: Color,
    val barBackground: Color,
    val success: Color,
    val danger: Color,
    val blurRadiusDp: Float
)

val LocalGlassPalette = staticCompositionLocalOf {
    buildGlassPalette(isDark = true, accentIndex = 0, blurIntensity = BlurIntensity.STANDARD)
}

private fun buildGlassPalette(
    isDark: Boolean,
    accentIndex: Int,
    blurIntensity: BlurIntensity
): HorizonGlassPalette {
    val accent = HorizonAccents.forIndex(accentIndex)
    return if (isDark) {
        HorizonGlassPalette(
            isDark = true,
            accent = accent,
            accentSoft = accent.copy(alpha = 0.22f),
            bgTop = Color(0xFF070B14),
            bgMid = Color(0xFF0C1426),
            bgBottom = Color(0xFF080D18),
            orbPrimary = accent.copy(alpha = 0.30f),
            orbSecondary = Color(0xFF4F46E5).copy(alpha = 0.26f),
            orbTertiary = Color(0xFF0EA5E9).copy(alpha = 0.20f),
            surfaceGlass = Color(0xFF151E30).copy(alpha = 0.60f),
            surfaceGlassStrong = Color(0xFF182338).copy(alpha = 0.80f),
            surfaceGlassSubtle = Color.White.copy(alpha = 0.06f),
            borderHighlight = Color.White.copy(alpha = 0.18f),
            borderSubtle = Color.White.copy(alpha = 0.08f),
            textPrimary = Color(0xFFF4F7FB),
            textSecondary = Color(0xFFB3C0D4),
            textTertiary = Color(0xFF7B8AA3),
            divider = Color.White.copy(alpha = 0.08f),
            sheetBackground = Color(0xFF0F1729).copy(alpha = 0.96f),
            barBackground = Color(0xFF121A2B).copy(alpha = 0.80f),
            success = Color(0xFF30D158),
            danger = Color(0xFFFF453A),
            blurRadiusDp = blurIntensity.radiusDp
        )
    } else {
        HorizonGlassPalette(
            isDark = false,
            accent = accent,
            accentSoft = accent.copy(alpha = 0.13f),
            bgTop = Color(0xFFF2F6FC),
            bgMid = Color(0xFFE7EFFA),
            bgBottom = Color(0xFFEDF1F9),
            orbPrimary = accent.copy(alpha = 0.24f),
            orbSecondary = Color(0xFF818CF8).copy(alpha = 0.20f),
            orbTertiary = Color(0xFF38BDF8).copy(alpha = 0.18f),
            surfaceGlass = Color.White.copy(alpha = 0.68f),
            surfaceGlassStrong = Color.White.copy(alpha = 0.86f),
            surfaceGlassSubtle = Color(0xFF0F172A).copy(alpha = 0.045f),
            borderHighlight = Color.White.copy(alpha = 0.92f),
            borderSubtle = Color(0xFF0F172A).copy(alpha = 0.07f),
            textPrimary = Color(0xFF0F172A),
            textSecondary = Color(0xFF475569),
            textTertiary = Color(0xFF7A899E),
            divider = Color(0xFF0F172A).copy(alpha = 0.07f),
            sheetBackground = Color(0xFFF7FAFE).copy(alpha = 0.97f),
            barBackground = Color.White.copy(alpha = 0.78f),
            success = Color(0xFF1F9D4C),
            danger = Color(0xFFD93025),
            blurRadiusDp = blurIntensity.radiusDp
        )
    }
}

private val HorizonTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraLight,
        fontSize = 68.sp,
        lineHeight = 72.sp,
        letterSpacing = (-2.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = (-1.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.15).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.5.sp
    )
)

@Composable
fun HorizonTheme(
    themeMode: ThemeMode,
    accentIndex: Int,
    blurIntensity: BlurIntensity = BlurIntensity.STANDARD,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val palette = buildGlassPalette(isDark, accentIndex, blurIntensity)

    val m3Scheme = if (isDark) {
        darkColorScheme(
            primary = palette.accent,
            background = palette.bgTop,
            surface = palette.surfaceGlassStrong,
            onPrimary = Color.White,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderSubtle,
            error = palette.danger
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            background = palette.bgTop,
            surface = palette.surfaceGlassStrong,
            onPrimary = Color.White,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderSubtle,
            error = palette.danger
        )
    }

    CompositionLocalProvider(LocalGlassPalette provides palette) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = HorizonTypography,
            content = content
        )
    }
}
