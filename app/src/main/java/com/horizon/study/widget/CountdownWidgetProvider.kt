package com.horizon.study.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.horizon.study.MainActivity
import com.horizon.study.R
import com.horizon.study.core.HorizonCore
import com.horizon.study.data.CountdownItem
import com.horizon.study.data.HorizonDatabase
import com.horizon.study.data.PreferencesStore
import com.horizon.study.data.ThemeMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CountdownWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        updateWidgets(context, appWidgetManager, intArrayOf(appWidgetId))
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val prefs = PreferencesStore(context)
        appWidgetIds.forEach { prefs.clearWidget(it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TICK_ROLLOVER, ACTION_REFRESH_ALL -> refreshAll(context)
        }
    }

    companion object {
        const val ACTION_TICK_ROLLOVER = "com.horizon.study.ACTION_WIDGET_TICK_ROLLOVER"
        const val ACTION_REFRESH_ALL = "com.horizon.study.ACTION_WIDGET_REFRESH_ALL"
        private const val ROLLOVER_REQ_CODE = 8201

        fun refreshAll(context: Context) {
            runCatching {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, CountdownWidgetProvider::class.java))
                if (ids.isNotEmpty()) {
                    updateWidgets(context, mgr, ids)
                }
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            val mgr = AppWidgetManager.getInstance(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && mgr.isRequestPinAppWidgetSupported) {
                val provider = ComponentName(context, CountdownWidgetProvider::class.java)
                return mgr.requestPinAppWidget(provider, null, null)
            }
            return false
        }

        private fun isDarkForWidget(context: Context, mode: ThemeMode): Boolean {
            return when (mode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> {
                    val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                    night == Configuration.UI_MODE_NIGHT_YES
                }
            }
        }

        fun updateWidgets(
            context: Context,
            mgr: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val allCountdowns = runCatching {
                HorizonDatabase(context).use { it.getAllCountdowns() }
            }.getOrDefault(emptyList())
            val prefs = PreferencesStore(context)
            val defaultId = prefs.getDefaultWidgetCountdown()
            val nowMs = System.currentTimeMillis()
            var earliestNextRefreshMs = Long.MAX_VALUE

            for (widgetId in appWidgetIds) {
                runCatching {
                    val assignedId = prefs.getWidgetCountdown(widgetId) ?: defaultId
                    val item: CountdownItem? = allCountdowns.firstOrNull { it.id == assignedId }
                        ?: allCountdowns.firstOrNull { it.isPinnedToWidget }
                        ?: allCountdowns.firstOrNull()

                    val themeMode = prefs.getWidgetTheme(widgetId)
                    val dark = resolveWidgetDark(context, themeMode)
                    val opts = mgr.getAppWidgetOptions(widgetId)
                    val minW = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
                    val minH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)

                    val layoutRes = when {
                        minW >= 240 && minH >= 165 -> R.layout.widget_countdown_large
                        minW < 170 || minH < 96 -> R.layout.widget_countdown_compact
                        else -> R.layout.widget_countdown_standard
                    }

                    val views = RemoteViews(context.packageName, layoutRes)

                    views.setInt(
                        R.id.widget_root,
                        "setBackgroundResource",
                        if (dark) R.drawable.widget_bg_dark else R.drawable.widget_bg_light
                    )

                    val primaryColor = if (dark) 0xFFFFFFFF.toInt() else 0xFF04251B.toInt()
                    val titleColor = if (dark) 0xE6FFFFFF.toInt() else 0xE6053023.toInt()
                    val subColor = if (dark) 0xB8A7F3D0.toInt() else 0xCC0D5D43.toInt()
                    val chronoColor = if (dark) 0xF0B7EED6.toInt() else 0xF005553C.toInt()

                    views.setTextColor(R.id.widget_title, titleColor)
                    views.setTextColor(R.id.widget_days, primaryColor)
                    views.setTextColor(R.id.widget_days_unit, subColor)
                    views.setTextColor(R.id.widget_chrono, chronoColor)

                    if (layoutRes != R.layout.widget_countdown_compact) {
                        views.setTextColor(R.id.widget_percent, subColor)
                        views.setViewVisibility(
                            R.id.widget_progress_dark,
                            if (dark) View.VISIBLE else View.GONE
                        )
                        views.setViewVisibility(
                            R.id.widget_progress_light,
                            if (dark) View.GONE else View.VISIBLE
                        )
                    }
                    if (layoutRes == R.layout.widget_countdown_large) {
                        val dateColor = if (dark) 0xA6FFFFFF.toInt() else 0xA61D4437.toInt()
                        views.setTextColor(R.id.widget_target_date, dateColor)
                        views.setTextColor(R.id.widget_start_label, dateColor)
                        views.setTextColor(R.id.widget_end_label, dateColor)
                    }

                    if (item == null) {
                        views.setTextViewText(R.id.widget_title, context.getString(R.string.widget_empty_title))
                        views.setTextViewText(R.id.widget_days, "—")
                        views.setTextViewText(R.id.widget_days_unit, "TAP TO SET")
                        views.setViewVisibility(R.id.widget_chrono, View.GONE)
                        if (layoutRes != R.layout.widget_countdown_compact) {
                            views.setTextViewText(R.id.widget_percent, "")
                            views.setProgressBar(R.id.widget_progress_dark, 10_000, 0, false)
                            views.setProgressBar(R.id.widget_progress_light, 10_000, 0, false)
                        }
                    } else {
                        val b = HorizonCore.computeCountdown(item.startEpochMs, item.targetEpochMs, nowMs)
                        views.setTextViewText(R.id.widget_title, item.title)

                        if (b.isExpired) {
                            views.setTextViewText(R.id.widget_days, "0")
                            views.setTextViewText(
                                R.id.widget_days_unit,
                                context.getString(R.string.widget_expired_label)
                            )
                            views.setViewVisibility(R.id.widget_chrono, View.VISIBLE)
                            views.setChronometer(
                                R.id.widget_chrono,
                                SystemClock.elapsedRealtime(),
                                "00:00:00",
                                false
                            )
                        } else {
                            views.setTextViewText(R.id.widget_days, b.days.toString())
                            val unitText = when {
                                layoutRes == R.layout.widget_countdown_large ->
                                    if (b.days == 1L) "DAY REMAINING" else "DAYS REMAINING"
                                else -> if (b.days == 1L) "DAY" else "DAYS"
                            }
                            views.setTextViewText(R.id.widget_days_unit, unitText)
                            views.setViewVisibility(R.id.widget_chrono, View.VISIBLE)

                            val chronoBase = SystemClock.elapsedRealtime() + b.remInDayMs
                            val format = if (b.remInDayMs < 3_600_000L) "00:%s" else "%s"
                            views.setChronometerCountDown(R.id.widget_chrono, true)
                            views.setChronometer(R.id.widget_chrono, chronoBase, format, true)

                            if (b.nextRolloverMs > nowMs && b.nextRolloverMs < earliestNextRefreshMs) {
                                earliestNextRefreshMs = b.nextRolloverMs
                            }
                            if (b.remInDayMs >= 3_600_000L) {
                                val oneHourBoundaryMs = nowMs + (b.remInDayMs - 3_600_000L) + 1_000L
                                if (oneHourBoundaryMs < earliestNextRefreshMs) {
                                    earliestNextRefreshMs = oneHourBoundaryMs
                                }
                            }
                        }

                        if (layoutRes != R.layout.widget_countdown_compact) {
                            val pct = (b.progressBps / 100).coerceIn(0, 100)
                            views.setTextViewText(R.id.widget_percent, "$pct%")
                            views.setProgressBar(R.id.widget_progress_dark, 10_000, b.progressBps, false)
                            views.setProgressBar(R.id.widget_progress_light, 10_000, b.progressBps, false)
                        }

                        if (layoutRes == R.layout.widget_countdown_large) {
                            val fullFmt = SimpleDateFormat("MMM dd, yyyy · hh:mm a", Locale.getDefault())
                            val shortFmt = SimpleDateFormat("MMM dd", Locale.getDefault())
                            views.setTextViewText(R.id.widget_target_date, fullFmt.format(Date(item.targetEpochMs)))
                            views.setTextViewText(R.id.widget_start_label, "Start ${shortFmt.format(Date(item.startEpochMs))}")
                            views.setTextViewText(R.id.widget_end_label, "Target ${shortFmt.format(Date(item.targetEpochMs))}")
                        }
                    }

                    val launchIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                    val pi = PendingIntent.getActivity(
                        context,
                        widgetId,
                        launchIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_root, pi)

                    views.glassTint(context, R.id.widget_root, mgr, widgetId)
                    mgr.updateAppWidget(widgetId, views)
                }
            }

            if (earliestNextRefreshMs < Long.MAX_VALUE) {
                scheduleNextRollover(context, earliestNextRefreshMs)
            }
        }

        private fun scheduleNextRollover(context: Context, triggerAtEpochMs: Long) {
            runCatching {
                val am = context.getSystemService(AlarmManager::class.java) ?: return
                val intent = Intent(context, CountdownWidgetProvider::class.java).apply {
                    action = ACTION_TICK_ROLLOVER
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    ROLLOVER_REQ_CODE,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    am.canScheduleExactAlarms()
                } else true

                if (canExact) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC, triggerAtEpochMs, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC, triggerAtEpochMs, pi)
                }
            }
        }
    }
}
