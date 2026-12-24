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
            MotionStyle.FLUID -> 0.86f
            MotionStyle.WATERY_BOUNCE -> (0.76f - (clampedBounce * 0.24f)).coerceIn(0.50f, 0.80f)
        }

    val navStiffness: Float
        get() = safeSpeed * safeSpeed * when (style) {
            MotionStyle.CRISP -> 600f
            MotionStyle.FLUID -> 380f
            MotionStyle.WATERY_BOUNCE -> 340f - (clampedBounce * 75f)
        }

    fun dpSpring(stiffnessOverride: Float? = null): FiniteAnimationSpec<Dp> = when (style) {
        MotionStyle.CRISP -> tween(durationMillis = (190 / safeSpeed).toInt().coerceAtLeast(40), easing = HorizonMotion.SmoothEase)
        else -> spring(dampingRatio = springDamping, stiffness = stiffnessOverride ?: navStiffness)
    }

    fun floatSpring(stiffnessOverride: Float? = null): FiniteAnimationSpec<Float> = when (style) {
        MotionStyle.CRISP -> tween(durationMillis = (170 / safeSpeed).toInt().coerceAtLeast(40), easing = HorizonMotion.SmoothEase)
        else -> spring(dampingRatio = springDamping, stiffness = stiffnessOverride ?: (navStiffness * 1.15f))
    }

    fun pressSpring(): FiniteAnimationSpec<Float> = when (style) {
        MotionStyle.CRISP -> tween(durationMillis = (120 / safeSpeed).toInt().coerceAtLeast(30), easing = HorizonMotion.SmoothEase)
        MotionStyle.FLUID -> spring(dampingRatio = 0.80f, stiffness = 520f * safeSpeed * safeSpeed)
        MotionStyle.WATERY_BOUNCE -> spring(
            dampingRatio = (0.64f - clampedBounce * 0.22f).coerceIn(0.42f, 0.68f),
            stiffness = 460f * safeSpeed * safeSpeed
        )
    }

    fun <T> contentSpec(): AnimationSpec<T> = when (style) {
        MotionStyle.CRISP -> tween(durationMillis = (190 / safeSpeed).toInt().coerceAtLeast(40), easing = HorizonMotion.SmoothEase)
        MotionStyle.FLUID -> tween(durationMillis = (280 / safeSpeed).toInt().coerceAtLeast(50), easing = HorizonMotion.WaterEase)
        MotionStyle.WATERY_BOUNCE -> tween(durationMillis = (320 / safeSpeed).toInt().coerceAtLeast(60), easing = HorizonMotion.WaterEase)
    }
}

val LocalMotionConfig = staticCompositionLocalOf { MotionConfig() }

/**
 * Watery liquid motion curves and reusable tween/spring specs.
 * Defaults to silky watery bounce, and adapts live to Appearance settings.
 */
object HorizonMotion {
    val SmoothEase = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    val WaterEase = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f)
    val StandardEase = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1.0f)

    fun <T> silky(durationMs: Int = 260): TweenSpec<T> =
        tween(durationMillis = durationMs, easing = WaterEase)

    fun <T> crisp(durationMs: Int = 180): TweenSpec<T> =
        tween(durationMillis = durationMs, easing = SmoothEase)

    fun <T> gentle(durationMs: Int = 360): TweenSpec<T> =
        tween(durationMillis = durationMs, easing = WaterEase)

    fun <T> waterySpring(dampingRatio: Float = 0.58f, stiffness: Float = 320f): FiniteAnimationSpec<T> =
        spring(dampingRatio = dampingRatio, stiffness = stiffness)
}
