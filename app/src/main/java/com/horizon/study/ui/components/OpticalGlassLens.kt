package com.horizon.study.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Real AGSL optical thick-glass refraction shader (Android 13 / API 33+).
 * Refined in v1.7.0 for softer, seamlessly blended specular rims (zero harsh milky edges)
 * while preserving real light bending, convex magnification, and subtle prism dispersion.
 * All pow() inputs are clamped >= 0.0001 and all smoothstep() use edge0 < edge1 for GPU safety.
 */
private const val LIQUID_LENS_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float uCornerRadius;
uniform float uBezelWidth;
uniform float uBendPx;
uniform float uDispPx;
uniform float uMagnification;
uniform float uLightAngle;
uniform float uEdgeGlow;
uniform float4 uTintColor;
uniform float uDepth;

float sdRoundRect(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float2 roundRectNormal(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    float2 s = float2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
    if (q.x > 0.0 && q.y > 0.0) {
        float l = length(q);
        return l > 0.0001 ? (q / l) * s : float2(0.0, -1.0);
    } else if (q.x > q.y) {
        return float2(s.x, 0.0);
    }
    return float2(0.0, s.y);
}

half4 main(float2 coord) {
    float2 halfSize = max(uSize * 0.5, float2(1.0));
    float2 center = halfSize;
    float r = clamp(uCornerRadius, 1.0, min(halfSize.x, halfSize.y) - 0.5);
    float2 p = coord - center;
    float dist = sdRoundRect(p, halfSize, r);

    if (dist > 1.0) {
        return half4(0.0);
    }

    float bw = max(uBezelWidth, 2.0);
    float t = clamp(-dist / bw, 0.0, 1.0);
    // Smooth optical curve: bends strongly at rim, fades silkily into flat glass plateau
    float curve = pow(max(1.0 - t, 0.0001), 2.35);
    float2 dir = roundRectNormal(p, halfSize, r);

    // Optical refraction displacement + subtle convex lens zoom
    float2 magOffset = -p * (uMagnification - 1.0) * (0.28 + 0.72 * (1.0 - curve));
    float2 refrOffset = dir * (curve * uBendPx);
    float2 maxC = max(uSize - float2(1.0), float2(1.0));
    float2 sampleBase = clamp(coord + refrOffset + magOffset, float2(0.0), maxC);

    // Real chromatic prism dispersion along curved glass bezel
    float2 dispVec = dir * (curve * uDispPx);
    half4 cR = content.eval(clamp(sampleBase - dispVec, float2(0.0), maxC));
    half4 cG = content.eval(sampleBase);
    half4 cB = content.eval(clamp(sampleBase + dispVec, float2(0.0), maxC));
    half3 refracted = half3(cR.r, cG.g, cB.b);

    // Soft glass body shading (no harsh inner rectangle seam!)
    float2 lightDir = float2(cos(uLightAngle), sin(uLightAngle));
    float lit = dot(dir, lightDir);
    float innerShadow = (1.0 - smoothstep(0.0, 0.85, t)) * clamp(-lit, 0.0, 1.0) * (0.14 * uDepth);
    float topBevelFill = (1.0 - smoothstep(0.0, 0.85, t)) * clamp(lit, 0.0, 1.0) * (0.09 * uDepth);

    half3 body = mix(refracted, half3(uTintColor.rgb), half(uTintColor.a));
    body *= half(1.0 - innerShadow);
    body += half3(topBevelFill);

    // Smooth, restrained Fresnel rim light (refined so top edge never looks chalky white)
    float specRim = pow(max(clamp(lit, 0.0, 1.0), 0.0001), 2.8) * (1.0 - smoothstep(0.0, 0.45, t)) * (0.45 + 0.55 * curve) * uEdgeGlow;
    float razorEdge = (1.0 - smoothstep(0.0, 2.2, -dist)) * (0.28 + 0.72 * clamp(lit, 0.0, 1.0)) * uEdgeGlow;
    float bounceRim = pow(max(clamp(-lit, 0.0, 1.0), 0.0001), 2.4) * (1.0 - smoothstep(0.0, 0.30, t)) * 0.22 * uEdgeGlow;

    // Subtle prism glint along glass edge
    float prismBand = (1.0 - smoothstep(0.02, 0.22, abs(t - 0.14))) * clamp(uDispPx / 7.0, 0.0, 1.0) * 0.12;
    half3 prismTint = half3(0.45 * clamp(dir.x + 0.5, 0.0, 1.0), 0.88, 0.96 * clamp(-dir.x + 0.5, 0.0, 1.0)) * half(prismBand);

    body += half3(specRim * 0.34 + razorEdge * 0.22 + bounceRim * 0.18) + prismTint;

    float alpha = 1.0 - smoothstep(-0.7, 0.8, dist);
    return half4(clamp(body, half3(0.0), half3(1.0)) * half(alpha), half(alpha));
}
"""

/** Normalized unit light direction vector from angle in degrees (0° = right, 270° = top, 300° = top-left). */
fun lightVector(angleDeg: Float): Offset {
    val rad = angleDeg * (PI / 180.0)
    return Offset(cos(rad).toFloat(), sin(rad).toFloat())
}

/**
 * Draws a strictly EXTERIOR-ONLY soft rounded shadow using ClipOp.Difference!
 * Eliminates the ugly dark inner rectangle/square bleeding through translucent glass cards & buttons.
 */
fun DrawScope.drawOuterOnlyShadow(
    cornerRadiusPx: Float,
    elevationDp: Float,
    lightAngleDeg: Float,
    alphaStrength: Float = 1f
) {
    if (elevationDp <= 0.3f || alphaStrength <= 0.02f) return
    val l = lightVector(lightAngleDeg)
    val offX = (-l.x * (elevationDp * 0.24f)).coerceIn(-6f, 6f)
    val offY = (-l.y * (elevationDp * 0.36f)).coerceIn(-4f, 10f)

    val innerClip = Path().apply {
        addRoundRect(RoundRect(Rect(0f, 0f, size.width, size.height), CornerRadius(cornerRadiusPx, cornerRadiusPx)))
    }
    clipPath(innerClip, clipOp = ClipOp.Difference) {
        val steps = 4
        for (i in steps downTo 1) {
            val frac = i / steps.toFloat()
            val spread = elevationDp * density * frac * 0.55f
            val a = ((1f - frac * 0.72f) * 0.11f * alphaStrength).coerceIn(0f, 0.18f)
            drawRoundRect(
                color = Color.Black.copy(alpha = a),
                topLeft = Offset(offX - spread, offY - spread * 0.8f),
                size = Size(size.width + spread * 2f, size.height + spread * 1.85f),
                cornerRadius = CornerRadius(cornerRadiusPx + spread, cornerRadiusPx + spread)
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun buildOpticalLensRenderEffect(
    shader: RuntimeShader,
    widthPx: Float,
    heightPx: Float,
    cornerRadiusPx: Float,
    blurPx: Float,
    lensEnabled: Boolean,
    thickness: Float,
    bendStrength: Float,
    dispersion: Float,
    magnification: Float,
    lightAngleDeg: Float,
    edgeGlow: Float,
    depth: Float,
    tintColor: Color
): RenderEffect? = runCatching {
    val blurEffect = if (blurPx > 0.7f) {
        RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
    } else null

    if (!lensEnabled) return@runCatching blurEffect

    shader.apply {
        val safeW = if (widthPx.isFinite()) widthPx.coerceAtLeast(2f) else 2f
        val safeH = if (heightPx.isFinite()) heightPx.coerceAtLeast(2f) else 2f
        val safeCorner = if (cornerRadiusPx.isFinite()) cornerRadiusPx.coerceAtLeast(1f) else 1f
        val safeThick = if (thickness.isFinite()) thickness.coerceIn(0f, 1f) else 0.5f
        val safeBend = if (bendStrength.isFinite()) bendStrength.coerceIn(0f, 1f) else 0.4f
        val safeDisp = if (dispersion.isFinite()) dispersion.coerceIn(0f, 1f) else 0.2f
        val safeMag = if (magnification.isFinite()) magnification.coerceIn(0.95f, 1.25f) else 1.04f
        val safeAngle = if (lightAngleDeg.isFinite()) lightAngleDeg else 234f
        val safeGlow = if (edgeGlow.isFinite()) edgeGlow.coerceIn(0f, 1.5f) else 0.5f
        val safeDepth = if (depth.isFinite()) depth.coerceIn(0f, 1f) else 0.5f

        setFloatUniform("uSize", safeW, safeH)
        setFloatUniform("uCornerRadius", safeCorner)
        val minDim = minOf(safeW, safeH).coerceAtLeast(2f)
        val bezel = (minDim * (0.15f + safeThick * 0.44f)).coerceAtLeast(6f)
        setFloatUniform("uBezelWidth", bezel)
        val bendPx = (safeBend * (10f + safeThick * 28f) * (minDim / 150f).coerceIn(0.65f, 1.45f))
        setFloatUniform("uBendPx", bendPx)
        val dispPx = safeDisp * (3.0f + safeBend * 7.0f)
        setFloatUniform("uDispPx", dispPx)
        setFloatUniform("uMagnification", safeMag)
        setFloatUniform("uLightAngle", (safeAngle * PI / 180.0).toFloat())
        setFloatUniform("uEdgeGlow", safeGlow)
        setFloatUniform("uDepth", safeDepth)
        setFloatUniform("uTintColor", tintColor.red, tintColor.green, tintColor.blue, tintColor.alpha)
    }

    val lensEffect = RenderEffect.createRuntimeShaderEffect(shader, "content")
    if (blurEffect != null) {
        RenderEffect.createChainEffect(lensEffect, blurEffect)
    } else {
        lensEffect
    }
}.getOrNull()

/**
 * Draws a live refracted thick-glass backdrop lens slice from a sibling GraphicsLayer.
 * Safe across API 26–35 with zero double-rim seam artifacts.
 */
@Composable
fun OpticalBackdropSurface(
    backdropLayer: GraphicsLayer?,
    offsetInBackdrop: Offset,
    cornerRadiusPx: Float,
    blurPx: Float,
    lensEnabled: Boolean,
    thickness: Float,
    bendStrength: Float,
    dispersion: Float,
    magnification: Float,
    lightAngleDeg: Float,
    edgeGlow: Float,
    depth: Float,
    tintColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val shaderInstance = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_LENS_AGSL) }.getOrNull()
        } else null
    }

    Box(modifier = modifier) {
        if (backdropLayer != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val w = size.width
                        val h = size.height
                        if (!w.isFinite() || !h.isFinite() || w < 2f || h < 2f) return@graphicsLayer
                        clip = true
                        val safeBlur = if (blurPx.isFinite()) blurPx.coerceIn(0f, 60f) else 0f
                        renderEffect = when {
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shaderInstance != null -> {
                                buildOpticalLensRenderEffect(
                                    shader = shaderInstance,
                                    widthPx = w,
                                    heightPx = h,
                                    cornerRadiusPx = cornerRadiusPx,
                                    blurPx = safeBlur,
                                    lensEnabled = lensEnabled,
                                    thickness = thickness,
                                    bendStrength = bendStrength,
                                    dispersion = dispersion,
                                    magnification = magnification,
                                    lightAngleDeg = lightAngleDeg,
                                    edgeGlow = edgeGlow,
                                    depth = depth,
                                    tintColor = tintColor
                                )?.asComposeRenderEffect()
                            }

                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && safeBlur > 0.7f -> {
                                runCatching {
                                    RenderEffect.createBlurEffect(safeBlur, safeBlur, Shader.TileMode.CLAMP)
                                        .asComposeRenderEffect()
                                }.getOrNull()
                            }

                            else -> null
                        }
                    }
                    .drawBehind {
                        val bw = backdropLayer.size.width
                        val bh = backdropLayer.size.height
                        val ox = if (offsetInBackdrop.x.isFinite()) offsetInBackdrop.x else 0f
                        val oy = if (offsetInBackdrop.y.isFinite()) offsetInBackdrop.y else 0f
                        if (bw > 0 && bh > 0) {
                            translate(left = -ox, top = -oy) {
                                drawLayer(backdropLayer)
                            }
                        } else {
                            drawRect(tintColor)
                        }
                    }
            )
        }

        // Only draw hairline bevel fallback when AGSL shader isn't already painting the rim (zero double seam!)
        if (backdropLayer == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !lensEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawSoftGlassRim(
                    cornerRadius = cornerRadiusPx,
                    lightAngleDeg = lightAngleDeg,
                    depth = depth,
                    edgeGlow = edgeGlow,
                    dispersion = dispersion,
                    isDark = isDark
                )
            }
        }
    }
}

/**
 * Seamless soft optical glass rim highlight + subtle inner sheen gradient.
 * ZERO thick flat inset Stroke (fixes the dark inner square visible inside translucent cards!).
 */
fun DrawScope.drawSoftGlassRim(
    cornerRadius: Float,
    lightAngleDeg: Float,
    depth: Float,
    edgeGlow: Float,
    dispersion: Float,
    isDark: Boolean
) {
    val l = lightVector(lightAngleDeg)
    val start = Offset(
        size.width * (0.5f + l.x * 0.68f),
        size.height * (0.5f + l.y * 0.68f)
    )
    val end = Offset(
        size.width * (0.5f - l.x * 0.68f),
        size.height * (0.5f - l.y * 0.68f)
    )
    val cr = CornerRadius(cornerRadius, cornerRadius)
    val glowK = edgeGlow.coerceIn(0f, 1.5f)
    val dK = depth.coerceIn(0f, 1f)

    // 1. Seamless full-surface directional optical light gradient (soft blend, NO inner box!)
    drawRoundRect(
        brush = Brush.linearGradient(
            0f to Color.White.copy(alpha = ((if (isDark) 0.08f else 0.42f) * (0.35f + dK * 0.65f)).coerceIn(0f, 0.55f)),
            0.42f to Color.Transparent,
            1f to Color.Black.copy(alpha = ((if (isDark) 0.12f else 0.03f) * dK).coerceIn(0f, 0.18f)),
            start = start,
            end = end
        ),
        cornerRadius = cr
    )

    // 2. Hairline subtle prism edge glint (only when dispersion > 0)
    if (dispersion > 0.04f && glowK > 0.08f) {
        val da = (dispersion * 0.16f * glowK).coerceIn(0f, 0.22f)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF67E8F9).copy(alpha = da),
                    Color.Transparent,
                    Color(0xFFA7F3D0).copy(alpha = da * 0.75f)
                ),
                start = start,
                end = end
            ),
            topLeft = Offset(1.2f, 1.2f),
            size = Size((size.width - 2.4f).coerceAtLeast(1f), (size.height - 2.4f).coerceAtLeast(1f)),
            cornerRadius = cr,
            style = Stroke(width = 1.1f)
        )
    }

    // 3. Single razor-soft outer specular rim (no thick inset band!)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = ((if (isDark) 0.30f else 0.85f) * (0.35f + glowK * 0.50f)).coerceIn(0f, 0.90f)),
                Color.Transparent,
                Color.White.copy(alpha = (0.10f * glowK).coerceIn(0f, 0.20f))
            ),
            start = start,
            end = end
        ),
        topLeft = Offset(0.5f, 0.5f),
        size = Size((size.width - 1f).coerceAtLeast(1f), (size.height - 1f).coerceAtLeast(1f)),
        cornerRadius = cr,
        style = Stroke(width = 1.0f)
    )
}
