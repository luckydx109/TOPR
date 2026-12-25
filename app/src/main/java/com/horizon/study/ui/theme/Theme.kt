package com.horizon.study.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.horizon.study.R
import com.horizon.study.data.AppSettings
import com.horizon.study.data.BarSeparationStyle
import com.horizon.study.data.BlurIntensity
import com.horizon.study.data.CardTintMode
import com.horizon.study.data.GlassPreset
import com.horizon.study.data.LiveBgStyle
import com.horizon.study.data.MotionStyle
import com.horizon.study.data.TabTransitionStyle
import com.horizon.study.data.ThemeMode

/**
 * Apple iOS-inspired soft rounded bold typeface (Nunito, SIL OFL 1.1).
 * Bundled as static TTF weights for consistent crisp rendering across API 26–35.
 */
val ToprFontFamily = FontFamily(
    Font(R.font.nunito_medium, FontWeight.Normal),
    Font(R.font.nunito_medium, FontWeight.Medium),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
    Font(R.font.nunito_extrabold, FontWeight.Black)
)

/**
 * Logo-sampled graphite-emerald default + curated Apple iOS system hues.
 */
object HorizonAccents {
    val palette: List<Color> = listOf(
        Color(0xFF2F7D63), // Logo Graphite-Emerald (default)
        Color(0xFF0A84FF), // iOS System Blue
        Color(0xFF30D158), // iOS System Mint / Green
        Color(0xFF5E5CE6), // iOS System Indigo
        Color(0xFF32ADE6), // iOS System Cyan
        Color(0xFFFF9F0A), // iOS System Amber
        Color(0xFFFF375F), // iOS System Rose
        Color(0xFF8E8E93)  // iOS Titanium Gray
    )

    val names: List<String> = listOf("Logo", "Blue", "Mint", "Indigo", "Cyan", "Amber", "Rose", "Silver")

    fun forIndex(index: Int): Color = palette[index.coerceIn(0, palette.lastIndex)]
}

/**
 * WCAG 2.1 contrast helpers — guarantee readable text/icons even under extreme custom colors.
 */
fun contrastRatio(fg: Color, bg: Color): Float {
    val l1 = fg.luminance()
    val l2 = bg.luminance()
    return (maxOf(l1, l2) + 0.05f) / (minOf(l1, l2) + 0.05f)
}

fun bestOnColor(background: Color): Color {
    // Matches Apple iOS: vivid saturated accents (Blue #0A84FF, Emerald, Indigo, Teal, Amber)
    // always carry crisp white icons/text; dark ink is reserved for genuinely light surfaces.
    return if (background.luminance() < 0.48f) Color(0xFFFFFFFF) else Color(0xFF0B0F12)
}

fun ensureReadable(fg: Color, bg: Color, minRatio: Float = 4.5f): Color {
    if (contrastRatio(fg, bg) >= minRatio) return fg
    val target = bestOnColor(bg)
    var candidate = fg
    for (step in 1..12) {
        candidate = lerp(fg, target, step / 12f)
        if (contrastRatio(candidate, bg) >= minRatio) return candidate
    }
    return target
}

/** Miniature swatch preview colors for each template card in Appearance Studio. */
@Immutable
data class PresetPreviewColors(
    val bgTop: Color,
    val bgBottom: Color,
    val glass: Color,
    val accent: Color,
    val ink: Color,
    val tagline: String
)

fun presetPreviewColors(preset: GlassPreset): PresetPreviewColors = when (preset) {
    GlassPreset.DEFAULT_TOPR -> PresetPreviewColors(
        Color(0xFF090B14), Color(0xFF000000), Color(0xFF10243C), Color(0xFF133E6A), Color(0xFFF5F8FF), "Signature Sapphire"
    )
    GlassPreset.MINIMAL -> PresetPreviewColors(
        Color(0xFF121214), Color(0xFF0C0C0E), Color(0xFF1E1E22), Color(0xFF2F7D63), Color(0xFFF2F2F7), "Zero-Anim Battery"
    )
    GlassPreset.LOGO_GRAPHITE -> PresetPreviewColors(
        Color(0xFF14211D), Color(0xFF070C0A), Color(0xFF1E322C), Color(0xFF2F7D63), Color(0xFFF2F7F5), "Signature Emerald"
    )
    GlassPreset.DEEP_OBSIDIAN -> PresetPreviewColors(
        Color(0xFF0B0F18), Color(0xFF000000), Color(0xFF161D2C), Color(0xFF0A84FF), Color(0xFFF5F5F7), "Midnight iOS Blue"
    )
    GlassPreset.EMERALD_CLEAR -> PresetPreviewColors(
        Color(0xFF042219), Color(0xFF01100B), Color(0xFF0E3E30), Color(0xFF30D158), Color(0xFFECFFF2), "Luminous Mint"
    )
    GlassPreset.THICK_LENS -> PresetPreviewColors(
        Color(0xFF0B1C26), Color(0xFF061016), Color(0xFF183648), Color(0xFF64D2FF), Color(0xFFEFF9FF), "Refracted Glacier"
    )
    GlassPreset.NEBULA_INDIGO -> PresetPreviewColors(
        Color(0xFF12102B), Color(0xFF070614), Color(0xFF221E4B), Color(0xFF5E5CE6), Color(0xFFF3F2FF), "Cosmic Indigo"
    )
    GlassPreset.FROSTED_MIST -> PresetPreviewColors(
        Color(0xFFF2F5F4), Color(0xFFE1E9E6), Color(0xFFFFFFFF), Color(0xFF236B53), Color(0xFF111815), "Soft Light Frost"
    )
    GlassPreset.IOS_DAYLIGHT -> PresetPreviewColors(
        Color(0xFFF5F5F7), Color(0xFFE3EAF6), Color(0xFFFFFFFF), Color(0xFF007AFF), Color(0xFF1C1C1E), "Apple Daylight"
    )
    GlassPreset.PEARL_SAGE -> PresetPreviewColors(
        Color(0xFFF6FAF8), Color(0xFFE2EEE9), Color(0xFFFFFFFF), Color(0xFF0D9488), Color(0xFF112220), "Porcelain Teal"
    )
    GlassPreset.WARM_SAND -> PresetPreviewColors(
        Color(0xFFFAF7F2), Color(0xFFECE2D4), Color(0xFFFFFFFF), Color(0xFFD97706), Color(0xFF231B12), "Warm Paper"
    )
}

private val CLASSIC_GLASS_SHAPE_SELECTOR = com.horizon.study.data.ShapeGlassStyle(
    glassThickness = 0.68f, opacity = 0.74f, blurDp = 12f, depth3d = 0.70f, innerLight = 0.82f,
    outerGlow = 0.0f, bend = 0.55f, dispersion = 0.28f, magnification = 1.08f,
    borderWidthDp = 1.2f, cornerScale = 1.0f, tintMix = 0.85f, bounce = 0.66f, pressMorph = 0.35f, ripple = 0.45f
)
private val CLASSIC_GLASS_SHAPE_BAR = com.horizon.study.data.ShapeGlassStyle(
    glassThickness = 0.58f, opacity = 0.54f, blurDp = 22f, depth3d = 0.64f, innerLight = 0.68f,
    outerGlow = 0.0f, bend = 0.52f, dispersion = 0.28f, magnification = 1.05f,
    borderWidthDp = 1.1f, cornerScale = 1.0f, tintMix = 0.08f, bounce = 0.45f, pressMorph = 0.20f, ripple = 0.30f
)
private val CLASSIC_GLASS_SHAPE_BOX = com.horizon.study.data.ShapeGlassStyle(
    glassThickness = 0.68f, opacity = 0.70f, blurDp = 14f, depth3d = 0.70f, innerLight = 0.72f,
    outerGlow = 0.0f, bend = 0.46f, dispersion = 0.22f, magnification = 1.03f,
    borderWidthDp = 1.15f, cornerScale = 1.0f, tintMix = 0.06f, bounce = 0.40f, pressMorph = 0.20f, ripple = 0.32f
)
private val CLASSIC_GLASS_SHAPE_SWITCH = com.horizon.study.data.ShapeGlassStyle(
    glassThickness = 0.68f, opacity = 0.70f, blurDp = 10f, depth3d = 0.76f, innerLight = 0.80f,
    outerGlow = 0.0f, bend = 0.52f, dispersion = 0.26f, magnification = 1.07f,
    borderWidthDp = 1.15f, cornerScale = 1.0f, tintMix = 0.75f, bounce = 0.70f, pressMorph = 0.42f, ripple = 0.48f
)
private val CLASSIC_GLASS_SHAPE_CONTROL = com.horizon.study.data.ShapeGlassStyle(
    glassThickness = 0.62f, opacity = 0.66f, blurDp = 10f, depth3d = 0.72f, innerLight = 0.76f,
    outerGlow = 0.0f, bend = 0.46f, dispersion = 0.22f, magnification = 1.05f,
    borderWidthDp = 1.1f, cornerScale = 1.0f, tintMix = 0.14f, bounce = 0.64f, pressMorph = 0.36f, ripple = 0.46f
)
private val CLASSIC_GLASS_SHAPE_WIDGET = com.horizon.study.data.ShapeGlassStyle(
    glassThickness = 0.72f, opacity = 0.86f, blurDp = 14f, depth3d = 0.74f, innerLight = 0.78f,
    outerGlow = 0.0f, bend = 0.52f, dispersion = 0.25f, magnification = 1.05f,
    borderWidthDp = 1.3f, cornerScale = 1.0f, tintMix = 0.08f, bounce = 0.0f, pressMorph = 0.0f, ripple = 0.0f
)

private val MINIMAL_FLAT_SHAPE = com.horizon.study.data.ShapeGlassStyle(
    glassThickness = 0.0f, opacity = 0.96f, blurDp = 0f, depth3d = 0.0f, innerLight = 0.0f,
    outerGlow = 0.0f, bend = 0.0f, dispersion = 0.0f, magnification = 1.0f,
    borderWidthDp = 0.8f, cornerScale = 1.0f, tintMix = 0.0f, bounce = 0.0f, pressMorph = 0.0f, ripple = 0.0f
)

private fun derivePresetShapes(s: AppSettings): AppSettings {
    val thick = s.glassThickness.coerceIn(0f, 1f)
    val bend = s.lensBendStrength.coerceIn(0f, 1f)
    val disp = s.chromaticDispersion.coerceIn(0f, 1f)
    val mag = s.lensMagnification.coerceIn(0.95f, 1.25f)
    val barOp = s.barOpacity.coerceIn(0.18f, 0.98f)
    val cardOp = s.glassOpacity.coerceIn(0.08f, 0.96f)
    val blur = s.blurRadiusDp.coerceIn(0f, 36f)
    val cDepth = s.cardDepth3d.coerceIn(0f, 1f)
    val bDepth = s.barDepth3d.coerceIn(0f, 1f)
    val iLight = (0.30f + s.borderGlow.coerceIn(0f, 1.5f) * 0.56f).coerceIn(0f, 1.4f)
    val bw = s.borderWidthDp.coerceIn(0.4f, 3.4f)
    val cs = s.cornerScale.coerceIn(0.45f, 1.45f)
    val oGlow = s.outerGlow.coerceIn(0f, 1f)
    val bnc = s.bounceStrength.coerceIn(0f, 1f)
    val pm = s.pressMorph.coerceIn(0f, 1f)

    return s.copy(
        selectorStyle = com.horizon.study.data.ShapeGlassStyle(
            glassThickness = (thick * 1.06f).coerceIn(0f, 1f),
            opacity = (barOp + 0.16f).coerceIn(0.24f, 0.96f),
            blurDp = (blur * 0.55f).coerceIn(0f, 36f),
            depth3d = (bDepth * 0.95f).coerceIn(0f, 1f),
            innerLight = (iLight * 1.08f).coerceIn(0f, 1.4f),
            outerGlow = (oGlow * 0.65f).coerceIn(0f, 1f),
            bend = bend,
            dispersion = disp,
            magnification = (1f + (mag - 1f) * 1.1f).coerceIn(0.95f, 1.25f),
            borderWidthDp = bw,
            cornerScale = cs,
            tintMix = 0.85f,
            bounce = bnc,
            pressMorph = (pm * 0.68f).coerceIn(0f, 1f),
            ripple = 0.44f
        ),
        barStyle = com.horizon.study.data.ShapeGlassStyle(
            glassThickness = thick,
            opacity = barOp,
            blurDp = blur,
            depth3d = bDepth,
            innerLight = iLight,
            outerGlow = (oGlow * 0.55f).coerceIn(0f, 1f),
            bend = bend,
            dispersion = disp,
            magnification = mag,
            borderWidthDp = bw,
            cornerScale = cs,
            tintMix = 0.08f,
            bounce = (bnc * 0.72f).coerceIn(0f, 1f),
            pressMorph = (pm * 0.40f).coerceIn(0f, 1f),
            ripple = 0.30f
        ),
        boxStyle = com.horizon.study.data.ShapeGlassStyle(
            glassThickness = (thick * 0.98f).coerceIn(0f, 1f),
            opacity = cardOp.coerceIn(0.18f, 0.96f),
            blurDp = (blur * 0.68f).coerceIn(0f, 36f),
            depth3d = cDepth,
            innerLight = (iLight * 0.94f).coerceIn(0f, 1.4f),
            outerGlow = (oGlow * 0.45f).coerceIn(0f, 1f),
            bend = (bend * 0.82f).coerceIn(0f, 1f),
            dispersion = (disp * 0.76f).coerceIn(0f, 1f),
            magnification = (1f + (mag - 1f) * 0.65f).coerceIn(0.95f, 1.25f),
            borderWidthDp = bw,
            cornerScale = cs,
            tintMix = 0.06f,
            bounce = (bnc * 0.62f).coerceIn(0f, 1f),
            pressMorph = (pm * 0.38f).coerceIn(0f, 1f),
            ripple = 0.32f
        ),
        switchStyle = com.horizon.study.data.ShapeGlassStyle(
            glassThickness = (thick * 1.04f).coerceIn(0f, 1f),
            opacity = (cardOp + 0.14f).coerceIn(0.28f, 0.96f),
            blurDp = (blur * 0.48f).coerceIn(0f, 36f),
            depth3d = (bDepth * 1.02f).coerceIn(0f, 1f),
            innerLight = (iLight * 1.06f).coerceIn(0f, 1.4f),
            outerGlow = (oGlow * 0.65f).coerceIn(0f, 1f),
            bend = (bend * 0.92f).coerceIn(0f, 1f),
            dispersion = (disp * 0.88f).coerceIn(0f, 1f),
            magnification = (1f + (mag - 1f) * 1.05f).coerceIn(0.95f, 1.25f),
            borderWidthDp = bw,
            cornerScale = cs,
            tintMix = 0.75f,
            bounce = bnc,
            pressMorph = (pm * 0.76f).coerceIn(0f, 1f),
            ripple = 0.46f
        ),
        controlStyle = com.horizon.study.data.ShapeGlassStyle(
            glassThickness = (thick * 0.96f).coerceIn(0f, 1f),
            opacity = (cardOp + 0.12f).coerceIn(0.26f, 0.96f),
            blurDp = (blur * 0.48f).coerceIn(0f, 36f),
            depth3d = cDepth.coerceAtLeast(bDepth * 0.85f).coerceIn(0f, 1f),
            innerLight = iLight,
            outerGlow = (oGlow * 0.55f).coerceIn(0f, 1f),
            bend = (bend * 0.85f).coerceIn(0f, 1f),
            dispersion = (disp * 0.80f).coerceIn(0f, 1f),
            magnification = (1f + (mag - 1f) * 0.85f).coerceIn(0.95f, 1.25f),
            borderWidthDp = bw,
            cornerScale = cs,
            tintMix = 0.14f,
            bounce = (bnc * 0.92f).coerceIn(0f, 1f),
            pressMorph = (pm * 0.65f).coerceIn(0f, 1f),
            ripple = 0.44f
        ),
        widgetStyle = com.horizon.study.data.ShapeGlassStyle(
            glassThickness = (thick * 1.04f).coerceIn(0f, 1f),
            opacity = (barOp + 0.34f).coerceIn(0.54f, 0.95f),
            blurDp = (blur * 0.60f).coerceIn(0f, 36f),
            depth3d = bDepth,
            innerLight = iLight,
            outerGlow = (oGlow * 0.50f).coerceIn(0f, 1f),
            bend = (bend * 0.90f).coerceIn(0f, 1f),
            dispersion = (disp * 0.82f).coerceIn(0f, 1f),
            magnification = mag,
            borderWidthDp = (bw + 0.1f).coerceIn(0.4f, 3.4f),
            cornerScale = cs,
            tintMix = 0.08f,
            bounce = 0f,
            pressMorph = 0f,
            ripple = 0f
        )
    )
}

private fun restoreClassicGlassBase(s: AppSettings): AppSettings = s.copy(
    ambientAnimsEnabled = true,
    sheenSweepEnabled = false,
    staggerCards = true,
    tickBurstEnabled = true,
    rollingDigits = true,
    motionStyle = MotionStyle.WATERY_BOUNCE,
    tabTransitionStyle = TabTransitionStyle.CREATIVE,
    bounceStrength = 0.65f,
    pressMorph = 0.55f,
    animSpeed = 1.0f,
    scrollEdgeEnabled = true,
    scrollEdgeHorizontal = true,
    scrollEdgeDirection = -0.75f,
    scrollEdgeIntensity = 0.72f,
    scrollEdgeMorph = 0.50f,
    scrollEdgeBlur = 0.45f,
    scrollEdgeBend = 0.62f,
    scrollEdgeSizeDp = 48f,
    scrollEdgeDepth = 0.55f,
    scrollEdgeFade = 0.75f,
    selectorStyle = CLASSIC_GLASS_SHAPE_SELECTOR,
    barStyle = CLASSIC_GLASS_SHAPE_BAR,
    boxStyle = CLASSIC_GLASS_SHAPE_BOX,
    switchStyle = CLASSIC_GLASS_SHAPE_SWITCH,
    controlStyle = CLASSIC_GLASS_SHAPE_CONTROL,
    widgetStyle = CLASSIC_GLASS_SHAPE_WIDGET
)

/**
 * Eleven studio-crafted complete presets (Default + Minimal + 5 Dark + 4 Light).
 * Keeps user's timer, storage & reminder preferences untouched.
 */
fun applyGlassPreset(preset: GlassPreset, s: AppSettings): AppSettings = when (preset) {
    GlassPreset.DEFAULT_TOPR -> {
        val def = AppSettings()
        s.copy(
            themeMode = def.themeMode,
            glassPreset = preset,
            syncBarToAllUi = def.syncBarToAllUi,
            autoContrastLock = def.autoContrastLock,
            cardTintMode = def.cardTintMode,
            barSeparationStyle = def.barSeparationStyle,
            glassOpacity = def.glassOpacity,
            strongGlassOpacity = def.strongGlassOpacity,
            blurRadiusDp = def.blurRadiusDp,
            barOpacity = def.barOpacity,
            lensEnabled = def.lensEnabled,
            lensBendStrength = def.lensBendStrength,
            glassThickness = def.glassThickness,
            chromaticDispersion = def.chromaticDispersion,
            lensMagnification = def.lensMagnification,
            lensOnCardsBevel = def.lensOnCardsBevel,
            iconGlow3d = def.iconGlow3d,
            iconDepth3d = def.iconDepth3d,
            cardDepth3d = def.cardDepth3d,
            barDepth3d = def.barDepth3d,
            borderGlow = def.borderGlow,
            iconGlowStrength = def.iconGlowStrength,
            lightAngleDeg = def.lightAngleDeg,
            cornerScale = def.cornerScale,
            borderWidthDp = def.borderWidthDp,
            outerGlow = def.outerGlow,
            customAccentArgb = def.customAccentArgb,
            customBgTopArgb = def.customBgTopArgb,
            customBgMidArgb = def.customBgMidArgb,
            customBgBottomArgb = def.customBgBottomArgb,
            gradientAngleDeg = def.gradientAngleDeg,
            gradientCenterStop = def.gradientCenterStop,
            gradientIntensity = def.gradientIntensity,
            liveBgEnabled = def.liveBgEnabled,
            liveBgStyle = def.liveBgStyle,
            liveBgIntensity = def.liveBgIntensity,
            liveBgSpeed = def.liveBgSpeed,
            showAmbientOrbs = def.showAmbientOrbs,
            orbIntensity = def.orbIntensity,
            motionStyle = def.motionStyle,
            tabTransitionStyle = def.tabTransitionStyle,
            staggerCards = def.staggerCards,
            tickBurstEnabled = def.tickBurstEnabled,
            rollingDigits = def.rollingDigits,
            ambientAnimsEnabled = def.ambientAnimsEnabled,
            sheenSweepEnabled = def.sheenSweepEnabled,
            glassSheenSweep = def.glassSheenSweep,
            densityScale = def.densityScale,
            bounceStrength = def.bounceStrength,
            pressMorph = def.pressMorph,
            animSpeed = def.animSpeed,
            scrollEdgeEnabled = def.scrollEdgeEnabled,
            scrollEdgeHorizontal = def.scrollEdgeHorizontal,
            scrollEdgeDirection = def.scrollEdgeDirection,
            scrollEdgeIntensity = def.scrollEdgeIntensity,
            scrollEdgeMorph = def.scrollEdgeMorph,
            scrollEdgeBlur = def.scrollEdgeBlur,
            scrollEdgeBend = def.scrollEdgeBend,
            scrollEdgeSizeDp = def.scrollEdgeSizeDp,
            scrollEdgeDepth = def.scrollEdgeDepth,
            scrollEdgeFade = def.scrollEdgeFade,
            selectorStyle = def.selectorStyle,
            barStyle = def.barStyle,
            boxStyle = def.boxStyle,
            switchStyle = def.switchStyle,
            controlStyle = def.controlStyle,
            widgetStyle = def.widgetStyle
        )
    }

    GlassPreset.MINIMAL -> s.copy(
        themeMode = ThemeMode.DARK,
        glassPreset = preset,
        syncBarToAllUi = true,
        autoContrastLock = true,
        cardTintMode = CardTintMode.MATCH_THEME,
        barSeparationStyle = BarSeparationStyle.FROSTED_FLOAT,
        glassOpacity = 0.94f,
        strongGlassOpacity = 0.98f,
        blurRadiusDp = 0f,
        barOpacity = 0.96f,
        lensEnabled = false,
        lensBendStrength = 0f,
        glassThickness = 0f,
        chromaticDispersion = 0f,
        lensMagnification = 1.0f,
        lensOnCardsBevel = false,
        iconGlow3d = false,
        iconDepth3d = 0f,
        cardDepth3d = 0f,
        barDepth3d = 0f,
        borderGlow = 0f,
        iconGlowStrength = 0f,
        lightAngleDeg = 270f,
        cornerScale = 1.0f,
        borderWidthDp = 0.8f,
        outerGlow = 0f,
        customAccentArgb = Color(0xFF2F7D63).toArgb().toLong(),
        customBgTopArgb = Color(0xFF0E0E10).toArgb().toLong(),
        customBgMidArgb = Color(0xFF0C0C0E).toArgb().toLong(),
        customBgBottomArgb = Color(0xFF0A0A0C).toArgb().toLong(),
        gradientAngleDeg = 180f,
        gradientCenterStop = 0.5f,
        gradientIntensity = 0f,
        liveBgEnabled = false,
        liveBgIntensity = 0f,
        showAmbientOrbs = false,
        orbIntensity = 0f,
        motionStyle = MotionStyle.CRISP,
        tabTransitionStyle = TabTransitionStyle.SLIDE,
        staggerCards = false,
        tickBurstEnabled = false,
        rollingDigits = false,
        ambientAnimsEnabled = false,
        sheenSweepEnabled = false,
        glassSheenSweep = 0f,
        densityScale = 1.0f,
        bounceStrength = 0f,
        pressMorph = 0f,
        animSpeed = 0.5f,
        scrollEdgeEnabled = false,
        scrollEdgeHorizontal = false,
        scrollEdgeDirection = 0f,
        scrollEdgeIntensity = 0f,
        scrollEdgeMorph = 0f,
        scrollEdgeBlur = 0f,
        scrollEdgeBend = 0f,
        scrollEdgeDepth = 0f,
        scrollEdgeFade = 0f,
        selectorStyle = MINIMAL_FLAT_SHAPE.copy(opacity = 0.98f, tintMix = 0.85f),
        barStyle = MINIMAL_FLAT_SHAPE.copy(opacity = 0.96f),
        boxStyle = MINIMAL_FLAT_SHAPE.copy(opacity = 0.94f),
        switchStyle = MINIMAL_FLAT_SHAPE.copy(opacity = 0.96f, tintMix = 0.85f),
        controlStyle = MINIMAL_FLAT_SHAPE.copy(opacity = 0.94f),
        widgetStyle = MINIMAL_FLAT_SHAPE.copy(opacity = 0.96f)
    )

    GlassPreset.LOGO_GRAPHITE -> derivePresetShapes(restoreClassicGlassBase(s).copy(
        themeMode = ThemeMode.DARK,
        glassPreset = preset,
        syncBarToAllUi = true,
        autoContrastLock = true,
        glassOpacity = 0.36f,
        strongGlassOpacity = 0.72f,
        blurRadiusDp = 22f,
        barOpacity = 0.46f,
        lensEnabled = true,
        lensBendStrength = 0.60f,
        glassThickness = 0.56f,
        chromaticDispersion = 0.30f,
        lensMagnification = 1.06f,
        lensOnCardsBevel = true,
        iconGlow3d = true,
        iconDepth3d = 0.64f,
        cardDepth3d = 0.54f,
        barDepth3d = 0.70f,
        borderGlow = 0.72f,
        iconGlowStrength = 0.72f,
        lightAngleDeg = 300f,
        cornerScale = 1.0f,
        borderWidthDp = 1.1f,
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
        liveBgIntensity = 0.64f,
        liveBgSpeed = 0.85f,
        showAmbientOrbs = false,
        orbIntensity = 0.35f,
        motionStyle = MotionStyle.WATERY_BOUNCE,
        tabTransitionStyle = TabTransitionStyle.CREATIVE,
        staggerCards = true,
        tickBurstEnabled = true,
        rollingDigits = true,
        glassSheenSweep = 0.42f,
        densityScale = 1.0f,
        bounceStrength = 0.65f,
        pressMorph = 0.55f,
        animSpeed = 1.0f,
        outerGlow = 0.12f,
        barSeparationStyle = BarSeparationStyle.FROSTED_FLOAT
    ))

    GlassPreset.DEEP_OBSIDIAN -> derivePresetShapes(restoreClassicGlassBase(s).copy(
        themeMode = ThemeMode.DARK,
        glassPreset = preset,
        syncBarToAllUi = true,
        autoContrastLock = true,
        glassOpacity = 0.42f,
        strongGlassOpacity = 0.78f,
        blurRadiusDp = 24f,
        barOpacity = 0.52f,
        lensEnabled = true,
        lensBendStrength = 0.58f,
        glassThickness = 0.62f,
        chromaticDispersion = 0.28f,
        lensMagnification = 1.06f,
        lensOnCardsBevel = true,
        iconGlow3d = true,
        iconDepth3d = 0.72f,
        cardDepth3d = 0.64f,
        barDepth3d = 0.78f,
        borderGlow = 0.68f,
        iconGlowStrength = 0.74f,
        borderWidthDp = 1.15f,
        customAccentArgb = Color(0xFF0A84FF).toArgb().toLong(),
        customBgTopArgb = Color(0xFF0B101B).toArgb().toLong(),
        customBgMidArgb = Color(0xFF05070D).toArgb().toLong(),
        customBgBottomArgb = Color(0xFF000000).toArgb().toLong(),
        gradientAngleDeg = 160f,
        cardTintMode = CardTintMode.SILVER,
        liveBgEnabled = true,
        liveBgStyle = LiveBgStyle.MESH,
        liveBgIntensity = 0.58f,
        glassSheenSweep = 0.50f,
        outerGlow = 0.18f
    ))

    GlassPreset.EMERALD_CLEAR -> derivePresetShapes(restoreClassicGlassBase(s).copy(
        themeMode = ThemeMode.DARK,
        glassPreset = preset,
        syncBarToAllUi = true,
        autoContrastLock = true,
        glassOpacity = 0.30f,
        strongGlassOpacity = 0.62f,
        blurRadiusDp = 22f,
        barOpacity = 0.40f,
        lensEnabled = true,
        lensBendStrength = 0.68f,
        glassThickness = 0.64f,
        chromaticDispersion = 0.38f,
        lensMagnification = 1.08f,
        lensOnCardsBevel = true,
        iconGlow3d = true,
        iconDepth3d = 0.74f,
        cardDepth3d = 0.62f,
        barDepth3d = 0.76f,
        borderGlow = 0.86f,
        iconGlowStrength = 0.84f,
        customAccentArgb = Color(0xFF30D158).toArgb().toLong(),
        customBgTopArgb = Color(0xFF032016).toArgb().toLong(),
        customBgMidArgb = Color(0xFF063425).toArgb().toLong(),
        customBgBottomArgb = Color(0xFF01120C).toArgb().toLong(),
        gradientAngleDeg = 140f,
        cardTintMode = CardTintMode.EMERALD,
        liveBgEnabled = true,
        liveBgStyle = LiveBgStyle.AURORA,
        liveBgIntensity = 0.78f,
        glassSheenSweep = 0.52f,
        outerGlow = 0.22f
    ))

    GlassPreset.THICK_LENS -> derivePresetShapes(restoreClassicGlassBase(s).copy(
        themeMode = ThemeMode.DARK,
        glassPreset = preset,
        syncBarToAllUi = true,
        autoContrastLock = true,
        glassOpacity = 0.24f,
        strongGlassOpacity = 0.50f,
        blurRadiusDp = 12f,
        barOpacity = 0.32f,
        lensEnabled = true,
        lensBendStrength = 0.90f,
        glassThickness = 0.86f,
        chromaticDispersion = 0.62f,
        lensMagnification = 1.12f,
        lensOnCardsBevel = true,
        iconGlow3d = true,
        iconDepth3d = 0.84f,
        cardDepth3d = 0.74f,
        barDepth3d = 0.88f,
        borderGlow = 0.94f,
        iconGlowStrength = 0.88f,
        borderWidthDp = 1.3f,
        customAccentArgb = Color(0xFF32ADE6).toArgb().toLong(),
        customBgTopArgb = Color(0xFF0A1D29).toArgb().toLong(),
        customBgMidArgb = Color(0xFF07141D).toArgb().toLong(),
        customBgBottomArgb = Color(0xFF040B11).toArgb().toLong(),
        gradientAngleDeg = 125f,
        cardTintMode = CardTintMode.PURE_GLASS,
        liveBgEnabled = true,
        liveBgStyle = LiveBgStyle.AURORA,
        liveBgIntensity = 0.74f,
        glassSheenSweep = 0.68f,
        outerGlow = 0.20f
    ))

    GlassPreset.NEBULA_INDIGO -> derivePresetShapes(restoreClassicGlassBase(s).copy(
        themeMode = ThemeMode.DARK,
        glassPreset = preset,
        syncBarToAllUi = true,
        autoContrastLock = true,
        glassOpacity = 0.34f,
        strongGlassOpacity = 0.68f,
        blurRadiusDp = 26f,
        barOpacity = 0.44f,
        lensEnabled = true,
        lensBendStrength = 0.62f,
        glassThickness = 0.60f,
        chromaticDispersion = 0.42f,
        lensMagnification = 1.07f,
        lensOnCardsBevel = true,
        iconGlow3d = true,
        iconDepth3d = 0.74f,
        cardDepth3d = 0.64f,
        barDepth3d = 0.78f,
        borderGlow = 0.80f,
        iconGlowStrength = 0.82f,
        customAccentArgb = Color(0xFF5E5CE6).toArgb().toLong(),
        customBgTopArgb = Color(0xFF151233).toArgb().toLong(),
        customBgMidArgb = Color(0xFF0C0A22).toArgb().toLong(),
        customBgBottomArgb = Color(0xFF060512).toArgb().toLong(),
        gradientAngleDeg = 145f,
        cardTintMode = CardTintMode.EMERALD,
        liveBgEnabled = true,
        liveBgStyle = LiveBgStyle.BOKEH,
        liveBgIntensity = 0.72f,
        glassSheenSweep = 0.56f,
        outerGlow = 0.24f
    ))

    GlassPreset.FROSTED_MIST -> derivePresetShapes(restoreClassicGlassBase(s).copy(
        themeMode = ThemeMode.LIGHT,
        glassPreset = preset,
        syncBarToAllUi = true,
        autoContrastLock = true,
        glassOpacity = 0.68f,
        strongGlassOpacity = 0.88f,
        blurRadiusDp = 34f,
        barOpacity = 0.72f,
        lensEnabled = true,
        lensBendStrength = 0.36f,
        glassThickness = 0.48f,
        chromaticDispersion = 0.14f,
        lensMagnification = 1.04f,
        lensOnCardsBevel = true,
        iconGlow3d = true,
        iconDepth3d = 0.50f,
        cardDepth3d = 0.44f,
        barDepth3d = 0.58f,
        borderGlow = 0.65f,
        borderWidthDp = 1.05f,
        customAccentArgb = 0L,
        customBgTopArgb = Color(0xFFF3F6F5).toArgb().toLong(),
        customBgMidArgb = Color(0xFFE9F0ED).toArgb().toLong(),
        customBgBottomArgb = Color(0xFFDEE7E3).toArgb().toLong(),
        gradientAngleDeg = 140f,
        cardTintMode = CardTintMode.PURE_GLASS,
        liveBgEnabled = true,
        liveBgStyle = LiveBgStyle.MESH,
        liveBgIntensity = 0.62f,
        glassSheenSweep = 0.38f,
        outerGlow = 0.0f
    ))

    GlassPreset.IOS_DAYLIGHT -> derivePresetShapes(restoreClassicGlassBase(s).copy(
        themeMode = ThemeMode.LIGHT,
        glassPreset = preset,
        syncBarToAllUi = true,
        autoContrastLock = true,
        glassOpacity = 0.70f,
        strongGlassOpacity = 0.90f,
        blurRadiusDp = 30f,
        barOpacity = 0.74f,
        lensEnabled = true,
        lensBendStrength = 0.40f,
        glassThickness = 0.50f,
        chromaticDispersion = 0.18f,
        lensMagnification = 1.04f,
        lensOnCardsBevel = true,
        iconGlow3d = true,
        iconDepth3d = 0.52f,
        cardDepth3d = 0.46f,
        barDepth3d = 0.60f,
        borderGlow = 0.70f,
        borderWidthDp = 1.0f,
        customAccentArgb = Color(0xFF007AFF).toArgb().toLong(),
        customBgTopArgb = Color(0xFFF5F5F7).toArgb().toLong(),
        customBgMidArgb = Color(0xFFECF0F8).toArgb().toLong(),
        customBgBottomArgb = Color(0xFFE1E8F5).toArgb().toLong(),
        gradientAngleDeg = 155f,
        cardTintMode = CardTintMode.PURE_GLASS,
        liveBgEnabled = true,
        liveBgStyle = LiveBgStyle.MESH,
        liveBgIntensity = 0.56f,
        glassSheenSweep = 0.40f,
        outerGlow = 0.0f
    ))

    GlassPreset.PEARL_SAGE -> derivePresetShapes(restoreClassicGlassBase(s).copy(
        themeMode = ThemeMode.LIGHT,
        glassPreset = preset,
        syncBarToAllUi = true,
        autoContrastLock = true,
        glassOpacity = 0.72f,
        strongGlassOpacity = 0.90f,
        blurRadiusDp = 28f,
        barOpacity = 0.76f,
        lensEnabled = true,
        lensBendStrength = 0.38f,
        glassThickness = 0.52f,
        chromaticDispersion = 0.16f,
        lensMagnification = 1.04f,
        lensOnCardsBevel = true,
        iconGlow3d = true,
        iconDepth3d = 0.48f,
        cardDepth3d = 0.42f,
        barDepth3d = 0.54f,
        borderGlow = 0.62f,
        borderWidthDp = 1.0f,
        customAccentArgb = Color(0xFF0D9488).toArgb().toLong(),
        customBgTopArgb = Color(0xFFF6FAF9).toArgb().toLong(),
        customBgMidArgb = Color(0xFFEAF3F0).toArgb().toLong(),
        customBgBottomArgb = Color(0xFFDCEBE6).toArgb().toLong(),
        gradientAngleDeg = 135f,
        cardTintMode = CardTintMode.MATCH_THEME,
        liveBgEnabled = true,
        liveBgStyle = LiveBgStyle.BOKEH,
        liveBgIntensity = 0.58f,
        glassSheenSweep = 0.36f,
        outerGlow = 0.0f
    ))

    GlassPreset.WARM_SAND -> derivePresetShapes(restoreClassicGlassBase(s).copy(
        themeMode = ThemeMode.LIGHT,
        glassPreset = preset,
        syncBarToAllUi = true,
        autoContrastLock = true,
        glassOpacity = 0.72f,
        strongGlassOpacity = 0.92f,
        blurRadiusDp = 28f,
        barOpacity = 0.76f,
        lensEnabled = true,
        lensBendStrength = 0.34f,
        glassThickness = 0.46f,
        chromaticDispersion = 0.12f,
        lensMagnification = 1.03f,
        lensOnCardsBevel = true,
        iconGlow3d = true,
        iconDepth3d = 0.46f,
        cardDepth3d = 0.40f,
        barDepth3d = 0.54f,
        borderGlow = 0.58f,
        borderWidthDp = 1.0f,
        customAccentArgb = Color(0xFFD97706).toArgb().toLong(),
        customBgTopArgb = Color(0xFFFAF7F2).toArgb().toLong(),
        customBgMidArgb = Color(0xFFF3ECE2).toArgb().toLong(),
        customBgBottomArgb = Color(0xFFEAE0D1).toArgb().toLong(),
        gradientAngleDeg = 145f,
        cardTintMode = CardTintMode.PURE_GLASS,
        liveBgEnabled = true,
        liveBgStyle = LiveBgStyle.AURORA,
        liveBgIntensity = 0.54f,
        glassSheenSweep = 0.34f,
        outerGlow = 0.0f
    ))
}

@Immutable
data class HorizonGlassPalette(
    val isDark: Boolean,
    val accent: Color,
    val accentSoft: Color,
    val accentBright: Color,
    val accentText: Color,
    val onAccent: Color,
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
    val glassSheenSweep: Float,
    val densityScale: Float,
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
    return if (isDark) lerp(base, Color(0xFFE6FFF4), 0.44f)
    else lerp(base, Color(0xFF0A2E22), 0.22f)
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
    val onAccent = bestOnColor(accent)

    // Default = TOPR graphite-emerald dark / Apple iOS crisp light frosted palette
    val defaultTop = if (isDark) Color(0xFF14211D) else Color(0xFFF3F6F5)
    val defaultMid = if (isDark) Color(0xFF0E1815) else Color(0xFFE9EEEC)
    val defaultBottom = if (isDark) Color(0xFF090F0D) else Color(0xFFE0E6E4)

    val rawTop = resolveCustomColor(settings.customBgTopArgb, defaultTop)
    val rawMid = resolveCustomColor(settings.customBgMidArgb, defaultMid)
    val rawBottom = resolveCustomColor(settings.customBgBottomArgb, defaultBottom)
    val (bgTop, bgMid, bgBottom) = applyGradientIntensity(rawTop, rawMid, rawBottom, settings.gradientIntensity)

    // Actual perceived luminance of the user's background — prevents hidden text when customizing!
    val bgAvgLum = bgTop.luminance() * 0.35f + bgMid.luminance() * 0.40f + bgBottom.luminance() * 0.25f
    val effDark = if (settings.autoContrastLock) bgAvgLum < 0.38f else isDark
    val accentBright = computeBrightAccent(accent, effDark)

    val barTintBase = when (settings.cardTintMode) {
        CardTintMode.MATCH_THEME -> if (effDark) lerp(bgTop, accent, 0.14f) else Color(0xFFFFFFFF)
        CardTintMode.PURE_GLASS -> if (effDark) Color(0xFFEAF3EF) else Color.White
        CardTintMode.EMERALD -> if (effDark) lerp(bgMid, accent, 0.34f) else lerp(Color.White, accent, 0.11f)
        CardTintMode.SILVER -> if (effDark) Color(0xFFBAC6C1) else Color(0xFFEDF1F0)
    }

    val cardBaseRGB = if (settings.syncBarToAllUi) {
        barTintBase
    } else when (settings.cardTintMode) {
        CardTintMode.MATCH_THEME -> if (effDark) lerp(bgTop, Color.White, 0.08f) else Color.White
        CardTintMode.PURE_GLASS -> Color.White
        CardTintMode.EMERALD -> if (effDark) lerp(bgMid, accent, 0.28f) else lerp(Color.White, accent, 0.09f)
        CardTintMode.SILVER -> if (effDark) Color(0xFFC3CFCA) else Color(0xFFEDF1EF)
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

    // Unified Sync: when ON, every card/button/icon inherits the Section Bar's opacity, depth & edge glow
    val effCardOp = if (settings.syncBarToAllUi) barOp else settings.glassOpacity.coerceIn(0.08f, 0.96f)
    val effStrongOp = if (settings.syncBarToAllUi) (barOp + 0.22f).coerceIn(0.28f, 0.95f) else settings.strongGlassOpacity.coerceIn(0.20f, 0.98f)
    val effCardDepth = if (settings.syncBarToAllUi) settings.barDepth3d.coerceIn(0f, 1f) else settings.cardDepth3d.coerceIn(0f, 1f)
    val effIconDepth = if (settings.syncBarToAllUi) settings.barDepth3d.coerceIn(0f, 1f) else settings.iconDepth3d.coerceIn(0f, 1f)
    val effIconGlow = if (settings.syncBarToAllUi) glow else settings.iconGlowStrength.coerceIn(0f, 1.5f)

    // Keep white/silver pure glass gentle on dark backgrounds so it looks crisp, never chalky
    val cardAlpha = if (effDark && (settings.cardTintMode == CardTintMode.PURE_GLASS || settings.cardTintMode == CardTintMode.SILVER)) {
        (effCardOp * 0.24f).coerceIn(0.06f, 0.34f)
    } else if (effDark) {
        (effCardOp * 0.62f).coerceIn(0.08f, 0.86f)
    } else {
        (effCardOp + 0.18f).coerceIn(0.32f, 0.96f)
    }

    val strongAlpha = if (effDark && (settings.cardTintMode == CardTintMode.PURE_GLASS || settings.cardTintMode == CardTintMode.SILVER)) {
        (effStrongOp * 0.32f).coerceIn(0.12f, 0.46f)
    } else if (effDark) {
        effStrongOp.coerceIn(0.22f, 0.95f)
    } else {
        (effStrongOp + 0.04f).coerceIn(0.42f, 0.98f)
    }

    val barSurfaceAlpha = if (effDark && (settings.cardTintMode == CardTintMode.PURE_GLASS || settings.cardTintMode == CardTintMode.SILVER)) {
        (effectiveBarOp * 0.28f).coerceIn(0.09f, 0.46f)
    } else if (effDark) {
        (effectiveBarOp * 0.82f).coerceIn(0.16f, 0.92f)
    } else {
        (effectiveBarOp + 0.06f).coerceIn(0.36f, 0.96f)
    }

    val surfaceGlassColor = cardBaseRGB.copy(alpha = cardAlpha)
    val surfaceEffectiveBg = surfaceGlassColor.compositeOver(bgMid)
    val cardIsDark = if (settings.autoContrastLock) surfaceEffectiveBg.luminance() < 0.38f else effDark

    // High-contrast Apple iOS inks guaranteed legible against effective glass surface
    val rawPrimary = if (cardIsDark) Color(0xFFF5F7F8) else Color(0xFF16181A)
    val rawSecondary = if (cardIsDark) Color(0xFFC5D0CE) else Color(0xFF3A4441)
    val rawTertiary = if (cardIsDark) Color(0xFF93A5A0) else Color(0xFF5A6863)

    val textPrimary = if (settings.autoContrastLock) ensureReadable(rawPrimary, surfaceEffectiveBg, 7.0f) else rawPrimary
    val textSecondary = if (settings.autoContrastLock) ensureReadable(rawSecondary, surfaceEffectiveBg, 4.6f) else rawSecondary
    val textTertiary = if (settings.autoContrastLock) ensureReadable(rawTertiary, surfaceEffectiveBg, 3.3f) else rawTertiary
    val accentText = if (settings.autoContrastLock) ensureReadable(accentBright, surfaceEffectiveBg, 4.5f) else accentBright

    val barShadow = when (settings.barSeparationStyle) {
        BarSeparationStyle.FROSTED_FLOAT -> 12f + settings.barDepth3d * 10f
        BarSeparationStyle.ELEVATED_PILL -> 16f + settings.barDepth3d * 12f
        BarSeparationStyle.ULTRA_FROST -> 14f + settings.barDepth3d * 8f
    }

    val rimBase = if (effDark) lerp(Color(0xFFC9D4D0), accentBright, 0.28f) else Color.White
    val barScrimAlpha = when (settings.barSeparationStyle) {
        BarSeparationStyle.FROSTED_FLOAT -> if (settings.lensEnabled) 0.14f else 0.42f
        BarSeparationStyle.ELEVATED_PILL -> if (settings.lensEnabled) 0.10f else 0.34f
        BarSeparationStyle.ULTRA_FROST -> 0.56f
    }

    val orbK = settings.orbIntensity.coerceIn(0f, 1f)
    val sheetBgBase = if (effDark) lerp(bgMid, Color(0xFF121817), 0.65f) else lerp(bgTop, Color.White, 0.65f)

    return HorizonGlassPalette(
        isDark = effDark,
        accent = accent,
        accentSoft = accent.copy(alpha = (if (effDark) 0.22f else 0.14f) + glow * 0.04f),
        accentBright = accentBright,
        accentText = accentText,
        onAccent = onAccent,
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
        orbPrimary = accent.copy(alpha = (if (effDark) 0.55f else 0.36f) * orbK),
        orbSecondary = lerp(accent, if (effDark) Color(0xFF0A4D38) else Color(0xFFFFFFFF), 0.45f).copy(alpha = (if (effDark) 0.65f else 0.28f) * orbK),
        orbTertiary = Color(0xFFC3CFCA).copy(alpha = (if (effDark) 0.26f else 0.42f) * orbK),
        surfaceGlass = surfaceGlassColor,
        surfaceGlassStrong = (if (effDark && settings.cardTintMode == CardTintMode.MATCH_THEME && !settings.syncBarToAllUi) lerp(bgTop, Color.White, 0.09f) else cardBaseRGB)
            .copy(alpha = strongAlpha),
        surfaceGlassSubtle = if (cardIsDark) Color.White.copy(alpha = 0.075f) else Color(0xFF091B15).copy(alpha = 0.055f),
        borderHighlight = Color.White.copy(alpha = ((if (effDark) 0.30f else 0.90f) * (0.42f + glow * 0.46f)).coerceIn(0.08f, 0.94f)),
        borderRimGlow = rimBase.copy(alpha = ((if (effDark) 0.26f else 0.30f) * (0.38f + glow * 0.58f)).coerceIn(0.05f, 0.68f)),
        borderSubtle = if (cardIsDark) Color.White.copy(alpha = (0.08f + glow * 0.04f).coerceIn(0.04f, 0.20f)) else Color(0xFF091B15).copy(alpha = 0.10f),
        borderWidthDp = settings.borderWidthDp.coerceIn(0.4f, 3.4f),
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textTertiary = textTertiary,
        divider = if (cardIsDark) Color.White.copy(alpha = 0.11f) else Color(0xFF091B15).copy(alpha = 0.10f),
        sheetBackground = sheetBgBase.copy(alpha = 0.97f),
        barBackground = barTintBase.copy(alpha = barSurfaceAlpha),
        barBackgroundTop = lerp(barTintBase, Color.White, if (effDark) 0.12f else 0.80f).copy(alpha = (barSurfaceAlpha + 0.06f).coerceAtMost(0.96f)),
        barBorderTop = Color.White.copy(alpha = ((if (effDark) 0.36f else 0.95f) * (0.46f + glow * 0.42f)).coerceIn(0.14f, 0.96f)),
        barScrimColor = bgBottom.copy(alpha = barScrimAlpha),
        barShadowElevationDp = barShadow,
        barTintBase = barTintBase,
        success = if (cardIsDark) Color(0xFF30D158) else Color(0xFF0D8A4E),
        danger = if (cardIsDark) Color(0xFFFF453A) else Color(0xFFD70015),
        syncBarToAllUi = settings.syncBarToAllUi,
        blurRadiusDp = blur,
        glassPreset = settings.glassPreset,
        glassOpacity = effCardOp,
        strongGlassOpacity = effStrongOp,
        borderGlow = glow,
        cornerScale = settings.cornerScale.coerceIn(0.45f, 1.45f),
        glassSheenAlpha = (0.11f * (0.4f + glow * 0.5f)).coerceIn(0.03f, 0.24f),
        glassSheenSweep = settings.glassSheenSweep.coerceIn(0f, 1f),
        densityScale = settings.densityScale.coerceIn(0.85f, 1.15f),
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
        lensMagnification = settings.lensMagnification.coerceIn(0.95f, 1.25f),
        lensOnCardsBevel = settings.lensOnCardsBevel
    )
}

private val HorizonTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = ToprFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 68.sp,
        lineHeight = 72.sp,
        letterSpacing = (-2.0).sp
    ),
    displayMedium = TextStyle(
        fontFamily = ToprFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = (-1.1).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = ToprFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 27.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontFamily = ToprFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = ToprFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = ToprFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = ToprFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = ToprFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = ToprFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp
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
            surfaceGlassSubtle = if (p.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF091B15).copy(alpha = 0.055f),
            borderHighlight = p.barBorderTop
        )
    }

    val motionConfig = remember(settings.motionStyle, settings.bounceStrength, settings.animSpeed) {
        MotionConfig(style = settings.motionStyle, bounceStrength = settings.bounceStrength, speed = settings.animSpeed)
    }

    val m3Scheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            background = palette.bgTop,
            surface = palette.surfaceGlassStrong,
            onPrimary = palette.onAccent,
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
            onPrimary = palette.onAccent,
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
            typography = HorizonTypography
        ) {
            ProvideTextStyle(
                value = TextStyle(fontFamily = ToprFontFamily, color = palette.textPrimary),
                content = content
            )
        }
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
