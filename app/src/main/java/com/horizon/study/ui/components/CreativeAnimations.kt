package com.horizon.study.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.horizon.study.data.TabTransitionStyle
import com.horizon.study.ui.theme.HorizonMotion
import com.horizon.study.ui.theme.LocalFx
import com.horizon.study.ui.theme.LocalGlassPalette
import com.horizon.study.ui.theme.LocalMotionConfig
import com.horizon.study.ui.theme.MotionConfig
import com.horizon.study.ui.theme.ToprFontFamily
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Creative per-destination navigation choreography.
 * Every main tab and overlay sheet opens with its own distinct optical feel
 * instead of a generic crossfade. Respects MotionStyle and UI Animation Speed.
 */
fun toprDestinationTransition(
    style: TabTransitionStyle,
    initialId: Int,
    targetId: Int,
    motion: MotionConfig
): ContentTransform {
    val durIn = motion.scaledMs(320, 90)
    val durOut = motion.scaledMs(210, 60)

    // Overlay screens (99=DailyReview, 100=NotesStudio, 101=AppearanceStudio)
    if (targetId == 101) {
        // Appearance Studio: Iris lens bloom from top-center
        return (scaleIn(tween(motion.scaledMs(360, 100), easing = HorizonMotion.WaterEase), initialScale = 0.88f, transformOrigin = TransformOrigin(0.5f, 0.14f)) +
            fadeIn(tween(motion.scaledMs(250, 70)))) togetherWith
            (scaleOut(tween(durOut), targetScale = 1.04f) + fadeOut(tween(motion.scaledMs(160, 50))))
    }
    if (initialId == 101) {
        return (scaleIn(tween(durIn, easing = HorizonMotion.WaterEase), initialScale = 1.03f) +
            fadeIn(tween(motion.scaledMs(220, 70)))) togetherWith
            (scaleOut(tween(motion.scaledMs(260, 80)), targetScale = 0.88f, transformOrigin = TransformOrigin(0.5f, 0.14f)) +
                fadeOut(tween(motion.scaledMs(180, 60))))
    }
    if (targetId == 100) {
        // Notes Studio: Crisp notebook page slide-unfold
        return (slideInHorizontally(tween(durIn, easing = HorizonMotion.CinematicEase)) { it / 2 } +
            scaleIn(tween(durIn, easing = HorizonMotion.WaterEase), initialScale = 0.94f) +
            fadeIn(tween(motion.scaledMs(220, 70)))) togetherWith
            (slideOutHorizontally(tween(durOut)) { -it / 6 } + fadeOut(tween(motion.scaledMs(160, 50))))
    }
    if (initialId == 100) {
        return (slideInHorizontally(tween(durIn, easing = HorizonMotion.WaterEase)) { -it / 6 } +
            fadeIn(tween(motion.scaledMs(220, 70)))) togetherWith
            (slideOutHorizontally(tween(motion.scaledMs(260, 80), easing = HorizonMotion.SmoothEase)) { it / 2 } +
                scaleOut(tween(motion.scaledMs(240, 80)), targetScale = 0.94f) +
                fadeOut(tween(motion.scaledMs(160, 50))))
    }
    if (targetId == 99) {
        // Daily Review: Calm upward evening journal rise
        return (slideInVertically(tween(motion.scaledMs(350, 90), easing = HorizonMotion.CinematicEase)) { it / 3 } +
            scaleIn(tween(motion.scaledMs(350, 90), easing = HorizonMotion.WaterEase), initialScale = 0.95f) +
            fadeIn(tween(motion.scaledMs(250, 70)))) togetherWith
            (scaleOut(tween(durOut), targetScale = 0.96f) + fadeOut(tween(motion.scaledMs(150, 50))))
    }
    if (initialId == 99) {
        return (scaleIn(tween(durIn, easing = HorizonMotion.WaterEase), initialScale = 0.96f) +
            fadeIn(tween(motion.scaledMs(220, 70)))) togetherWith
            (slideOutVertically(tween(motion.scaledMs(270, 80), easing = HorizonMotion.SmoothEase)) { it / 3 } +
                fadeOut(tween(motion.scaledMs(170, 50))))
    }

    val forward = targetId >= initialId
    val dir = if (forward) 1 else -1

    return when (style) {
        TabTransitionStyle.SLIDE -> {
            (slideInHorizontally(tween(durIn, easing = HorizonMotion.WaterEase)) { dir * it / 4 } +
                fadeIn(tween(motion.scaledMs(220, 60)))) togetherWith
                (slideOutHorizontally(tween(durOut, easing = HorizonMotion.SmoothEase)) { -dir * it / 5 } +
                    fadeOut(tween(motion.scaledMs(150, 50))))
        }

        TabTransitionStyle.MORPH -> {
            (scaleIn(tween(durIn, easing = HorizonMotion.OvershootEase), initialScale = 0.90f) +
                fadeIn(tween(motion.scaledMs(240, 70)))) togetherWith
                (scaleOut(tween(durOut), targetScale = 1.06f) +
                    fadeOut(tween(motion.scaledMs(140, 50))))
        }

        TabTransitionStyle.FOLD -> {
            (slideInHorizontally(tween(durIn, easing = HorizonMotion.CinematicEase)) { dir * it / 5 } +
                scaleIn(
                    tween(durIn, easing = HorizonMotion.WaterEase),
                    initialScale = 0.88f,
                    transformOrigin = TransformOrigin(if (forward) 0.15f else 0.85f, 0.5f)
                ) + fadeIn(tween(motion.scaledMs(240, 70)))) togetherWith
                (slideOutHorizontally(tween(durOut)) { -dir * it / 6 } +
                    scaleOut(
                        tween(durOut),
                        targetScale = 0.90f,
                        transformOrigin = TransformOrigin(if (forward) 0.85f else 0.15f, 0.5f)
                    ) + fadeOut(tween(motion.scaledMs(150, 50))))
        }

        // CREATIVE: Unique signature choreography per tab!
        TabTransitionStyle.CREATIVE -> when (targetId) {
            0 -> {
                // Dates: Aperture horizon lift + subtle zoom focus
                (scaleIn(tween(durIn, easing = HorizonMotion.OvershootEase), initialScale = 0.92f, transformOrigin = TransformOrigin(0.5f, 0.35f)) +
                    slideInVertically(tween(durIn, easing = HorizonMotion.WaterEase)) { -it / 14 } +
                    fadeIn(tween(motion.scaledMs(220, 70)))) togetherWith
                    (scaleOut(tween(durOut), targetScale = 1.03f) + fadeOut(tween(motion.scaledMs(140, 50))))
            }
            1 -> {
                // Tasks: Crisp card-deck deal slide + spring settle
                (slideInHorizontally(tween(durIn, easing = HorizonMotion.OvershootEase)) { dir * it / 3 } +
                    scaleIn(tween(durIn, easing = HorizonMotion.WaterEase), initialScale = 0.94f, transformOrigin = TransformOrigin(0.2f, 0.8f)) +
                    fadeIn(tween(motion.scaledMs(200, 60)))) togetherWith
                    (slideOutHorizontally(tween(durOut)) { -dir * it / 6 } + fadeOut(tween(motion.scaledMs(130, 50))))
            }
            2 -> {
                // Syllabus: Glass binder fan unfold from left spine
                (scaleIn(tween(durIn, easing = HorizonMotion.CinematicEase), initialScale = 0.88f, transformOrigin = TransformOrigin(0.08f, 0.45f)) +
                    slideInHorizontally(tween(durIn, easing = HorizonMotion.WaterEase)) { dir * it / 7 } +
                    fadeIn(tween(motion.scaledMs(230, 70)))) togetherWith
                    (scaleOut(tween(durOut), targetScale = 0.92f, transformOrigin = TransformOrigin(0.92f, 0.45f)) +
                        fadeOut(tween(motion.scaledMs(140, 50))))
            }
            3 -> {
                // Focus: Zen radial breathing bloom straight from center dial
                (scaleIn(tween(motion.scaledMs(370, 100), easing = HorizonMotion.OvershootEase), initialScale = 0.84f, transformOrigin = TransformOrigin(0.5f, 0.46f)) +
                    fadeIn(tween(motion.scaledMs(260, 70)))) togetherWith
                    (scaleOut(tween(durOut), targetScale = 0.92f, transformOrigin = TransformOrigin(0.5f, 0.46f)) +
                        fadeOut(tween(motion.scaledMs(150, 50))))
            }
            else -> {
                // Manage: Frosted control drawer gliding up from bottom bar
                (slideInVertically(tween(durIn, easing = HorizonMotion.CinematicEase)) { it / 5 } +
                    scaleIn(tween(durIn, easing = HorizonMotion.WaterEase), initialScale = 0.95f, transformOrigin = TransformOrigin(0.5f, 0.9f)) +
                    fadeIn(tween(motion.scaledMs(220, 60)))) togetherWith
                    (slideOutVertically(tween(durOut)) { it / 8 } + fadeOut(tween(motion.scaledMs(130, 50))))
            }
        }
    }
}

/**
 * Staggered spring entrance modifier for cards & list items.
 * Plays smoothly once per mount/key without interfering with scrolling.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    resetKey: Any = Unit
): Modifier = composed {
    val fx = LocalFx.current
    val motion = LocalMotionConfig.current
    if (!fx.staggerCards) return@composed this

    val clampedIdx = index.coerceIn(0, 8)
    val progress = remember(resetKey) { Animatable(0f) }

    LaunchedEffect(resetKey) {
        delay((clampedIdx * motion.scaledMs(36, 10)).toLong())
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = motion.springDamping.coerceIn(0.58f, 0.92f),
                stiffness = (motion.navStiffness * 1.15f).coerceIn(220f, 900f)
            )
        )
    }

    graphicsLayer {
        val p = progress.value.coerceIn(0f, 1.15f)
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * 28.dp.toPx()
        val s = 0.95f + p * 0.05f
        scaleX = s
        scaleY = s
    }
}

/**
 * Subtle diagonal caustic glass sheen sweep for hero glass surfaces.
 * Zero harsh shapes — pure soft feathered highlight ribbon.
 */
fun Modifier.glassSheenSweep(intensity: Float): Modifier = composed {
    val fx = LocalFx.current
    if (!fx.sheenSweepEnabled) return@composed this
    val k = intensity.coerceIn(0f, 1f)
    if (k <= 0.02f) return@composed this

    val transition = rememberInfiniteTransition(label = "glass_sheen_sweep")
    val progress by transition.animateFloat(
        initialValue = -0.55f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6_400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen_pos"
    )

    drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        if (w <= 2f || h <= 2f) return@drawWithContent
        val cx = w * progress
        val band = maxOf(w * 0.34f, 60f)
        drawRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0f to Color.Transparent,
                    0.46f to Color.White.copy(alpha = 0.09f * k),
                    0.50f to Color.White.copy(alpha = 0.16f * k),
                    0.54f to Color.White.copy(alpha = 0.09f * k),
                    1f to Color.Transparent
                ),
                start = Offset(cx - band, 0f),
                end = Offset(cx + band, h)
            )
        )
    }
}

/**
 * Per-character vertical odometer digit flip animation.
 * Only digits that actually change flip smoothly; respects `rollingDigits` preference.
 */
@Composable
fun RollingDigitText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    fontWeight: FontWeight = FontWeight.Bold,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    lineHeight: TextUnit = TextUnit.Unspecified,
    modifier: Modifier = Modifier
) {
    val fx = LocalFx.current
    val motion = LocalMotionConfig.current
    val style = TextStyle(
        fontFamily = ToprFontFamily,
        fontFeatureSettings = "tnum",
        fontSize = fontSize,
        fontWeight = fontWeight,
        color = color,
        letterSpacing = letterSpacing,
        lineHeight = lineHeight
    )

    if (!fx.rollingDigits) {
        Text(text = text, style = style, maxLines = 1, modifier = modifier)
        return
    }

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        text.forEachIndexed { idx, ch ->
            AnimatedContent(
                targetState = ch,
                transitionSpec = {
                    val isDigit = targetState.isDigit() && initialState.isDigit()
                    if (!isDigit) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                    } else {
                        val ms = motion.scaledMs(240, 80)
                        (slideInVertically(tween(ms, easing = HorizonMotion.WaterEase)) { it / 2 } +
                            fadeIn(tween(ms))) togetherWith
                            (slideOutVertically(tween(ms, easing = HorizonMotion.SmoothEase)) { -it / 2 } +
                                fadeOut(tween(motion.scaledMs(140, 50))))
                    }
                },
                label = "digit_$idx"
            ) { c ->
                Text(text = c.toString(), style = style, maxLines = 1)
            }
        }
    }
}

/**
 * Path-drawn checkmark with delicate 8-ray micro-spark burst and expanding halo ring
 * triggered solely when transitioning from unchecked -> checked.
 */
@Composable
fun AnimatedCheckBurst(
    checked: Boolean,
    checkColor: Color,
    burstColor: Color,
    modifier: Modifier = Modifier
) {
    val fx = LocalFx.current
    val drawProg = remember { Animatable(if (checked) 1f else 0f) }
    val burstProg = remember { Animatable(0f) }
    var wasChecked by remember { mutableStateOf(checked) }

    LaunchedEffect(checked) {
        if (checked) {
            if (!wasChecked && fx.tickBurstEnabled) {
                burstProg.snapTo(0f)
                drawProg.snapTo(0f)
                drawProg.animateTo(1f, tween(210, easing = HorizonMotion.WaterEase))
                burstProg.animateTo(1f, tween(420, easing = HorizonMotion.SmoothEase))
            } else {
                drawProg.animateTo(1f, tween(160))
            }
        } else {
            drawProg.animateTo(0f, tween(120))
            burstProg.snapTo(0f)
        }
        wasChecked = checked
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val cx = w * 0.5f
        val cy = h * 0.5f

        // Expanding sparkle burst ring + 8 micro rays
        val bp = burstProg.value
        if (bp > 0.01f && bp < 0.99f && fx.tickBurstEnabled) {
            val fade = (1f - bp).coerceIn(0f, 1f)
            val ringR = w * (0.48f + bp * 0.58f)
            drawCircle(
                color = burstColor.copy(alpha = fade * 0.45f),
                radius = ringR,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx() * fade)
            )
            repeat(8) { i ->
                val ang = (i * 45.0) * (PI / 180.0)
                val inner = w * (0.50f + bp * 0.22f)
                val outer = w * (0.62f + bp * 0.50f)
                drawLine(
                    color = burstColor.copy(alpha = fade * 0.78f),
                    start = Offset(cx + (cos(ang) * inner).toFloat(), cy + (sin(ang) * inner).toFloat()),
                    end = Offset(cx + (cos(ang) * outer).toFloat(), cy + (sin(ang) * outer).toFloat()),
                    strokeWidth = 2.dp.toPx() * fade,
                    cap = StrokeCap.Round
                )
            }
        }

        // Progressive checkmark stroke draw-in
        val p = drawProg.value.coerceIn(0f, 1f)
        if (p > 0.02f) {
            val p0 = Offset(w * 0.27f, h * 0.52f)
            val p1 = Offset(w * 0.43f, h * 0.68f)
            val p2 = Offset(w * 0.74f, h * 0.34f)
            val path = Path().apply {
                moveTo(p0.x, p0.y)
                if (p < 0.42f) {
                    val t = p / 0.42f
                    lineTo(p0.x + (p1.x - p0.x) * t, p0.y + (p1.y - p0.y) * t)
                } else {
                    lineTo(p1.x, p1.y)
                    val t = ((p - 0.42f) / 0.58f).coerceIn(0f, 1f)
                    lineTo(p1.x + (p2.x - p1.x) * t, p1.y + (p2.y - p1.y) * t)
                }
            }
            drawPath(
                path = path,
                color = checkColor,
                style = Stroke(
                    width = (w * 0.11f).coerceIn(1.8.dp.toPx(), 3.2.dp.toPx()),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

/**
 * Breathing dual concentric halo + orbiting luminous comet bead around Focus dial.
 */
@Composable
fun OrbitHaloRing(
    isRunning: Boolean,
    ringColor: Color,
    modifier: Modifier = Modifier
) {
    if (!isRunning || !LocalFx.current.ambientAnimsEnabled) return

    val transition = rememberInfiniteTransition(label = "focus_orbit")
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbit_pulse"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val minDim = minOf(size.width, size.height)
        if (minDim <= 4f) return@Canvas
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseR = minDim * 0.5f

        // Soft pulsing outer aura ring
        val auraR = (baseR + (4.dp.toPx() + pulse * 9.dp.toPx())).coerceAtLeast(2f)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.78f to Color.Transparent,
                    0.92f to ringColor.copy(alpha = 0.14f + pulse * 0.10f),
                    1f to Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = auraR
            ),
            radius = auraR,
            center = Offset(cx, cy)
        )

        // Orbiting glowing bead on the ring perimeter
        val rad = orbitAngle * (PI / 180.0)
        val beadR = baseR - 5.5.dp.toPx()
        val bx = cx + (cos(rad) * beadR).toFloat()
        val by = cy + (sin(rad) * beadR).toFloat()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.90f), ringColor.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(bx, by),
                radius = 12.dp.toPx()
            ),
            radius = 12.dp.toPx(),
            center = Offset(bx, by)
        )
        drawCircle(color = Color.White, radius = 3.dp.toPx(), center = Offset(bx, by))
    }
}

/**
 * Gently levitating 3D glass emblem with breathing ring for clean, living empty states.
 * Renders statically (zero infinite animation) when ambientAnimsEnabled is OFF to save battery.
 */
@Composable
fun EmptyStateOrb(
    icon: ImageVector,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val ambientOn = LocalFx.current.ambientAnimsEnabled
    val floatY: Float
    val halo: Float
    if (ambientOn) {
        val transition = rememberInfiniteTransition(label = "empty_orb")
        val fY by transition.animateFloat(
            initialValue = -3.5f,
            targetValue = 3.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "empty_float"
        )
        val hA by transition.animateFloat(
            initialValue = 0.12f,
            targetValue = 0.30f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "empty_halo"
        )
        floatY = fY
        halo = hA
    } else {
        floatY = 0f
        halo = 0.14f
    }

    Box(modifier = modifier.size(size + 26.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = minOf(this.size.width, this.size.height) * 0.5f
            if (r > 2f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.accent.copy(alpha = halo), Color.Transparent),
                        center = Offset(this.size.width / 2f, this.size.height / 2f),
                        radius = r
                    ),
                    radius = r
                )
            }
        }
        Glass3DIconBadge(
            icon = icon,
            size = size,
            cornerRadius = size * 0.32f,
            emphasized = true,
            modifier = Modifier.graphicsLayer { translationY = floatY.dp.toPx() }
        )
    }
}
