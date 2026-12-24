package com.horizon.study.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.horizon.study.R
import com.horizon.study.data.PreferencesStore
import com.horizon.study.data.ThemeMode
import com.horizon.study.ui.theme.buildGlassPalette

/**
 * Resolves whether widget text should render in dark-mode (white ink) or light-mode (dark ink),
 * accounting for the actual painted GlassTint surface luminance when syncBarToAllUi is ON.
 * Prevents invisible white-on-light or dark-on-dark widget text after switching templates!
 */
fun resolveWidgetDark(context: Context, mode: ThemeMode): Boolean {
    val s = PreferencesStore(context).loadSettings()
    val nominalDark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> {
            val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            night == Configuration.UI_MODE_NIGHT_YES
        }
    }
    if (!s.syncBarToAllUi) return nominalDark
    val p = buildGlassPalette(nominalDark, s)
    val effectiveBg = p.barBackground.compositeOver(p.bgMid)
    return if (s.autoContrastLock) effectiveBg.luminance() < 0.40f else p.isDark
}

/** Draws the section bar's colour, border, corners and depth behind a widget. */
fun RemoteViews.glassTint(context: Context, rootId: Int, mgr: AppWidgetManager, widgetId: Int) {
    runCatching {
        val s = PreferencesStore(context).loadSettings()
        if (!s.syncBarToAllUi) {
            setImageViewResource(R.id.glass_bg, 0)
            return@runCatching
        }
        val isDark = when (s.widgetThemeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> {
                val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                night == Configuration.UI_MODE_NIGHT_YES
            }
        }
        val p = buildGlassPalette(isDark, s)
        val options = mgr.getAppWidgetOptions(widgetId)
        val rawW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180).coerceIn(60, 500)
        val rawH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110).coerceIn(40, 500)
        // Cap max bitmap dimension so RemoteViews stays well under Android's Binder IPC limit on high-DPI screens.
        val densityScale = (context.resources.displayMetrics.density * 0.5f).coerceAtLeast(0.5f)
        val maxDimPx = 420f
        val fitScale = minOf(densityScale, maxDimPx / maxOf(rawW, rawH).toFloat())
        val w = (rawW * fitScale).toInt().coerceAtLeast(16)
        val h = (rawH * fitScale).toInt().coerceAtLeast(16)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val stroke = (p.borderWidthDp.coerceIn(0.5f, 3.0f) * fitScale).coerceAtLeast(1f)
        val radius = 24f * p.cornerScale.coerceIn(0.55f, 1.40f) * fitScale
        val rect = RectF(stroke / 2f, stroke / 2f, w - stroke / 2f, h - stroke / 2f)
        val opacity = s.widgetGlassOpacity.coerceIn(0.45f, 1f)
        fun solid(c: Color) = c.compositeOver(p.bgMid).copy(alpha = opacity).toArgb()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        fun draw(x: Float, y0: Float, y1: Float, from: Int, to: Int) {
            paint.shader = LinearGradient(0f, y0, x, y1, from, to, Shader.TileMode.CLAMP)
            canvas.drawRoundRect(rect, radius, radius, paint)
        }
        val height = h.toFloat()
        draw(0f, 0f, height, solid(p.barBackgroundTop), solid(p.barBackground))
        draw(0f, height / 2f, height, 0, Color.Black.copy(alpha = 0.28f * p.barDepth3d.coerceIn(0f, 1f)).toArgb())
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = stroke
        draw(w.toFloat(), 0f, height, p.borderHighlight.toArgb(), p.borderRimGlow.toArgb())
        setInt(rootId, "setBackgroundResource", 0)
        setImageViewBitmap(R.id.glass_bg, bitmap)
    }
}
