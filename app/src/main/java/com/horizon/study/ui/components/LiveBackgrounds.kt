package com.horizon.study.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import com.horizon.study.data.LiveBgStyle
import com.horizon.study.ui.theme.LocalGlassPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Four ultra-soft, executive-grade live animated backgrounds crafted specifically to shine
 * through TOPR's optical thick-glass cards and AGSL refracting bottom section bar!
 * All colors automatically adapt to the user's custom Accent & Background gradient.
 */
@Composable
fun LiveAnimatedBackground(
    style: LiveBgStyle,
    intensity: Float,
    speed: Float,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val k = intensity.coerceIn(0f, 1f)
    if (k <= 0.01f) return

    val cycleMs = (22_000f / speed.coerceIn(0.2f, 2.0f)).toInt().coerceIn(8_000, 90_000)
    val transition = rememberInfiniteTransition(label = "topr_live_bg")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = cycleMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_phase"
    )

    val c1 = palette.accent
    val c2 = if (palette.isDark) lerp(palette.accentBright, Color(0xFF4FD1C5), 0.35f)
    else lerp(palette.accent, Color(0xFF34D399), 0.45f)
    val c3 = if (palette.isDark) Color(0xFFC3CFCA) else Color(0xFF7FA396)

    // Precomputed stable bokeh seeds
    val particles = remember {
        List(16) { i ->
            val fx = ((i * 37 + 13) % 100) / 100f
            val fy = ((i * 61 + 29) % 100) / 100f
            val r = 0.03f + ((i * 19) % 10) / 100f
            val sp = 0.5f + ((i * 13) % 7) * 0.14f
            BokehSeed(fx, fy, r, sp, i % 3)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 2f || h <= 2f) return@Canvas
        val alphaScale = if (palette.isDark) k else k * 0.68f

        when (style) {
            LiveBgStyle.AURORA -> {
                // Soft flowing northern aurora ribbons sweeping diagonally behind the glass
                for (band in 0..2) {
                    val shift = phase + band * 2.1f
                    val yBase = h * (0.26f + band * 0.27f)
                    val cx = w * (0.5f + 0.34f * sin(shift * 0.7f + band))
                    val cy = yBase + h * 0.09f * cos(shift * 0.8f)
                    val col = when (band) {
                        0 -> c1
                        1 -> c2
                        else -> c3
                    }
                    val radius = (maxOf(w, h) * (0.52f + band * 0.08f)).coerceAtLeast(10f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0f to col.copy(alpha = (0.30f - band * 0.06f) * alphaScale),
                                0.45f to col.copy(alpha = (0.12f - band * 0.02f) * alphaScale),
                                1f to Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = radius
                        ),
                        radius = radius,
                        center = Offset(cx, cy)
                    )
                }
            }

            LiveBgStyle.MESH -> {
                // Apple-style 4-corner breathing fluid mesh pools
                val pts = listOf(
                    Triple(
                        Offset(w * (0.18f + 0.16f * sin(phase)), h * (0.16f + 0.12f * cos(phase))),
                        c1,
                        (maxOf(w, h) * 0.62f).coerceAtLeast(10f)
                    ),
                    Triple(
                        Offset(w * (0.85f + 0.14f * cos(phase + 1.4f)), h * (0.28f + 0.15f * sin(phase + 0.9f))),
                        c2,
                        (maxOf(w, h) * 0.54f).coerceAtLeast(10f)
                    ),
                    Triple(
                        Offset(w * (0.24f + 0.18f * cos(phase + 2.8f)), h * (0.78f + 0.10f * sin(phase + 2.1f))),
                        c2,
                        (maxOf(w, h) * 0.58f).coerceAtLeast(10f)
                    ),
                    Triple(
                        Offset(w * (0.80f + 0.14f * sin(phase + 4.1f)), h * (0.82f + 0.10f * cos(phase + 3.6f))),
                        c3,
                        (maxOf(w, h) * 0.50f).coerceAtLeast(10f)
                    )
                )
                pts.forEachIndexed { idx, (center, col, rad) ->
                    val a = (if (idx == 3) 0.18f else 0.28f) * alphaScale
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(col.copy(alpha = a), col.copy(alpha = a * 0.35f), Color.Transparent),
                            center = center,
                            radius = rad
                        ),
                        radius = rad,
                        center = center
                    )
                }
            }

            LiveBgStyle.WAVES -> {
                // Soft silk light curtains gently rippling across the screen (great for lens bending!)
                for (waveIdx in 0..2) {
                    val baseY = h * (0.34f + waveIdx * 0.24f)
                    val amp = h * (0.045f + waveIdx * 0.014f)
                    val path = Path().apply {
                        moveTo(0f, baseY)
                        val steps = 28
                        for (s in 0..steps) {
                            val x = (s.toFloat() / steps) * w
                            val normX = (s.toFloat() / steps) * 2f * PI.toFloat()
                            val y = baseY + sin(normX + phase + waveIdx * 1.6f) * amp +
                                cos(normX * 1.5f - phase * 0.6f) * (amp * 0.45f)
                            lineTo(x, y)
                        }
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    val col = when (waveIdx) {
                        0 -> c1
                        1 -> c2
                        else -> c3
                    }
                    val aTop = (if (waveIdx == 2) 0.13f else 0.20f) * alphaScale
                    drawPath(
                        path = path,
                        brush = Brush.verticalGradient(
                            colors = listOf(col.copy(alpha = aTop), Color.Transparent),
                            startY = baseY - amp,
                            endY = baseY + h * 0.34f
                        )
                    )
                }
            }

            LiveBgStyle.BOKEH -> {
                // Calm minimalist soft-focus depth spheres drifting upward silently
                particles.forEachIndexed { idx, p ->
                    val driftY = (p.y - ((phase / (2f * PI.toFloat())) * p.speed))
                    val wrappedY = ((driftY % 1f) + 1f) % 1f
                    val swayX = p.x + 0.04f * sin(phase + idx * 1.3f)
                    val cx = swayX * w
                    val cy = wrappedY * h
                    val r = (p.radiusFraction * w).coerceAtLeast(6f)
                    val col = when (p.colorSlot) {
                        0 -> c1
                        1 -> c2
                        else -> c3
                    }
                    val a = (0.20f - (p.radiusFraction * 0.45f)).coerceIn(0.06f, 0.22f) * alphaScale
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0f to col.copy(alpha = a),
                                0.55f to col.copy(alpha = a * 0.38f),
                                1f to Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = r
                        ),
                        radius = r,
                        center = Offset(cx, cy)
                    )
                }
            }

            LiveBgStyle.SILK -> {
                // Diagonal sweeping luminous silk curtains designed to shimmer under optical refraction
                for (i in 0..3) {
                    val t = phase + i * 1.55f
                    val xCenter = w * (0.20f + 0.60f * ((i / 3f) + 0.18f * sin(t * 0.8f)))
                    val ribbonW = (w * (0.28f + 0.06f * cos(t))).coerceAtLeast(24f)
                    val col = when (i % 3) {
                        0 -> c1
                        1 -> c2
                        else -> c3
                    }
                    val path = Path().apply {
                        moveTo(xCenter - ribbonW * 0.6f, -h * 0.1f)
                        cubicTo(
                            xCenter - ribbonW * 0.2f + w * 0.12f * sin(t), h * 0.33f,
                            xCenter + ribbonW * 0.2f - w * 0.10f * cos(t), h * 0.66f,
                            xCenter - ribbonW * 0.1f, h * 1.1f
                        )
                        lineTo(xCenter + ribbonW * 0.7f, h * 1.1f)
                        cubicTo(
                            xCenter + ribbonW * 0.9f - w * 0.10f * cos(t), h * 0.66f,
                            xCenter + ribbonW * 0.5f + w * 0.12f * sin(t), h * 0.33f,
                            xCenter + ribbonW * 0.25f, -h * 0.1f
                        )
                        close()
                    }
                    drawPath(
                        path = path,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                col.copy(alpha = (0.20f - i * 0.025f) * alphaScale),
                                col.copy(alpha = (0.10f) * alphaScale),
                                Color.Transparent
                            )
                        )
                    )
                }
            }
        }
    }
}

private data class BokehSeed(
    val x: Float,
    val y: Float,
    val radiusFraction: Float,
    val speed: Float,
    val colorSlot: Int
)
