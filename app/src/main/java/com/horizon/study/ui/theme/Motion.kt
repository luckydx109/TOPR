package com.horizon.study.ui.theme

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import com.horizon.study.data.MotionStyle

@Immutable
data class MotionConfig(
    val style: MotionStyle = MotionStyle.WATERY_BOUNCE,
    val bounceStrength: Float = 0.65f,
    val speed: Float = 1f
) {
    private val clampedBounce: Float get() = bounceStrength.coerceIn(0f, 1f)
    private val safeSpeed: Float get() = speed.coerceIn(0.4f, 2.5f)

    /** Lower damping ratio = richer watery bounce (clamped safely so UI never jitters wildly). */
    val springDamping: Float
        get() = when (style) {
            MotionStyle.CRISP -> Spring.DampingRatioNoBouncy
            MotionStyle.FLUID -> 0.84f
            MotionStyle.WATERY_BOUNCE -> (0.74f - (clampedBounce * 0.25f)).coerceIn(0.48f, 0.78f)
            MotionStyle.CINEMATIC -> (0.68f - (clampedBounce * 0.16f)).coerceIn(0.50f, 0.74f)
        }

    val navStiffness: Float
        get() = safeSpeed * safeSpeed * when (style) {
            MotionStyle.CRISP -> 680f
            MotionStyle.FLUID -> 400f
            MotionStyle.WATERY_BOUNCE -> 350f - (clampedBounce * 75f)
            MotionStyle.CINEMATIC -> 230f - (clampedBounce * 45f)
        }

    val durationScale: Float get() = 1f / safeSpeed

    fun scaledMs(baseMs: Int, minMs: Int = 50): Int =
        (baseMs * durationScale).toInt().coerceAtLeast(minMs)

    fun dpSpring(stiffnessOverride: Float? = null): FiniteAnimationSpec<Dp> = when (style) {
        MotionStyle.CRISP -> tween(durationMillis = scaledMs(175, 40), easing = HorizonMotion.SmoothEase)
        else -> spring(dampingRatio = springDamping, stiffness = stiffnessOverride ?: navStiffness)
    }

    /** Slightly slower trailing spring used to stretch liquid navigation pills mid-flight. */
    fun dpTailSpring(): FiniteAnimationSpec<Dp> = when (style) {
        MotionStyle.CRISP -> tween(durationMillis = scaledMs(220, 50), easing = HorizonMotion.SmoothEase)
        else -> spring(
            dampingRatio = (springDamping + 0.10f).coerceAtMost(0.92f),
            stiffness = (navStiffness * 0.56f).coerceAtLeast(90f)
        )
    }

    fun floatSpring(stiffnessOverride: Float? = null): FiniteAnimationSpec<Float> = when (style) {
        MotionStyle.CRISP -> tween(durationMillis = scaledMs(160, 40), easing = HorizonMotion.SmoothEase)
        else -> spring(dampingRatio = springDamping, stiffness = stiffnessOverride ?: (navStiffness * 1.15f))
    }

    fun pressSpring(): FiniteAnimationSpec<Float> = when (style) {
        MotionStyle.CRISP -> tween(durationMillis = scaledMs(110, 30), easing = HorizonMotion.SmoothEase)
        MotionStyle.FLUID -> spring(dampingRatio = 0.78f, stiffness = 540f * safeSpeed * safeSpeed)
        MotionStyle.WATERY_BOUNCE -> spring(
            dampingRatio = (0.62f - clampedBounce * 0.24f).coerceIn(0.40f, 0.66f),
            stiffness = 460f * safeSpeed * safeSpeed
        )
        MotionStyle.CINEMATIC -> spring(
            dampingRatio = (0.58f - clampedBounce * 0.16f).coerceIn(0.42f, 0.62f),
            stiffness = 340f * safeSpeed * safeSpeed
        )
    }

    fun <T> contentSpec(): AnimationSpec<T> = when (style) {
        MotionStyle.CRISP -> tween(durationMillis = scaledMs(185, 40), easing = HorizonMotion.SmoothEase)
        MotionStyle.FLUID -> tween(durationMillis = scaledMs(290, 50), easing = HorizonMotion.WaterEase)
        MotionStyle.WATERY_BOUNCE -> tween(durationMillis = scaledMs(340, 60), easing = HorizonMotion.WaterEase)
        MotionStyle.CINEMATIC -> tween(durationMillis = scaledMs(420, 90), easing = HorizonMotion.CinematicEase)
    }
}

val LocalMotionConfig = staticCompositionLocalOf { MotionConfig() }

/**
 * Apple iOS fluid & creative liquid motion curves and reusable tween/spring specs.
 * Adapts live to Appearance MotionStyle, Bounce Elasticity & UI Animation Speed.
 */
object HorizonMotion {
    val SmoothEase = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    val WaterEase = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f)
    val CinematicEase = CubicBezierEasing(0.19f, 1.0f, 0.22f, 1.0f)
    val StandardEase = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1.0f)
    val OvershootEase = CubicBezierEasing(0.34f, 1.38f, 0.64f, 1.0f)

    fun <T> silky(durationMs: Int = 260): TweenSpec<T> =
        tween(durationMillis = durationMs, easing = WaterEase)

    fun <T> crisp(durationMs: Int = 180): TweenSpec<T> =
        tween(durationMillis = durationMs, easing = SmoothEase)

    fun <T> gentle(durationMs: Int = 380): TweenSpec<T> =
        tween(durationMillis = durationMs, easing = CinematicEase)

    fun <T> playful(durationMs: Int = 360): TweenSpec<T> =
        tween(durationMillis = durationMs, easing = OvershootEase)

    fun <T> waterySpring(dampingRatio: Float = 0.56f, stiffness: Float = 320f): FiniteAnimationSpec<T> =
        spring(dampingRatio = dampingRatio, stiffness = stiffness)
}
