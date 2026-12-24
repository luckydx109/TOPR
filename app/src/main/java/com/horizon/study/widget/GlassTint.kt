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
        val stroke = (ws.borderWidthDp.coerceIn(0.4f, 3.4f) * fitScale).coerceAtLeast(1f)
        val radius = 24f * ws.cornerScale.coerceIn(0.45f, 1.45f) * fitScale
        val rect = RectF(stroke / 2f, stroke / 2f, w - stroke / 2f, h - stroke / 2f)
        val opacity = ws.opacity.coerceIn(0.20f, 1f)
        val tintMix = ws.tintMix.coerceIn(0f, 1f)
        fun solid(c: Color): Int {
            val tinted = androidx.compose.ui.graphics.lerp(c, p.accent, tintMix * 0.42f)
            return tinted.compositeOver(p.bgMid).copy(alpha = opacity).toArgb()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        fun draw(x: Float, y0: Float, y1: Float, from: Int, to: Int, r: RectF = rect, rad: Float = radius) {
            paint.shader = LinearGradient(0f, y0, x, y1, from, to, Shader.TileMode.CLAMP)
            canvas.drawRoundRect(r, rad, rad, paint)
        }
        val height = h.toFloat()
        // Optional subtle outer halo glow (progressive curve)
        val ogK = com.horizon.study.ui.components.progressiveCurve(ws.outerGlow)
        if (ogK > 0.02f) {
            val gW = (2.0f + ogK * 4.0f) * fitScale
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = gW
            paint.shader = null
            paint.color = p.accentBright.copy(alpha = (ogK * 0.34f).coerceIn(0f, 0.40f)).toArgb()
            canvas.drawRoundRect(RectF(gW * 0.5f, gW * 0.5f, w - gW * 0.5f, h - gW * 0.5f), radius, radius, paint)
            paint.style = Paint.Style.FILL
        }
        // Base thick glass body
        draw(0f, 0f, height, solid(p.barBackgroundTop), solid(p.barBackground))
        // Frosted haze boost driven by widget blurDp slider
        val blurHint = (ws.blurDp / 36f).coerceIn(0f, 1f)
        if (blurHint > 0.04f) {
            paint.shader = null
            paint.color = Color.White.copy(alpha = blurHint * (if (isDark) 0.08f else 0.24f)).toArgb()
            canvas.drawRoundRect(rect, radius, radius, paint)
        }
        // 3D depth underside shading (heavy sculpted glass feel)
        if (ws.depth3d > 0.02f) {
            draw(
                0f, height * 0.38f, height,
                0,
                Color.Black.copy(alpha = (0.38f * ws.depth3d.coerceIn(0f, 1f)).coerceIn(0f, 0.48f)).toArgb()
            )
        }
        // Upper convex inner specular light sheen (NO waves!)
        val magBoost = ((ws.magnification - 1f).coerceIn(0f, 0.25f) * 1.4f)
        val specA = (0.10f + ws.innerLight.coerceIn(0f, 1.4f) * 0.18f + magBoost * 0.12f) * (if (isDark) 1.0f else 1.35f)
        draw(
            w.toFloat() * 0.35f, 0f, height * 0.56f,
            Color.White.copy(alpha = specA.coerceIn(0f, 0.48f)).toArgb(),
            0
        )
        // Thick inner glass bevel rim
        if (ws.glassThickness > 0.04f) {
            val bevelW = (1.0f + ws.glassThickness * 7.2f) * fitScale
            val innerInset = bevelW * 0.52f + stroke
            val innerRect = RectF(
                innerInset, innerInset,
                (w - innerInset).coerceAtLeast(innerInset + 4f),
                (h - innerInset).coerceAtLeast(innerInset + 4f)
            )
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = bevelW
            val bevA = (if (isDark) 0.22f else 0.52f) * (0.32f + ws.innerLight * 0.52f)
            draw(
                w.toFloat(), 0f, height,
                Color.White.copy(alpha = bevA.coerceIn(0f, 0.65f)).toArgb(),
                Color.White.copy(alpha = (bevA * 0.28f).coerceIn(0f, 0.28f)).toArgb(),
                innerRect, (radius - innerInset * 0.5f).coerceAtLeast(2f)
            )
        }
        // Curved inner bend specular band (NO waves!)
        val bendK = com.horizon.study.ui.components.progressiveCurve(ws.bend)
        if (bendK > 0.02f) {
            val bInset = stroke + (1.4f + ws.glassThickness * 3.0f) * fitScale
            val bRect = RectF(bInset, bInset, (w - bInset).coerceAtLeast(bInset + 4f), (h - bInset).coerceAtLeast(bInset + 4f))
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = (1.0f + ws.bend * 1.8f) * fitScale
            draw(
                w.toFloat(), 0f, height,
                Color.White.copy(alpha = (0.10f + bendK * 0.34f).coerceIn(0f, 0.48f)).toArgb(),
                Color.White.copy(alpha = (0.04f + bendK * 0.16f).coerceIn(0f, 0.24f)).toArgb(),
                bRect, (radius - bInset * 0.5f).coerceAtLeast(2f)
            )
        }
        // Prism dispersion hairline (cyan/amber split — zero waves!)
        val dispK = com.horizon.study.ui.components.progressiveCurve(ws.dispersion)
        if (dispK > 0.02f) {
            val pInset = stroke + (1.1f + ws.glassThickness * 1.8f) * fitScale
            val pRect = RectF(pInset, pInset, (w - pInset).coerceAtLeast(pInset + 4f), (h - pInset).coerceAtLeast(pInset + 4f))
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = (1.0f + ws.dispersion * 1.4f) * fitScale
            val prismA = (0.06f + dispK * 0.36f) * (if (isDark) 1f else 0.62f)
            draw(
                w.toFloat(), 0f, height,
                Color(0xFF7CE8FF).copy(alpha = prismA.coerceIn(0f, 0.42f)).toArgb(),
                Color(0xFFFFB28A).copy(alpha = (prismA * 0.75f).coerceIn(0f, 0.34f)).toArgb(),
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
