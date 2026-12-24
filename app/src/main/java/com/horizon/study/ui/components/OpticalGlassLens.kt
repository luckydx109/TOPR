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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Real AGSL optical thick-glass refraction shader (Android 13 / API 33+).
 * Warps and magnifies sibling backdrop pixels along a rounded-rect convex bezel,
 * adds real RGB chromatic dispersion fringes, directional Fresnel rim lighting,
 * opposite internal bounce light, and recessed edge depth (no fake circle glows).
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
    // Snell-inspired curved thick-glass slope: steepest near edge, smooth flat plateau inside
    float curve = pow(max(1.0 - t, 0.0001), 2.15);
    float2 dir = roundRectNormal(p, halfSize, r);

    // Optical refraction displacement + subtle convex lens zoom
    float2 magOffset = -p * (uMagnification - 1.0) * (0.28 + 0.72 * (1.0 - curve));
    float2 refrOffset = dir * (curve * uBendPx);
    float2 maxC = max(uSize - float2(1.0), float2(1.0));
    float2 sampleBase = clamp(coord + refrOffset + magOffset, float2(0.0), maxC);

    // Real chromatic prism dispersion only where bezel bends light
    float2 dispVec = dir * (curve * uDispPx);
    half4 cR = content.eval(clamp(sampleBase - dispVec, float2(0.0), maxC));
    half4 cG = content.eval(sampleBase);
    half4 cB = content.eval(clamp(sampleBase + dispVec, float2(0.0), maxC));
    half3 refracted = half3(cR.r, cG.g, cB.b);

    // Subtle glass thickness body darkening right inside the curved rim
    float2 lightDir = float2(cos(uLightAngle), sin(uLightAngle));
    float lit = dot(dir, lightDir);
    float innerShadow = (1.0 - smoothstep(0.14, 0.65, t)) * clamp(-lit, 0.0, 1.0) * (0.22 * uDepth);
    float topBevelFill = (1.0 - smoothstep(0.05, 0.70, t)) * clamp(lit, 0.0, 1.0) * (0.14 * uDepth);

    // Apply body tint smoothly (lower bar opacity = clearer dramatic lens bend!)
    half3 body = mix(refracted, half3(uTintColor.rgb), half(uTintColor.a));
    body *= half(1.0 - innerShadow);
    body += half3(topBevelFill);

    // Directional Fresnel specular edge light + opposite internal bounce reflection
    float specRim = pow(max(clamp(lit, 0.0, 1.0), 0.0001), 2.6) * (1.0 - smoothstep(0.0, 0.38, t)) * (0.50 + 0.50 * curve) * uEdgeGlow;
    float razorEdge = (1.0 - smoothstep(0.0, 2.4, -dist)) * (0.35 + 0.65 * clamp(lit, 0.0, 1.0)) * uEdgeGlow;
    float bounceRim = pow(max(clamp(-lit, 0.0, 1.0), 0.0001), 2.2) * (1.0 - smoothstep(0.0, 0.24, t)) * 0.34 * uEdgeGlow;

    // Micro chromatic edge glint along thick glass chamfer
    float prismBand = (1.0 - smoothstep(0.02, 0.18, abs(t - 0.12))) * clamp(uDispPx / 6.0, 0.0, 1.0) * 0.16;
    half3 prismTint = half3(0.42 * clamp(dir.x + 0.5, 0.0, 1.0), 0.90, 0.98 * clamp(-dir.x + 0.5, 0.0, 1.0)) * half(prismBand);

    body += half3(specRim * 0.62 + razorEdge * 0.38 + bounceRim * 0.28) + prismTint;

    // Anti-aliased outer edge mask
    float alpha = 1.0 - smoothstep(-0.7, 0.8, dist);
    return half4(clamp(body, half3(0.0), half3(1.0)) * half(alpha), half(alpha));
}
"""

/** Normalized unit light direction vector from angle in degrees (0° = right, 270° = top, 305° = top-left/top). */
fun lightVector(angleDeg: Float): Offset {
    val rad = angleDeg * (PI / 180.0)
    return Offset(cos(rad).toFloat(), sin(rad).toFloat())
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
        setFloatUniform("uSize", widthPx.coerceAtLeast(2f), heightPx.coerceAtLeast(2f))
        setFloatUniform("uCornerRadius", cornerRadiusPx.coerceAtLeast(1f))
        val minDim = minOf(widthPx, heightPx).coerceAtLeast(2f)
        val bezel = (minDim * (0.14f + thickness.coerceIn(0f, 1f) * 0.44f)).coerceAtLeast(6f)
        setFloatUniform("uBezelWidth", bezel)
        val bendPx = (bendStrength.coerceIn(0f, 1f) * (10f + thickness * 28f) * (minDim / 150f).coerceIn(0.65f, 1.45f))
        setFloatUniform("uBendPx", bendPx)
        val dispPx = dispersion.coerceIn(0f, 1f) * (3.5f + bendStrength * 8.0f)
        setFloatUniform("uDispPx", dispPx)
        setFloatUniform("uMagnification", magnification.coerceIn(0.95f, 1.20f))
        setFloatUniform("uLightAngle", (lightAngleDeg * PI / 180.0).toFloat())
        setFloatUniform("uEdgeGlow", edgeGlow.coerceIn(0f, 1.5f))
        setFloatUniform("uDepth", depth.coerceIn(0f, 1f))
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
 * Safe across all Android versions:
 *  - API 33+: Full AGSL optical refraction + chromatic prism + Fresnel bevel shader
 *  - API 31–32: Live hardware Gaussian blur + layered Fresnel specular rim fallback
 *  - API 26–30: Clean translucent tinted slab + directional optical bevel highlight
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

    val canUseBackdrop = backdropLayer != null

    Box(modifier = modifier) {
        if (backdropLayer != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val w = size.width
                        val h = size.height
                        if (w < 2f || h < 2f) return@graphicsLayer
                        clip = true
                        renderEffect = when {
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shaderInstance != null -> {
                                buildOpticalLensRenderEffect(
                                    shader = shaderInstance,
                                    widthPx = w,
                                    heightPx = h,
                                    cornerRadiusPx = cornerRadiusPx,
                                    blurPx = blurPx,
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

                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurPx > 0.7f -> {
                                runCatching {
                                    RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                                        .asComposeRenderEffect()
                                }.getOrNull()
                            }

                            else -> null
                        }
                    }
                    .drawBehind {
                        val bw = backdropLayer.size.width
                        val bh = backdropLayer.size.height
                        if (bw > 0 && bh > 0) {
                            translate(left = -offsetInBackdrop.x, top = -offsetInBackdrop.y) {
                                drawLayer(backdropLayer)
                            }
                        } else {
                            drawRect(tintColor)
                        }
                    }
            )
        }

        // Physical Fresnel optical bevel & fallback chromatic edge rim (adds crisp thickness on every API)
        if (!canUseBackdrop || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !lensEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawPhysicalGlassBevel(
                    cornerRadius = cornerRadiusPx,
                    lightAngleDeg = lightAngleDeg,
                    depth = depth,
                    edgeGlow = edgeGlow,
                    thickness = thickness,
                    dispersion = dispersion,
                    isDark = isDark
                )
            }
        }
    }
}

/**
 * Draws a physically lit thick-glass inner bevel, directional specular rim,
 * opposite internal bounce edge, and subtle chromatic prism line (zero fake circle halos).
 */
fun DrawScope.drawPhysicalGlassBevel(
    cornerRadius: Float,
    lightAngleDeg: Float,
    depth: Float,
    edgeGlow: Float,
    thickness: Float,
    dispersion: Float,
    isDark: Boolean
) {
    val l = lightVector(lightAngleDeg)
    val start = Offset(
        size.width * (0.5f + l.x * 0.65f),
        size.height * (0.5f + l.y * 0.65f)
    )
    val end = Offset(
        size.width * (0.5f - l.x * 0.65f),
        size.height * (0.5f - l.y * 0.65f)
    )

    val cr = CornerRadius(cornerRadius, cornerRadius)
    val bevelPx = (1.5f + thickness.coerceIn(0f, 1f) * 7f) * (0.45f + depth.coerceIn(0f, 1f) * 0.75f)
    val glowK = edgeGlow.coerceIn(0f, 1.5f)

    // 1. Thick curved chamfer band shading (lit edge bright, opposite edge recessed dark)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = ((if (isDark) 0.16f else 0.58f) * (0.4f + depth * 0.7f)).coerceIn(0f, 0.78f)),
                Color.Transparent,
                Color.Black.copy(alpha = ((if (isDark) 0.34f else 0.12f) * depth).coerceIn(0f, 0.45f))
            ),
            start = start,
            end = end
        ),
        topLeft = Offset(bevelPx * 0.5f, bevelPx * 0.5f),
        size = Size((size.width - bevelPx).coerceAtLeast(1f), (size.height - bevelPx).coerceAtLeast(1f)),
        cornerRadius = cr,
        style = Stroke(width = bevelPx)
    )

    // 2. Subtle chromatic glass edge dispersion (only when prism > 0)
    if (dispersion > 0.04f) {
        val dispAlpha = (dispersion * 0.24f * glowK).coerceIn(0f, 0.32f)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF67E8F9).copy(alpha = dispAlpha),
                    Color.Transparent,
                    Color(0xFFA7F3D0).copy(alpha = dispAlpha * 0.85f)
                ),
                start = start,
                end = end
            ),
            topLeft = Offset(2f, 2f),
            size = Size((size.width - 4f).coerceAtLeast(1f), (size.height - 4f).coerceAtLeast(1f)),
            cornerRadius = cr,
            style = Stroke(width = 1.6f)
        )
    }

    // 3. Sharp directional Fresnel specular rim + secondary opposite bounce light
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = ((if (isDark) 0.48f else 0.96f) * (0.35f + glowK * 0.55f)).coerceIn(0f, 1f)),
                Color.Transparent,
                Color.White.copy(alpha = (0.14f * glowK).coerceIn(0f, 0.28f))
            ),
            start = start,
            end = end
        ),
        topLeft = Offset(0.75f, 0.75f),
        size = Size((size.width - 1.5f).coerceAtLeast(1f), (size.height - 1.5f).coerceAtLeast(1f)),
        cornerRadius = cr,
        style = Stroke(width = 1.5f)
    )
}
