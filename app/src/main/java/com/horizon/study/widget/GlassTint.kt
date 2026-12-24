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
        val ws = s.widgetStyle
        val stroke = (p.borderWidthDp.coerceIn(0.6f, 2.8f) * (0.75f + ws.glassThickness * 0.65f) * fitScale).coerceAtLeast(1f)
        val radius = 24f * p.cornerScale.coerceIn(0.55f, 1.40f) * fitScale
        val rect = RectF(stroke / 2f, stroke / 2f, w - stroke / 2f, h - stroke / 2f)
        val opacity = ws.opacity.coerceIn(0.40f, 1f)
        fun solid(c: Color) = c.compositeOver(p.bgMid).copy(alpha = opacity).toArgb()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        fun draw(x: Float, y0: Float, y1: Float, from: Int, to: Int, r: RectF = rect, rad: Float = radius) {
            paint.shader = LinearGradient(0f, y0, x, y1, from, to, Shader.TileMode.CLAMP)
            canvas.drawRoundRect(r, rad, rad, paint)
        }
        val height = h.toFloat()
        // Base thick glass body
        draw(0f, 0f, height, solid(p.barBackgroundTop), solid(p.barBackground))
        // 3D depth underside shading (heavy sculpted glass feel)
        draw(
            0f, height * 0.42f, height,
            0,
            Color.Black.copy(alpha = (0.34f * ws.depth3d.coerceIn(0f, 1f)).coerceIn(0f, 0.45f)).toArgb()
        )
        // Upper convex inner specular light sheen (NO waves!)
        val specA = (0.14f + ws.innerLight.coerceIn(0f, 1.4f) * 0.16f) * (if (isDark) 1.0f else 1.35f)
        draw(
            w.toFloat() * 0.35f, 0f, height * 0.56f,
            Color.White.copy(alpha = specA.coerceIn(0f, 0.42f)).toArgb(),
            0
        )
        // Thick inner glass bevel rim
        if (ws.glassThickness > 0.08f) {
            val bevelW = (1.5f + ws.glassThickness * 5.0f) * fitScale
            val innerInset = bevelW * 0.52f + stroke
            val innerRect = RectF(
                innerInset, innerInset,
                (w - innerInset).coerceAtLeast(innerInset + 4f),
                (h - innerInset).coerceAtLeast(innerInset + 4f)
            )
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = bevelW
            val bevA = (if (isDark) 0.18f else 0.44f) * (0.4f + ws.innerLight * 0.45f)
            draw(
                w.toFloat(), 0f, height,
                Color.White.copy(alpha = bevA.coerceIn(0f, 0.56f)).toArgb(),
                Color.White.copy(alpha = (bevA * 0.25f).coerceIn(0f, 0.24f)).toArgb(),
                innerRect, (radius - innerInset * 0.5f).coerceAtLeast(2f)
            )
        }
        // Subtle optical edge bend prism dispersion hairline (zero waves!)
        if (ws.bend > 0.06f) {
            val magBoost = ((ws.magnification - 1f).coerceIn(0f, 0.25f) * 1.8f)
            val prismA = (0.06f + ws.bend * 0.16f + magBoost * 0.08f) * (if (isDark) 1f else 0.55f)
            val pInset = stroke + (1.2f + ws.glassThickness * 1.8f) * fitScale
            val pRect = RectF(
                pInset, pInset,
                (w - pInset).coerceAtLeast(pInset + 4f),
                (h - pInset).coerceAtLeast(pInset + 4f)
            )
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = (1.0f + ws.bend * 1.1f) * fitScale
            draw(
                w.toFloat(), 0f, height,
                Color(0xFF7CE8FF).copy(alpha = prismA.coerceIn(0f, 0.30f)).toArgb(),
                Color(0xFFFFB28A).copy(alpha = (prismA * 0.7f).coerceIn(0f, 0.24f)).toArgb(),
                pRect, (radius - pInset * 0.5f).coerceAtLeast(2f)
            )
        }
        // Outer crisp specular border
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = stroke
        draw(w.toFloat(), 0f, height, p.borderHighlight.toArgb(), p.borderRimGlow.toArgb())
        setInt(rootId, "setBackgroundResource", 0)
        setImageViewBitmap(R.id.glass_bg, bitmap)
    }
}
