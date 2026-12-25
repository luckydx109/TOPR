package com.horizon.study.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.horizon.study.data.BarSeparationStyle
import com.horizon.study.ui.theme.HorizonMotion
import com.horizon.study.ui.theme.LocalGlassPalette
import com.horizon.study.ui.theme.LocalMotionConfig
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dynamic rotatable multi-stop gradient backdrop + 4 soft professional Live Animated Backgrounds
 * (Aurora, Mesh, Bokeh, Silk) + optional subtle ambient light orbs.
 */
@Composable
fun AmbientGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val angleRad = palette.gradientAngleDeg * (PI / 180.0)
    val dx = cos(angleRad).toFloat()
    val dy = sin(angleRad).toFloat()
    val centerStop = palette.gradientCenterStop.coerceIn(0.10f, 0.90f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val radius = maxOf(size.width, size.height) * 0.68f
                val start = Offset(cx - dx * radius, cy - dy * radius)
                val end = Offset(cx + dx * radius, cy + dy * radius)
                drawRect(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0f to palette.bgTop,
                            centerStop to palette.bgMid,
                            1f to palette.bgBottom
                        ),
                        start = start,
                        end = end
                    )
                )
            }
    ) {
        if (palette.liveBgEnabled) {
            LiveAnimatedBackground(
                style = palette.liveBgStyle,
                intensity = palette.liveBgIntensity,
                speed = palette.liveBgSpeed
            )
        }

        if (palette.showAmbientOrbs && palette.orbIntensity > 0.02f) {
            val transition = rememberInfiniteTransition(label = "liquid_drift")
            val drift by transition.animateFloat(
                initialValue = -1f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 18_000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "drift"
            )
            val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && palette.blurRadiusDp > 1f) {
                Modifier.blur((palette.blurRadiusDp * 0.9f).dp)
            } else Modifier

            Box(modifier = Modifier.fillMaxSize().then(blurMod)) {
                Box(
                    modifier = Modifier
                        .size(400.dp)
                        .align(Alignment.TopStart)
                        .graphicsLayer {
                            translationX = -100f + drift * 34f
                            translationY = -80f + drift * 22f
                        }
                        .background(Brush.radialGradient(listOf(palette.orbPrimary, Color.Transparent)), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(370.dp)
                        .align(Alignment.CenterEnd)
                        .graphicsLayer {
                            translationX = 110f - drift * 28f
                            translationY = -30f + drift * 38f
                        }
                        .background(Brush.radialGradient(listOf(palette.orbSecondary, Color.Transparent)), CircleShape)
                )
            }
        }
        content()
    }
}

/**
 * Clean crystal-clear Liquid Glass Card / Section Box.
 * Fixed in v1.7.0:
 *  - Uses strictly EXTERIOR-ONLY ClipOp.Difference shadow (zero dark square bleeding through card!)
 *  - Uses seamless soft directional rim (zero thick hard inner rectangle!)
 *  - Automatically inherits Section Bar settings when syncBarToAllUi is checked.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    strong: Boolean = false,
    padding: PaddingValues = PaddingValues(18.dp),
    sheenSweep: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val density = LocalDensity.current
    val fx = com.horizon.study.ui.theme.LocalFx.current
    val bs = fx.boxStyle
    val scaledRadius = cornerRadius * bs.cornerScale.coerceIn(0.45f, 1.45f)
    val radiusPx = with(density) { scaledRadius.toPx() }
    val shape: Shape = remember(scaledRadius) { RoundedCornerShape(scaledRadius) }
    val rawBase = if (strong) palette.surfaceGlassStrong else palette.surfaceGlass
    val baseFill = lerp(rawBase, palette.accent, bs.tintMix.coerceIn(0f, 1f) * 0.38f)
    val lightDir = lightVector(palette.lightAngleDeg)
    val depth = bs.depth3d.coerceIn(0f, 1f)
    val glow = bs.innerLight.coerceIn(0f, 1.4f)
    val borderW = bs.borderWidthDp.coerceIn(0.4f, 3.4f).dp
    val effectiveAlpha = if (strong) {
        (bs.opacity + 0.12f).coerceIn(0.14f, 0.98f)
    } else {
        bs.opacity.coerceIn(0.08f, 0.96f)
    }

    val clickMod = if (onClick != null) {
        Modifier
            .wateryPress(scaleDown = (0.99f - bs.bounce * 0.045f - bs.pressMorph * 0.025f).coerceIn(0.90f, 0.995f), onClick = onClick)
            .liquidTouchRipple(strength = bs.ripple, color = if (palette.isDark) Color.White else palette.accent)
    } else Modifier

    val sheenBrush = Brush.linearGradient(
        colors = if (palette.isDark) {
            listOf(
                Color.White.copy(alpha = (bs.innerLight * 0.14f + bs.glassThickness * 0.06f).coerceAtMost(0.34f)),
                Color.Transparent,
                Color.Black.copy(alpha = 0.22f * depth)
            )
        } else {
            listOf(
                Color.White.copy(alpha = (0.28f + glow * 0.22f + bs.glassThickness * 0.16f).coerceAtMost(0.86f)),
                Color.Transparent,
                Color.Black.copy(alpha = 0.08f * depth)
            )
        },
        start = Offset(if (lightDir.x > 0) 0f else 900f, if (lightDir.y > 0) 0f else 600f),
        end = Offset(if (lightDir.x > 0) 900f else 0f, if (lightDir.y > 0) 600f else 0f)
    )

    val specularBorder = BorderStroke(
        width = borderW,
        brush = Brush.linearGradient(
            0f to palette.borderHighlight.copy(alpha = ((if (palette.isDark) 0.45f else 0.92f) * (0.45f + glow * 0.50f)).coerceIn(0.10f, 0.98f)),
            0.48f to palette.borderSubtle.copy(alpha = (0.10f + bs.tintMix * 0.24f).coerceIn(0.06f, 0.42f)),
            1f to palette.borderRimGlow.copy(alpha = (0.16f + bs.bend * 0.48f).coerceIn(0.08f, 0.85f))
        )
    )

    Box(
        modifier = modifier
            .then(clickMod)
            .drawBehind {
                if (size.width <= 1f || size.height <= 1f) return@drawBehind
                drawShapeOuterGlow(radiusPx, bs.outerGlow, palette.accentBright)
                if (depth > 0.04f) {
                    drawOuterOnlyShadow(
                        cornerRadiusPx = radiusPx,
                        elevationDp = depth * (11f + bs.glassThickness * 6f),
                        lightAngleDeg = palette.lightAngleDeg,
                        alphaStrength = if (palette.isDark) 0.96f else 0.48f
                    )
                }
            }
            .clip(shape)
            .background(
                if (palette.syncBarToAllUi) {
                    val topTint = lerp(palette.barBackgroundTop, palette.accent, bs.tintMix.coerceIn(0f, 1f) * 0.36f)
                    val botTint = lerp(palette.barBackground, palette.accent, bs.tintMix.coerceIn(0f, 1f) * 0.36f)
                    Brush.verticalGradient(
                        listOf(
                            topTint.copy(alpha = (effectiveAlpha + 0.06f).coerceIn(0.08f, 0.98f)),
                            botTint.copy(alpha = effectiveAlpha)
                        )
                    )
                } else androidx.compose.ui.graphics.SolidColor(baseFill.copy(alpha = effectiveAlpha))
            )
            .background(sheenBrush)
            .then(if (sheenSweep) Modifier.glassSheenSweep(palette.glassSheenSweep) else Modifier)
            .drawBehind {
                if (size.width <= 1f || size.height <= 1f) return@drawBehind
                if (bs.glassThickness > 0.02f || glow > 0.03f || bs.bend > 0.02f || bs.dispersion > 0.02f || bs.blurDp > 0.8f) {
                    drawOpticalGlassBevel(
                        cornerRadiusPx = radiusPx,
                        thickness = bs.glassThickness,
                        innerLight = glow,
                        bend = bs.bend,
                        magnification = bs.magnification,
                        lightAngleDeg = palette.lightAngleDeg,
                        isDark = palette.isDark,
                        dispersion = bs.dispersion,
                        blurHint = bs.blurDp / 36f,
                        tintMix = bs.tintMix,
                        accentColor = palette.accent
                    )
                }
            }
            .border(specularBorder, shape)
    ) {
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(shapeSafeInset(bs, scale = 0.85f)),
            content = content
        )
    }
}

/**
 * Circular Liquid Glass Button (+, Search, Back, Widget, Reset, etc.).
 * Uses contrast-safe palette.onAccent on accent-filled buttons so icons never disappear.
 */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    tint: Color? = null,
    accentFill: Boolean = false
) {
    val palette = LocalGlassPalette.current
    val cs = com.horizon.study.ui.theme.LocalFx.current.controlStyle
    val density = LocalDensity.current
    val use3d = palette.iconGlow3d
    val depth = if (use3d) cs.depth3d.coerceIn(0f, 1f) else 0f
    val edgeGlow = if (use3d) cs.innerLight.coerceIn(0f, 1.4f) else 0f
    val lightDir = lightVector(palette.lightAngleDeg)
    val iconTint = tint ?: if (accentFill) palette.onAccent else palette.textPrimary
    val radDp = (size * 0.5f * cs.cornerScale.coerceIn(0.45f, 1.45f)).coerceAtMost(size * 0.5f)
    val btnShape = if (cs.cornerScale >= 0.96f) CircleShape else RoundedCornerShape(radDp)
    val radPx = with(density) { radDp.toPx() }
    val litStart = Offset(if (lightDir.x > 0) 0f else 120f, if (lightDir.y > 0) 0f else 120f)
    val litEnd = Offset(if (lightDir.x > 0) 120f else 0f, if (lightDir.y > 0) 120f else 0f)

    val bgBrush = when {
        accentFill -> Brush.linearGradient(
            colorStops = arrayOf(
                0f to lerp(palette.accent, Color.White, (0.18f * (0.6f + edgeGlow * 0.3f)).coerceAtMost(0.34f)),
                0.50f to palette.accent.copy(alpha = (0.40f + cs.opacity * 0.58f).coerceIn(0.28f, 0.98f)),
                1f to lerp(palette.accent, Color.Black, 0.28f * (0.4f + depth * 0.6f))
            ),
            start = litStart,
            end = litEnd
        )
        palette.isDark -> {
            val baseT = lerp(palette.barTintBase, palette.accent, cs.tintMix.coerceIn(0f, 1f) * 0.50f)
            Brush.linearGradient(
                colorStops = arrayOf(
                    0f to lerp(baseT, Color.White, 0.14f * (0.4f + edgeGlow * 0.45f))
                        .copy(alpha = (0.14f + cs.opacity * 0.80f).coerceIn(0.10f, 0.96f)),
                    0.52f to baseT.copy(alpha = (0.10f + cs.opacity * 0.76f).coerceIn(0.08f, 0.92f)),
                    1f to Color.Black.copy(alpha = 0.26f * (0.3f + depth * 0.7f))
                ),
                start = litStart,
                end = litEnd
            )
        }
        else -> {
            val baseT = lerp(palette.surfaceGlassStrong, palette.accent, cs.tintMix.coerceIn(0f, 1f) * 0.38f)
            Brush.linearGradient(
                colorStops = arrayOf(
                    0f to Color.White.copy(alpha = (0.44f + cs.opacity * 0.54f).coerceAtMost(0.99f)),
                    0.60f to baseT.copy(alpha = (0.36f + cs.opacity * 0.56f).coerceIn(0.28f, 0.96f)),
                    1f to lerp(baseT, Color(0xFFB5C7BF), 0.16f)
                ),
                start = litStart,
                end = litEnd
            )
        }
    }

    val border = BorderStroke(
        width = cs.borderWidthDp.coerceIn(0.4f, 3.4f).dp,
        brush = Brush.linearGradient(
            colors = if (accentFill) {
                listOf(
                    Color.White.copy(alpha = (0.48f * (0.5f + edgeGlow * 0.4f)).coerceAtMost(0.84f)),
                    palette.accent.copy(alpha = 0.28f)
                )
            } else {
                listOf(
                    palette.borderHighlight.copy(alpha = (0.35f + edgeGlow * 0.45f).coerceIn(0.12f, 0.95f)),
                    palette.borderSubtle,
                    palette.borderRimGlow.copy(alpha = (0.16f + cs.bend * 0.42f).coerceIn(0.08f, 0.80f))
                )
            },
            start = litStart,
            end = litEnd
        )
    )

    Box(
        modifier = modifier
            .size(size)
            .wateryPress(scaleDown = (0.985f - cs.bounce * 0.11f - cs.pressMorph * 0.05f).coerceIn(0.76f, 0.99f), onClick = onClick)
            .drawBehind {
                if (this@drawBehind.size.width <= 1f) return@drawBehind
                drawShapeOuterGlow(radPx, cs.outerGlow, if (accentFill) palette.accentBright else palette.accent)
                if (use3d && depth > 0.04f) {
                    drawOuterOnlyShadow(
                        cornerRadiusPx = radPx,
                        elevationDp = 1.5f + depth * 7f,
                        lightAngleDeg = palette.lightAngleDeg,
                        alphaStrength = if (palette.isDark) 0.95f else 0.42f
                    )
                }
            }
            .clip(btnShape)
            .background(bgBrush)
            .liquidTouchRipple(strength = cs.ripple, color = if (accentFill || palette.isDark) Color.White else palette.accent)
            .drawBehind {
                if (this@drawBehind.size.width > 1f) {
                    drawOpticalGlassBevel(
                        cornerRadiusPx = radPx,
                        thickness = cs.glassThickness * 0.82f,
                        innerLight = edgeGlow,
                        bend = cs.bend,
                        magnification = cs.magnification,
                        lightAngleDeg = palette.lightAngleDeg,
                        isDark = palette.isDark || accentFill,
                        dispersion = cs.dispersion,
                        blurHint = cs.blurDp / 36f,
                        tintMix = cs.tintMix,
                        accentColor = palette.accent
                    )
                }
            }
            .border(border, btnShape),
        contentAlignment = Alignment.Center
    ) {
        val rimInset = shapeSafeInset(cs, scale = 0.60f)
        val iconSize = (size - rimInset * 1.5f).coerceIn(size * 0.34f, size * 0.52f)
        if (use3d && depth > 0.06f) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.Black.copy(alpha = if (accentFill || palette.isDark) 0.22f else 0.09f),
                modifier = Modifier
                    .size(iconSize)
                    .offset(
                        x = (-lightDir.x * (0.22f + depth * 0.40f)).dp,
                        y = (-lightDir.y * (0.32f + depth * 0.55f)).dp
                    )
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun GlassPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = false,
    destructive: Boolean = false
) {
    val palette = LocalGlassPalette.current
    val cs = com.horizon.study.ui.theme.LocalFx.current.controlStyle
    val density = LocalDensity.current
    val use3d = palette.iconGlow3d
    val depth = if (use3d) cs.depth3d.coerceIn(0f, 1f) else 0f
    val pillRadDp = (22f * cs.cornerScale.coerceIn(0.45f, 1.45f)).dp
    val pillShape = remember(pillRadDp) { RoundedCornerShape(pillRadDp) }
    val pillRadiusPx = with(density) { pillRadDp.toPx() }
    val bgBrush = when {
        primary -> Brush.verticalGradient(
            listOf(
                lerp(palette.accent, Color.White, (0.12f + cs.innerLight * 0.12f).coerceAtMost(0.36f)),
                palette.accent.copy(alpha = (0.40f + cs.opacity * 0.58f).coerceIn(0.28f, 0.98f)),
                lerp(palette.accent, Color.Black, 0.24f * (0.35f + depth * 0.65f))
            )
        )
        destructive -> Brush.verticalGradient(
            listOf(
                palette.danger.copy(alpha = if (palette.isDark) 0.28f else 0.16f),
                palette.danger.copy(alpha = if (palette.isDark) 0.18f else 0.10f)
            )
        )
        else -> {
            val baseT = lerp(palette.surfaceGlassStrong, palette.accent, cs.tintMix.coerceIn(0f, 1f) * 0.36f)
            Brush.verticalGradient(
                listOf(
                    baseT.copy(alpha = (cs.opacity + 0.10f).coerceIn(0.14f, 0.98f)),
                    baseT.copy(alpha = cs.opacity.coerceIn(0.10f, 0.94f))
                )
            )
        }
    }
    val fg = when {
        primary -> palette.onAccent
        destructive -> palette.danger
        else -> palette.textPrimary
    }
    val borderBrush = when {
        primary -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.52f), palette.accent.copy(alpha = 0.32f)))
        destructive -> Brush.linearGradient(listOf(palette.danger.copy(alpha = 0.48f), palette.danger.copy(alpha = 0.20f)))
        else -> Brush.linearGradient(listOf(palette.borderHighlight, palette.borderRimGlow))
    }

    val pillInset = shapeSafeInset(cs, scale = 0.72f)
    val fontScale = density.fontScale.coerceIn(1f, 1.4f)
    Box(
        modifier = modifier
            .heightIn(min = (44.dp + pillInset * 1.4f) * fontScale)
            .wateryPress(scaleDown = (0.985f - cs.bounce * 0.08f - cs.pressMorph * 0.04f).coerceIn(0.84f, 0.99f), onClick = onClick)
            .drawBehind {
                if (size.width <= 1f) return@drawBehind
                drawShapeOuterGlow(pillRadiusPx, cs.outerGlow, if (destructive) palette.danger else palette.accentBright)
                if (use3d && depth > 0.04f) {
                    drawOuterOnlyShadow(
                        cornerRadiusPx = pillRadiusPx,
                        elevationDp = 1.5f + depth * (if (primary) 7f else 5f),
                        lightAngleDeg = palette.lightAngleDeg,
                        alphaStrength = if (primary || palette.isDark) 0.88f else 0.40f
                    )
                }
            }
            .clip(pillShape)
            .background(bgBrush)
            .liquidTouchRipple(strength = cs.ripple, color = if (primary || palette.isDark) Color.White else palette.accent)
            .drawBehind {
                if (size.width > 1f) {
                    drawOpticalGlassBevel(
                        cornerRadiusPx = pillRadiusPx,
                        thickness = cs.glassThickness * 0.78f,
                        innerLight = cs.innerLight,
                        bend = cs.bend,
                        magnification = cs.magnification,
                        lightAngleDeg = palette.lightAngleDeg,
                        isDark = palette.isDark || primary,
                        dispersion = cs.dispersion,
                        blurHint = cs.blurDp / 36f,
                        tintMix = cs.tintMix,
                        accentColor = palette.accent
                    )
                }
            }
            .border(cs.borderWidthDp.coerceIn(0.4f, 3.4f).dp, borderBrush, pillShape),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = 14.dp + pillInset,
                vertical = 6.dp + pillInset * 0.65f
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = label,
                color = fg,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GlassSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    val palette = LocalGlassPalette.current
    val fx = com.horizon.study.ui.theme.LocalFx.current
    val barSt = fx.barStyle
    val selSt = fx.selectorStyle
    val density = LocalDensity.current
    val barInset = shapeSafeInset(barSt, scale = 0.65f)
    val selInset = shapeSafeInset(selSt, scale = 0.50f)
    val fontScale = density.fontScale.coerceIn(1f, 1.4f)
    val outerPadding = 4.dp + barInset * 0.65f
    val controlHeight = (42.dp + barInset * 0.85f + selInset * 0.9f) * fontScale
    val trackRadDp = ((controlHeight.value * 0.5f) * barSt.cornerScale.coerceIn(0.45f, 1.45f)).dp
    val selRadDp = (((controlHeight - outerPadding * 2).value * 0.5f).coerceAtLeast(8f) * selSt.cornerScale.coerceIn(0.45f, 1.45f)).dp
    val shape = remember(trackRadDp) { RoundedCornerShape(trackRadDp) }
    val selShape = remember(selRadDp) { RoundedCornerShape(selRadDp) }
    val trackRadPx = with(density) { trackRadDp.toPx() }
    val selRadPx = with(density) { selRadDp.toPx() }
    val safeIndex = selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0))
    val barTint = lerp(if (palette.isDark) palette.barTintBase else palette.surfaceGlassSubtle, palette.accent, barSt.tintMix.coerceIn(0f, 1f) * 0.40f)
    val selTint = lerp(if (palette.isDark) palette.surfaceGlassStrong else Color.White, palette.accent, selSt.tintMix.coerceIn(0f, 1f) * 0.55f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(controlHeight)
            .drawBehind {
                if (size.width <= 1f) return@drawBehind
                drawShapeOuterGlow(trackRadPx, barSt.outerGlow, palette.accentBright)
                if (barSt.depth3d > 0.04f) {
                    drawOuterOnlyShadow(
                        cornerRadiusPx = trackRadPx,
                        elevationDp = barSt.depth3d * 8f,
                        lightAngleDeg = palette.lightAngleDeg,
                        alphaStrength = if (palette.isDark) 0.78f else 0.30f
                    )
                }
            }
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (palette.isDark) listOf(
                        barTint.copy(alpha = (0.08f + barSt.opacity * 0.78f).coerceIn(0.06f, 0.94f)),
                        Color.Black.copy(alpha = (0.10f + barSt.opacity * 0.34f).coerceIn(0.06f, 0.56f))
                    ) else listOf(
                        Color.White.copy(alpha = (0.20f + barSt.opacity * 0.68f).coerceIn(0.16f, 0.96f)),
                        barTint.copy(alpha = (0.18f + barSt.opacity * 0.66f).coerceIn(0.14f, 0.92f))
                    )
                )
            )
            .drawBehind {
                if (size.width > 1f) {
                    drawOpticalGlassBevel(
                        cornerRadiusPx = trackRadPx,
                        thickness = barSt.glassThickness * 0.80f,
                        innerLight = barSt.innerLight * 0.90f,
                        bend = barSt.bend,
                        magnification = barSt.magnification,
                        lightAngleDeg = palette.lightAngleDeg,
                        isDark = palette.isDark,
                        dispersion = barSt.dispersion,
                        blurHint = barSt.blurDp / 36f,
                        tintMix = barSt.tintMix,
                        accentColor = palette.accent
                    )
                }
            }
            .border(
                width = barSt.borderWidthDp.coerceIn(0.4f, 3.4f).dp,
                brush = Brush.verticalGradient(
                    listOf(
                        palette.borderHighlight.copy(alpha = (0.22f + barSt.innerLight * 0.52f).coerceIn(0.10f, 0.95f)),
                        palette.borderSubtle
                    )
                ),
                shape = shape
            )
            .padding(outerPadding)
    ) {
        val segmentWidth = maxWidth / options.size.coerceAtLeast(1)
        val targetStart = segmentWidth * safeIndex
        val leadOffset by animateDpAsState(
            targetValue = targetStart,
            animationSpec = shapeBounceDpSpring(selSt.bounce),
            label = "seg_lead"
        )
        val tailOffset by animateDpAsState(
            targetValue = targetStart,
            animationSpec = shapeBounceTailDpSpring(selSt.bounce),
            label = "seg_tail"
        )
        val pillStart = minOf(leadOffset, tailOffset)
        val stretchExtra = (maxOf(leadOffset, tailOffset) - pillStart) * (0.35f + selSt.pressMorph * 0.85f)
        val pillWidth = (segmentWidth + stretchExtra).coerceAtLeast(segmentWidth)

        Box(
            modifier = Modifier
                .offset(x = pillStart)
                .width(pillWidth)
                .fillMaxHeight()
                .drawBehind {
                    if (size.width <= 1f) return@drawBehind
                    drawShapeOuterGlow(selRadPx, selSt.outerGlow, palette.accentBright)
                    if (selSt.depth3d > 0.04f) {
                        drawOuterOnlyShadow(
                            cornerRadiusPx = selRadPx,
                            elevationDp = 1.2f + selSt.depth3d * 6.5f,
                            lightAngleDeg = palette.lightAngleDeg,
                            alphaStrength = if (palette.isDark) 0.84f else 0.34f
                        )
                    }
                }
                .clip(selShape)
                .background(
                    Brush.verticalGradient(
                        if (palette.isDark) listOf(
                            lerp(selTint, Color.White, 0.14f + selSt.innerLight * 0.10f)
                                .copy(alpha = (0.18f + selSt.opacity * 0.78f).coerceIn(0.14f, 0.98f)),
                            selTint.copy(alpha = (0.16f + selSt.opacity * 0.78f).coerceIn(0.12f, 0.96f))
                        ) else listOf(
                            lerp(Color.White, selTint, selSt.tintMix * 0.30f).copy(alpha = (0.48f + selSt.opacity * 0.50f).coerceIn(0.38f, 0.99f)),
                            selTint.copy(alpha = (0.38f + selSt.opacity * 0.56f).coerceIn(0.28f, 0.96f))
                        )
                    )
                )
                .drawBehind {
                    if (size.width > 1f) {
                        drawOpticalGlassBevel(
                            cornerRadiusPx = selRadPx,
                            thickness = selSt.glassThickness,
                            innerLight = selSt.innerLight,
                            bend = selSt.bend,
                            magnification = selSt.magnification,
                            lightAngleDeg = palette.lightAngleDeg,
                            isDark = palette.isDark,
                            dispersion = selSt.dispersion,
                            blurHint = selSt.blurDp / 36f,
                            tintMix = selSt.tintMix,
                            accentColor = palette.accent
                        )
                    }
                }
                .border(
                    width = selSt.borderWidthDp.coerceIn(0.4f, 3.4f).dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = ((if (palette.isDark) 0.44f else 0.95f) * (0.40f + selSt.innerLight * 0.48f)).coerceIn(0.14f, 0.98f)),
                            palette.borderHighlight.copy(alpha = (0.20f + selSt.bend * 0.32f).coerceIn(0.10f, 0.72f))
                        )
                    ),
                    shape = selShape
                )
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, label ->
                val selected = idx == safeIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) {
                        if (selSt.tintMix > 0.55f && selSt.opacity > 0.45f) com.horizon.study.ui.theme.bestOnColor(selTint) else palette.textPrimary
                    } else palette.textSecondary,
                    animationSpec = HorizonMotion.crisp(150),
                    label = "seg_color"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(selShape)
                        .wateryPress(scaleDown = (0.985f - selSt.bounce * 0.08f - selSt.pressMorph * 0.04f).coerceIn(0.84f, 0.99f)) { onSelect(idx) }
                        .liquidTouchRipple(strength = selSt.ripple, color = if (palette.isDark) Color.White else palette.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = textColor,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp + selInset * 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
fun GlassProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    tint: Color? = null
) {
    val palette = LocalGlassPalette.current
    val motion = LocalMotionConfig.current
    val fill = tint ?: palette.accent
    val clamped = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
    val animatedFill by animateFloatAsState(
        targetValue = clamped,
        animationSpec = motion.floatSpring(),
        label = "progress_bar_fill"
    )
    val safeFill = if (animatedFill.isFinite()) animatedFill.coerceIn(0f, 1f) else 0f
    val safeHeight = height.coerceAtLeast(3.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(safeHeight)
            .clip(RoundedCornerShape(999.dp))
            .background(if (palette.isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF053325).copy(alpha = 0.11f))
    ) {
        if (safeFill > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(safeFill)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(fill, if (palette.isDark) lerp(fill, Color.White, 0.36f) else lerp(fill, Color.White, 0.18f))
                        )
                    )
            )
        }
    }
}

data class NavTabItem(
    val label: String,
    val icon: ImageVector
)

/**
 * Floating Optical Liquid Glass Bottom Section Bar with Elastic Mercury Pill Stretch.
 */
@Composable
fun GlassBottomBar(
    items: List<NavTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdropLayer: GraphicsLayer? = null,
    backdropOriginInRoot: Offset = Offset.Zero
) {
    val palette = LocalGlassPalette.current
    val fx = com.horizon.study.ui.theme.LocalFx.current
    val barSt = fx.barStyle
    val selSt = fx.selectorStyle
    val density = LocalDensity.current
    val barInset = shapeSafeInset(barSt, scale = 0.72f)
    val selInset = shapeSafeInset(selSt, scale = 0.45f)
    val barHeight = opticalBottomBarHeightDp(barSt, selSt, density.fontScale)
    val pillRadius = ((barHeight.value * 0.485f) * barSt.cornerScale.coerceIn(0.45f, 1.45f)).dp
    val slotOuterPad = 5.dp + barInset * 0.55f
    val innerRadius = (((barHeight - slotOuterPad * 2).value * 0.48f).coerceAtLeast(10f) * selSt.cornerScale.coerceIn(0.45f, 1.45f)).dp
    val pillShape = remember(pillRadius) { RoundedCornerShape(pillRadius) }
    val innerShape = remember(innerRadius) { RoundedCornerShape(innerRadius) }
    val pillRadiusPx = with(density) { pillRadius.toPx() }
    val innerRadiusPx = with(density) { innerRadius.toPx() }
    val barBlurPx = with(density) { barSt.blurDp.dp.toPx() }
    val selBlurPx = with(density) { selSt.blurDp.dp.toPx() }

    var barPosInRoot by remember { mutableStateOf(Offset.Zero) }
    val barDepth = barSt.depth3d.coerceIn(0f, 1f)
    val glow = barSt.innerLight.coerceIn(0f, 1.4f)
    val borderWidth = barSt.borderWidthDp.coerceIn(0.4f, 3.4f).dp
    val barTintColor = lerp(palette.barBackground, palette.accent, barSt.tintMix.coerceIn(0f, 1f) * 0.42f)
    val barTintTop = lerp(palette.barBackgroundTop, palette.accent, barSt.tintMix.coerceIn(0f, 1f) * 0.42f)
    val barLensOn = palette.lensEnabled && (barSt.bend > 0.02f || barSt.dispersion > 0.02f || barSt.magnification > 1.015f)
    val selLensOn = palette.lensEnabled && (selSt.bend > 0.03f || selSt.dispersion > 0.03f || selSt.magnification > 1.015f || selSt.blurDp > 0.8f)

    Box(modifier = modifier.fillMaxWidth()) {
        // Ultra-soft seamless ambient depth beneath the floating bar (live background remains continuous)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight + 18.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            0.55f to palette.bgBottom.copy(alpha = if (palette.isDark) 0.16f else 0.12f),
                            1f to palette.bgBottom.copy(alpha = if (palette.isDark) 0.42f else 0.30f)
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .onGloballyPositioned { coords ->
                    barPosInRoot = coords.positionInRoot()
                }
                .drawBehind {
                    if (size.width <= 1f || size.height <= 1f) return@drawBehind
                    drawShapeOuterGlow(pillRadiusPx, barSt.outerGlow, palette.accentBright)
                    if (barDepth > 0.04f) {
                        drawOuterOnlyShadow(
                            cornerRadiusPx = pillRadiusPx,
                            elevationDp = 3f + barDepth * 14f,
                            lightAngleDeg = palette.lightAngleDeg,
                            alphaStrength = if (palette.isDark) 1.05f else 0.48f
                        )
                    }
                }
                .height(barHeight)
                .clip(pillShape)
                .border(
                    width = borderWidth,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.barBorderTop.copy(alpha = (0.28f + glow * 0.48f).coerceIn(0.12f, 0.98f)),
                            palette.borderSubtle,
                            palette.borderRimGlow.copy(alpha = (0.16f + barSt.bend * 0.40f).coerceIn(0.08f, 0.80f))
                        )
                    ),
                    shape = pillShape
                )
        ) {
            // 1. Track glass surface — 100% direct barStyle control (skips shader when OFF to save battery!)
            if (backdropLayer != null && (barLensOn || barBlurPx > 0.7f)) {
                OpticalBackdropSurface(
                    backdropLayer = backdropLayer,
                    offsetInBackdrop = barPosInRoot - backdropOriginInRoot,
                    cornerRadiusPx = pillRadiusPx,
                    blurPx = barBlurPx,
                    lensEnabled = barLensOn,
                    thickness = barSt.glassThickness,
                    bendStrength = barSt.bend,
                    dispersion = barSt.dispersion,
                    magnification = barSt.magnification,
                    lightAngleDeg = palette.lightAngleDeg,
                    edgeGlow = glow * 0.85f,
                    depth = barDepth,
                    tintColor = barTintColor.copy(alpha = barSt.opacity.coerceIn(0.08f, 0.98f)),
                    isDark = palette.isDark,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    barTintTop.copy(alpha = barSt.opacity.coerceIn(0.10f, 0.98f)),
                                    barTintColor.copy(alpha = barSt.opacity.coerceIn(0.10f, 0.98f))
                                )
                            )
                        )
                        .drawBehind {
                            if (size.width > 1f) {
                                drawOpticalGlassBevel(
                                    cornerRadiusPx = pillRadiusPx,
                                    thickness = barSt.glassThickness,
                                    innerLight = glow,
                                    bend = barSt.bend,
                                    magnification = barSt.magnification,
                                    lightAngleDeg = palette.lightAngleDeg,
                                    isDark = palette.isDark,
                                    dispersion = barSt.dispersion,
                                    blurHint = barSt.blurDp / 36f,
                                    tintMix = barSt.tintMix,
                                    accentColor = palette.accent
                                )
                            }
                        }
                )
            }

            // 2. Interactive Navigation Slots + Thick Liquid Glass Moving Capsule (`selectorStyle`)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(slotOuterPad)
            ) {
                val safeIndex = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
                val slotWidth = maxWidth / items.size.coerceAtLeast(1)
                val targetX = slotWidth * safeIndex

                val leadX by animateDpAsState(
                    targetValue = targetX,
                    animationSpec = shapeBounceDpSpring(selSt.bounce),
                    label = "nav_lead"
                )
                val tailX by animateDpAsState(
                    targetValue = targetX,
                    animationSpec = shapeBounceTailDpSpring(selSt.bounce),
                    label = "nav_tail"
                )
                val capsuleStart = minOf(leadX, tailX)
                val stretchExtra = (maxOf(leadX, tailX) - capsuleStart) * (0.35f + selSt.pressMorph * 0.85f)
                val capsuleWidth = (slotWidth + stretchExtra).coerceAtLeast(slotWidth)
                val capOffsetPx = Offset(
                    with(density) { (slotOuterPad + capsuleStart).toPx() },
                    with(density) { slotOuterPad.toPx() }
                )
                val selFillBase = lerp(
                    if (palette.isDark) palette.surfaceGlassStrong else Color.White,
                    palette.accent,
                    selSt.tintMix.coerceIn(0f, 1f)
                )

                Box(
                    modifier = Modifier
                        .offset(x = capsuleStart)
                        .width(capsuleWidth)
                        .fillMaxHeight()
                        .drawBehind {
                            if (size.width <= 1f) return@drawBehind
                            drawShapeOuterGlow(innerRadiusPx, selSt.outerGlow, palette.accentBright)
                            if (selSt.depth3d > 0.04f) {
                                drawOuterOnlyShadow(
                                    cornerRadiusPx = innerRadiusPx,
                                    elevationDp = 1.2f + selSt.depth3d * 7.0f,
                                    lightAngleDeg = palette.lightAngleDeg,
                                    alphaStrength = if (palette.isDark) 0.84f else 0.34f
                                )
                            }
                        }
                        .clip(innerShape)
                ) {
                    // Live optical lens bending & magnification inside the active capsule ONLY when active (saves battery!)
                    if (backdropLayer != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && selLensOn) {
                        OpticalBackdropSurface(
                            backdropLayer = backdropLayer,
                            offsetInBackdrop = (barPosInRoot + capOffsetPx) - backdropOriginInRoot,
                            cornerRadiusPx = innerRadiusPx,
                            blurPx = selBlurPx,
                            lensEnabled = true,
                            thickness = selSt.glassThickness,
                            bendStrength = selSt.bend,
                            dispersion = selSt.dispersion,
                            magnification = selSt.magnification,
                            lightAngleDeg = palette.lightAngleDeg,
                            edgeGlow = selSt.innerLight,
                            depth = selSt.depth3d,
                            tintColor = selFillBase.copy(alpha = (0.18f + selSt.opacity * 0.78f).coerceIn(0.14f, 0.98f)),
                            isDark = palette.isDark,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            lerp(selFillBase, Color.White, 0.16f).copy(alpha = selSt.opacity.coerceIn(0.16f, 0.98f)),
                                            selFillBase.copy(alpha = selSt.opacity.coerceIn(0.16f, 0.98f)),
                                            lerp(selFillBase, Color.Black, 0.22f * selSt.depth3d).copy(alpha = selSt.opacity.coerceIn(0.16f, 0.98f))
                                        )
                                    )
                                )
                        )
                    }
                    // Thick-glass specular rim & subtle optical edge bend inside the moving pill
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                if (size.width > 1f) {
                                    drawOpticalGlassBevel(
                                        cornerRadiusPx = innerRadiusPx,
                                        thickness = selSt.glassThickness,
                                        innerLight = selSt.innerLight,
                                        bend = selSt.bend,
                                        magnification = selSt.magnification,
                                        lightAngleDeg = palette.lightAngleDeg,
                                        isDark = palette.isDark,
                                        dispersion = selSt.dispersion,
                                        blurHint = selSt.blurDp / 36f,
                                        tintMix = selSt.tintMix,
                                        accentColor = palette.accent
                                    )
                                }
                            }
                            .border(
                                width = selSt.borderWidthDp.coerceIn(0.4f, 3.4f).dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = (0.28f + selSt.innerLight * 0.34f).coerceIn(0.14f, 0.92f)),
                                        selFillBase.copy(alpha = 0.28f)
                                    )
                                ),
                                shape = innerShape
                            )
                    )
                }

                Row(modifier = Modifier.fillMaxSize()) {
                    items.forEachIndexed { idx, item ->
                        val selected = idx == safeIndex
                        val selectedInk = if (selSt.tintMix > 0.45f) com.horizon.study.ui.theme.bestOnColor(selFillBase) else palette.textPrimary
                        val tint by animateColorAsState(
                            targetValue = if (selected) selectedInk else palette.textPrimary.copy(alpha = if (palette.isDark) 0.84f else 0.78f),
                            animationSpec = HorizonMotion.crisp(150),
                            label = "nav_tint"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(innerShape)
                                .wateryPress(scaleDown = (0.985f - selSt.bounce * 0.11f - selSt.pressMorph * 0.05f).coerceIn(0.78f, 0.99f)) { onSelect(idx) }
                                .liquidTouchRipple(strength = selSt.ripple, color = if (selected) Color.White else palette.accentBright)
                                .padding(horizontal = 2.dp + selInset * 0.4f, vertical = selInset * 0.25f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            GlassNav3DIcon(
                                icon = item.icon,
                                contentDescription = item.label,
                                selected = selected,
                                tint = tint
                            )
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = item.label,
                                color = tint,
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlassCheckButton(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    accentColor: Color? = null,
    checkIcon: ImageVector
) {
    val palette = LocalGlassPalette.current
    val cs = com.horizon.study.ui.theme.LocalFx.current.controlStyle
    val activeColor = accentColor ?: palette.accent
    val checkInk = com.horizon.study.ui.theme.bestOnColor(activeColor)
    val radDp = (size * 0.5f * cs.cornerScale.coerceIn(0.45f, 1.45f)).coerceAtMost(size * 0.5f)
    val chkShape = if (cs.cornerScale >= 0.96f) CircleShape else RoundedCornerShape(radDp)
    val checkBorderW = cs.borderWidthDp.coerceIn(0.6f, 2.8f).dp
    val checkInnerPad = (checkBorderW * 0.55f + shapeSafeInset(cs, scale = 0.22f)).coerceAtMost(size * 0.16f)
    val bg by animateColorAsState(
        targetValue = if (checked) activeColor.copy(alpha = (0.45f + cs.opacity * 0.55f).coerceIn(0.32f, 1f)) else Color.Transparent,
        animationSpec = HorizonMotion.crisp(150),
        label = "check_bg"
    )
    val border by animateColorAsState(
        targetValue = if (checked) Color.White.copy(alpha = (0.28f + cs.innerLight * 0.32f).coerceIn(0.18f, 0.92f)) else palette.textTertiary.copy(alpha = 0.68f),
        animationSpec = HorizonMotion.crisp(150),
        label = "check_border"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (checked) 1f + (cs.magnification - 1f).coerceIn(0f, 0.2f) * 0.28f else 0.94f,
        animationSpec = shapeBounceFloatSpring(cs.bounce),
        label = "check_scale"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = checkScale
                scaleY = checkScale
            }
            .wateryPress(scaleDown = (0.96f - cs.bounce * 0.16f - cs.pressMorph * 0.06f).coerceIn(0.72f, 0.98f), onClick = onToggle)
            .liquidTouchRipple(strength = cs.ripple, color = if (checked) Color.White else activeColor),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(chkShape)
                .background(bg)
                .border(checkBorderW, border, chkShape)
        )
        AnimatedCheckBurst(
            checked = checked,
            checkColor = checkInk,
            burstColor = activeColor,
            modifier = Modifier.fillMaxSize().padding(checkInnerPad)
        )
    }
}
