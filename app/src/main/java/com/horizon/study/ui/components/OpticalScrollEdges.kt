package com.horizon.study.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Single-pass AGSL liquid-glass scroll edge shader (Android 13 / API 33+).
 *
 * Completely DISCONNECTED from the bottom Section Bar settings:
 *  - ZERO tinted fog / grey stain / beige smear (`barTintBase` is never mixed in!)
 *  - ZERO horizontal border/sheen line mark
 *  - ZERO overlapping two-layer blur artifacts
 *
 * Instead, as cards/text scroll upward toward the pinned header (or toward the edge when
 * [uBotActive] > 0), a C2-continuous cylindrical meniscus curve gently bends their outer
 * edges INWARD toward center with smooth depth foreshortening and pure premultiplied-alpha
 * liquid dissolve. In the middle of the screen, pixels pass through 1:1 untouched.
 */
private const val LIQUID_SCROLL_WARP_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float uTopPx;
uniform float uBotPx;
uniform float uTopActive;
uniform float uBotActive;

half4 sampleLiquid(float2 uv, float2 sizePx) {
    if (uv.x < 0.0 || uv.x > sizePx.x || uv.y < 0.0 || uv.y > sizePx.y) {
        return half4(0.0);
    }
    return content.eval(uv);
}

half4 main(float2 coord) {
    float w = max(uSize.x, 2.0);
    float h = max(uSize.y, 2.0);

    bool inTop = (uTopActive > 0.004) && (coord.y < uTopPx);
    bool inBot = (uBotActive > 0.004) && (coord.y > h - uBotPx);
    if (!inTop && !inBot) {
        return content.eval(coord);
    }

    float u = 0.0;
    float dir = 1.0;
    float lipPx = max(uTopPx, 1.0);
    if (inTop) {
        u = clamp(1.0 - coord.y / max(uTopPx, 1.0), 0.0, 1.0) * uTopActive;
        dir = 1.0;
        lipPx = max(uTopPx, 1.0);
    } else {
        u = clamp((coord.y - (h - uBotPx)) / max(uBotPx, 1.0), 0.0, 1.0) * uBotActive;
        dir = -1.0;
        lipPx = max(uBotPx, 1.0);
    }

    // C2-smooth liquid meniscus curve (zero slope & curvature at lip start -> zero crease/stain)
    float s = u * u * (3.0 - 2.0 * u);
    float curve = s * s;

    float cx = w * 0.5;
    float nx = (coord.x - cx) / max(cx, 1.0);
    float dome = clamp(1.0 - nx * nx, 0.0, 1.0);

    // Liquid-glass inward bend: edges tuck gracefully inward toward center as content rolls up
    float pinchScale = 1.0 + curve * 0.22;
    float sampleX = cx + (coord.x - cx) * pinchScale;

    // Gentle upward/downward depth foreshortening with subtle central meniscus arch
    float sampleY = coord.y + dir * curve * lipPx * (0.44 + 0.14 * dome);

    // Pure premultiplied-alpha optical softening (NO color tint -> ZERO dirty stain on white cards!)
    float softPx = curve * 4.5;
    half4 c0 = sampleLiquid(float2(sampleX, sampleY), uSize);
    half4 c1 = sampleLiquid(float2(sampleX, sampleY - softPx), uSize);
    half4 c2 = sampleLiquid(float2(sampleX, sampleY + softPx), uSize);
    half4 c3 = sampleLiquid(float2(sampleX - softPx * 0.55, sampleY), uSize);
    half4 c4 = sampleLiquid(float2(sampleX + softPx * 0.55, sampleY), uSize);

    half4 blended = c0 * half(0.36) + (c1 + c2) * half(0.20) + (c3 + c4) * half(0.12);

    // Pure alpha melt to 0 right at the edge — merges seamlessly into ANY background!
    float fade = 1.0 - smoothstep(0.18, 0.96, u);
    return blended * half(fade);
}
"""

/**
 * Single-pass AGSL horizontal liquid-glass scroll edge shader (API 33+).
 * Gently curves left/right scrolling pills & chips inward vertically as they glide out of view,
 * with pure alpha melt and zero color stains or coupling to the bottom Section Bar.
 */
private const val HORIZONTAL_LIQUID_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float uEdgePx;
uniform float uLeftActive;
uniform float uRightActive;

half4 sampleH(float2 uv, float2 sizePx) {
    if (uv.x < 0.0 || uv.x > sizePx.x || uv.y < 0.0 || uv.y > sizePx.y) {
        return half4(0.0);
    }
    return content.eval(uv);
}

half4 main(float2 coord) {
    float w = max(uSize.x, 2.0);
    float h = max(uSize.y, 2.0);

    bool inLeft = (uLeftActive > 0.004) && (coord.x < uEdgePx);
    bool inRight = (uRightActive > 0.004) && (coord.x > w - uEdgePx);
    if (!inLeft && !inRight) {
        return content.eval(coord);
    }

    float u = 0.0;
    float dir = 1.0;
    if (inLeft) {
        u = clamp(1.0 - coord.x / max(uEdgePx, 1.0), 0.0, 1.0) * uLeftActive;
        dir = 1.0;
    } else {
        u = clamp((coord.x - (w - uEdgePx)) / max(uEdgePx, 1.0), 0.0, 1.0) * uRightActive;
        dir = -1.0;
    }

    float s = u * u * (3.0 - 2.0 * u);
    float curve = s * s;

    float cy = h * 0.5;
    float pinchY = 1.0 + curve * 0.16;
    float sampleY = cy + (coord.y - cy) * pinchY;
    float sampleX = coord.x + dir * curve * uEdgePx * 0.24;

    half4 c = sampleH(float2(sampleX, sampleY), uSize);
    float fade = 1.0 - smoothstep(0.14, 0.96, u);
    return c * half(fade);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun buildLiquidScrollEffect(
    shader: RuntimeShader,
    widthPx: Float,
    heightPx: Float,
    topPx: Float,
    botPx: Float,
    topActive: Float,
    botActive: Float
): RenderEffect? = runCatching {
    shader.apply {
        setFloatUniform("uSize", widthPx.coerceAtLeast(2f), heightPx.coerceAtLeast(2f))
        setFloatUniform("uTopPx", topPx.coerceAtLeast(1f))
        setFloatUniform("uBotPx", botPx.coerceAtLeast(1f))
        setFloatUniform("uTopActive", topActive.coerceIn(0f, 1f))
        setFloatUniform("uBotActive", botActive.coerceIn(0f, 1f))
    }
    RenderEffect.createRuntimeShaderEffect(shader, "content")
}.getOrNull()

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun buildHorizontalLiquidEffect(
    shader: RuntimeShader,
    widthPx: Float,
    heightPx: Float,
    edgePx: Float,
    leftActive: Float,
    rightActive: Float
): RenderEffect? = runCatching {
    shader.apply {
        setFloatUniform("uSize", widthPx.coerceAtLeast(2f), heightPx.coerceAtLeast(2f))
        setFloatUniform("uEdgePx", edgePx.coerceAtLeast(1f))
        setFloatUniform("uLeftActive", leftActive.coerceIn(0f, 1f))
        setFloatUniform("uRightActive", rightActive.coerceIn(0f, 1f))
    }
    RenderEffect.createRuntimeShaderEffect(shader, "content")
}.getOrNull()

/**
 * Pure-alpha vertical edge dissolve (used for Android 8–12 fallback and compact sheets).
 * Completely untinted — zero grey smudge or stain on Light or Dark themes.
 */
fun Modifier.opticalVerticalEdges(
    topFadeDp: Dp = 36.dp,
    bottomFadeDp: Dp = 36.dp,
    topStrength: Float = 1f,
    bottomStrength: Float = 1f
): Modifier = composed {
    val density = LocalDensity.current
    val topPx = with(density) { topFadeDp.toPx() }.coerceAtLeast(1f)
    val botPx = with(density) { bottomFadeDp.toPx() }.coerceAtLeast(1f)
    val tK = topStrength.coerceIn(0f, 1f)
    val bK = bottomStrength.coerceIn(0f, 1f)

    if (tK <= 0.01f && bK <= 0.01f) return@composed this

    this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val w = size.width
            val h = size.height
            if (w <= 2f || h <= 2f) return@drawWithContent

            if (tK > 0.01f) {
                val th = minOf(topPx, h * 0.32f)
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black.copy(alpha = 1f - tK),
                            0.32f to Color.Black.copy(alpha = 1f - tK * 0.68f),
                            0.68f to Color.Black.copy(alpha = 1f - tK * 0.24f),
                            1f to Color.Black
                        ),
                        startY = 0f,
                        endY = th
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w, th),
                    blendMode = BlendMode.DstIn
                )
            }

            if (bK > 0.01f) {
                val bh = minOf(botPx, h * 0.34f)
                val startY = (h - bh).coerceAtLeast(0f)
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black,
                            0.32f to Color.Black.copy(alpha = 1f - bK * 0.24f),
                            0.68f to Color.Black.copy(alpha = 1f - bK * 0.68f),
                            1f to Color.Black.copy(alpha = 1f - bK)
                        ),
                        startY = startY,
                        endY = h
                    ),
                    topLeft = Offset(0f, startY),
                    size = Size(w, bh),
                    blendMode = BlendMode.DstIn
                )
            }
        }
}

/**
 * Pure, stain-free horizontal liquid-glass scroll edges disconnected from the Section Bar.
 * On API 33+, uses a single-pass AGSL vertical inward pinch + pure alpha melt.
 * On API < 33, uses a pure untinted Offscreen DstIn fade.
 */
fun Modifier.opticalHorizontalScrollEdges(
    scrollState: ScrollState,
    edgeFadeDp: Dp = 28.dp
): Modifier = composed {
    val density = LocalDensity.current
    val fadePx = with(density) { edgeFadeDp.toPx() }.coerceAtLeast(12f)
    val leftK = (scrollState.value.toFloat() / fadePx).coerceIn(0f, 1f)
    val rightRemaining = (scrollState.maxValue - scrollState.value).coerceAtLeast(0)
    val rightK = (rightRemaining.toFloat() / fadePx).coerceIn(0f, 1f)

    if (leftK <= 0.01f && rightK <= 0.01f) return@composed this

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { runCatching { RuntimeShader(HORIZONTAL_LIQUID_AGSL) }.getOrNull() }
        if (shader != null) {
            return@composed this.graphicsLayer {
                val w = size.width
                val h = size.height
                if (w < 4f || h < 2f) return@graphicsLayer
                clip = true
                val edgeW = minOf(fadePx, w * 0.30f)
                renderEffect = buildHorizontalLiquidEffect(
                    shader = shader,
                    widthPx = w,
                    heightPx = h,
                    edgePx = edgeW,
                    leftActive = leftK,
                    rightActive = rightK
                )?.asComposeRenderEffect()
            }
        }
    }

    // Pure untinted DstIn fallback for API < 33
    this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val w = size.width
            val h = size.height
            if (w <= 4f || h <= 2f) return@drawWithContent
            val edgeW = minOf(fadePx, w * 0.30f)

            if (leftK > 0.01f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black.copy(alpha = 1f - leftK),
                            0.38f to Color.Black.copy(alpha = 1f - leftK * 0.62f),
                            0.78f to Color.Black.copy(alpha = 1f - leftK * 0.16f),
                            1f to Color.Black
                        ),
                        startX = 0f,
                        endX = edgeW
                    ),
                    topLeft = Offset.Zero,
                    size = Size(edgeW, h),
                    blendMode = BlendMode.DstIn
                )
            }
            if (rightK > 0.01f) {
                val rx = (w - edgeW).coerceAtLeast(0f)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black,
                            0.22f to Color.Black.copy(alpha = 1f - rightK * 0.16f),
                            0.62f to Color.Black.copy(alpha = 1f - rightK * 0.62f),
                            1f to Color.Black.copy(alpha = 1f - rightK)
                        ),
                        startX = rx,
                        endX = w
                    ),
                    topLeft = Offset(rx, 0f),
                    size = Size(edgeW, h),
                    blendMode = BlendMode.DstIn
                )
            }
        }
}

/**
 * Seamless single-pass liquid-glass scroll viewport — completely independent of the Section Bar.
 * Cards rolling toward the top pinned header bend gracefully inward and dissolve purely via alpha
 * into ANY Light or Dark background with ZERO grey smudge, ZERO stain, and ZERO seam line.
 */
@Composable
fun OpticalScrollViewport(
    modifier: Modifier = Modifier,
    topStrength: Float = 1f,
    bottomStrength: Float = 1f,
    topFadeDp: Dp = 48.dp,
    bottomFadeDp: Dp = 40.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    val topPx = with(density) { topFadeDp.toPx() }.coerceAtLeast(1f)
    val botPx = with(density) { bottomFadeDp.toPx() }.coerceAtLeast(1f)
    val tK = topStrength.coerceIn(0f, 1f)
    val bK = bottomStrength.coerceIn(0f, 1f)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { runCatching { RuntimeShader(LIQUID_SCROLL_WARP_AGSL) }.getOrNull() }
        if (shader != null) {
            val active = tK > 0.004f || bK > 0.004f
            Box(
                modifier = modifier.graphicsLayer {
                    val w = size.width
                    val h = size.height
                    clip = true
                    renderEffect = if (active && w >= 2f && h >= 2f) {
                        buildLiquidScrollEffect(
                            shader = shader,
                            widthPx = w,
                            heightPx = h,
                            topPx = minOf(topPx, h * 0.30f),
                            botPx = minOf(botPx, h * 0.28f),
                            topActive = tK,
                            botActive = bK
                        )?.asComposeRenderEffect()
                    } else null
                },
                content = content
            )
            return
        }
    }

    // Pure untinted DstIn fallback on API < 33 (zero tint, zero seam line)
    Box(
        modifier = modifier.opticalVerticalEdges(
            topFadeDp = topFadeDp * 0.78f,
            bottomFadeDp = bottomFadeDp * 0.78f,
            topStrength = tK,
            bottomStrength = bK
        ),
        content = content
    )
}

/**
 * Enforces a strict bottom scroll boundary aligned to the lower rim of the floating section bar.
 * Content smoothly dissolves over [fadeBandDp] behind the glass pill and becomes 100% transparent
 * below [cutoffBottomDp] so nothing can EVER peek out underneath or past the section bar, while
 * keeping the live animated background seamlessly visible edge-to-edge behind it.
 */
fun Modifier.opticalBottomScrollBoundary(
    cutoffBottomDp: Dp,
    fadeBandDp: Dp = 44.dp
): Modifier = composed {
    val density = LocalDensity.current
    val cutoffPx = with(density) { cutoffBottomDp.toPx() }.coerceAtLeast(0f)
    val bandPx = with(density) { fadeBandDp.toPx() }.coerceAtLeast(1f)

    this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val w = size.width
            val h = size.height
            if (w <= 2f || h <= 2f) return@drawWithContent

            val hardY = (h - cutoffPx).coerceIn(0f, h)
            val fadeStartY = (hardY - bandPx).coerceIn(0f, hardY)

            if (hardY > fadeStartY + 1f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black,
                            0.42f to Color.Black.copy(alpha = 0.68f),
                            0.78f to Color.Black.copy(alpha = 0.24f),
                            1f to Color.Transparent
                        ),
                        startY = fadeStartY,
                        endY = hardY
                    ),
                    topLeft = Offset(0f, fadeStartY),
                    size = Size(w, hardY - fadeStartY),
                    blendMode = BlendMode.DstIn
                )
            }
            if (cutoffPx > 0.5f) {
                drawRect(
                    color = Color.Transparent,
                    topLeft = Offset(0f, hardY),
                    size = Size(w, (h - hardY).coerceAtLeast(0f)),
                    blendMode = BlendMode.Clear
                )
            }
        }
}

/** Smooth normalized 0..1 scroll progress for top edge bend on a ScrollState. */
fun ScrollState.topEdgeStrength(thresholdPx: Float = 96f): Float =
    (value.toFloat() / thresholdPx.coerceAtLeast(1f)).coerceIn(0f, 1f)

/** Smooth normalized 0..1 scroll progress for bottom edge fade on a ScrollState. */
fun ScrollState.bottomEdgeStrength(thresholdPx: Float = 84f): Float =
    ((maxValue - value).coerceAtLeast(0).toFloat() / thresholdPx.coerceAtLeast(1f)).coerceIn(0f, 1f)

/** Smooth normalized 0..1 scroll progress for top edge bend on a LazyListState. */
fun LazyListState.topEdgeStrength(thresholdPx: Float = 96f): Float =
    if (firstVisibleItemIndex > 0) 1f
    else (firstVisibleItemScrollOffset.toFloat() / thresholdPx.coerceAtLeast(1f)).coerceIn(0f, 1f)

/** Smooth normalized 0..1 scroll progress for bottom edge fade on a LazyListState. */
fun LazyListState.bottomEdgeStrength(): Float =
    if (!canScrollForward) 0f else 1f
