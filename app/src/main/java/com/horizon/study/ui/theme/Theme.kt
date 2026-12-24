package com.horizon.study.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.horizon.study.data.AppSettings
import com.horizon.study.data.BarSeparationStyle
import com.horizon.study.data.BlurIntensity
import com.horizon.study.data.GlassPreset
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
    val barBackgroundTop: Color,
    val barBorderTop: Color,
    val barScrimColor: Color,
    val barShadowElevationDp: Float,
    val success: Color,
    val danger: Color,
    val blurRadiusDp: Float,
    val glassPreset: GlassPreset,
    val glassOpacity: Float,
    val borderGlow: Float,
    val cornerScale: Float,
    val glassSheenAlpha: Float,
    val iconGlow3d: Boolean,
    val iconGlowStrength: Float,
    val showAmbientOrbs: Boolean,
    val barSeparationStyle: BarSeparationStyle,
    val barOpacity: Float
)

val LocalGlassPalette = staticCompositionLocalOf {
    buildGlassPalette(isDark = true, settings = AppSettings())
}

fun buildGlassPalette(
    isDark: Boolean,
    settings: AppSettings
): HorizonGlassPalette {
    val accent = HorizonAccents.forIndex(0)
    val op = settings.glassOpacity.coerceIn(0.25f, 0.95f)
    val glow = settings.borderGlow.coerceIn(0f, 1.5f)
    val blur = settings.blurRadiusDp.coerceIn(0f, 72f)
    val corner = settings.cornerScale.coerceIn(0.65f, 1.35f)
    val barOp = settings.barOpacity.coerceIn(0.68f, 0.98f)
    val barBoost = when (settings.barSeparationStyle) {
        BarSeparationStyle.FROSTED_FLOAT -> 0f
        BarSeparationStyle.ELEVATED_PILL -> 0.04f
        BarSeparationStyle.ULTRA_FROST -> 0.08f
    }
    val effectiveBarOp = (barOp + barBoost).coerceIn(0.68f, 0.99f)

    return if (isDark) {
        val (bgTop, bgMid, bgBottom, cardBase, strongBase, sheenBase) = when (settings.glassPreset) {
            GlassPreset.EMERALD_CLEAR -> DarkPresetTokens(
                bgTop = Color(0xFF021610),
                bgMid = Color(0xFF052E22),
                bgBottom = Color(0xFF01130E),
                cardBase = Color(0xFF072B21),
                strongBase = Color(0xFF0B3A2C),
                sheenBase = 0.14f
            )
            GlassPreset.FROSTED_MIST -> DarkPresetTokens(
                bgTop = Color(0xFF041C16),
                bgMid = Color(0xFF0A3A2E),
                bgBottom = Color(0xFF031712),
                cardBase = Color(0xFF134438),
                strongBase = Color(0xFF1B5244),
                sheenBase = 0.22f
            )
            GlassPreset.DEEP_OBSIDIAN -> DarkPresetTokens(
                bgTop = Color(0xFF010B08),
                bgMid = Color(0xFF031A14),
                bgBottom = Color(0xFF000705),
                cardBase = Color(0xFF041711),
                strongBase = Color(0xFF072119),
                sheenBase = 0.10f
            )
        }
        val barShadow = when (settings.barSeparationStyle) {
            BarSeparationStyle.FROSTED_FLOAT -> 20f
            BarSeparationStyle.ELEVATED_PILL -> 28f
            BarSeparationStyle.ULTRA_FROST -> 24f
        }
        HorizonGlassPalette(
            isDark = true,
            accent = accent,
            accentSoft = accent.copy(alpha = (0.24f + glow * 0.06f).coerceIn(0.14f, 0.38f)),
            accentBright = Color(0xFF6EE7B7),
            bgTop = bgTop,
            bgMid = bgMid,
            bgBottom = bgBottom,
            orbPrimary = Color(0xFF2DA87A).copy(alpha = if (settings.glassPreset == GlassPreset.DEEP_OBSIDIAN) 0.24f else 0.36f),
            orbSecondary = Color(0xFF05553C).copy(alpha = if (settings.glassPreset == GlassPreset.DEEP_OBSIDIAN) 0.30f else 0.48f),
            orbTertiary = Color(0xFFB7EED6).copy(alpha = if (settings.glassPreset == GlassPreset.FROSTED_MIST) 0.22f else 0.15f),
            surfaceGlass = cardBase.copy(alpha = op),
            surfaceGlassStrong = strongBase.copy(alpha = (op + 0.17f).coerceAtMost(0.97f)),
            surfaceGlassSubtle = Color.White.copy(alpha = (0.06f + sheenBase * 0.25f).coerceAtMost(0.18f)),
            borderHighlight = Color(0xFFD8F7EA).copy(alpha = (0.26f * (0.45f + glow * 0.72f)).coerceIn(0.06f, 0.65f)),
            borderRimGlow = accent.copy(alpha = (0.34f * (0.35f + glow * 0.80f)).coerceIn(0.05f, 0.72f)),
            borderSubtle = Color.White.copy(alpha = (0.10f * (0.5f + glow * 0.5f)).coerceIn(0.04f, 0.24f)),
            textPrimary = Color(0xFFF3FBF7),
            textSecondary = Color(0xFFC2DDD1),
            textTertiary = Color(0xFF88B0A0),
            divider = Color(0xFFD1FAE5).copy(alpha = 0.11f),
            sheetBackground = bgMid.copy(alpha = 0.96f),
            barBackground = (if (settings.glassPreset == GlassPreset.FROSTED_MIST) Color(0xFF0E3D31) else Color(0xFF072B21)).copy(alpha = effectiveBarOp),
            barBackgroundTop = (if (settings.glassPreset == GlassPreset.FROSTED_MIST) Color(0xFF1A5A49) else Color(0xFF104B3A)).copy(alpha = (effectiveBarOp + 0.03f).coerceAtMost(0.99f)),
            barBorderTop = Color(0xFFD8FBE9).copy(alpha = (0.42f * (0.55f + glow * 0.55f)).coerceIn(0.18f, 0.78f)),
            barScrimColor = bgBottom.copy(alpha = when (settings.barSeparationStyle) {
                BarSeparationStyle.FROSTED_FLOAT -> 0.72f
                BarSeparationStyle.ELEVATED_PILL -> 0.62f
                BarSeparationStyle.ULTRA_FROST -> 0.86f
            }),
            barShadowElevationDp = barShadow,
            success = Color(0xFF34D399),
            danger = Color(0xFFFF5A52),
            blurRadiusDp = blur,
            glassPreset = settings.glassPreset,
            glassOpacity = op,
            borderGlow = glow,
            cornerScale = corner,
            glassSheenAlpha = (sheenBase * (0.5f + glow * 0.5f)).coerceIn(0.04f, 0.34f),
            iconGlow3d = settings.iconGlow3d,
            iconGlowStrength = settings.iconGlowStrength.coerceIn(0f, 1.5f),
            showAmbientOrbs = settings.showAmbientOrbs,
            barSeparationStyle = settings.barSeparationStyle,
            barOpacity = effectiveBarOp
        )
    } else {
        val (bgTop, bgMid, bgBottom, cardBase, sheenBase) = when (settings.glassPreset) {
            GlassPreset.EMERALD_CLEAR -> LightPresetTokens(
                bgTop = Color(0xFFEEF7F3),
                bgMid = Color(0xFFDCEEE5),
                bgBottom = Color(0xFFE7F3ED),
                cardBase = Color.White,
                sheenBase = 0.62f
            )
            GlassPreset.FROSTED_MIST -> LightPresetTokens(
                bgTop = Color(0xFFF3FAF7),
                bgMid = Color(0xFFE5F2EC),
                bgBottom = Color(0xFFEDF7F2),
                cardBase = Color(0xFFFBFFFD),
                sheenBase = 0.80f
            )
            GlassPreset.DEEP_OBSIDIAN -> LightPresetTokens(
                bgTop = Color(0xFFDFEDE6),
                bgMid = Color(0xFFCDE2D8),
                bgBottom = Color(0xFFD7E8E0),
                cardBase = Color(0xFFF2F9F6),
                sheenBase = 0.52f
            )
        }
        val lightAccent = Color(0xFF0B7A54)
        val barShadow = when (settings.barSeparationStyle) {
            BarSeparationStyle.FROSTED_FLOAT -> 18f
            BarSeparationStyle.ELEVATED_PILL -> 26f
            BarSeparationStyle.ULTRA_FROST -> 22f
        }
        HorizonGlassPalette(
            isDark = false,
            accent = lightAccent,
            accentSoft = lightAccent.copy(alpha = (0.14f + glow * 0.05f).coerceIn(0.10f, 0.28f)),
            accentBright = Color(0xFF10A36E),
            bgTop = bgTop,
            bgMid = bgMid,
            bgBottom = bgBottom,
            orbPrimary = Color(0xFF2DA87A).copy(alpha = 0.30f),
            orbSecondary = Color(0xFF147D5C).copy(alpha = 0.22f),
            orbTertiary = Color(0xFF9FE6C8).copy(alpha = 0.34f),
            surfaceGlass = cardBase.copy(alpha = (op + 0.05f).coerceAtMost(0.95f)),
            surfaceGlassStrong = cardBase.copy(alpha = (op + 0.22f).coerceAtMost(0.98f)),
            surfaceGlassSubtle = Color(0xFF053325).copy(alpha = 0.065f),
            borderHighlight = Color.White.copy(alpha = (0.90f * (0.5f + glow * 0.45f)).coerceIn(0.35f, 1.0f)),
            borderRimGlow = Color(0xFF2DA87A).copy(alpha = (0.28f * (0.4f + glow * 0.65f)).coerceIn(0.06f, 0.58f)),
            borderSubtle = Color(0xFF053325).copy(alpha = 0.11f),
            textPrimary = Color(0xFF052219),
            textSecondary = Color(0xFF234B3E),
            textTertiary = Color(0xFF4B7566),
            divider = Color(0xFF053325).copy(alpha = 0.10f),
            sheetBackground = Color(0xFFF3FAF7).copy(alpha = 0.97f),
            barBackground = Color(0xFFF5FCF8).copy(alpha = (effectiveBarOp - 0.02f).coerceIn(0.76f, 0.98f)),
            barBackgroundTop = Color.White.copy(alpha = (effectiveBarOp + 0.04f).coerceAtMost(1.0f)),
            barBorderTop = Color.White.copy(alpha = 0.98f),
            barScrimColor = bgBottom.copy(alpha = when (settings.barSeparationStyle) {
                BarSeparationStyle.FROSTED_FLOAT -> 0.72f
                BarSeparationStyle.ELEVATED_PILL -> 0.60f
                BarSeparationStyle.ULTRA_FROST -> 0.86f
            }),
            barShadowElevationDp = barShadow,
            success = Color(0xFF0E8F60),
            danger = Color(0xFFD93025),
            blurRadiusDp = blur,
            glassPreset = settings.glassPreset,
            glassOpacity = op,
            borderGlow = glow,
            cornerScale = corner,
            glassSheenAlpha = (sheenBase * (0.5f + glow * 0.5f)).coerceIn(0.20f, 0.88f),
            iconGlow3d = settings.iconGlow3d,
            iconGlowStrength = settings.iconGlowStrength.coerceIn(0f, 1.5f),
            showAmbientOrbs = settings.showAmbientOrbs,
            barSeparationStyle = settings.barSeparationStyle,
            barOpacity = effectiveBarOp
        )
    }
}

private data class DarkPresetTokens(
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val cardBase: Color,
    val strongBase: Color,
    val sheenBase: Float
)

private data class LightPresetTokens(
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val cardBase: Color,
    val sheenBase: Float
)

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
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val palette = remember(
        isDark,
        settings.glassPreset,
        settings.glassOpacity,
        settings.blurRadiusDp,
        settings.borderGlow,
        settings.cornerScale,
        settings.iconGlow3d,
        settings.iconGlowStrength,
        settings.showAmbientOrbs,
        settings.barSeparationStyle,
        settings.barOpacity
    ) {
        val base = buildGlassPalette(isDark, settings).copy(
            iconGlow3d = false,
            iconGlowStrength = 0f,
            showAmbientOrbs = false,
            barShadowElevationDp = 8f
        )
        // Neutral graphite-emerald with a brushed-silver rim, taken from the logo.
        if (isDark) base.copy(
            accent = Color(0xFF2F7D63),
            accentSoft = Color(0x332F7D63),
            accentBright = Color(0xFF9DC7B5),
            bgTop = Color(0xFF14211D),
            bgMid = Color(0xFF0E1815),
            bgBottom = Color(0xFF090F0D),
            surfaceGlass = Color.White.copy(alpha = 0.06f),
            surfaceGlassStrong = Color(0xF21A2824),
            borderRimGlow = Color(0x33C3CFCA)
        ) else base.copy(
            accent = Color(0xFF236B53),
            accentBright = Color(0xFF2F7D63),
            bgTop = Color(0xFFF2F4F3),
            bgMid = Color(0xFFE9EDEB),
            bgBottom = Color(0xFFE2E7E5),
            borderRimGlow = Color(0x33536B62)
        )
    }

    val motionConfig = remember(settings.motionStyle, settings.bounceStrength) {
        MotionConfig(style = settings.motionStyle, bounceStrength = settings.bounceStrength)
    }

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

    CompositionLocalProvider(
        LocalGlassPalette provides palette,
        LocalMotionConfig provides motionConfig
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = HorizonTypography,
            content = content
        )
    }
}

/** Overload kept for WidgetConfigActivity compatibility. */
@Composable
fun HorizonTheme(
    themeMode: ThemeMode,
    accentIndex: Int,
    blurIntensity: BlurIntensity = BlurIntensity.STANDARD,
    content: @Composable () -> Unit
) {
    HorizonTheme(
        settings = AppSettings(
            themeMode = themeMode,
            accentIndex = accentIndex,
            blurIntensity = blurIntensity,
            blurRadiusDp = blurIntensity.radiusDp
        ),
        content = content
    )
}
