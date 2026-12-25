package com.horizon.study.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import com.horizon.study.data.ShapeGlassStyle
import com.horizon.study.data.safeFinite
import com.horizon.study.ui.theme.HorizonMotion
import com.horizon.study.ui.theme.LocalFx
import com.horizon.study.ui.theme.LocalGlassPalette
import kotlinx.coroutines.launch
import kotlin.math.max

/**
 * Progressive exponential curve so low slider positions stay whisper-soft/off,
 * middle sits smoothly balanced, and high positions deliver bold, strong punch!
 */
fun progressiveCurve(raw: Float): Float {
    val k = raw.safeFinite(0f, 0f, 1f)
    return k * k * (0.65f + 0.35f * k)
}

/**
 * Safe inner margin needed so text, icons, and progress bars never collide with a shape's
 * painted thick glass bevel and outer border.
 */
fun glassSafeInsetDp(
    thickness: Float,
    borderWidthDp: Float = 1.1f,
    scale: Float = 1f
): Dp {
    val t = thickness.safeFinite(0f, 0f, 1f)
    val bw = borderWidthDp.safeFinite(1.1f, 0.4f, 3.4f)
    val raw = (t * 6.4f + (bw - 1.0f).coerceAtLeast(0f) * 0.85f) * scale.coerceAtLeast(0f)
    return raw.coerceIn(0f, 9.5f).dp
}

/** Convenience overload reading thickness & border directly from a [ShapeGlassStyle]. */
fun shapeSafeInset(style: ShapeGlassStyle, scale: Float = 1f): Dp =
    glassSafeInsetDp(style.glassThickness, style.borderWidthDp, scale)

/**
 * Shared dynamic height for [GlassBottomBar] and `opticalSectionBarShapeMask` so thick glass
 * bevels or large system fonts never clip navigation labels or leak pixels beneath the pill.
 */
fun opticalBottomBarHeightDp(
    barStyle: ShapeGlassStyle,
    selStyle: ShapeGlassStyle,
    fontScale: Float
): Dp {
    val barInset = shapeSafeInset(barStyle, scale = 0.72f)
    val selInset = shapeSafeInset(selStyle, scale = 0.45f)
    val fontExtra = ((fontScale.safeFinite(1f, 0.85f, 1.4f) - 1f).coerceAtLeast(0f) * 18f).dp
    return (66.dp + barInset * 1.1f + selInset * 0.7f + fontExtra).coerceIn(66.dp, 92.dp)
}

/**
 * Spring physics derived directly from a shape category's own Bounce slider (0..1).
 * Bounce <= 0.02 produces a crisp zero-overshoot snap.
 */
fun shapeBounceDpSpring(bounce: Float) = if (bounce <= 0.02f) {
    tween<Dp>(durationMillis = 85)
} else {
    val b = bounce.coerceIn(0f, 1f)
    spring<Dp>(
        dampingRatio = (0.96f - b * 0.62f).coerceIn(0.32f, 0.96f),
        stiffness = 380f + b * 170f
    )
}

fun shapeBounceTailDpSpring(bounce: Float) = if (bounce <= 0.02f) {
    tween<Dp>(durationMillis = 85)
} else {
    val b = bounce.coerceIn(0f, 1f)
    spring<Dp>(
        dampingRatio = (0.99f - b * 0.48f).coerceIn(0.45f, 0.99f),
        stiffness = 220f + (1f - b) * 140f
    )
}

fun shapeBounceFloatSpring(bounce: Float) = if (bounce <= 0.02f) {
    tween<Float>(durationMillis = 85)
} else {
    val b = bounce.coerceIn(0f, 1f)
    spring<Float>(
        dampingRatio = (0.96f - b * 0.62f).coerceIn(0.32f, 0.96f),
        stiffness = 400f + b * 160f
    )
}

/**
 * Soft progressive outer rim halo (0 = completely OFF, mid = subtle glow, 1 = strong bright glow).
 */
fun DrawScope.drawShapeOuterGlow(
    cornerRadiusPx: Float,
    outerGlow: Float,
    glowColor: Color
) {
    val k = progressiveCurve(outerGlow)
    if (k <= 0.008f || size.width <= 1f || size.height <= 1f) return
    val baseStroke = (2.4f + k * 2.8f).dp.toPx()
    for (i in 1..4) {
        val d = (2.0f + k * 2.2f).dp.toPx() * i
        drawRoundRect(
            color = glowColor.copy(alpha = (k * 0.24f / i).coerceIn(0f, 0.30f)),
            topLeft = Offset(-d, -d),
            size = Size(size.width + 2f * d, size.height + 2f * d),
            cornerRadius = CornerRadius(cornerRadiusPx + d),
            style = Stroke(width = baseStroke)
        )
    }
}

/**
 * Non-consuming progressive liquid-glass touch ripple.
 * - Low (0–30%): completely off or ultra-gentle mist whisper
 * - Medium (50%): smooth balanced caustic ring
 * - High (80–100%): sharp, bright, bold liquid shockwave
 * Zero pointerInput / allocation overhead when [strength] <= 0.02f.
 */
fun Modifier.liquidTouchRipple(
    strength: Float,
    color: Color = Color.White,
    enabled: Boolean = true
): Modifier = composed {
    val k = strength.coerceIn(0f, 1f)
    if (!enabled || k <= 0.02f) return@composed this

    val curve = progressiveCurve(k)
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
                        animationSpec = tween(
                            durationMillis = (260 + (k * 240)).toInt(),
                            easing = HorizonMotion.WaterEase
                        )
                    )
                }
            }
        }
        .drawWithContent {
            drawContent()
            val p = progress.value
            if (!p.isFinite() || p <= 0.005f || p >= 0.995f || tapPos == Offset.Unspecified || !tapPos.x.isFinite() || !tapPos.y.isFinite()) return@drawWithContent
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@drawWithContent

            val maxR = max(w, h) * (0.58f + p * (0.45f + k * 0.25f))
            val r = (maxR * (0.14f + p * 0.86f)).coerceAtLeast(1f)
            val fade = (1f - p) * (1f - p)
            val alpha = (0.04f + curve * 0.58f) * fade
            if (alpha <= 0.003f) return@drawWithContent

            // Low settings are wide soft mist; high settings tighten into a crisp punchy caustic crest
            val innerStop = (0.30f + k * 0.34f).coerceIn(0.30f, 0.68f)
            val peakStop = (0.68f + k * 0.16f).coerceIn(0.68f, 0.88f)
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0f to color.copy(alpha = alpha * (0.18f + (1f - k) * 0.22f)),
                        innerStop to color.copy(alpha = alpha * 0.60f),
                        peakStop to color.copy(alpha = alpha.coerceAtMost(0.64f)),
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
 * Rich multi-layer optical glass bevel, curved refraction arc, prism dispersion edge split,
 * frosted haze & convex center dome sheen (ZERO fake waves!).
 */
fun DrawScope.drawOpticalGlassBevel(
    cornerRadiusPx: Float,
    thickness: Float,
    innerLight: Float,
    bend: Float,
    magnification: Float,
    lightAngleDeg: Float,
    isDark: Boolean,
    dispersion: Float = bend * 0.45f,
    blurHint: Float = 0f,
    tintMix: Float = 0f,
    accentColor: Color = Color.White
) {
    val w = size.width
    val h = size.height
    if (w <= 2f || h <= 2f) return
    val minDim = minOf(w, h)
    val t = thickness.safeFinite(0f, 0f, 1f)
    val l = innerLight.safeFinite(0f, 0f, 1.4f)
    val b = bend.safeFinite(0f, 0f, 1f)
    val d = dispersion.safeFinite(0f, 0f, 1f)
    val bh = blurHint.safeFinite(0f, 0f, 1f)
    val magDelta = (magnification.safeFinite(1f, 0.95f, 1.25f) - 1f).coerceIn(-0.05f, 0.25f)
    val lightDir = lightVector(lightAngleDeg.safeFinite(234f, 0f, 360f))
    val start = Offset(if (lightDir.x > 0) 0f else w, if (lightDir.y > 0) 0f else h)
    val end = Offset(if (lightDir.x > 0) w else 0f, if (lightDir.y > 0) h else 0f)
    val r = cornerRadiusPx.safeFinite(0f, 0f, minDim * 0.5f)

    // 1. Optional frosted haze boost (gives non-AGSL boxes/switches/controls clear milky blur response)
    if (bh > 0.04f) {
        val hazeColor = lerp(Color.White, accentColor, tintMix.safeFinite(0f, 0f, 1f) * 0.5f)
        drawRoundRect(
            color = hazeColor.copy(alpha = (bh * if (isDark) 0.075f else 0.22f).coerceIn(0f, 0.26f)),
            cornerRadius = CornerRadius(r)
        )
    }

    // 2. Convex dome magnification sheen (center brighter when magnifying > 1.0x)
    if (magDelta > 0.01f) {
        val domeR = (maxOf(w, h) * (0.48f + magDelta * 1.4f)).coerceAtLeast(1f)
        val domeCenter = Offset(w * (0.5f + lightDir.x * 0.14f), h * (0.38f + lightDir.y * 0.14f))
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = (magDelta * (if (isDark) 0.62f else 0.85f)).coerceIn(0f, 0.28f)),
                    Color.Transparent
                ),
                center = domeCenter,
                radius = domeR
            ),
            cornerRadius = CornerRadius(r)
        )
    }

    // 3. Thick curved sculpted glass lip bevel — strictly inset inside the shape boundary
    if (t > 0.02f || l > 0.04f) {
        val bevelStroke = (0.8.dp.toPx() + t * 6.8.dp.toPx()).coerceIn(0.5f, minDim * 0.24f)
        val inset = bevelStroke * 0.5f
        val topA = ((if (isDark) 0.24f else 0.64f) * (0.28f + t * 0.62f) * (0.35f + l * 0.52f)).coerceIn(0f, 0.78f)
        drawRoundRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0f to Color.White.copy(alpha = topA),
                    0.32f to Color.Transparent,
                    0.70f to Color.Transparent,
                    1f to Color.White.copy(alpha = topA * 0.48f)
                ),
                start = start,
                end = end
            ),
            topLeft = Offset(inset, inset),
            size = Size((w - bevelStroke).coerceAtLeast(1f), (h - bevelStroke).coerceAtLeast(1f)),
            cornerRadius = CornerRadius((r - inset).coerceAtLeast(0f)),
            style = Stroke(width = bevelStroke)
        )
    }

    // 4. Curved inner optical bend band (crisp specular meniscus line — zero waves!)
    if (b > 0.04f) {
        val bendW = (0.9f + b * 1.6f).dp.toPx().coerceIn(0.5f, minDim * 0.09f)
        val bendInset = (1.5f + t * 3.4f).dp.toPx().coerceAtMost(minDim * 0.22f)
        val bendAlpha = ((0.06f + progressiveCurve(b) * 0.34f) * (0.5f + l * 0.35f)).coerceIn(0f, 0.50f)
        drawRoundRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0f to Color.White.copy(alpha = bendAlpha),
                    0.26f to Color.White.copy(alpha = bendAlpha * 0.22f),
                    0.50f to Color.Transparent,
                    0.78f to Color.White.copy(alpha = bendAlpha * 0.16f),
                    1f to Color.White.copy(alpha = bendAlpha * 0.75f)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            topLeft = Offset(bendInset, bendInset),
            size = Size((w - bendInset * 2f).coerceAtLeast(1f), (h - bendInset * 2f).coerceAtLeast(1f)),
            cornerRadius = CornerRadius((r - bendInset * 0.7f).coerceAtLeast(0f)),
            style = Stroke(width = bendW)
        )
    }

    // 5. Prism chromatic edge dispersion (cyan/amber split — zero waves!)
    if (d > 0.03f) {
        val prismA = ((0.05f + progressiveCurve(d) * 0.38f) * (if (isDark) 1.0f else 0.65f)).coerceIn(0f, 0.42f)
        val pInset = (1.0f + t * 2.2f).dp.toPx().coerceAtMost(minDim * 0.20f)
        val pW = (0.9f + d * 1.4f).dp.toPx().coerceIn(0.5f, minDim * 0.08f)
        drawRoundRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0f to Color(0xFF7CE8FF).copy(alpha = prismA),
                    0.48f to Color.Transparent,
                    1f to Color(0xFFFFB28A).copy(alpha = prismA * 0.78f)
                ),
                start = start,
                end = end
            ),
            topLeft = Offset(pInset, pInset),
            size = Size((w - pInset * 2f).coerceAtLeast(1f), (h - pInset * 2f).coerceAtLeast(1f)),
            cornerRadius = CornerRadius((r - pInset * 0.7f).coerceAtLeast(0f)),
            style = Stroke(width = pW)
        )
    }
}

/**
 * Bespoke sculpted 3D Liquid Glass Toggle Switch driven 100% by `fx.switchStyle` (all 15 controls!).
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
    val borderW = st.borderWidthDp.safeFinite(1.1f, 0.4f, 3.4f).dp
    val pad = 4.dp + shapeSafeInset(st, scale = 0.45f)
    val thumbSize = 22.dp
    val trackH = (thumbSize + pad * 2).coerceIn(30.dp, 40.dp)
    val trackW = (trackH + 22.dp).coerceIn(52.dp, 62.dp)
    val travelDist = (trackW - thumbSize - pad * 2).coerceAtLeast(0.dp)
    val scaledTrackRad = ((trackH.value * 0.5f) * st.cornerScale.safeFinite(1f, 0.45f, 1.45f)).dp
    val scaledThumbRad = ((thumbSize.value * 0.5f) * st.cornerScale.safeFinite(1f, 0.45f, 1.45f)).dp
    val trackShape = remember(scaledTrackRad) { RoundedCornerShape(scaledTrackRad) }
    val thumbShape = remember(scaledThumbRad) { RoundedCornerShape(scaledThumbRad) }
    val trackRadPx = with(density) { scaledTrackRad.toPx() }
    val thumbRadPx = with(density) { scaledThumbRad.toPx() }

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
    val stretchExtra = (maxOf(leadX, tailX) - thumbX) * (0.35f + st.pressMorph * 0.85f)
    val stretchW = (thumbSize + stretchExtra).coerceIn(thumbSize, trackW - pad * 2)

    val thumbScale by animateFloatAsState(
        targetValue = if (checked) 1f + (st.magnification - 1f).coerceIn(-0.05f, 0.25f) * 0.55f else 0.94f,
        animationSpec = shapeBounceFloatSpring(st.bounce),
        label = "sw_scale"
    )
    val onTint = lerp(if (palette.isDark) Color(0xFF98B0A8) else Color(0xFF6B7F78), palette.accent, st.tintMix.coerceIn(0f, 1f))
    val trackBaseColor by animateColorAsState(
        targetValue = if (checked) {
            onTint.copy(alpha = (0.30f + st.opacity * 0.68f).coerceIn(0.18f, 0.98f))
        } else if (palette.isDark) {
            lerp(Color.White, palette.accent, st.tintMix * 0.28f).copy(alpha = (0.06f + st.opacity * 0.28f).coerceIn(0.06f, 0.42f))
        } else {
            lerp(Color(0xFF14211D), palette.accent, st.tintMix * 0.25f).copy(alpha = (0.06f + st.opacity * 0.24f).coerceIn(0.06f, 0.36f))
        },
        animationSpec = HorizonMotion.crisp(150),
        label = "sw_track"
    )

    val effectiveAlpha = if (enabled) 1f else 0.45f

    Box(
        modifier = modifier
            .width(trackW)
            .height(trackH)
            .graphicsLayer { alpha = effectiveAlpha }
            .drawBehind {
                if (size.width <= 1f) return@drawBehind
                drawShapeOuterGlow(trackRadPx, st.outerGlow, if (checked) palette.accentBright else Color.White)
                if (st.depth3d > 0.04f) {
                    drawOuterOnlyShadow(
                        cornerRadiusPx = trackRadPx,
                        elevationDp = 1.2f + st.depth3d * 7.5f,
                        lightAngleDeg = palette.lightAngleDeg,
                        alphaStrength = if (palette.isDark) 0.92f else 0.38f
                    )
                }
            }
            .clip(trackShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        lerp(trackBaseColor, Color.White, if (checked) 0.16f * st.innerLight.coerceAtMost(1.3f) else 0.08f),
                        trackBaseColor,
                        lerp(trackBaseColor, Color.Black, 0.24f * st.depth3d)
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
                    thickness = st.glassThickness * 0.78f,
                    innerLight = st.innerLight * 0.90f,
                    bend = st.bend * 0.85f,
                    magnification = st.magnification,
                    lightAngleDeg = palette.lightAngleDeg,
                    isDark = palette.isDark,
                    dispersion = st.dispersion,
                    blurHint = st.blurDp / 36f,
                    tintMix = st.tintMix,
                    accentColor = palette.accent
                )
            }
            .border(
                width = borderW,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = ((if (palette.isDark) 0.42f else 0.86f) * (0.42f + st.innerLight * 0.42f)).coerceIn(0.12f, 0.92f)),
                        Color.White.copy(alpha = (0.10f + st.bend * 0.22f).coerceAtMost(0.48f))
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
                            elevationDp = 1.4f + st.depth3d * 6.0f,
                            lightAngleDeg = palette.lightAngleDeg,
                            alphaStrength = if (checked || palette.isDark) 0.76f else 0.36f
                        )
                    }
                }
                .clip(thumbShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = (0.76f + st.opacity * 0.24f).coerceAtMost(1f)),
                            lerp(Color.White, if (checked) palette.accentBright else Color(0xFFD5DFDB), 0.10f + st.glassThickness * 0.18f + st.tintMix * 0.12f)
                        )
                    )
                )
                .drawWithContent {
                    drawContent()
                    drawOpticalGlassBevel(
                        cornerRadiusPx = thumbRadPx,
                        thickness = st.glassThickness * 0.92f,
                        innerLight = st.innerLight,
                        bend = st.bend,
                        magnification = st.magnification,
                        lightAngleDeg = palette.lightAngleDeg,
                        isDark = false,
                        dispersion = st.dispersion,
                        blurHint = st.blurDp / 48f,
                        tintMix = st.tintMix * 0.5f,
                        accentColor = palette.accent
                    )
                }
                .border(
                    width = (borderW * 0.65f).coerceIn(0.4.dp, 2.2.dp),
                    brush = Brush.verticalGradient(
                        listOf(Color.White, Color.White.copy(alpha = 0.25f))
                    ),
                    shape = thumbShape
                )
        )
    }
}
