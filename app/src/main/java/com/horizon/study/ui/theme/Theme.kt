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

/**
 * Color palette tuned directly from the TOPR emerald forest & brushed-silver logo.
 */
object HorizonAccents {
    val palette: List<Color> = listOf(
        Color(0xFF1EA372), // TOPR Emerald (default)
        Color(0xFF2DD4BF), // Luminous Mint
        Color(0xFF7CA899), // Brushed Sage Silver
        Color(0xFF0A84FF), // Glacier Blue
        Color(0xFF6366F1), // Deep Indigo
        Color(0xFFD9822B)  // Warm Amber
    )

    val names: List<String> = listOf("Emerald", "Mint", "Silver", "Blue", "Indigo", "Amber")

    fun forIndex(index: Int): Color = palette[index.coerceIn(0, palette.lastIndex)]
}

@Immutable
data class HorizonGlassPalette(
    val isDark: Boolean,
    val accent: Color,
    val accentSoft: Color,
    val accentBright: Color,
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
    val borderRimGlow: Color,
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
    val accentBright = Color(0xFF6EE7B7)
    return if (isDark) {
        HorizonGlassPalette(
            isDark = true,
            accent = accent,
            accentSoft = accent.copy(alpha = 0.24f),
            accentBright = accentBright,
            // Deep obsidian forest gradient directly sampled from the TOPR logo
            bgTop = Color(0xFF021610),
            bgMid = Color(0xFF052E22),
            bgBottom = Color(0xFF01130E),
            orbPrimary = Color(0xFF2DA87A).copy(alpha = 0.34f),
            orbSecondary = Color(0xFF05553C).copy(alpha = 0.45f),
            orbTertiary = Color(0xFFB7EED6).copy(alpha = 0.14f),
            surfaceGlass = Color(0xFF072B21).copy(alpha = 0.56f),
            surfaceGlassStrong = Color(0xFF0A3629).copy(alpha = 0.72f),
            surfaceGlassSubtle = Color.White.copy(alpha = 0.08f),
            borderHighlight = Color(0xFFD8F7EA).copy(alpha = 0.28f),
            borderRimGlow = accent.copy(alpha = 0.34f),
            borderSubtle = Color.White.copy(alpha = 0.10f),
            textPrimary = Color(0xFFF3FBF7),
            textSecondary = Color(0xFFC2DDD1),
            textTertiary = Color(0xFF88B0A0),
            divider = Color(0xFFD1FAE5).copy(alpha = 0.10f),
            sheetBackground = Color(0xFF052118).copy(alpha = 0.97f),
            barBackground = Color(0xFF06291F).copy(alpha = 0.80f),
            success = Color(0xFF34D399),
            danger = Color(0xFFFF5A52),
            blurRadiusDp = blurIntensity.radiusDp
        )
    } else {
        HorizonGlassPalette(
            isDark = false,
            accent = if (accentIndex == 0) Color(0xFF0B7A54) else accent,
            accentSoft = (if (accentIndex == 0) Color(0xFF0B7A54) else accent).copy(alpha = 0.14f),
            accentBright = Color(0xFF10A36E),
            bgTop = Color(0xFFEEF7F3),
            bgMid = Color(0xFFDCEEE5),
            bgBottom = Color(0xFFE7F3ED),
            orbPrimary = Color(0xFF2DA87A).copy(alpha = 0.28f),
            orbSecondary = Color(0xFF147D5C).copy(alpha = 0.22f),
            orbTertiary = Color(0xFF9FE6C8).copy(alpha = 0.30f),
            surfaceGlass = Color.White.copy(alpha = 0.64f),
            surfaceGlassStrong = Color.White.copy(alpha = 0.82f),
            surfaceGlassSubtle = Color(0xFF053325).copy(alpha = 0.06f),
            borderHighlight = Color.White.copy(alpha = 0.95f),
            borderRimGlow = Color(0xFF2DA87A).copy(alpha = 0.24f),
            borderSubtle = Color(0xFF053325).copy(alpha = 0.09f),
            textPrimary = Color(0xFF052219),
            textSecondary = Color(0xFF234B3E),
            textTertiary = Color(0xFF4B7566),
            divider = Color(0xFF053325).copy(alpha = 0.09f),
            sheetBackground = Color(0xFFF3FAF7).copy(alpha = 0.97f),
            barBackground = Color.White.copy(alpha = 0.78f),
            success = Color(0xFF0E8F60),
            danger = Color(0xFFD93025),
            blurRadiusDp = blurIntensity.radiusDp
        )
    }
}

/**
 * Slightly heavier, crisp, fast-to-scan typography weights for maximum mobile clarity.
 */
private val HorizonTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 68.sp,
        lineHeight = 72.sp,
        letterSpacing = (-2.2).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = (-1.2).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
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
