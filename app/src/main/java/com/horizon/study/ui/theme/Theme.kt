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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.horizon.study.data.AppSettings
import com.horizon.study.data.BarSeparationStyle
import com.horizon.study.data.BlurIntensity
import com.horizon.study.data.CardTintMode
import com.horizon.study.data.GlassPreset
import com.horizon.study.data.LiveBgStyle
import com.horizon.study.data.MotionStyle
import com.horizon.study.data.ThemeMode

/**
 * Logo-sampled graphite-emerald & brushed-silver palette + curated customization swatches.
 */
object HorizonAccents {
    val palette: List<Color> = listOf(
        Color(0xFF2F7D63), // TOPR Logo Graphite-Emerald (default)
        Color(0xFF1EA372), // Vivid Emerald
        Color(0xFF2DD4BF), // Luminous Mint
        Color(0xFF7FA396), // Brushed Sage Silver
        Color(0xFF2A85FF), // Glacier Blue
        Color(0xFF6366F1), // Optical Indigo
        Color(0xFFD9822B), // Warm Amber
        Color(0xFFE05D7C)  // Optical Rose
    )

    val names: List<String> = listOf("Logo", "Emerald", "Mint", "Silver", "Blue", "Indigo", "Amber", "Rose")

    fun forIndex(index: Int): Color = palette[index.coerceIn(0, palette.lastIndex)]
}

/**
 * One-tap complete optical presets (keeps user's timer/storage prefs untouched).
 */
fun applyGlassPreset(preset: GlassPreset, s: AppSettings): AppSettings = when (preset) {
    GlassPreset.LOGO_GRAPHITE -> s.copy(
        glassPreset = preset,
        syncBarToAllUi = true,
        glassOpacity = 0.36f,
        strongGlassOpacity = 0.72f,
        blurRadiusDp = 20f,
        barOpacity = 0.44f,
        lensEnabled = true,
        lensBendStrength = 0.56f,
        glassThickness = 0.52f,
        chromaticDispersion = 0.28f,
        lensMagnification = 1.06f,
        lensOnCardsBevel = true,
        iconGlow3d = true,
        iconDepth3d = 0.62f,
        cardDepth3d = 0.52f,
        barDepth3d = 0.68f,
        borderGlow = 0.68f,
        iconGlowStrength = 0.68f,
        lightAngleDeg = 300f,
        cornerScale = 1.0f,
        borderWidthDp = 1.15f,
        customAccentArgb = 0L,
        customBgTopArgb = 0L,
        customBgMidArgb = 0L,
        customBgBottomArgb = 0L,
        gradientAngleDeg = 135f,
        gradientCenterStop = 0.48f,
        gradientIntensity = 1.0f,
        cardTintMode = CardTintMode.MATCH_THEME,
        liveBgEnabled = true,
        liveBgStyle = LiveBgStyle.AURORA,
        liveBgIntensity = 0.62f,
        liveBgSpeed = 0.85f,
        showAmbientOrbs = false,
        orbIntensity = 0.35f,
        motionStyle = MotionStyle.WATERY_BOUNCE,
        bounceStrength = 0.60f,
        scrollLight = 0.5f,
        lightBend = 0.5f,
        pressMorph = 0.5f,
        animSpeed = 1.0f,
        outerGlow = 0.0f,
        edgeRefraction = 0.4f,
        lightWidth = 0.5f,
        barSeparationStyle = BarSeparationStyle.FROSTED_FLOAT
    )

    GlassPreset.THICK_LENS -> s.copy(
        glassPreset = preset,
        syncBarToAllUi = true,
        glassOpacity = 0.22f,
        strongGlassOpacity = 0.48f,
        blurRadiusDp = 10f,
        barOpacity = 0.30f,
        lensEnabled = true,
        lensBendStrength = 0.86f,
        glassThickness = 0.82f,
        chromaticDispersion = 0.58f,
        lensMagnification = 1.11f,
        lensOnCardsBevel = true,
        iconGlow3d = true,
        iconDepth3d = 0.82f,
        cardDepth3d = 0.72f,
        barDepth3d = 0.86f,
        borderGlow = 0.90f,
        iconGlowStrength = 0.85f,
        borderWidthDp = 1.35f,
        liveBgEnabled = true,
        liveBgStyle = LiveBgStyle.WAVES,
        liveBgIntensity = 0.72f
    )

    GlassPreset.FROSTED_MIST -> s.copy(
        glassPreset = preset,
        syncBarToAllUi = true,
        glassOpacity = 0.62f,
        strongGlassOpacity = 0.82f,
        blurRadiusDp = 36f,
        barOpacity = 0.64f,
        lensEnabled = true,
        lensBendStrength = 0.30f,
        glassThickness = 0.45f,
        chromaticDispersion = 0.12f,
        lensMagnification = 1.03f,
        lensOnCardsBevel = true,
        iconGlow3d = true,
        iconDepth3d = 0.48f,
        cardDepth3d = 0.45f,
        barDepth3d = 0.55f,
        borderGlow = 0.58f,
        borderWidthDp = 1.05f,
        liveBgEnabled = true,
        liveBgStyle = LiveBgStyle.MESH,
        liveBgIntensity = 0.68f
    )

    GlassPreset.EMERALD_CLEAR -> s.copy(
        glassPreset = preset,
        syncBarToAllUi = true,
        glassOpacity = 0.32f,
        strongGlassOpacity = 0.64f,
        blurRadiusDp = 22f,
        barOpacity = 0.42f,
        lensEnabled = true,
        lensBendStrength = 0.64f,
        glassThickness = 0.62f,
        chromaticDispersion = 0.34f,
        lensMagnification = 1.08f,
        lensOnCardsBevel = true,
        iconGlow3d = true,
        iconDepth3d = 0.72f,
        cardDepth3d = 0.62f,
        barDepth3d = 0.76f,
        borderGlow = 0.82f,
        iconGlowStrength = 0.82f,
        customAccentArgb = Color(0xFF1EA372).toArgb().toLong(),
        customBgTopArgb = Color(0xFF032017).toArgb().toLong(),
        customBgMidArgb = Color(0xFF063728).toArgb().toLong(),
        customBgBottomArgb = Color(0xFF01130D).toArgb().toLong(),
        cardTintMode = CardTintMode.EMERALD,
        liveBgEnabled = true,
        liveBgStyle = LiveBgStyle.AURORA,
        liveBgIntensity = 0.78f
    )

    GlassPreset.DEEP_OBSIDIAN -> s.copy(
        glassPreset = preset,
        syncBarToAllUi = true,
        glassOpacity = 0.48f,
        strongGlassOpacity = 0.84f,
        blurRadiusDp = 16f,
        barOpacity = 0.56f,
        lensEnabled = true,
        lensBendStrength = 0.48f,
        glassThickness = 0.64f,
        chromaticDispersion = 0.22f,
        lensMagnification = 1.05f,
        lensOnCardsBevel = true,
        iconGlow3d = true,
        iconDepth3d = 0.75f,
        cardDepth3d = 0.68f,
        barDepth3d = 0.78f,
        borderGlow = 0.55f,
        borderWidthDp = 1.2f,
        customAccentArgb = Color(0xFF2F7D63).toArgb().toLong(),
        customBgTopArgb = Color(0xFF0B110F).toArgb().toLong(),
        customBgMidArgb = Color(0xFF060A09).toArgb().toLong(),
        customBgBottomArgb = Color(0xFF020403).toArgb().toLong(),
        cardTintMode = CardTintMode.SILVER,
        liveBgEnabled = true,
        liveBgStyle = LiveBgStyle.BOKEH,
        liveBgIntensity = 0.58f
    )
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
    val gradientAngleDeg: Float,
    val gradientCenterStop: Float,
    val gradientIntensity: Float,
    val liveBgEnabled: Boolean,
    val liveBgStyle: LiveBgStyle,
    val liveBgIntensity: Float,
    val liveBgSpeed: Float,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val surfaceGlass: Color,
    val surfaceGlassStrong: Color,
    val surfaceGlassSubtle: Color,
    val borderHighlight: Color,
    val borderRimGlow: Color,
    val borderSubtle: Color,
    val borderWidthDp: Float,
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
    val barTintBase: Color,
    val success: Color,
    val danger: Color,
    // Flexible optical, unified sync, 3D depth & geometry tokens
    val syncBarToAllUi: Boolean,
    val blurRadiusDp: Float,
    val glassPreset: GlassPreset,
    val glassOpacity: Float,
    val strongGlassOpacity: Float,
    val borderGlow: Float,
    val cornerScale: Float,
    val glassSheenAlpha: Float,
    val iconGlow3d: Boolean,
    val iconDepth3d: Float,
    val cardDepth3d: Float,
    val barDepth3d: Float,
    val iconGlowStrength: Float,
    val lightAngleDeg: Float,
    val showAmbientOrbs: Boolean,
    val orbIntensity: Float,
    val barSeparationStyle: BarSeparationStyle,
    val barOpacity: Float,
    val lensEnabled: Boolean,
    val lensBendStrength: Float,
    val glassThickness: Float,
    val chromaticDispersion: Float,
    val lensMagnification: Float,
    val lensOnCardsBevel: Boolean
)

val LocalFx = staticCompositionLocalOf { AppSettings() }

val LocalGlassPalette = staticCompositionLocalOf {
    buildGlassPalette(isDark = true, settings = AppSettings())
}

private fun resolveCustomColor(raw: Long, fallback: Color): Color {
    return if (raw == 0L) fallback else Color(raw.toInt())
}

private fun computeBrightAccent(base: Color, isDark: Boolean): Color {
    return if (isDark) lerp(base, Color(0xFFD6F5E8), 0.45f)
    else lerp(base, Color(0xFF0A4D38), 0.15f)
}

private fun applyGradientIntensity(top: Color, mid: Color, bottom: Color, intensity: Float): Triple<Color, Color, Color> {
    val k = intensity.coerceIn(0f, 1.5f)
    if (k <= 1f) {
        return Triple(lerp(mid, top, k), mid, lerp(mid, bottom, k))
    }
    val extra = (k - 1f) * 0.65f
    val boostedTop = if (top.luminance() >= bottom.luminance()) lerp(top, Color.White, extra * 0.25f) else lerp(top, Color.Black, extra * 0.35f)
    val boostedBottom = if (bottom.luminance() <= top.luminance()) lerp(bottom, Color.Black, extra * 0.45f) else lerp(bottom, Color.White, extra * 0.25f)
    return Triple(boostedTop, mid, boostedBottom)
}

fun buildGlassPalette(
    isDark: Boolean,
    settings: AppSettings
): HorizonGlassPalette {
    val defaultAccent = if (isDark) Color(0xFF2F7D63) else Color(0xFF236B53)
    val accent = resolveCustomColor(settings.customAccentArgb, defaultAccent)
    val accentBright = computeBrightAccent(accent, isDark)

    // Default = TOPR logo-sampled neutral graphite-emerald + brushed-silver rim
    val defaultTop = if (isDark) Color(0xFF14211D) else Color(0xFFF2F4F3)
    val defaultMid = if (isDark) Color(0xFF0E1815) else Color(0xFFE9EDEB)
    val defaultBottom = if (isDark) Color(0xFF090F0D) else Color(0xFFE2E7E5)

    val rawTop = resolveCustomColor(settings.customBgTopArgb, defaultTop)
    val rawMid = resolveCustomColor(settings.customBgMidArgb, defaultMid)
    val rawBottom = resolveCustomColor(settings.customBgBottomArgb, defaultBottom)
    val (bgTop, bgMid, bgBottom) = applyGradientIntensity(rawTop, rawMid, rawBottom, settings.gradientIntensity)

    val barTintBase = when (settings.cardTintMode) {
        CardTintMode.MATCH_THEME -> if (isDark) lerp(bgTop, accent, 0.14f) else Color(0xFFF7FAF8)
        CardTintMode.PURE_GLASS -> if (isDark) Color(0xFFEAF3EF) else Color.White
        CardTintMode.EMERALD -> if (isDark) lerp(Color(0xFF082E22), accent, 0.38f) else lerp(Color.White, accent, 0.12f)
        CardTintMode.SILVER -> if (isDark) Color(0xFFBAC6C1) else Color(0xFFEBF0EE)
    }

    val cardBaseRGB = if (settings.syncBarToAllUi) {
        barTintBase
    } else when (settings.cardTintMode) {
        CardTintMode.MATCH_THEME -> if (isDark) lerp(bgTop, Color.White, 0.08f) else Color.White
        CardTintMode.PURE_GLASS -> Color.White
        CardTintMode.EMERALD -> if (isDark) lerp(Color(0xFF0A3226), accent, 0.30f) else lerp(Color.White, accent, 0.09f)
        CardTintMode.SILVER -> if (isDark) Color(0xFFC3CFCA) else Color(0xFFEDF1EF)
    }

    val glow = settings.borderGlow.coerceIn(0f, 1.5f)
    val blur = settings.blurRadiusDp.coerceIn(0f, 60f)
    val barOp = settings.barOpacity.coerceIn(0.18f, 0.98f)
    val barBoost = when (settings.barSeparationStyle) {
        BarSeparationStyle.FROSTED_FLOAT -> 0f
        BarSeparationStyle.ELEVATED_PILL -> 0.06f
        BarSeparationStyle.ULTRA_FROST -> 0.18f
    }
    val effectiveBarOp = (barOp + barBoost).coerceIn(0.18f, 0.98f)

    // Unified Sync: when ON, every card/button/icon inherits the Section Bar's opacity, depth & edge glow!
    val effCardOp = if (settings.syncBarToAllUi) barOp else settings.glassOpacity.coerceIn(0.08f, 0.96f)
    val effStrongOp = if (settings.syncBarToAllUi) (barOp + 0.24f).coerceIn(0.28f, 0.94f) else settings.strongGlassOpacity.coerceIn(0.20f, 0.98f)
    val effCardDepth = if (settings.syncBarToAllUi) settings.barDepth3d.coerceIn(0f, 1f) else settings.cardDepth3d.coerceIn(0f, 1f)
    val effIconDepth = if (settings.syncBarToAllUi) settings.barDepth3d.coerceIn(0f, 1f) else settings.iconDepth3d.coerceIn(0f, 1f)
    val effIconGlow = if (settings.syncBarToAllUi) glow else settings.iconGlowStrength.coerceIn(0f, 1.5f)

    // Keep white/silver pure glass gentle on dark backgrounds so it looks crisp, never chalky
    val cardAlpha = if (isDark && (settings.cardTintMode == CardTintMode.PURE_GLASS || settings.cardTintMode == CardTintMode.SILVER)) {
        (effCardOp * 0.26f).coerceIn(0.05f, 0.36f)
    } else if (isDark) {
        (effCardOp * 0.62f).coerceIn(0.06f, 0.84f)
    } else {
        (effCardOp + 0.18f).coerceIn(0.24f, 0.95f)
    }

    val strongAlpha = if (isDark && (settings.cardTintMode == CardTintMode.PURE_GLASS || settings.cardTintMode == CardTintMode.SILVER)) {
        (effStrongOp * 0.34f).coerceIn(0.12f, 0.50f)
    } else if (isDark) {
        effStrongOp.coerceIn(0.20f, 0.95f)
    } else {
        (effStrongOp + 0.04f).coerceIn(0.32f, 0.98f)
    }

    val barSurfaceAlpha = if (isDark && (settings.cardTintMode == CardTintMode.PURE_GLASS || settings.cardTintMode == CardTintMode.SILVER)) {
        (effectiveBarOp * 0.28f).coerceIn(0.08f, 0.48f)
    } else if (isDark) {
        (effectiveBarOp * 0.82f).coerceIn(0.14f, 0.92f)
    } else {
        (effectiveBarOp + 0.06f).coerceIn(0.26f, 0.96f)
    }

    val barShadow = when (settings.barSeparationStyle) {
        BarSeparationStyle.FROSTED_FLOAT -> 12f + settings.barDepth3d * 10f
        BarSeparationStyle.ELEVATED_PILL -> 16f + settings.barDepth3d * 12f
        BarSeparationStyle.ULTRA_FROST -> 14f + settings.barDepth3d * 8f
    }

    val rimBase = if (isDark) lerp(Color(0xFFC3CFCA), accentBright, 0.30f) else Color.White
    val barScrimAlpha = when (settings.barSeparationStyle) {
        BarSeparationStyle.FROSTED_FLOAT -> if (settings.lensEnabled) 0.14f else 0.42f
        BarSeparationStyle.ELEVATED_PILL -> if (settings.lensEnabled) 0.10f else 0.34f
        BarSeparationStyle.ULTRA_FROST -> 0.56f
    }

    val orbK = settings.orbIntensity.coerceIn(0f, 1f)

    return HorizonGlassPalette(
        isDark = isDark,
        accent = accent,
        accentSoft = accent.copy(alpha = (0.18f + glow * 0.06f).coerceIn(0.10f, 0.34f)),
        accentBright = accentBright,
        bgTop = bgTop,
        bgMid = bgMid,
        bgBottom = bgBottom,
        gradientAngleDeg = settings.gradientAngleDeg,
        gradientCenterStop = settings.gradientCenterStop.coerceIn(0.10f, 0.90f),
        gradientIntensity = settings.gradientIntensity.coerceIn(0f, 1.5f),
        liveBgEnabled = settings.liveBgEnabled,
        liveBgStyle = settings.liveBgStyle,
        liveBgIntensity = settings.liveBgIntensity.coerceIn(0f, 1f),
        liveBgSpeed = settings.liveBgSpeed.coerceIn(0.2f, 2.0f),
        orbPrimary = accent.copy(alpha = (if (isDark) 0.55f else 0.38f) * orbK),
        orbSecondary = lerp(accent, Color(0xFF0A4D38), 0.45f).copy(alpha = (if (isDark) 0.65f else 0.28f) * orbK),
        orbTertiary = Color(0xFFC3CFCA).copy(alpha = (if (isDark) 0.26f else 0.45f) * orbK),
        surfaceGlass = cardBaseRGB.copy(alpha = cardAlpha),
        surfaceGlassStrong = (if (isDark && settings.cardTintMode == CardTintMode.MATCH_THEME && !settings.syncBarToAllUi) Color(0xFF1A2824) else cardBaseRGB)
            .copy(alpha = strongAlpha),
        surfaceGlassSubtle = if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFF08241B).copy(alpha = 0.055f),
        borderHighlight = Color.White.copy(alpha = ((if (isDark) 0.28f else 0.88f) * (0.40f + glow * 0.48f)).coerceIn(0.06f, 0.92f)),
        borderRimGlow = rimBase.copy(alpha = ((if (isDark) 0.24f else 0.28f) * (0.35f + glow * 0.60f)).coerceIn(0.04f, 0.65f)),
        borderSubtle = if (isDark) Color.White.copy(alpha = (0.06f + glow * 0.04f).coerceIn(0.03f, 0.18f)) else Color(0xFF08241B).copy(alpha = 0.09f),
        borderWidthDp = settings.borderWidthDp.coerceIn(0.5f, 3.0f),
        textPrimary = if (isDark) Color(0xFFF2F7F5) else Color(0xFF091B15),
        textSecondary = if (isDark) Color(0xFFBACCC4) else Color(0xFF28473D),
        textTertiary = if (isDark) Color(0xFF819A90) else Color(0xFF537065),
        divider = if (isDark) Color(0xFFD5E8E0).copy(alpha = 0.10f) else Color(0xFF091B15).copy(alpha = 0.09f),
        sheetBackground = (if (isDark) Color(0xFF101B18) else Color(0xFFF4F7F5)).copy(alpha = 0.96f),
        barBackground = barTintBase.copy(alpha = barSurfaceAlpha),
        barBackgroundTop = lerp(barTintBase, Color.White, if (isDark) 0.10f else 0.78f).copy(alpha = (barSurfaceAlpha + 0.06f).coerceAtMost(0.95f)),
        barBorderTop = Color.White.copy(alpha = ((if (isDark) 0.34f else 0.94f) * (0.45f + glow * 0.42f)).coerceIn(0.12f, 0.96f)),
        barScrimColor = bgBottom.copy(alpha = barScrimAlpha),
        barShadowElevationDp = barShadow,
        barTintBase = barTintBase,
        success = if (isDark) Color(0xFF34D399) else Color(0xFF0E8F60),
        danger = if (isDark) Color(0xFFFF5A52) else Color(0xFFD93025),
        syncBarToAllUi = settings.syncBarToAllUi,
        blurRadiusDp = blur,
        glassPreset = settings.glassPreset,
        glassOpacity = effCardOp,
        strongGlassOpacity = effStrongOp,
        borderGlow = glow,
        cornerScale = settings.cornerScale.coerceIn(0.55f, 1.40f),
        glassSheenAlpha = (0.10f * (0.4f + glow * 0.5f)).coerceIn(0.03f, 0.22f),
        iconGlow3d = settings.iconGlow3d,
        iconDepth3d = effIconDepth,
        cardDepth3d = effCardDepth,
        barDepth3d = settings.barDepth3d.coerceIn(0f, 1f),
        iconGlowStrength = effIconGlow,
        lightAngleDeg = settings.lightAngleDeg,
        showAmbientOrbs = settings.showAmbientOrbs,
        orbIntensity = orbK,
        barSeparationStyle = settings.barSeparationStyle,
        barOpacity = effectiveBarOp,
        lensEnabled = settings.lensEnabled,
        lensBendStrength = settings.lensBendStrength.coerceIn(0f, 1f),
        glassThickness = settings.glassThickness.coerceIn(0f, 1f),
        chromaticDispersion = settings.chromaticDispersion.coerceIn(0f, 1f),
        lensMagnification = settings.lensMagnification.coerceIn(0.95f, 1.20f),
        lensOnCardsBevel = settings.lensOnCardsBevel
    )
}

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
    val palette = remember(isDark, settings) {
        val p = buildGlassPalette(isDark, settings)
        if (!settings.syncBarToAllUi) p else p.copy(
            surfaceGlass = p.barBackground,
            surfaceGlassStrong = p.barBackgroundTop,
            surfaceGlassSubtle = p.barBackground,
            borderHighlight = p.barBorderTop
        )
    }

    val motionConfig = remember(settings.motionStyle, settings.bounceStrength, settings.animSpeed) {
        MotionConfig(style = settings.motionStyle, bounceStrength = settings.bounceStrength, speed = settings.animSpeed)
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
        LocalMotionConfig provides motionConfig,
        LocalFx provides settings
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
