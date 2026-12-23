package com.horizon.study.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween

/**
 * Silky, Apple-inspired deceleration curves with zero bounce or overshoot.
 */
object HorizonMotion {
    val SmoothEase = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    val StandardEase = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1.0f)

    fun <T> silky(durationMs: Int = 260): TweenSpec<T> =
        tween(durationMillis = durationMs, easing = SmoothEase)

    fun <T> crisp(durationMs: Int = 180): TweenSpec<T> =
        tween(durationMillis = durationMs, easing = SmoothEase)

    fun <T> gentle(durationMs: Int = 360): TweenSpec<T> =
        tween(durationMillis = durationMs, easing = SmoothEase)
}
