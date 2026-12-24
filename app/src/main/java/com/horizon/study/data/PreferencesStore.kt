package com.horizon.study.data

import android.content.Context
import android.content.SharedPreferences

class PreferencesStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isSeeded(): Boolean = prefs.getBoolean(KEY_SEEDED, false)
    fun markSeeded() = prefs.edit().putBoolean(KEY_SEEDED, true).apply()

    fun loadSettings(): AppSettings {
        val legacyBlur = BlurIntensity.fromKey(
            prefs.getString(KEY_BLUR_INTENSITY, BlurIntensity.STANDARD.key)
        )
        return AppSettings(
            themeMode = ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.key)),
            accentIndex = prefs.getInt(KEY_ACCENT_INDEX, 0).coerceIn(0, 5),
            blurIntensity = legacyBlur,
            glassPreset = GlassPreset.fromKey(prefs.getString(KEY_GLASS_PRESET, GlassPreset.EMERALD_CLEAR.key)),
            glassOpacity = prefs.getFloat(KEY_GLASS_OPACITY, 0.62f).coerceIn(0.25f, 0.95f),
            blurRadiusDp = prefs.getFloat(KEY_BLUR_RADIUS_DP, legacyBlur.radiusDp).coerceIn(0f, 72f),
            borderGlow = prefs.getFloat(KEY_BORDER_GLOW, 0.80f).coerceIn(0f, 1.5f),
            cornerScale = prefs.getFloat(KEY_CORNER_SCALE, 1.0f).coerceIn(0.65f, 1.35f),
            iconGlow3d = prefs.getBoolean(KEY_ICON_GLOW_3D, true),
            iconGlowStrength = prefs.getFloat(KEY_ICON_GLOW_STRENGTH, 0.85f).coerceIn(0f, 1.5f),
            showAmbientOrbs = prefs.getBoolean(KEY_AMBIENT_ORBS, true),
            motionStyle = MotionStyle.fromKey(prefs.getString(KEY_MOTION_STYLE, MotionStyle.WATERY_BOUNCE.key)),
            bounceStrength = prefs.getFloat(KEY_BOUNCE_STRENGTH, 0.65f).coerceIn(0f, 1f),
            barSeparationStyle = BarSeparationStyle.fromKey(
                prefs.getString(KEY_BAR_SEPARATION, BarSeparationStyle.FROSTED_FLOAT.key)
            ),
            barOpacity = prefs.getFloat(KEY_BAR_OPACITY, 0.90f).coerceIn(0.68f, 0.98f),
            stdFocusMin = prefs.getInt(KEY_STD_FOCUS, 25).coerceIn(5, 180),
            stdShortBreakMin = prefs.getInt(KEY_STD_SHORT, 5).coerceIn(1, 60),
            stdLongBreakMin = prefs.getInt(KEY_STD_LONG, 15).coerceIn(5, 90),
            customFocusMin = prefs.getInt(KEY_CUSTOM_FOCUS, 45).coerceIn(1, 240),
            customShortBreakMin = prefs.getInt(KEY_CUSTOM_SHORT, 10).coerceIn(1, 120),
            customLongBreakMin = prefs.getInt(KEY_CUSTOM_LONG, 20).coerceIn(1, 120),
            cyclesBeforeLong = prefs.getInt(KEY_CYCLES_LONG, 4).coerceIn(1, 12),
            autoStartBreaks = prefs.getBoolean(KEY_AUTO_START_BREAK, false),
            enableHaptics = prefs.getBoolean(KEY_HAPTICS, true),
            enableSound = prefs.getBoolean(KEY_SOUND, true),
            keepScreenOn = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true),
            widgetThemeMode = ThemeMode.fromKey(
                prefs.getString(KEY_WIDGET_THEME, ThemeMode.DARK.key)
            ),
            widgetGlassOpacity = prefs.getFloat(KEY_WIDGET_OPACITY, 0.88f).coerceIn(0.45f, 1f),
            defaultWidgetCountdownId = prefs.getString(KEY_DEFAULT_WIDGET_COUNTDOWN, null),
            dailyReminderEnabled = prefs.getBoolean(KEY_REMINDER_ENABLED, true),
            dailyReminderHour = prefs.getInt(KEY_REMINDER_HOUR, 22).coerceIn(0, 23),
            dailyReminderMinute = prefs.getInt(KEY_REMINDER_MINUTE, 0).coerceIn(0, 59),
            storageTreeUri = prefs.getString(KEY_STORAGE_TREE_URI, null),
            storageFolderLabel = prefs.getString(KEY_STORAGE_FOLDER_LABEL, null),
            lastSyncedAtMs = prefs.getLong(KEY_LAST_SYNCED_MS, 0L)
        )
    }

    fun saveSettings(s: AppSettings) {
        prefs.edit()
            .putString(KEY_THEME_MODE, s.themeMode.key)
            .putInt(KEY_ACCENT_INDEX, s.accentIndex)
            .putString(KEY_BLUR_INTENSITY, s.blurIntensity.key)
            .putString(KEY_GLASS_PRESET, s.glassPreset.key)
            .putFloat(KEY_GLASS_OPACITY, s.glassOpacity)
            .putFloat(KEY_BLUR_RADIUS_DP, s.blurRadiusDp)
            .putFloat(KEY_BORDER_GLOW, s.borderGlow)
            .putFloat(KEY_CORNER_SCALE, s.cornerScale)
            .putBoolean(KEY_ICON_GLOW_3D, s.iconGlow3d)
            .putFloat(KEY_ICON_GLOW_STRENGTH, s.iconGlowStrength)
            .putBoolean(KEY_AMBIENT_ORBS, s.showAmbientOrbs)
            .putString(KEY_MOTION_STYLE, s.motionStyle.key)
            .putFloat(KEY_BOUNCE_STRENGTH, s.bounceStrength)
            .putString(KEY_BAR_SEPARATION, s.barSeparationStyle.key)
            .putFloat(KEY_BAR_OPACITY, s.barOpacity)
            .putInt(KEY_STD_FOCUS, s.stdFocusMin)
            .putInt(KEY_STD_SHORT, s.stdShortBreakMin)
            .putInt(KEY_STD_LONG, s.stdLongBreakMin)
            .putInt(KEY_CUSTOM_FOCUS, s.customFocusMin)
            .putInt(KEY_CUSTOM_SHORT, s.customShortBreakMin)
            .putInt(KEY_CUSTOM_LONG, s.customLongBreakMin)
            .putInt(KEY_CYCLES_LONG, s.cyclesBeforeLong)
            .putBoolean(KEY_AUTO_START_BREAK, s.autoStartBreaks)
            .putBoolean(KEY_HAPTICS, s.enableHaptics)
            .putBoolean(KEY_SOUND, s.enableSound)
            .putBoolean(KEY_KEEP_SCREEN_ON, s.keepScreenOn)
            .putString(KEY_WIDGET_THEME, s.widgetThemeMode.key)
            .putFloat(KEY_WIDGET_OPACITY, s.widgetGlassOpacity)
            .putString(KEY_DEFAULT_WIDGET_COUNTDOWN, s.defaultWidgetCountdownId)
            .putBoolean(KEY_REMINDER_ENABLED, s.dailyReminderEnabled)
            .putInt(KEY_REMINDER_HOUR, s.dailyReminderHour)
            .putInt(KEY_REMINDER_MINUTE, s.dailyReminderMinute)
            .putString(KEY_STORAGE_TREE_URI, s.storageTreeUri)
            .putString(KEY_STORAGE_FOLDER_LABEL, s.storageFolderLabel)
            .putLong(KEY_LAST_SYNCED_MS, s.lastSyncedAtMs)
            .apply()
    }

    fun setDefaultWidgetCountdown(id: String?) {
        prefs.edit().putString(KEY_DEFAULT_WIDGET_COUNTDOWN, id).apply()
    }

    fun getDefaultWidgetCountdown(): String? =
        prefs.getString(KEY_DEFAULT_WIDGET_COUNTDOWN, null)

    fun setWidgetCountdown(appWidgetId: Int, countdownId: String) {
        prefs.edit().putString("$KEY_WIDGET_PREFIX$appWidgetId", countdownId).apply()
    }

    fun getWidgetCountdown(appWidgetId: Int): String? =
        prefs.getString("$KEY_WIDGET_PREFIX$appWidgetId", null)

    fun setWidgetTheme(appWidgetId: Int, mode: ThemeMode) {
        prefs.edit().putString("$KEY_WIDGET_THEME_PREFIX$appWidgetId", mode.key).apply()
    }

    fun getWidgetTheme(appWidgetId: Int): ThemeMode {
        val raw = prefs.getString("$KEY_WIDGET_THEME_PREFIX$appWidgetId", null)
        return if (raw != null) ThemeMode.fromKey(raw)
        else ThemeMode.fromKey(prefs.getString(KEY_WIDGET_THEME, ThemeMode.DARK.key))
    }

    fun clearWidget(appWidgetId: Int) {
        prefs.edit()
            .remove("$KEY_WIDGET_PREFIX$appWidgetId")
            .remove("$KEY_WIDGET_THEME_PREFIX$appWidgetId")
            .remove("$KEY_TASKS_WIDGET_TAB_PREFIX$appWidgetId")
            .apply()
    }

    fun setTasksWidgetTab(appWidgetId: Int, tabIndex: Int) {
        prefs.edit().putInt("$KEY_TASKS_WIDGET_TAB_PREFIX$appWidgetId", tabIndex.coerceIn(0, 2)).apply()
    }

    fun getTasksWidgetTab(appWidgetId: Int): Int =
        prefs.getInt("$KEY_TASKS_WIDGET_TAB_PREFIX$appWidgetId", 0).coerceIn(0, 2)

    fun loadTimerSnapshot(): TimerSnapshot {
        return TimerSnapshot(
            mode = prefs.getInt(KEY_TIMER_MODE, 0),
            phase = prefs.getInt(KEY_TIMER_PHASE, 0),
            cycle = prefs.getInt(KEY_TIMER_CYCLE, 1).coerceAtLeast(1),
            isRunning = prefs.getBoolean(KEY_TIMER_RUNNING, false),
            targetDurationMs = prefs.getLong(KEY_TIMER_TARGET_MS, 25 * 60_000L),
            accumulatedMs = prefs.getLong(KEY_TIMER_ACCUM_MS, 0L),
            startedAtMs = prefs.getLong(KEY_TIMER_STARTED_MS, 0L),
            activeLabel = prefs.getString(KEY_TIMER_LABEL, "Deep Focus") ?: "Deep Focus"
        )
    }

    fun saveTimerSnapshot(t: TimerSnapshot) {
        prefs.edit()
            .putInt(KEY_TIMER_MODE, t.mode)
            .putInt(KEY_TIMER_PHASE, t.phase)
            .putInt(KEY_TIMER_CYCLE, t.cycle)
            .putBoolean(KEY_TIMER_RUNNING, t.isRunning)
            .putLong(KEY_TIMER_TARGET_MS, t.targetDurationMs)
            .putLong(KEY_TIMER_ACCUM_MS, t.accumulatedMs)
            .putLong(KEY_TIMER_STARTED_MS, t.startedAtMs)
            .putString(KEY_TIMER_LABEL, t.activeLabel)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "horizon_prefs"
        private const val KEY_SEEDED = "seeded_v1"

        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ACCENT_INDEX = "accent_index"
        private const val KEY_BLUR_INTENSITY = "blur_intensity"
        private const val KEY_GLASS_PRESET = "glass_preset"
        private const val KEY_GLASS_OPACITY = "glass_opacity"
        private const val KEY_BLUR_RADIUS_DP = "blur_radius_dp"
        private const val KEY_BORDER_GLOW = "border_glow"
        private const val KEY_CORNER_SCALE = "corner_scale"
        private const val KEY_ICON_GLOW_3D = "icon_glow_3d"
        private const val KEY_ICON_GLOW_STRENGTH = "icon_glow_strength"
        private const val KEY_AMBIENT_ORBS = "ambient_orbs"
        private const val KEY_MOTION_STYLE = "motion_style"
        private const val KEY_BOUNCE_STRENGTH = "bounce_strength"
        private const val KEY_BAR_SEPARATION = "bar_separation"
        private const val KEY_BAR_OPACITY = "bar_opacity"
        private const val KEY_STD_FOCUS = "std_focus"
        private const val KEY_STD_SHORT = "std_short"
        private const val KEY_STD_LONG = "std_long"
        private const val KEY_CUSTOM_FOCUS = "custom_focus"
        private const val KEY_CUSTOM_SHORT = "custom_short"
        private const val KEY_CUSTOM_LONG = "custom_long"
        private const val KEY_CYCLES_LONG = "cycles_long"
        private const val KEY_AUTO_START_BREAK = "auto_start_break"
        private const val KEY_HAPTICS = "haptics"
        private const val KEY_SOUND = "sound"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_WIDGET_THEME = "widget_theme"
        private const val KEY_WIDGET_OPACITY = "widget_opacity"
        private const val KEY_DEFAULT_WIDGET_COUNTDOWN = "default_widget_countdown"
        private const val KEY_REMINDER_ENABLED = "reminder_enabled"
        private const val KEY_REMINDER_HOUR = "reminder_hour"
        private const val KEY_REMINDER_MINUTE = "reminder_minute"
        private const val KEY_STORAGE_TREE_URI = "storage_tree_uri"
        private const val KEY_STORAGE_FOLDER_LABEL = "storage_folder_label"
        private const val KEY_LAST_SYNCED_MS = "last_synced_ms"

        private const val KEY_WIDGET_PREFIX = "widget_cd_"
        private const val KEY_WIDGET_THEME_PREFIX = "widget_th_"
        private const val KEY_TASKS_WIDGET_TAB_PREFIX = "tasks_widget_tab_"

        private const val KEY_TIMER_MODE = "timer_mode"
        private const val KEY_TIMER_PHASE = "timer_phase"
        private const val KEY_TIMER_CYCLE = "timer_cycle"
        private const val KEY_TIMER_RUNNING = "timer_running"
        private const val KEY_TIMER_TARGET_MS = "timer_target_ms"
        private const val KEY_TIMER_ACCUM_MS = "timer_accum_ms"
        private const val KEY_TIMER_STARTED_MS = "timer_started_ms"
        private const val KEY_TIMER_LABEL = "timer_label"
    }
}
