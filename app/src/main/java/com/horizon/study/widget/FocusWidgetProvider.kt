package com.horizon.study.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.horizon.study.HorizonApp
import com.horizon.study.MainActivity
import com.horizon.study.R
import com.horizon.study.core.HorizonCore
import com.horizon.study.data.PreferencesStore
import com.horizon.study.data.ThemeMode
import com.horizon.study.data.TimerSnapshot
import com.horizon.study.service.FocusTimerService

/**
 * Interactive emerald liquid-glass Focus Timer home screen widget.
 * Supports switching Standard Pomodoro, Infinite Pomodoro, and Stopwatch live,
 * Start/Pause & Reset directly on the home screen, and opening the app for Custom intervals.
 */
class FocusWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        updateWidgets(context, mgr, ids)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        runCatching {
            when (intent.action) {
                ACTION_SWITCH_MODE -> {
                    val mode = intent.getIntExtra(EXTRA_MODE, HorizonCore.MODE_STANDARD)
                    switchModeFromWidget(context, mode)
                }

                ACTION_TIMER_TOGGLE -> toggleTimerFromWidget(context)
                ACTION_TIMER_RESET -> resetTimerFromWidget(context)
                ACTION_REFRESH_ALL -> refreshAll(context)
            }
        }
    }

    private fun switchModeFromWidget(context: Context, mode: Int) {
        val prefs = PreferencesStore(context)
        val settings = prefs.loadSettings()
        val app = context.applicationContext as? HorizonApp
        val repo = app?.repository

        FocusTimerService.stop(context)

        val focusMin = if (mode == HorizonCore.MODE_CUSTOM) settings.customFocusMin else settings.stdFocusMin
        val dur = if (mode == HorizonCore.MODE_STOPWATCH) 0L else focusMin * 60_000L
        val next = TimerSnapshot(
            mode = mode,
            phase = if (mode == HorizonCore.MODE_STOPWATCH) HorizonCore.PHASE_STOPWATCH else HorizonCore.PHASE_FOCUS,
            cycle = 1,
            isRunning = false,
            targetDurationMs = dur,
            accumulatedMs = 0L,
            startedAtMs = 0L,
            activeLabel = when (mode) {
                HorizonCore.MODE_INFINITE -> "Infinite Flow"
                HorizonCore.MODE_CUSTOM -> "Custom Focus"
                HorizonCore.MODE_STOPWATCH -> "Open Study"
                else -> "Deep Focus"
            }
        )
        if (repo != null) {
            repo.persistTimer(next)
        } else {
            prefs.saveTimerSnapshot(next)
            refreshAll(context)
        }
    }

    private fun toggleTimerFromWidget(context: Context) {
        val prefs = PreferencesStore(context)
        val snap = prefs.loadTimerSnapshot()
        val app = context.applicationContext as? HorizonApp
        val repo = app?.repository
        val now = System.currentTimeMillis()

        val next = if (snap.isRunning) {
            val elapsed = snap.accumulatedMs + (now - snap.startedAtMs).coerceAtLeast(0L)
            FocusTimerService.stop(context)
            snap.copy(isRunning = false, accumulatedMs = elapsed, startedAtMs = 0L)
        } else {
            // Restart from full duration if already finished
            val baseTarget = if (snap.mode != HorizonCore.MODE_STOPWATCH && snap.targetDurationMs <= 0L) {
                val s = prefs.loadSettings()
                (if (snap.mode == HorizonCore.MODE_CUSTOM) s.customFocusMin else s.stdFocusMin) * 60_000L
            } else snap.targetDurationMs
            val freshAccum = if (snap.mode != HorizonCore.MODE_STOPWATCH && snap.accumulatedMs >= baseTarget) 0L else snap.accumulatedMs
            snap.copy(
                isRunning = true,
                targetDurationMs = baseTarget,
                accumulatedMs = freshAccum,
                startedAtMs = now
            )
        }

        if (repo != null) {
            repo.persistTimer(next)
        } else {
            prefs.saveTimerSnapshot(next)
            refreshAll(context)
        }
        if (next.isRunning) {
            FocusTimerService.sync(context)
        }
    }

    private fun resetTimerFromWidget(context: Context) {
        val prefs = PreferencesStore(context)
        val settings = prefs.loadSettings()
        val snap = prefs.loadTimerSnapshot()
        val app = context.applicationContext as? HorizonApp
        val repo = app?.repository

        FocusTimerService.stop(context)
        if (snap.mode == HorizonCore.MODE_STOPWATCH) {
            val readout = HorizonCore.computeTimerReadout(
                mode = snap.mode,
                isRunning = snap.isRunning,
                targetDurationMs = snap.targetDurationMs,
                accumulatedMs = snap.accumulatedMs,
                startedAtMs = snap.startedAtMs,
                nowMs = System.currentTimeMillis()
            )
            val loggedMin = (readout.displayMs / 60_000L).toInt()
            if (loggedMin >= 1 && repo != null) {
                repo.recordFocusSession(HorizonCore.MODE_STOPWATCH, loggedMin, "Stopwatch Study")
            }
        }

        val dur = if (snap.mode == HorizonCore.MODE_STOPWATCH) 0L
        else (if (snap.mode == HorizonCore.MODE_CUSTOM) settings.customFocusMin else settings.stdFocusMin) * 60_000L
        val next = snap.copy(
            phase = if (snap.mode == HorizonCore.MODE_STOPWATCH) HorizonCore.PHASE_STOPWATCH else HorizonCore.PHASE_FOCUS,
            cycle = 1,
            isRunning = false,
            targetDurationMs = dur,
            accumulatedMs = 0L,
            startedAtMs = 0L
        )
        if (repo != null) {
            repo.persistTimer(next)
        } else {
            prefs.saveTimerSnapshot(next)
            refreshAll(context)
        }
    }

    companion object {
        const val ACTION_SWITCH_MODE = "com.horizon.study.ACTION_FOCUS_WIDGET_MODE"
        const val ACTION_TIMER_TOGGLE = "com.horizon.study.ACTION_FOCUS_WIDGET_TOGGLE"
        const val ACTION_TIMER_RESET = "com.horizon.study.ACTION_FOCUS_WIDGET_RESET"
        const val ACTION_REFRESH_ALL = "com.horizon.study.ACTION_FOCUS_WIDGET_REFRESH"
        const val EXTRA_MODE = "extra_focus_mode"
        const val EXTRA_OPEN_FOCUS_MODE = "open_focus_mode"

        fun refreshAll(context: Context) {
            runCatching {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, FocusWidgetProvider::class.java))
                if (ids.isNotEmpty()) updateWidgets(context, mgr, ids)
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            val mgr = AppWidgetManager.getInstance(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && mgr.isRequestPinAppWidgetSupported) {
                return mgr.requestPinAppWidget(ComponentName(context, FocusWidgetProvider::class.java), null, null)
            }
            return false
        }

        private fun isDark(context: Context, mode: ThemeMode): Boolean = when (mode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> {
                val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                night == Configuration.UI_MODE_NIGHT_YES
            }
        }

        private fun formatDuration(ms: Long): String {
            val totalSec = (ms / 1_000L).coerceAtLeast(0L)
            val h = totalSec / 3600
            val m = (totalSec % 3600) / 60
            val s = totalSec % 60
            return if (h > 0) String.format("%d:%02d:%02d", h, m, s)
            else String.format("%02d:%02d", m, s)
        }

        fun updateWidgets(context: Context, mgr: AppWidgetManager, ids: IntArray) {
            val prefs = PreferencesStore(context)
            val settings = prefs.loadSettings()
            val snap = prefs.loadTimerSnapshot()
            val nowMs = System.currentTimeMillis()
            val dark = resolveWidgetDark(context, settings.widgetThemeMode)

            val bgRes = if (dark) R.drawable.widget_bg_dark else R.drawable.widget_bg_light
            val idleTabRes = if (dark) R.drawable.widget_tab_idle_dark else R.drawable.widget_tab_idle_light
            val textPrimary = if (dark) 0xFFFFFFFF.toInt() else 0xFF04251B.toInt()
            val textMuted = if (dark) 0xCCFFFFFF.toInt() else 0xCC053023.toInt()
            val phaseColor = if (dark) 0xCC6EE7B7.toInt() else 0xCC0B7A54.toInt()

            val readout = HorizonCore.computeTimerReadout(
                mode = snap.mode,
                isRunning = snap.isRunning,
                targetDurationMs = snap.targetDurationMs,
                accumulatedMs = snap.accumulatedMs,
                startedAtMs = snap.startedAtMs,
                nowMs = nowMs
            )

            val modeLabel = when (snap.mode) {
                HorizonCore.MODE_INFINITE -> "INFINITE"
                HorizonCore.MODE_CUSTOM -> "CUSTOM"
                HorizonCore.MODE_STOPWATCH -> "STOPWATCH"
                else -> "STANDARD"
            }
            val phaseLabel = when {
                snap.mode == HorizonCore.MODE_STOPWATCH ->
                    if (snap.isRunning) "STOPWATCH · LIVE" else if (readout.displayMs > 0L) "STOPWATCH · PAUSED" else "STOPWATCH · READY"
                readout.isCompleted && !snap.isRunning -> "$modeLabel · COMPLETE"
                snap.phase == HorizonCore.PHASE_SHORT_BREAK -> "$modeLabel · SHORT BREAK"
                snap.phase == HorizonCore.PHASE_LONG_BREAK -> "$modeLabel · LONG BREAK"
                else -> "$modeLabel · FOCUS · C${snap.cycle}"
            }

            for (widgetId in ids) {
                runCatching {
                    val views = RemoteViews(context.packageName, R.layout.widget_focus_timer)
                    views.setInt(R.id.fw_root, "setBackgroundResource", bgRes)

                    // Mode tabs: Std, Inf, Watch switch live; Custom opens app Focus tab in Custom mode
                    val tabDefs = listOf(
                        Triple(R.id.fw_mode_std, HorizonCore.MODE_STANDARD, false),
                        Triple(R.id.fw_mode_inf, HorizonCore.MODE_INFINITE, false),
                        Triple(R.id.fw_mode_custom, HorizonCore.MODE_CUSTOM, true),
                        Triple(R.id.fw_mode_watch, HorizonCore.MODE_STOPWATCH, false)
                    )
                    tabDefs.forEachIndexed { idx, (viewId, mode, openApp) ->
                        val selected = snap.mode == mode
                        views.setInt(viewId, "setBackgroundResource", if (selected) R.drawable.widget_tab_active else idleTabRes)
                        views.setTextColor(viewId, if (selected) 0xFFFFFFFF.toInt() else textMuted)
                        val pi = if (openApp) {
                            val openCustom = Intent(context, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                putExtra(FocusTimerService.EXTRA_OPEN_TAB, 3)
                                putExtra(EXTRA_OPEN_FOCUS_MODE, HorizonCore.MODE_CUSTOM)
                            }
                            PendingIntent.getActivity(
                                context,
                                widgetId * 100 + 30 + idx,
                                openCustom,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                        } else {
                            val switchIntent = Intent(context, FocusWidgetProvider::class.java).apply {
                                action = ACTION_SWITCH_MODE
                                putExtra(EXTRA_MODE, mode)
                            }
                            PendingIntent.getBroadcast(
                                context,
                                widgetId * 100 + 30 + idx,
                                switchIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                        }
                        views.setOnClickPendingIntent(viewId, pi)
                    }

                    // Status & clock tap opens Focus screen in app
                    val openFocus = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(FocusTimerService.EXTRA_OPEN_TAB, 3)
                    }
                    val openFocusPi = PendingIntent.getActivity(
                        context,
                        widgetId * 100 + 40,
                        openFocus,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.fw_clock_zone, openFocusPi)
                    views.setTextViewText(R.id.fw_phase_label, phaseLabel)
                    views.setTextColor(R.id.fw_phase_label, phaseColor)
                    views.setTextColor(R.id.fw_chrono_live, textPrimary)
                    views.setTextColor(R.id.fw_time_static, textPrimary)

                    // Live native Chronometer when running, exact formatted TextView when paused/idle
                    if (snap.isRunning) {
                        views.setViewVisibility(R.id.fw_time_static, View.GONE)
                        views.setViewVisibility(R.id.fw_chrono_live, View.VISIBLE)
                        if (snap.mode == HorizonCore.MODE_STOPWATCH) {
                            val base = SystemClock.elapsedRealtime() - readout.displayMs
                            views.setChronometerCountDown(R.id.fw_chrono_live, false)
                            views.setChronometer(R.id.fw_chrono_live, base, "%s", true)
                        } else {
                            val base = SystemClock.elapsedRealtime() + readout.displayMs
                            views.setChronometerCountDown(R.id.fw_chrono_live, true)
                            views.setChronometer(R.id.fw_chrono_live, base, "%s", true)
                        }
                    } else {
                        views.setViewVisibility(R.id.fw_chrono_live, View.GONE)
                        views.setViewVisibility(R.id.fw_time_static, View.VISIBLE)
                        views.setTextViewText(R.id.fw_time_static, formatDuration(readout.displayMs))
                    }

                    // Paired progress bars (no setProgressDrawable reflection)
                    val progressBps = if (snap.mode == HorizonCore.MODE_STOPWATCH) 0 else readout.progressBps
                    views.setViewVisibility(R.id.fw_progress_dark, if (dark) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.fw_progress_light, if (dark) View.GONE else View.VISIBLE)
                    views.setProgressBar(R.id.fw_progress_dark, 10_000, progressBps, false)
                    views.setProgressBar(R.id.fw_progress_light, 10_000, progressBps, false)

                    // Reset & Start/Pause buttons
                    views.setInt(R.id.fw_btn_reset, "setBackgroundResource", idleTabRes)
                    views.setTextColor(R.id.fw_btn_reset, textPrimary)
                    views.setTextViewText(
                        R.id.fw_btn_reset,
                        if (snap.mode == HorizonCore.MODE_STOPWATCH && readout.displayMs >= 60_000L) "↺ Save" else "↺ Reset"
                    )
                    val resetPi = PendingIntent.getBroadcast(
                        context,
                        widgetId * 100 + 50,
                        Intent(context, FocusWidgetProvider::class.java).setAction(ACTION_TIMER_RESET),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.fw_btn_reset, resetPi)

                    views.setInt(R.id.fw_btn_toggle, "setBackgroundResource", R.drawable.widget_tab_active)
                    views.setTextColor(R.id.fw_btn_toggle, 0xFFFFFFFF.toInt())
                    views.setTextViewText(
                        R.id.fw_btn_toggle,
                        if (snap.isRunning) "❚❚ Pause" else if (readout.displayMs > 0L && snap.accumulatedMs > 0L) "▶ Resume" else "▶ Start"
                    )
                    val togglePi = PendingIntent.getBroadcast(
                        context,
                        widgetId * 100 + 51,
                        Intent(context, FocusWidgetProvider::class.java).setAction(ACTION_TIMER_TOGGLE),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.fw_btn_toggle, togglePi)

                    views.glassTint(context, R.id.fw_root, mgr, widgetId)
                    mgr.updateAppWidget(widgetId, views)
                }
            }
        }
    }
}
