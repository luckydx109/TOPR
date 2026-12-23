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
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, CountdownWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                updateWidgets(context, mgr, ids)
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
            val db = HorizonDatabase(context)
            val prefs = PreferencesStore(context)
            val allCountdowns = db.getAllCountdowns()
            val defaultId = prefs.getDefaultWidgetCountdown()
            val nowMs = System.currentTimeMillis()
            var earliestNextRefreshMs = Long.MAX_VALUE

            for (widgetId in appWidgetIds) {
                val assignedId = prefs.getWidgetCountdown(widgetId) ?: defaultId
                val item: CountdownItem? = allCountdowns.firstOrNull { it.id == assignedId }
                    ?: allCountdowns.firstOrNull { it.isPinnedToWidget }
                    ?: allCountdowns.firstOrNull()

                val themeMode = prefs.getWidgetTheme(widgetId)
                val dark = isDarkForWidget(context, themeMode)
                val opts = mgr.getAppWidgetOptions(widgetId)
                val minW = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
                val minH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)

                val layoutRes = when {
                    minW >= 240 && minH >= 165 -> R.layout.widget_countdown_large
                    minW < 170 || minH < 96 -> R.layout.widget_countdown_compact
                    else -> R.layout.widget_countdown_standard
                }

                val views = RemoteViews(context.packageName, layoutRes)

                // Theme surfaces & contrast
                views.setInt(
                    R.id.widget_root,
                    "setBackgroundResource",
                    if (dark) R.drawable.widget_bg_dark else R.drawable.widget_bg_light
                )

                val primaryColor = if (dark) 0xFFFFFFFF.toInt() else 0xFF0F172A.toInt()
                val titleColor = if (dark) 0xD9FFFFFF.toInt() else 0xD91E293B.toInt()
                val subColor = if (dark) 0x99FFFFFF.toInt() else 0x99475569.toInt()
                val chronoColor = if (dark) 0xE6BAE6FD.toInt() else 0xE60369A1.toInt()
                val progressBg = if (dark) R.drawable.widget_progress_dark else R.drawable.widget_progress_light

                views.setTextColor(R.id.widget_title, titleColor)
                views.setTextColor(R.id.widget_days, primaryColor)
                views.setTextColor(R.id.widget_days_unit, subColor)
                views.setTextColor(R.id.widget_chrono, chronoColor)

                if (layoutRes != R.layout.widget_countdown_compact) {
                    views.setTextColor(R.id.widget_percent, subColor)
                    views.setInt(R.id.widget_progress, "setProgressDrawable", progressBg)
                }
                if (layoutRes == R.layout.widget_countdown_large) {
                    views.setTextColor(R.id.widget_target_date, subColor)
                    views.setTextColor(R.id.widget_start_label, subColor)
                    views.setTextColor(R.id.widget_end_label, subColor)
                }

                if (item == null) {
                    views.setTextViewText(R.id.widget_title, context.getString(R.string.widget_empty_title))
                    views.setTextViewText(R.id.widget_days, "—")
                    views.setTextViewText(R.id.widget_days_unit, "TAP TO SET")
                    views.setViewVisibility(R.id.widget_chrono, View.GONE)
                    if (layoutRes != R.layout.widget_countdown_compact) {
                        views.setTextViewText(R.id.widget_percent, "")
                        views.setProgressBar(R.id.widget_progress, 10000, 0, false)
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
                        views.setChronometer(R.id.widget_chrono, SystemClock.elapsedRealtime(), "00:00:00", false)
                    } else {
                        views.setTextViewText(R.id.widget_days, b.days.toString())
                        val unitText = when {
                            layoutRes == R.layout.widget_countdown_large ->
                                if (b.days == 1L) "DAY REMAINING" else "DAYS REMAINING"
                            else -> if (b.days == 1L) "DAY" else "DAYS"
                        }
                        views.setTextViewText(R.id.widget_days_unit, unitText)
                        views.setViewVisibility(R.id.widget_chrono, View.VISIBLE)

                        // Native OS Chronometer counts down every second with zero background wakeups!
                        val chronoBase = SystemClock.elapsedRealtime() + b.remInDayMs
                        val format = if (b.remInDayMs < 3_600_000L) "00:%s" else "%s"
                        views.setChronometer(R.id.widget_chrono, chronoBase, format, true)
                        views.setChronometerCountDown(R.id.widget_chrono, true)

                        // Refresh at day rollover AND at the 1-hour boundary so 00:MM:SS stays crisp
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
                        views.setProgressBar(R.id.widget_progress, 10_000, b.progressBps, false)
                    }

                    if (layoutRes == R.layout.widget_countdown_large) {
                        val fullFmt = SimpleDateFormat("MMM dd, yyyy · hh:mm a", Locale.getDefault())
                        val shortFmt = SimpleDateFormat("MMM dd", Locale.getDefault())
                        views.setTextViewText(R.id.widget_target_date, fullFmt.format(Date(item.targetEpochMs)))
                        views.setTextViewText(R.id.widget_start_label, "Start ${shortFmt.format(Date(item.startEpochMs))}")
                        views.setTextViewText(R.id.widget_end_label, "Target ${shortFmt.format(Date(item.targetEpochMs))}")
                    }
                }

                // Tapping widget opens Horizon directly on Countdown tab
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

                mgr.updateAppWidget(widgetId, views)
            }

            if (earliestNextRefreshMs < Long.MAX_VALUE) {
                scheduleNextRollover(context, earliestNextRefreshMs)
            }
        }

        private fun scheduleNextRollover(context: Context, triggerAtEpochMs: Long) {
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
            runCatching {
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
