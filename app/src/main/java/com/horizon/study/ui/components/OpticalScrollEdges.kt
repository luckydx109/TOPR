package com.horizon.study.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.horizon.study.ui.theme.LocalFx
import kotlin.math.abs

/**
 * Single-pass AGSL liquid-glass scroll edge shader (Android 13 / API 33+).
 *
 * Completely DISCONNECTED from the bottom Section Bar settings — driven exclusively by the
 * user's dedicated "Scroll & Slide Liquid Glass" controls in Appearance Studio (`scrollEdge*`):
 *  - ZERO tinted fog / grey stain / beige smear
 *  - ZERO horizontal border/sheen line mark
 *  - Supports smooth Inward (Andar, -1..0) and Outward (Bahar, 0..+1) bending, Intensity,
 *    Morph/Arch, Soft Blur, Bend Amount, Edge Size/Reach, Depth Roll, and Alpha Fade.
 */
private const val LIQUID_SCROLL_WARP_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float uTopPx;
uniform float uBotPx;
uniform float uTopActive;
uniform float uBotActive;
uniform float uDirection; // -1 = Inward (Andar), +1 = Outward (Bahar)
uniform float uBend;      // 0..1
uniform float uMorph;     // 0..1
uniform float uDepth;     // 0..1
uniform float uBlurPx;    // 0..14
uniform float uFade;      // 0..1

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

    // Symmetrical Inward (Andar, dir < 0 -> pinch > 1) or Outward (Bahar, dir > 0 -> pinch < 1)
    float pinchScale = clamp(1.0 - uDirection * uBend * curve * 0.44, 0.58, 1.50);
    float sampleX = cx + (coord.x - cx) * pinchScale;

    // Symmetrical liquid morph arch + vertical depth foreshortening
    float arch = dome * 0.36 + 0.12 * cos(nx * 3.14159265);
    float sampleY = coord.y + dir * curve * lipPx * (uDepth * 0.62 + uMorph * arch);

    // Pure premultiplied-alpha optical softening (NO tint -> ZERO dirty stain!)
    float softPx = curve * uBlurPx;
    half4 blended;
    if (softPx <= 0.15) {
        blended = sampleLiquid(float2(sampleX, sampleY), uSize);
    } else {
        half4 c0 = sampleLiquid(float2(sampleX, sampleY), uSize);
        half4 c1 = sampleLiquid(float2(sampleX, sampleY - softPx), uSize);
        half4 c2 = sampleLiquid(float2(sampleX, sampleY + softPx), uSize);
        half4 c3 = sampleLiquid(float2(sampleX - softPx * 0.62, sampleY), uSize);
        half4 c4 = sampleLiquid(float2(sampleX + softPx * 0.62, sampleY), uSize);
        blended = c0 * half(0.36) + (c1 + c2) * half(0.20) + (c3 + c4) * half(0.12);
    }

    // Pure alpha melt controlled by user's Alpha Fade slider (strictly ascending smoothstep)
    float fStart = clamp(0.88 - uFade * 0.74, 0.08, 0.84);
    float fEnd = clamp(0.99 - (1.0 - uFade) * 0.04, fStart + 0.08, 1.0);
    float fadeK = smoothstep(0.0, 0.18, uFade);
    float fade = 1.0 - (smoothstep(fStart, fEnd, u) * fadeK);
    return blended * half(fade);
}
"""

/**
 * Single-pass AGSL horizontal liquid-glass scroll edge shader (API 33+).
 * Mirrors the user's dedicated "Scroll & Slide Liquid Glass" controls on horizontal strips.
 */
private const val HORIZONTAL_LIQUID_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float uEdgePx;
uniform float uLeftActive;
uniform float uRightActive;
uniform float uDirection; // -1 = Inward, +1 = Outward
uniform float uBend;
uniform float uMorph;
uniform float uDepth;
uniform float uBlurPx;
uniform float uFade;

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
    float ny = (coord.y - cy) / max(cy, 1.0);
    float dome = clamp(1.0 - ny * ny, 0.0, 1.0);

    float pinchY = clamp(1.0 - uDirection * uBend * curve * 0.34, 0.68, 1.38);
    float sampleY = cy + (coord.y - cy) * pinchY;
    float sampleX = coord.x + dir * curve * uEdgePx * (uDepth * 0.32 + uMorph * dome * 0.16);

    float softPx = curve * uBlurPx * 0.72;
    half4 blended;
    if (softPx <= 0.15) {
        blended = sampleH(float2(sampleX, sampleY), uSize);
    } else {
        half4 c0 = sampleH(float2(sampleX, sampleY), uSize);
        half4 c1 = sampleH(float2(sampleX - softPx, sampleY), uSize);
        half4 c2 = sampleH(float2(sampleX + softPx, sampleY), uSize);
        blended = c0 * half(0.52) + (c1 + c2) * half(0.24);
    }

    float fStart = clamp(0.88 - uFade * 0.74, 0.08, 0.84);
    float fEnd = clamp(0.99 - (1.0 - uFade) * 0.04, fStart + 0.08, 1.0);
    float fadeK = smoothstep(0.0, 0.18, uFade);
    float fade = 1.0 - (smoothstep(fStart, fEnd, u) * fadeK);
    return blended * half(fade);
}
"""

private fun Float.finiteOr(default: Float, min: Float, max: Float): Float =
    if (isFinite()) coerceIn(min, max) else default.coerceIn(min, max)

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun buildLiquidScrollEffect(
    shader: RuntimeShader,
    widthPx: Float,
    heightPx: Float,
    topPx: Float,
    botPx: Float,
    topActive: Float,
    botActive: Float,
    direction: Float,
    bend: Float,
    morph: Float,
    depth: Float,
    blurPx: Float,
    fade: Float
): RenderEffect? = runCatching {
    shader.apply {
        setFloatUniform("uSize", widthPx.finiteOr(2f, 2f, 16384f), heightPx.finiteOr(2f, 2f, 16384f))
        setFloatUniform("uTopPx", topPx.finiteOr(1f, 1f, 4096f))
        setFloatUniform("uBotPx", botPx.finiteOr(1f, 1f, 4096f))
        setFloatUniform("uTopActive", topActive.finiteOr(0f, 0f, 1f))
        setFloatUniform("uBotActive", botActive.finiteOr(0f, 0f, 1f))
        setFloatUniform("uDirection", direction.finiteOr(0f, -1f, 1f))
        setFloatUniform("uBend", bend.finiteOr(0f, 0f, 1f))
        setFloatUniform("uMorph", morph.finiteOr(0f, 0f, 1f))
        setFloatUniform("uDepth", depth.finiteOr(0f, 0f, 1f))
        setFloatUniform("uBlurPx", blurPx.finiteOr(0f, 0f, 14f))
        setFloatUniform("uFade", fade.finiteOr(0f, 0f, 1f))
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
    rightActive: Float,
    direction: Float,
    bend: Float,
    morph: Float,
    depth: Float,
    blurPx: Float,
    fade: Float
): RenderEffect? = runCatching {
    shader.apply {
        setFloatUniform("uSize", widthPx.finiteOr(2f, 2f, 16384f), heightPx.finiteOr(2f, 2f, 16384f))
        setFloatUniform("uEdgePx", edgePx.finiteOr(1f, 1f, 4096f))
        setFloatUniform("uLeftActive", leftActive.finiteOr(0f, 0f, 1f))
        setFloatUniform("uRightActive", rightActive.finiteOr(0f, 0f, 1f))
        setFloatUniform("uDirection", direction.finiteOr(0f, -1f, 1f))
        setFloatUniform("uBend", bend.finiteOr(0f, 0f, 1f))
        setFloatUniform("uMorph", morph.finiteOr(0f, 0f, 1f))
        setFloatUniform("uDepth", depth.finiteOr(0f, 0f, 1f))
        setFloatUniform("uBlurPx", blurPx.finiteOr(0f, 0f, 12f))
        setFloatUniform("uFade", fade.finiteOr(0f, 0f, 1f))
    }
    RenderEffect.createRuntimeShaderEffect(shader, "content")
}.getOrNull()

/**
 * Pure-alpha vertical edge dissolve (used for Android 8–12 fallback and compact modal sheets).
 * Reads only the independent `scrollEdge*` settings from `LocalFx`.
 */
fun Modifier.opticalVerticalEdges(
    topFadeDp: Dp = 36.dp,
    bottomFadeDp: Dp = 36.dp,
    topStrength: Float = 1f,
    bottomStrength: Float = 1f
): Modifier = composed {
    val fx = LocalFx.current
    if (!fx.scrollEdgeEnabled || fx.scrollEdgeIntensity <= 0.01f) return@composed this

    val density = LocalDensity.current
    val k = fx.scrollEdgeIntensity.coerceIn(0f, 1f)
    val fadeAmt = fx.scrollEdgeFade.coerceIn(0f, 1f) * k
    val sizeScale = (fx.scrollEdgeSizeDp.coerceIn(18f, 96f) / 48f)
    val topPx = with(density) { (topFadeDp * sizeScale).toPx() }.coerceAtLeast(1f)
    val botPx = with(density) { (bottomFadeDp * sizeScale).toPx() }.coerceAtLeast(1f)
    val tK = (topStrength.coerceIn(0f, 1f) * fadeAmt).coerceIn(0f, 1f)
    val bK = (bottomStrength.coerceIn(0f, 1f) * fadeAmt).coerceIn(0f, 1f)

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
 * Pure, stain-free horizontal liquid-glass scroll edges driven solely by `scrollEdge*` settings.
 * Zero coupling to the bottom Section Bar.
 */
fun Modifier.opticalHorizontalScrollEdges(
    scrollState: ScrollState,
    edgeFadeDp: Dp = 28.dp
): Modifier = composed {
    val fx = LocalFx.current
    if (!fx.scrollEdgeEnabled || !fx.scrollEdgeHorizontal || fx.scrollEdgeIntensity <= 0.01f) {
        return@composed this
    }

    val density = LocalDensity.current
    val k = fx.scrollEdgeIntensity.coerceIn(0f, 1f)
    val userEdgeDp = (edgeFadeDp * (fx.scrollEdgeSizeDp.coerceIn(18f, 96f) / 48f)).coerceIn(14.dp, 64.dp)
    val fadePx = with(density) { userEdgeDp.toPx() }.coerceAtLeast(12f)
    val leftK = (scrollState.value.toFloat() / fadePx).coerceIn(0f, 1f)
    val rightRemaining = (scrollState.maxValue - scrollState.value).coerceAtLeast(0)
    val rightK = (rightRemaining.toFloat() / fadePx).coerceIn(0f, 1f)

    if (leftK <= 0.01f && rightK <= 0.01f) return@composed this

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { runCatching { RuntimeShader(HORIZONTAL_LIQUID_AGSL) }.getOrNull() }
        if (shader != null) {
            val bendAmt = (fx.scrollEdgeBend * k).coerceIn(0f, 1f)
            val morphAmt = (fx.scrollEdgeMorph * k).coerceIn(0f, 1f)
            val depthAmt = (fx.scrollEdgeDepth * k).coerceIn(0f, 1f)
            val blurPx = (fx.scrollEdgeBlur * k * 11f).coerceIn(0f, 12f)
            val fadeAmt = (fx.scrollEdgeFade * (0.45f + k * 0.55f)).coerceIn(0f, 1f)
            val dir = fx.scrollEdgeDirection.coerceIn(-1f, 1f)

            return@composed this.graphicsLayer {
                val w = size.width
                val h = size.height
                if (w < 4f || h < 2f) return@graphicsLayer
                clip = true
                val edgeW = minOf(fadePx, w * 0.34f)
                renderEffect = buildHorizontalLiquidEffect(
                    shader = shader,
                    widthPx = w,
                    heightPx = h,
                    edgePx = edgeW,
                    leftActive = leftK,
                    rightActive = rightK,
                    direction = dir,
                    bend = bendAmt,
                    morph = morphAmt,
                    depth = depthAmt,
                    blurPx = blurPx,
                    fade = fadeAmt
                )?.asComposeRenderEffect()
            }
        }
    }

    // Pure untinted DstIn fallback for API < 33
    val effFade = (fx.scrollEdgeFade * k).coerceIn(0f, 1f)
    if (effFade <= 0.01f) return@composed this

    this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val w = size.width
            val h = size.height
            if (w <= 4f || h <= 2f) return@drawWithContent
            val edgeW = minOf(fadePx, w * 0.34f)
            val lA = leftK * effFade
            val rA = rightK * effFade

            if (lA > 0.01f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black.copy(alpha = 1f - lA),
                            0.38f to Color.Black.copy(alpha = 1f - lA * 0.62f),
                            0.78f to Color.Black.copy(alpha = 1f - lA * 0.16f),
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
            if (rA > 0.01f) {
                val rx = (w - edgeW).coerceAtLeast(0f)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black,
                            0.22f to Color.Black.copy(alpha = 1f - rA * 0.16f),
                            0.62f to Color.Black.copy(alpha = 1f - rA * 0.62f),
                            1f to Color.Black.copy(alpha = 1f - rA)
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
 * Seamless single-pass liquid-glass scroll viewport driven exclusively by `scrollEdge*` settings
 * in Appearance Studio (100% independent of bottom Section Bar settings).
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
    val fx = LocalFx.current
    if (!fx.scrollEdgeEnabled || fx.scrollEdgeIntensity <= 0.01f) {
        Box(modifier = modifier, content = content)
        return
    }

    val density = LocalDensity.current
    val k = fx.scrollEdgeIntensity.coerceIn(0f, 1f)
    val userLipDp = fx.scrollEdgeSizeDp.coerceIn(18f, 96f).dp
    val scaleFactor = (fx.scrollEdgeSizeDp.coerceIn(18f, 96f) / 48f)
    val effTopDp = if (topFadeDp == 48.dp) userLipDp else (topFadeDp * scaleFactor).coerceIn(18.dp, 96.dp)
    val effBotDp = (bottomFadeDp * scaleFactor.coerceIn(0.65f, 1.45f)).coerceIn(18.dp, 120.dp)
    val topPx = with(density) { effTopDp.toPx() }.coerceAtLeast(1f)
    val botPx = with(density) { effBotDp.toPx() }.coerceAtLeast(1f)
    val tK = topStrength.coerceIn(0f, 1f)
    val bK = bottomStrength.coerceIn(0f, 1f)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { runCatching { RuntimeShader(LIQUID_SCROLL_WARP_AGSL) }.getOrNull() }
        if (shader != null) {
            val active = tK > 0.004f || bK > 0.004f
            val bendAmt = (fx.scrollEdgeBend * k).coerceIn(0f, 1f)
            val morphAmt = (fx.scrollEdgeMorph * k).coerceIn(0f, 1f)
            val depthAmt = (fx.scrollEdgeDepth * k).coerceIn(0f, 1f)
            val blurPx = (fx.scrollEdgeBlur * k * 12f).coerceIn(0f, 14f)
            val fadeAmt = (fx.scrollEdgeFade * (0.45f + k * 0.55f)).coerceIn(0f, 1f)
            val dir = fx.scrollEdgeDirection.coerceIn(-1f, 1f)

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
                            topPx = minOf(topPx, h * 0.34f),
                            botPx = minOf(botPx, h * 0.30f),
                            topActive = tK,
                            botActive = bK,
                            direction = dir,
                            bend = bendAmt,
                            morph = morphAmt,
                            depth = depthAmt,
                            blurPx = blurPx,
                            fade = fadeAmt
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
            topFadeDp = effTopDp * 0.78f,
            bottomFadeDp = effBotDp * 0.78f,
            topStrength = tK,
            bottomStrength = bK
        ),
        content = content
    )
}

/**
 * Enforces a strict bottom scroll boundary aligned to the floating section bar so page content
 * dissolves cleanly above it and NEVER appears underneath or below the bar.
 */
fun Modifier.opticalBottomScrollBoundary(
    cutoffBottomDp: Dp,
    fadeBandDp: Dp = 46.dp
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

/**
 * Exact dynamic shape mask matching the floating bottom [GlassBottomBar]:
 *  - Everything above the bar's vertical midline flows freely downward.
 *  - Below the midline, content stays visible ONLY inside the bar's exact live rounded pill
 *    silhouette (`cornerScale`-synced!), so cards/text pass "aar-paar" behind the glass pill
 *    to refract and bend cleanly through the AGSL lens — while ZERO pixels ever appear below
 *    or outside the bar's bottom boundary!
 */
fun Modifier.opticalSectionBarShapeMask(
    navBarBottomDp: Dp,
    cornerScale: Float,
    sideMarginDp: Dp = 20.dp,
    barHeightDp: Dp = 66.dp,
    bottomMarginDp: Dp = 10.dp
): Modifier = composed {
    val density = LocalDensity.current
    val sidePx = with(density) { sideMarginDp.toPx() }.coerceAtLeast(0f)
    val barHPx = with(density) { barHeightDp.toPx() }.coerceAtLeast(4f)
    val bottomGapPx = with(density) { (navBarBottomDp + bottomMarginDp).toPx() }.coerceAtLeast(0f)
    val safeCornerScale = if (cornerScale.isFinite()) cornerScale.coerceIn(0.45f, 1.45f) else 1f
    val rawRadiusDp = (32f * safeCornerScale).dp
    val rawRadiusPx = with(density) { rawRadiusDp.toPx() }.coerceAtLeast(0f)

    this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val w = size.width
            val h = size.height
            if (w <= 2f || h <= 2f) return@drawWithContent

            val pillBottom = (h - bottomGapPx).coerceIn(0f, h)
            val pillTop = (pillBottom - barHPx).coerceAtLeast(0f)
            val pillMidY = (pillTop + pillBottom) * 0.5f
            val effectiveR = minOf(rawRadiusPx, (pillBottom - pillTop) * 0.5f).coerceAtLeast(0f)

            val keepPath = Path().apply {
                // Upper screen flows cleanly down into the pill's top half
                addRect(Rect(0f, 0f, w, pillMidY))
                // Exact live pill-bottom silhouette (0.5px inset prevents anti-aliased edge bleed)
                addRoundRect(
                    RoundRect(
                        left = sidePx + 0.5f,
                        top = pillTop,
                        right = (w - sidePx - 0.5f).coerceAtLeast(sidePx + 2f),
                        bottom = (pillBottom - 0.5f).coerceAtLeast(pillTop + 2f),
                        cornerRadius = CornerRadius(effectiveR, effectiveR)
                    )
                )
            }
            clipPath(keepPath, clipOp = ClipOp.Difference) {
                drawRect(
                    color = Color.Transparent,
                    topLeft = Offset.Zero,
                    size = Size(w, h),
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
