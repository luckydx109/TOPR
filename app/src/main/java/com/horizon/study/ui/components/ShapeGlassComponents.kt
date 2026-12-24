package com.horizon.study.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.horizon.study.ui.theme.HorizonMotion
import com.horizon.study.ui.theme.LocalFx
import com.horizon.study.ui.theme.LocalGlassPalette
import kotlinx.coroutines.launch
import kotlin.math.max

/**
 * Spring physics derived directly from a shape category's own Bounce slider (0..1).
 */
fun shapeBounceDpSpring(bounce: Float) = spring<Dp>(
    dampingRatio = (0.94f - bounce.coerceIn(0f, 1f) * 0.56f).coerceIn(0.36f, 0.96f),
    stiffness = 380f + bounce.coerceIn(0f, 1f) * 140f
)

fun shapeBounceTailDpSpring(bounce: Float) = spring<Dp>(
    dampingRatio = (0.98f - bounce.coerceIn(0f, 1f) * 0.44f).coerceIn(0.48f, 0.98f),
    stiffness = 210f + (1f - bounce.coerceIn(0f, 1f)) * 120f
)

fun shapeBounceFloatSpring(bounce: Float) = spring<Float>(
    dampingRatio = (0.94f - bounce.coerceIn(0f, 1f) * 0.56f).coerceIn(0.36f, 0.96f),
    stiffness = 400f + bounce.coerceIn(0f, 1f) * 130f
)

/**
 * Non-consuming feathered liquid-glass touch ripple.
 * Expands a soft radial caustic wave from the exact tap point without blocking clicks.
 * Zero allocations and zero animation overhead when [strength] <= 0.01f.
 */
fun Modifier.liquidTouchRipple(
    strength: Float,
    color: Color = Color.White,
    enabled: Boolean = true
): Modifier = composed {
    val k = strength.coerceIn(0f, 1f)
    if (!enabled || k <= 0.01f) return@composed this

    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var tapPos by remember { mutableStateOf(Offset.Unspecified) }

    this
        .pointerInput(k) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                tapPos = down.position
                scope.launch {
                    progress.snapTo(0f)
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = (340 + (k * 200)).toInt(), easing = HorizonMotion.WaterEase)
                    )
                }
            }
        }
        .drawWithContent {
            drawContent()
            val p = progress.value
            if (p <= 0.005f || p >= 0.995f || tapPos == Offset.Unspecified) return@drawWithContent
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@drawWithContent

            val maxR = max(w, h) * (0.62f + p * 0.58f)
            val r = (maxR * (0.15f + p * 0.85f)).coerceAtLeast(1f)
            val fade = (1f - p) * (1f - p)
            val alpha = (0.34f * k * fade).coerceIn(0f, 0.42f)

            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0f to color.copy(alpha = alpha * 0.28f),
                        0.48f to color.copy(alpha = alpha * 0.72f),
                        0.76f to color.copy(alpha = alpha),
                        1f to Color.Transparent
                    ),
                    center = tapPos,
                    radius = r
                ),
                radius = r,
                center = tapPos
            )
        }
}

/**
 * Clean thick-glass specular bevel + edge light-bending highlight (NO waves!).
 * Reusable across Boxes, Bars, Selectors, Switches & Circle Controls.
 */
fun DrawScope.drawOpticalGlassBevel(
    cornerRadiusPx: Float,
    thickness: Float,
    innerLight: Float,
    bend: Float,
    magnification: Float,
    lightAngleDeg: Float,
    isDark: Boolean
) {
    val w = size.width
    val h = size.height
    if (w <= 2f || h <= 2f) return
    val t = thickness.coerceIn(0f, 1f)
    val l = innerLight.coerceIn(0f, 1.4f)
    val b = bend.coerceIn(0f, 1f)
    val magBoost = ((magnification - 1f).coerceIn(0f, 0.25f) * 2.4f)
    val lightDir = lightVector(lightAngleDeg)
    val start = Offset(if (lightDir.x > 0) 0f else w, if (lightDir.y > 0) 0f else h)
    val end = Offset(if (lightDir.x > 0) w else 0f, if (lightDir.y > 0) h else 0f)
    val r = cornerRadiusPx.coerceIn(0f, minOf(w, h) * 0.5f)

    // 1. Thick curved glass lip bevel (inner thickness refraction)
    if (t > 0.04f || l > 0.04f) {
        val bevelStroke = (1.5.dp.toPx() + t * 5.5.dp.toPx()).coerceAtMost(minOf(w, h) * 0.35f)
        val topA = ((if (isDark) 0.20f else 0.56f) * (0.35f + t * 0.50f) * (0.4f + l * 0.45f)).coerceIn(0f, 0.68f)
        drawRoundRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0f to Color.White.copy(alpha = topA),
                    0.34f to Color.Transparent,
                    0.72f to Color.Transparent,
                    1f to Color.White.copy(alpha = topA * 0.42f)
                ),
                start = start,
                end = end
            ),
            topLeft = Offset(bevelStroke * 0.42f, bevelStroke * 0.42f),
            size = Size((w - bevelStroke * 0.84f).coerceAtLeast(1f), (h - bevelStroke * 0.84f).coerceAtLeast(1f)),
            cornerRadius = CornerRadius((r - bevelStroke * 0.35f).coerceAtLeast(0f)),
            style = Stroke(width = bevelStroke)
        )
    }

    // 2. Subtle optical prism edge bend (R/B hairline dispersion along glass curve — ZERO waves!)
    if (b > 0.05f || magBoost > 0.05f) {
        val prismA = ((0.06f + b * 0.14f + magBoost * 0.08f) * (if (isDark) 1.0f else 0.58f)).coerceIn(0f, 0.28f)
        val inset = (1.2f + t * 2.2f).dp.toPx()
        val strokeW = (0.9f + b * 1.1f).dp.toPx()
        drawRoundRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0f to Color(0xFF7CE8FF).copy(alpha = prismA),
                    0.5f to Color.Transparent,
                    1f to Color(0xFFFFB28A).copy(alpha = prismA * 0.72f)
                ),
                start = start,
                end = end
            ),
            topLeft = Offset(inset, inset),
            size = Size((w - inset * 2f).coerceAtLeast(1f), (h - inset * 2f).coerceAtLeast(1f)),
            cornerRadius = CornerRadius((r - inset * 0.6f).coerceAtLeast(0f)),
            style = Stroke(width = strokeW)
        )
    }
}

/**
 * Bespoke sculpted 3D Liquid Glass Toggle Switch driven entirely by `fx.switchStyle`
 * (Thickness, Opacity/Heavy, 3D Depth, Inner Light, Light Bend, Magnification, Bounce & Touch Ripple).
 */
@Composable
fun GlassLiquidSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = LocalGlassPalette.current
    val st = LocalFx.current.switchStyle
    val density = LocalDensity.current
    val trackW = 54.dp
    val trackH = 31.dp
    val thumbSize = 23.dp
    val pad = 4.dp
    val travelDist = trackW - thumbSize - pad * 2
    val trackShape = remember { RoundedCornerShape(999.dp) }
    val trackRadPx = with(density) { (trackH * 0.5f).toPx() }
    val thumbRadPx = with(density) { (thumbSize * 0.5f).toPx() }

    val targetOffset = if (checked) travelDist else 0.dp
    val leadX by animateDpAsState(
        targetValue = targetOffset,
        animationSpec = shapeBounceDpSpring(st.bounce),
        label = "sw_lead"
    )
    val tailX by animateDpAsState(
        targetValue = targetOffset,
        animationSpec = shapeBounceTailDpSpring(st.bounce),
        label = "sw_tail"
    )
    val thumbX = minOf(leadX, tailX)
    val stretchW = (maxOf(leadX, tailX) - thumbX + thumbSize).coerceIn(thumbSize, trackW - pad * 2)

    val thumbScale by animateFloatAsState(
        targetValue = if (checked) 1f + (st.magnification - 1f).coerceIn(0f, 0.25f) * 0.35f else 0.96f,
        animationSpec = shapeBounceFloatSpring(st.bounce),
        label = "sw_scale"
    )
    val trackBaseColor by animateColorAsState(
        targetValue = if (checked) {
            palette.accent.copy(alpha = (0.48f + st.opacity * 0.48f).coerceIn(0.32f, 0.98f))
        } else if (palette.isDark) {
            Color.White.copy(alpha = (0.08f + st.opacity * 0.16f).coerceIn(0.08f, 0.32f))
        } else {
            Color(0xFF14211D).copy(alpha = (0.08f + st.opacity * 0.14f).coerceIn(0.08f, 0.28f))
        },
        animationSpec = HorizonMotion.crisp(160),
        label = "sw_track"
    )

    val borderW = (0.8f + st.glassThickness * 1.15f).dp
    val effectiveAlpha = if (enabled) 1f else 0.45f

    Box(
        modifier = modifier
            .width(trackW)
            .height(trackH)
            .graphicsLayer { alpha = effectiveAlpha }
            .drawBehind {
                if (st.depth3d > 0.05f && size.width > 1f) {
                    drawOuterOnlyShadow(
                        cornerRadiusPx = trackRadPx,
                        elevationDp = 1.5f + st.depth3d * 5.5f,
                        lightAngleDeg = palette.lightAngleDeg,
                        alphaStrength = if (palette.isDark) 0.85f else 0.34f
                    )
                }
            }
            .clip(trackShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        lerp(trackBaseColor, Color.White, if (checked) 0.16f * st.innerLight.coerceAtMost(1.2f) else 0.06f),
                        trackBaseColor,
                        lerp(trackBaseColor, Color.Black, 0.18f * st.depth3d)
                    )
                )
            )
            .liquidTouchRipple(
                strength = st.ripple,
                color = if (checked) Color.White else palette.accentBright,
                enabled = enabled
            )
            .drawWithContent {
                drawContent()
                drawOpticalGlassBevel(
                    cornerRadiusPx = trackRadPx,
                    thickness = st.glassThickness * 0.72f,
                    innerLight = st.innerLight * 0.85f,
                    bend = st.bend * 0.80f,
                    magnification = st.magnification,
                    lightAngleDeg = palette.lightAngleDeg,
                    isDark = palette.isDark
                )
            }
            .border(
                width = borderW,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = ((if (palette.isDark) 0.38f else 0.82f) * (0.45f + st.innerLight * 0.40f)).coerceIn(0.14f, 0.88f)),
                        Color.White.copy(alpha = (0.10f + st.bend * 0.18f).coerceAtMost(0.42f))
                    )
                ),
                shape = trackShape
            )
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
    ) {
        // Elastic sculpted 3D liquid-glass droplet thumb
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = pad + thumbX)
                .width(stretchW)
                .height(thumbSize)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .drawBehind {
                    if (st.depth3d > 0.04f && size.width > 1f) {
                        drawOuterOnlyShadow(
                            cornerRadiusPx = thumbRadPx,
                            elevationDp = 1.5f + st.depth3d * 5.0f,
                            lightAngleDeg = palette.lightAngleDeg,
                            alphaStrength = if (checked || palette.isDark) 0.70f else 0.34f
                        )
                    }
                }
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = (0.86f + st.opacity * 0.14f).coerceAtMost(1f)),
                            lerp(Color.White, if (checked) palette.accentBright else Color(0xFFD5DFDB), 0.14f + st.glassThickness * 0.14f)
                        )
                    )
                )
                .drawWithContent {
                    drawContent()
                    drawOpticalGlassBevel(
                        cornerRadiusPx = thumbRadPx,
                        thickness = st.glassThickness * 0.90f,
                        innerLight = st.innerLight,
                        bend = st.bend,
                        magnification = st.magnification,
                        lightAngleDeg = palette.lightAngleDeg,
                        isDark = false
                    )
                }
                .border(
                    width = (0.7f + st.glassThickness * 0.5f).dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White, Color.White.copy(alpha = 0.25f))
                    ),
                    shape = CircleShape
                )
        )
    }
}
