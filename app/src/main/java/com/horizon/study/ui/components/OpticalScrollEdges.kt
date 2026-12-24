package com.horizon.study.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.horizon.study.ui.theme.LocalGlassPalette

/**
 * AGSL curved edge refraction shader (API 33+) applied softly along scroll boundaries
 * (under pinned sticky headers and above the floating section bar) so scrolling cards
 * organically bend & melt into the glass edge instead of getting sharply clipped flat.
 * Uses a bell-curve alpha envelope gated by sampled content alpha so empty background
 * stays crystal clear and there is never a hard cut line at the outer rim.
 * All smoothstep edges satisfy edge0 < edge1 and pow bases >= 0.0001 for GPU safety.
 */
private const val EDGE_WARP_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float uTopFade;
uniform float uIsBottom;
uniform float uBendPx;
uniform float uDispPx;
uniform float uFrostAlpha;
uniform float4 uTint;

half4 main(float2 coord) {
    float h = max(uSize.y, 2.0);
    float w = max(uSize.x, 2.0);
    // Normalized edge proximity: 1.0 at clipped boundary -> 0.0 toward inner content
    float yNorm = uIsBottom > 0.5 ? (coord.y / h) : (1.0 - coord.y / h);
    float t = clamp(yNorm, 0.0, 1.0);
    float curve = pow(max(t, 0.0001), 1.8);

    // Curved optical lens ripple ("tedha medha") synced to section bar settings
    float waveX = sin((coord.x / w) * 6.28318 + t * 3.1) * uBendPx * 0.36 * curve;
    float shiftY = (uIsBottom > 0.5 ? -1.0 : 1.0) * uBendPx * curve;
    float2 maxC = max(uSize - float2(1.0), float2(1.0));
    float2 sampleBase = clamp(coord + float2(waveX, shiftY), float2(0.0), maxC);

    float2 disp = float2(0.0, uDispPx * curve * (uIsBottom > 0.5 ? -1.0 : 1.0));
    half4 cR = content.eval(clamp(sampleBase - disp, float2(0.0), maxC));
    half4 cG = content.eval(sampleBase);
    half4 cB = content.eval(clamp(sampleBase + disp, float2(0.0), maxC));
    half3 col = half3(cR.r, cG.g, cB.b);

    // Blend gently toward frosted glass tint only where scrolling content exists
    col = mix(col, half3(uTint.rgb), half(clamp(uFrostAlpha * curve, 0.0, 0.65)));

    float sampleA = max(max(cR.a, cG.a), cB.a);
    // Smooth bell envelope: 0.0 at outer header rim (no razor cut!) and 0.0 at inner edge
    float bell = smoothstep(0.0, 0.42, t) * smoothstep(0.0, 0.30, 1.0 - t);
    float edgeAlpha = bell * uTopFade * clamp(sampleA, 0.0, 1.0);
    return half4(col * half(edgeAlpha), half(edgeAlpha));
}
"""

/**
 * Reusable dynamic vertical scroll-edge optical fade mask (using Offscreen DstIn alpha blending)
 * so scrolled cards dissolve smoothly into ANY live animated background without flat razor cuts.
 */
fun Modifier.opticalVerticalEdges(
    topFadeDp: Dp = 28.dp,
    bottomFadeDp: Dp = 36.dp,
    topStrength: Float = 1f,
    bottomStrength: Float = 1f
): Modifier = composed {
    val density = LocalDensity.current
    val topPx = with(density) { topFadeDp.toPx() }.coerceAtLeast(1f)
    val botPx = with(density) { bottomFadeDp.toPx() }.coerceAtLeast(1f)
    val tK = topStrength.coerceIn(0f, 1f)
    val bK = bottomStrength.coerceIn(0f, 1f)

    this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val w = size.width
            val h = size.height
            if (w <= 2f || h <= 2f) return@drawWithContent

            if (tK > 0.01f) {
                val th = minOf(topPx, h * 0.35f)
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black.copy(alpha = 1f - tK),
                            0.35f to Color.Black.copy(alpha = 1f - tK * 0.62f),
                            0.72f to Color.Black.copy(alpha = 1f - tK * 0.18f),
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
                val bh = minOf(botPx, h * 0.38f)
                val startY = (h - bh).coerceAtLeast(0f)
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black,
                            0.28f to Color.Black.copy(alpha = 1f - bK * 0.18f),
                            0.68f to Color.Black.copy(alpha = 1f - bK * 0.64f),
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
 * Reusable dynamic horizontal scroll-edge glass fade mask + subtle prism edge sheen.
 * Applied to ALL horizontalScroll rows (template strips, color swatches, breadcrumbs,
 * category chips, Notes page tabs & toolbar) so nothing EVER gets cut sharply left or right.
 */
fun Modifier.opticalHorizontalScrollEdges(
    scrollState: ScrollState,
    edgeFadeDp: Dp = 26.dp,
    tintEdges: Boolean = true
): Modifier = composed {
    val palette = LocalGlassPalette.current
    val density = LocalDensity.current
    val fadePx = with(density) { edgeFadeDp.toPx() }.coerceAtLeast(1f)
    val lensK = if (palette.lensEnabled) palette.lensBendStrength.coerceIn(0f, 1f) else 0f
    val dispK = if (palette.lensEnabled) palette.chromaticDispersion.coerceIn(0f, 1f) else 0f
    val effFadePx = (fadePx * (0.80f + lensK * 0.55f)).coerceAtLeast(12f)

    this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val w = size.width
            val h = size.height
            if (w <= 4f || h <= 2f) return@drawWithContent

            val leftK = (scrollState.value.toFloat() / effFadePx).coerceIn(0f, 1f)
            val rightRemaining = (scrollState.maxValue - scrollState.value).coerceAtLeast(0)
            val rightK = (rightRemaining.toFloat() / effFadePx).coerceIn(0f, 1f)
            val edgeW = minOf(effFadePx, w * 0.30f)

            if (leftK > 0.01f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black.copy(alpha = 1f - leftK * 0.96f),
                            0.38f to Color.Black.copy(alpha = 1f - leftK * 0.56f),
                            0.78f to Color.Black.copy(alpha = 1f - leftK * 0.14f),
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
                            0.22f to Color.Black.copy(alpha = 1f - rightK * 0.14f),
                            0.62f to Color.Black.copy(alpha = 1f - rightK * 0.56f),
                            1f to Color.Black.copy(alpha = 1f - rightK * 0.96f)
                        ),
                        startX = rx,
                        endX = w
                    ),
                    topLeft = Offset(rx, 0f),
                    size = Size(edgeW, h),
                    blendMode = BlendMode.DstIn
                )
            }

            // Subtle curved optical prism shimmer along active scrolled edges (synced to section bar)
            if (tintEdges && (lensK > 0.05f || dispK > 0.05f)) {
                val glowA = ((0.06f + lensK * 0.08f + dispK * 0.07f) * (0.5f + palette.borderGlow.coerceIn(0f, 1.5f) * 0.3f))
                    .coerceIn(0f, 0.22f)
                if (leftK > 0.05f) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                palette.accentBright.copy(alpha = glowA * leftK),
                                Color.Transparent
                            ),
                            startX = 0f,
                            endX = edgeW * 0.48f
                        ),
                        topLeft = Offset.Zero,
                        size = Size(edgeW * 0.48f, h)
                    )
                }
                if (rightK > 0.05f) {
                    val gx = (w - edgeW * 0.48f).coerceAtLeast(0f)
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                palette.accentBright.copy(alpha = glowA * rightK)
                            ),
                            startX = gx,
                            endX = w
                        ),
                        topLeft = Offset(gx, 0f),
                        size = Size(edgeW * 0.48f, h)
                    )
                }
            }
        }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun buildEdgeWarpEffect(
    shader: RuntimeShader,
    widthPx: Float,
    heightPx: Float,
    strength: Float,
    isBottom: Boolean,
    blurPx: Float,
    bendPx: Float,
    dispPx: Float,
    frostAlpha: Float,
    tint: Color
): RenderEffect? = runCatching {
    shader.apply {
        setFloatUniform("uSize", widthPx.coerceAtLeast(2f), heightPx.coerceAtLeast(2f))
        setFloatUniform("uTopFade", strength.coerceIn(0f, 1f))
        setFloatUniform("uIsBottom", if (isBottom) 1f else 0f)
        setFloatUniform("uBendPx", bendPx.coerceIn(0f, 26f))
        setFloatUniform("uDispPx", dispPx.coerceIn(0f, 8f))
        setFloatUniform("uFrostAlpha", frostAlpha.coerceIn(0f, 0.72f))
        setFloatUniform("uTint", tint.red, tint.green, tint.blue, tint.alpha)
    }
    val warp = RenderEffect.createRuntimeShaderEffect(shader, "content")
    if (blurPx > 1f) {
        RenderEffect.createChainEffect(warp, RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP))
    } else warp
}.getOrNull()

/**
 * Full-screen/container scroll region wrapper with:
 *  - Dynamic DstIn optical top & bottom alpha dissolve (ZERO razor-sharp cuts!)
 *  - Real AGSL curved refraction edge veil under the pinned sticky header & above the bottom bar
 *    (automatically follows the user's Section Bar lens, bend, prism & frost settings!)
 *  - Sibling GraphicsLayer capture (ZERO cyclic recursion!)
 */
@Composable
fun OpticalScrollViewport(
    modifier: Modifier = Modifier,
    topStrength: Float = 1f,
    bottomStrength: Float = 1f,
    topFadeDp: Dp = 30.dp,
    bottomFadeDp: Dp = 94.dp,
    topEdgeHeight: Dp = 28.dp,
    showBottomVeil: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val density = LocalDensity.current
    val layer = rememberGraphicsLayer()
    val useShader = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && palette.lensEnabled &&
        (topStrength > 0.02f || (showBottomVeil && bottomStrength > 0.02f))
    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(EDGE_WARP_AGSL) }.getOrNull()
        } else null
    }
    val topVeilH = (topEdgeHeight * (0.85f + palette.glassThickness * 0.45f)).coerceIn(18.dp, 46.dp)
    val blurEdgePx = with(density) { (palette.blurRadiusDp * 0.36f).coerceIn(0f, 14f).dp.toPx() }
    val bendEdgePx = (palette.lensBendStrength * (6f + palette.glassThickness * 14f)).coerceIn(0f, 22f)
    val dispEdgePx = (palette.chromaticDispersion * 4.5f).coerceIn(0f, 6f)
    val frostEdgeAlpha = (palette.barOpacity * 0.34f).coerceIn(0.06f, 0.42f)

    Box(modifier = modifier) {
        // 1. Primary scrolling content with silky Offscreen DstIn edge fade
        Box(
            modifier = Modifier
                .fillMaxSize()
                .opticalVerticalEdges(
                    topFadeDp = topFadeDp,
                    bottomFadeDp = bottomFadeDp,
                    topStrength = topStrength,
                    bottomStrength = bottomStrength
                )
                .then(
                    if (useShader) {
                        Modifier.drawWithContent {
                            layer.record { this@drawWithContent.drawContent() }
                            drawLayer(layer)
                        }
                    } else Modifier
                ),
            content = content
        )

        // 2. Curved refracting glass veil sitting right beneath the pinned sticky header
        if (useShader && shader != null && topStrength > 0.03f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topVeilH)
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        val w = size.width
                        val h = size.height
                        if (w < 2f || h < 2f) return@graphicsLayer
                        clip = true
                        renderEffect = buildEdgeWarpEffect(
                            shader = shader,
                            widthPx = w,
                            heightPx = h,
                            strength = topStrength * 0.72f,
                            isBottom = false,
                            blurPx = blurEdgePx,
                            bendPx = bendEdgePx,
                            dispPx = dispEdgePx,
                            frostAlpha = frostEdgeAlpha,
                            tint = palette.barTintBase
                        )?.let { it.asComposeRenderEffect() }
                    }
                    .drawBehind {
                        if (layer.size.width > 0 && layer.size.height > 0) {
                            drawLayer(layer)
                        }
                    }
            )
        }

        // 3. Soft accent-tinted top horizon sheen line while actively scrolled
        if (topStrength > 0.05f && palette.borderGlow > 0.08f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.TopCenter)
                    .drawBehind {
                        val a = ((0.14f + palette.borderGlow * 0.10f) * topStrength).coerceIn(0f, 0.34f)
                        drawRect(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    palette.borderHighlight.copy(alpha = a),
                                    palette.accentBright.copy(alpha = a * 0.75f),
                                    palette.borderHighlight.copy(alpha = a),
                                    Color.Transparent
                                )
                            )
                        )
                    }
            )
        }
    }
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

/** Smooth normalized 0..1 scroll progress for top edge fade on a ScrollState. */
fun ScrollState.topEdgeStrength(thresholdPx: Float = 64f): Float =
    (value.toFloat() / thresholdPx.coerceAtLeast(1f)).coerceIn(0f, 1f)

/** Smooth normalized 0..1 scroll progress for bottom edge fade on a ScrollState. */
fun ScrollState.bottomEdgeStrength(thresholdPx: Float = 64f): Float =
    ((maxValue - value).coerceAtLeast(0).toFloat() / thresholdPx.coerceAtLeast(1f)).coerceIn(0f, 1f)

/** Smooth normalized 0..1 scroll progress for top edge fade on a LazyListState. */
fun LazyListState.topEdgeStrength(thresholdPx: Float = 64f): Float =
    if (firstVisibleItemIndex > 0) 1f
    else (firstVisibleItemScrollOffset.toFloat() / thresholdPx.coerceAtLeast(1f)).coerceIn(0f, 1f)

/** Smooth normalized 0..1 scroll progress for bottom edge fade on a LazyListState. */
fun LazyListState.bottomEdgeStrength(): Float =
    if (!canScrollForward) 0f else 1f
