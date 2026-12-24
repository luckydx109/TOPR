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
    val scaledRadius = cornerRadius * palette.cornerScale.coerceIn(0.55f, 1.40f)
    val radiusPx = with(density) { scaledRadius.toPx() }
    val shape: Shape = remember(scaledRadius) { RoundedCornerShape(scaledRadius) }
    val fx = com.horizon.study.ui.theme.LocalFx.current
    val bs = fx.boxStyle
    val outerGlowK = fx.outerGlow.coerceIn(0f, 1f)
    val baseFill = if (strong) palette.surfaceGlassStrong else palette.surfaceGlass
    val lightDir = lightVector(palette.lightAngleDeg)
    val depth = bs.depth3d.coerceIn(0f, 1f)
    val glow = bs.innerLight.coerceIn(0f, 1.4f)
    val borderW = (palette.borderWidthDp * (0.72f + bs.glassThickness * 0.72f)).coerceIn(0.6f, 2.8f).dp
    val effectiveAlpha = if (strong) {
        (bs.opacity + 0.14f).coerceIn(0.24f, 0.98f)
    } else {
        bs.opacity.coerceIn(0.14f, 0.96f)
    }

    val clickMod = if (onClick != null) {
        Modifier
            .wateryPress(scaleDown = (0.985f - bs.bounce * 0.03f).coerceIn(0.93f, 0.99f), onClick = onClick)
            .liquidTouchRipple(strength = bs.ripple, color = if (palette.isDark) Color.White else palette.accent)
    } else Modifier

    val sheenBrush = Brush.linearGradient(
        colors = if (palette.isDark) {
            listOf(
                Color.White.copy(alpha = (palette.glassSheenAlpha * 0.42f + bs.innerLight * 0.09f).coerceAtMost(0.32f)),
                Color.Transparent,
                Color.Black.copy(alpha = 0.12f * (0.35f + depth * 0.65f))
            )
        } else {
            listOf(
                Color.White.copy(alpha = (0.36f + glow * 0.18f + bs.glassThickness * 0.14f).coerceAtMost(0.84f)),
                Color.Transparent,
                Color.Black.copy(alpha = 0.05f * depth)
            )
        },
        start = Offset(if (lightDir.x > 0) 0f else 900f, if (lightDir.y > 0) 0f else 600f),
        end = Offset(if (lightDir.x > 0) 900f else 0f, if (lightDir.y > 0) 600f else 0f)
    )

    val specularBorder = BorderStroke(
        width = borderW,
        brush = Brush.linearGradient(
            0f to palette.borderHighlight.copy(alpha = (palette.borderHighlight.alpha * (0.65f + glow * 0.35f)).coerceIn(0.14f, 0.98f)),
            0.48f to palette.borderSubtle,
            1f to palette.borderRimGlow.copy(alpha = (palette.borderRimGlow.alpha * (0.65f + bs.bend * 0.45f)).coerceIn(0.10f, 0.85f))
        )
    )

    Box(
        modifier = modifier
            .then(clickMod)
            .drawBehind {
                if (size.width <= 1f || size.height <= 1f) return@drawBehind
                if (outerGlowK > 0.01f) for (i in 1..4) {
                    val d = 3.dp.toPx() * i
                    drawRoundRect(
                        palette.accentBright.copy(alpha = (outerGlowK * 0.14f / i).coerceIn(0f, 0.25f)),
                        topLeft = Offset(-d, -d),
                        size = androidx.compose.ui.geometry.Size(size.width + 2 * d, size.height + 2 * d),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radiusPx + d),
                        style = Stroke(3.dp.toPx())
                    )
                }
                if (depth > 0.06f) {
                    drawOuterOnlyShadow(
                        cornerRadiusPx = radiusPx,
                        elevationDp = depth * (10f + bs.glassThickness * 5f),
                        lightAngleDeg = palette.lightAngleDeg,
                        alphaStrength = if (palette.isDark) 0.94f else 0.46f
                    )
                }
            }
            .clip(shape)
            .background(
                if (palette.syncBarToAllUi) Brush.verticalGradient(
                    listOf(
                        palette.barBackgroundTop.copy(alpha = (effectiveAlpha + 0.06f).coerceIn(0.14f, 0.98f)),
                        palette.barBackground.copy(alpha = effectiveAlpha)
                    )
                ) else androidx.compose.ui.graphics.SolidColor(baseFill.copy(alpha = effectiveAlpha))
            )
            .background(sheenBrush)
            .then(if (sheenSweep) Modifier.glassSheenSweep(palette.glassSheenSweep) else Modifier)
            .drawBehind {
                if (size.width <= 1f || size.height <= 1f) return@drawBehind
                if (palette.lensOnCardsBevel && (depth > 0.04f || glow > 0.05f || bs.glassThickness > 0.05f)) {
                    drawOpticalGlassBevel(
                        cornerRadiusPx = radiusPx,
                        thickness = bs.glassThickness,
                        innerLight = glow,
                        bend = bs.bend,
                        magnification = bs.magnification,
                        lightAngleDeg = palette.lightAngleDeg,
                        isDark = palette.isDark
                    )
                }
            }
            .border(specularBorder, shape)
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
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
    val depth = if (use3d) ((palette.iconDepth3d * 0.35f + cs.depth3d * 0.65f)).coerceIn(0f, 1f) else 0f
    val edgeGlow = if (use3d) ((palette.iconGlowStrength * 0.35f + cs.innerLight * 0.65f)).coerceIn(0f, 1.5f) else 0f
    val lightDir = lightVector(palette.lightAngleDeg)
    val iconTint = tint ?: if (accentFill) palette.onAccent else palette.textPrimary
    val radPx = with(density) { (size / 2f).toPx() }
    val litStart = Offset(if (lightDir.x > 0) 0f else 120f, if (lightDir.y > 0) 0f else 120f)
    val litEnd = Offset(if (lightDir.x > 0) 120f else 0f, if (lightDir.y > 0) 120f else 0f)

    val bgBrush = when {
        accentFill -> Brush.linearGradient(
            colorStops = arrayOf(
                0f to lerp(palette.accent, Color.White, (0.18f * (0.6f + edgeGlow * 0.3f)).coerceAtMost(0.32f)),
                0.50f to palette.accent.copy(alpha = (0.62f + cs.opacity * 0.36f).coerceIn(0.45f, 0.98f)),
                1f to lerp(palette.accent, Color.Black, 0.24f * (0.5f + depth * 0.5f))
            ),
            start = litStart,
            end = litEnd
        )
        palette.isDark -> Brush.linearGradient(
            colorStops = arrayOf(
                0f to lerp(palette.barTintBase, Color.White, 0.14f * (0.5f + edgeGlow * 0.4f))
                    .copy(alpha = (0.28f + cs.opacity * 0.62f).coerceIn(0.22f, 0.92f)),
                0.52f to palette.barTintBase.copy(alpha = (0.20f + cs.opacity * 0.58f).coerceIn(0.18f, 0.86f)),
                1f to Color.Black.copy(alpha = 0.26f)
            ),
            start = litStart,
            end = litEnd
        )
        else -> Brush.linearGradient(
            colorStops = arrayOf(
                0f to Color.White.copy(alpha = (0.76f + cs.opacity * 0.22f).coerceAtMost(0.98f)),
                0.60f to palette.surfaceGlassStrong.copy(alpha = (0.64f + cs.opacity * 0.30f).coerceIn(0.50f, 0.96f)),
                1f to lerp(palette.surfaceGlassStrong, Color(0xFFB5C7BF), 0.16f)
            ),
            start = litStart,
            end = litEnd
        )
    }

    val border = BorderStroke(
        width = (palette.borderWidthDp * (0.72f + cs.glassThickness * 0.65f)).coerceIn(0.6f, 2.2f).dp,
        brush = Brush.linearGradient(
            colors = if (accentFill) {
                listOf(
                    Color.White.copy(alpha = (0.48f * (0.6f + edgeGlow * 0.3f)).coerceAtMost(0.75f)),
                    palette.accent.copy(alpha = 0.25f)
                )
            } else {
                listOf(palette.borderHighlight, palette.borderSubtle, palette.borderRimGlow)
            },
            start = litStart,
            end = litEnd
        )
    )

    Box(
        modifier = modifier
            .size(size)
            .wateryPress(scaleDown = (0.96f - cs.bounce * 0.12f).coerceIn(0.80f, 0.97f), onClick = onClick)
            .drawBehind {
                if (use3d && depth > 0.06f && this@drawBehind.size.width > 1f) {
                    drawOuterOnlyShadow(
                        cornerRadiusPx = radPx,
                        elevationDp = 2f + depth * 6f,
                        lightAngleDeg = palette.lightAngleDeg,
                        alphaStrength = if (palette.isDark) 0.95f else 0.42f
                    )
                }
            }
            .clip(CircleShape)
            .background(bgBrush)
            .liquidTouchRipple(strength = cs.ripple, color = if (accentFill || palette.isDark) Color.White else palette.accent)
            .drawBehind {
                if (use3d && this@drawBehind.size.width > 1f) {
                    drawOpticalGlassBevel(
                        cornerRadiusPx = radPx,
                        thickness = cs.glassThickness * 0.78f,
                        innerLight = edgeGlow * 0.90f,
                        bend = cs.bend,
                        magnification = cs.magnification,
                        lightAngleDeg = palette.lightAngleDeg,
                        isDark = palette.isDark || accentFill
                    )
                }
            }
            .border(border, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (use3d && depth > 0.06f) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.Black.copy(alpha = if (accentFill || palette.isDark) 0.22f else 0.09f),
                modifier = Modifier
                    .size(size * 0.51f)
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
            modifier = Modifier.size(size * 0.51f)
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
    val pillRadiusPx = with(density) { 22.dp.toPx() }
    val bgBrush = when {
        primary -> Brush.verticalGradient(
            listOf(
                lerp(palette.accent, Color.White, (0.14f + cs.innerLight * 0.08f).coerceAtMost(0.32f)),
                palette.accent.copy(alpha = (0.62f + cs.opacity * 0.36f).coerceIn(0.45f, 0.98f)),
                lerp(palette.accent, Color.Black, 0.22f)
            )
        )
        destructive -> Brush.verticalGradient(
            listOf(
                palette.danger.copy(alpha = if (palette.isDark) 0.28f else 0.16f),
                palette.danger.copy(alpha = if (palette.isDark) 0.18f else 0.10f)
            )
        )
        else -> Brush.verticalGradient(
            listOf(
                palette.surfaceGlassStrong.copy(alpha = (cs.opacity + 0.10f).coerceIn(0.24f, 0.96f)),
                palette.surfaceGlassStrong.copy(alpha = cs.opacity.coerceIn(0.18f, 0.92f))
            )
        )
    }
    val fg = when {
        primary -> palette.onAccent
        destructive -> palette.danger
        else -> palette.textPrimary
    }
    val borderBrush = when {
        primary -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.48f), palette.accent.copy(alpha = 0.30f)))
        destructive -> Brush.linearGradient(listOf(palette.danger.copy(alpha = 0.48f), palette.danger.copy(alpha = 0.20f)))
        else -> Brush.linearGradient(listOf(palette.borderHighlight, palette.borderRimGlow))
    }

    Box(
        modifier = modifier
            .height(44.dp)
            .wateryPress(scaleDown = (0.97f - cs.bounce * 0.08f).coerceIn(0.86f, 0.98f), onClick = onClick)
            .drawBehind {
                if (use3d && depth > 0.06f && size.width > 1f) {
                    drawOuterOnlyShadow(
                        cornerRadiusPx = pillRadiusPx,
                        elevationDp = 2f + depth * (if (primary) 6f else 4f),
                        lightAngleDeg = palette.lightAngleDeg,
                        alphaStrength = if (primary || palette.isDark) 0.85f else 0.38f
                    )
                }
            }
            .clip(RoundedCornerShape(999.dp))
            .background(bgBrush)
            .liquidTouchRipple(strength = cs.ripple, color = if (primary || palette.isDark) Color.White else palette.accent)
            .drawBehind {
                if (size.width > 1f) {
                    drawOpticalGlassBevel(
                        cornerRadiusPx = pillRadiusPx,
                        thickness = cs.glassThickness * 0.72f,
                        innerLight = cs.innerLight * 0.85f,
                        bend = cs.bend,
                        magnification = cs.magnification,
                        lightAngleDeg = palette.lightAngleDeg,
                        isDark = palette.isDark || primary
                    )
                }
            }
            .border((palette.borderWidthDp * (0.72f + cs.glassThickness * 0.62f)).coerceIn(0.6f, 2.2f).dp, borderBrush, RoundedCornerShape(999.dp)),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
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
    val palette = LocalGlassPalette.current
    val fx = com.horizon.study.ui.theme.LocalFx.current
    val barSt = fx.barStyle
    val selSt = fx.selectorStyle
    val density = LocalDensity.current
    val shape = remember { RoundedCornerShape(999.dp) }
    val trackRadPx = with(density) { 21.dp.toPx() }
    val selRadPx = with(density) { 17.dp.toPx() }
    val outerPadding = 4.dp
    val safeIndex = selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0))

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .drawBehind {
                if (barSt.depth3d > 0.06f && size.width > 1f) {
                    drawOuterOnlyShadow(
                        cornerRadiusPx = trackRadPx,
                        elevationDp = barSt.depth3d * 7f,
                        lightAngleDeg = palette.lightAngleDeg,
                        alphaStrength = if (palette.isDark) 0.72f else 0.28f
                    )
                }
            }
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (palette.isDark) listOf(
                        palette.barTintBase.copy(alpha = (0.14f + barSt.opacity * 0.56f).coerceIn(0.10f, 0.85f)),
                        Color.Black.copy(alpha = (0.14f + barSt.opacity * 0.26f).coerceIn(0.10f, 0.52f))
                    ) else listOf(
                        Color.White.copy(alpha = (0.34f + barSt.opacity * 0.44f).coerceIn(0.24f, 0.90f)),
                        palette.surfaceGlassSubtle.copy(alpha = (0.28f + barSt.opacity * 0.42f).coerceIn(0.20f, 0.82f))
                    )
                )
            )
            .drawBehind {
                if (size.width > 1f) {
                    drawOpticalGlassBevel(
                        cornerRadiusPx = trackRadPx,
                        thickness = barSt.glassThickness * 0.72f,
                        innerLight = barSt.innerLight * 0.85f,
                        bend = barSt.bend,
                        magnification = barSt.magnification,
                        lightAngleDeg = palette.lightAngleDeg,
                        isDark = palette.isDark
                    )
                }
            }
            .border(
                width = (0.75f + barSt.glassThickness * 0.75f).dp,
                brush = Brush.verticalGradient(
                    listOf(
                        palette.borderHighlight.copy(alpha = (palette.borderHighlight.alpha * (0.55f + barSt.innerLight * 0.40f)).coerceIn(0.14f, 0.92f)),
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
        val pillWidth = (maxOf(leadOffset, tailOffset) - pillStart + segmentWidth).coerceAtLeast(segmentWidth)

        Box(
            modifier = Modifier
                .offset(x = pillStart)
                .width(pillWidth)
                .fillMaxHeight()
                .drawBehind {
                    if (selSt.depth3d > 0.05f && size.width > 1f) {
                        drawOuterOnlyShadow(
                            cornerRadiusPx = selRadPx,
                            elevationDp = 1.5f + selSt.depth3d * 5.5f,
                            lightAngleDeg = palette.lightAngleDeg,
                            alphaStrength = if (palette.isDark) 0.78f else 0.30f
                        )
                    }
                }
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        if (palette.isDark) listOf(
                            Color.White.copy(alpha = (0.14f + selSt.innerLight * 0.14f).coerceIn(0.10f, 0.38f)),
                            palette.surfaceGlassStrong.copy(alpha = (0.28f + selSt.opacity * 0.66f).coerceIn(0.24f, 0.96f))
                        ) else listOf(
                            Color.White.copy(alpha = (0.64f + selSt.opacity * 0.34f).coerceIn(0.50f, 0.99f)),
                            Color.White.copy(alpha = (0.48f + selSt.opacity * 0.40f).coerceIn(0.38f, 0.94f))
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
                            isDark = palette.isDark
                        )
                    }
                }
                .border(
                    width = (0.75f + selSt.glassThickness * 0.75f).dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = ((if (palette.isDark) 0.42f else 0.95f) * (0.45f + selSt.innerLight * 0.45f)).coerceIn(0.16f, 0.96f)),
                            palette.borderHighlight.copy(alpha = (0.22f + selSt.bend * 0.25f).coerceIn(0.12f, 0.65f))
                        )
                    ),
                    shape = shape
                )
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, label ->
                val selected = idx == safeIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) palette.textPrimary else palette.textSecondary,
                    animationSpec = HorizonMotion.crisp(150),
                    label = "seg_color"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(shape)
                        .wateryPress(scaleDown = (0.97f - selSt.bounce * 0.08f).coerceIn(0.86f, 0.98f)) { onSelect(idx) }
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
                        modifier = Modifier.padding(horizontal = 4.dp)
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
    val clamped = progress.coerceIn(0f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = clamped,
        animationSpec = motion.floatSpring(),
        label = "progress_bar_fill"
    )
    val safeFill = animatedFill.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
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
    val pillRadius = (32f * palette.cornerScale.coerceIn(0.65f, 1.30f)).dp
    val innerRadius = (26f * palette.cornerScale.coerceIn(0.65f, 1.30f)).dp
    val pillShape = remember(pillRadius) { RoundedCornerShape(pillRadius) }
    val innerShape = remember(innerRadius) { RoundedCornerShape(innerRadius) }
    val pillRadiusPx = with(density) { pillRadius.toPx() }
    val innerRadiusPx = with(density) { innerRadius.toPx() }
    val blurPx = with(density) { palette.blurRadiusDp.dp.toPx() }

    var barPosInRoot by remember { mutableStateOf(Offset.Zero) }
    val barDepth = barSt.depth3d.coerceIn(0f, 1f)
    val glow = barSt.innerLight.coerceIn(0f, 1.4f)
    val borderWidth = (palette.borderWidthDp * (0.72f + barSt.glassThickness * 0.65f) * when (palette.barSeparationStyle) {
        BarSeparationStyle.FROSTED_FLOAT -> 0.90f
        BarSeparationStyle.ELEVATED_PILL -> 1.15f
        BarSeparationStyle.ULTRA_FROST -> 1.05f
    }).coerceIn(0.6f, 2.6f).dp

    Box(modifier = modifier.fillMaxWidth()) {
        // Ultra-soft seamless ambient depth beneath the floating bar (live background remains continuous)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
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
                    drawOuterOnlyShadow(
                        cornerRadiusPx = pillRadiusPx,
                        elevationDp = (palette.barShadowElevationDp * 0.50f) + barDepth * 8f,
                        lightAngleDeg = palette.lightAngleDeg,
                        alphaStrength = if (palette.isDark) 1.05f else 0.48f
                    )
                }
                .height(66.dp)
                .clip(pillShape)
                .border(
                    width = borderWidth,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.barBorderTop,
                            palette.borderSubtle,
                            palette.borderRimGlow
                        )
                    ),
                    shape = pillShape
                )
        ) {
            // 1. REAL Optical Lens Refracted Backdrop Layer (driven by barStyle + Lens settings)
            OpticalBackdropSurface(
                backdropLayer = backdropLayer,
                offsetInBackdrop = barPosInRoot - backdropOriginInRoot,
                cornerRadiusPx = pillRadiusPx,
                blurPx = blurPx,
                lensEnabled = palette.lensEnabled,
                thickness = (palette.glassThickness * 0.45f + barSt.glassThickness * 0.55f).coerceIn(0f, 1f),
                bendStrength = (palette.lensBendStrength * 0.45f + barSt.bend * 0.55f).coerceIn(0f, 1f),
                dispersion = palette.chromaticDispersion,
                magnification = (palette.lensMagnification * 0.45f + barSt.magnification * 0.55f).coerceIn(0.95f, 1.25f),
                lightAngleDeg = palette.lightAngleDeg,
                edgeGlow = glow * 0.78f,
                depth = barDepth,
                tintColor = palette.barBackground.copy(alpha = (barSt.opacity * 0.85f).coerceIn(0.14f, 0.96f)),
                isDark = palette.isDark,
                modifier = Modifier.fillMaxSize()
            )

            // Fallback frosted gradient only when sibling backdrop capture is unavailable (API < 31)
            if (backdropLayer == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    palette.barBackgroundTop.copy(alpha = barSt.opacity.coerceIn(0.18f, 0.96f)),
                                    palette.barBackground.copy(alpha = barSt.opacity.coerceIn(0.18f, 0.96f))
                                )
                            )
                        )
                )
            }

            // 2. Interactive Navigation Slots + Thick Liquid Glass Moving Capsule (`selectorStyle`)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp)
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
                val capsuleWidth = (maxOf(leadX, tailX) - capsuleStart + slotWidth).coerceAtLeast(slotWidth)
                val capOffsetPx = Offset(
                    with(density) { (5.dp + capsuleStart).toPx() },
                    with(density) { 5.dp.toPx() }
                )

                Box(
                    modifier = Modifier
                        .offset(x = capsuleStart)
                        .width(capsuleWidth)
                        .fillMaxHeight()
                        .drawBehind {
                            if (selSt.depth3d > 0.06f && size.width > 1f) {
                                drawOuterOnlyShadow(
                                    cornerRadiusPx = innerRadiusPx,
                                    elevationDp = 1.5f + selSt.depth3d * 5.5f,
                                    lightAngleDeg = palette.lightAngleDeg,
                                    alphaStrength = if (palette.isDark) 0.72f else 0.30f
                                )
                            }
                        }
                        .clip(innerShape)
                ) {
                    // Live optical lens bending & magnification right inside the moving active capsule!
                    if (backdropLayer != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && (selSt.bend > 0.04f || selSt.magnification > 1.01f)) {
                        OpticalBackdropSurface(
                            backdropLayer = backdropLayer,
                            offsetInBackdrop = (barPosInRoot + capOffsetPx) - backdropOriginInRoot,
                            cornerRadiusPx = innerRadiusPx,
                            blurPx = blurPx * 0.45f,
                            lensEnabled = true,
                            thickness = selSt.glassThickness,
                            bendStrength = selSt.bend,
                            dispersion = selSt.bend * 0.55f,
                            magnification = selSt.magnification,
                            lightAngleDeg = palette.lightAngleDeg,
                            edgeGlow = selSt.innerLight,
                            depth = selSt.depth3d,
                            tintColor = palette.accent.copy(alpha = (0.34f + selSt.opacity * 0.62f).coerceIn(0.28f, 0.96f)),
                            isDark = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            lerp(palette.accent, Color.White, 0.16f).copy(alpha = selSt.opacity.coerceIn(0.32f, 0.98f)),
                                            palette.accent.copy(alpha = selSt.opacity.coerceIn(0.32f, 0.98f)),
                                            lerp(palette.accent, Color.Black, 0.20f * selSt.depth3d).copy(alpha = selSt.opacity.coerceIn(0.32f, 0.98f))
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
                                        isDark = true
                                    )
                                }
                            }
                            .border(
                                width = (0.75f + selSt.glassThickness * 0.75f).dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = (0.32f + selSt.innerLight * 0.28f).coerceIn(0.18f, 0.85f)),
                                        palette.accent.copy(alpha = 0.28f)
                                    )
                                ),
                                shape = innerShape
                            )
                    )
                }

                Row(modifier = Modifier.fillMaxSize()) {
                    items.forEachIndexed { idx, item ->
                        val selected = idx == safeIndex
                        val tint by animateColorAsState(
                            targetValue = if (selected) palette.onAccent else palette.textPrimary.copy(alpha = if (palette.isDark) 0.84f else 0.78f),
                            animationSpec = HorizonMotion.crisp(150),
                            label = "nav_tint"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(innerShape)
                                .wateryPress(scaleDown = (0.96f - selSt.bounce * 0.12f).coerceIn(0.82f, 0.97f)) { onSelect(idx) }
                                .liquidTouchRipple(strength = selSt.ripple, color = if (selected) Color.White else palette.accentBright),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            GlassNav3DIcon(
                                icon = item.icon,
                                contentDescription = item.label,
                                selected = selected,
                                tint = tint
                            )
                            Spacer(Modifier.height(2.dp))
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
    val motion = LocalMotionConfig.current
    val activeColor = accentColor ?: palette.accent
    val checkInk = com.horizon.study.ui.theme.bestOnColor(activeColor)
    val bg by animateColorAsState(
        targetValue = if (checked) activeColor else Color.Transparent,
        animationSpec = HorizonMotion.crisp(150),
        label = "check_bg"
    )
    val border by animateColorAsState(
        targetValue = if (checked) Color.White.copy(alpha = 0.44f) else palette.textTertiary.copy(alpha = 0.68f),
        animationSpec = HorizonMotion.crisp(150),
        label = "check_border"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (checked) 1f else 0.94f,
        animationSpec = motion.floatSpring(),
        label = "check_scale"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = checkScale
                scaleY = checkScale
            }
            .wateryPress(scaleDown = 0.78f, onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(bg)
                .border(1.8.dp, border, CircleShape)
        )
        AnimatedCheckBurst(
            checked = checked,
            checkColor = checkInk,
            burstColor = activeColor,
            modifier = Modifier.fillMaxSize()
        )
    }
}
