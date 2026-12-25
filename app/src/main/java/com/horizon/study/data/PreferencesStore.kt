package com.horizon.study.data

import android.content.Context
import android.content.SharedPreferences

class PreferencesStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun safeFloat(key: String, default: Float, min: Float, max: Float): Float =
        runCatching { prefs.getFloat(key, default) }.getOrDefault(default).safeFinite(default, min, max)

    private fun safeInt(key: String, default: Int): Int =
        runCatching { prefs.getInt(key, default) }.getOrDefault(default)

    private fun safeLong(key: String, default: Long): Long =
        runCatching { prefs.getLong(key, default) }.getOrDefault(default)

    private fun safeBoolean(key: String, default: Boolean): Boolean =
        runCatching { prefs.getBoolean(key, default) }.getOrDefault(default)

    private fun safeString(key: String, default: String? = null): String? =
        runCatching { prefs.getString(key, default) }.getOrDefault(default)

    fun isSeeded(): Boolean = safeBoolean(KEY_SEEDED, false)
    fun markSeeded() { runCatching { prefs.edit().putBoolean(KEY_SEEDED, true).apply() } }

    fun loadSettings(): AppSettings {
        val def = AppSettings()
        val legacyBlur = BlurIntensity.fromKey(
            safeString(KEY_BLUR_INTENSITY, BlurIntensity.STANDARD.key)
        )
        return AppSettings(
            themeMode = ThemeMode.fromKey(safeString(KEY_THEME_MODE, ThemeMode.DARK.key)),
            accentIndex = safeInt(KEY_ACCENT_INDEX, 0).coerceIn(0, 7),
            blurIntensity = legacyBlur,
            glassPreset = GlassPreset.fromKey(safeString(KEY_GLASS_PRESET, GlassPreset.DEFAULT_TOPR.key)),
            syncBarToAllUi = safeBoolean(KEY_SYNC_BAR_TO_ALL, true),
            autoContrastLock = safeBoolean(KEY_AUTO_CONTRAST_LOCK, true),
            glassOpacity = safeFloat(KEY_GLASS_OPACITY, 0.42f, 0.08f, 0.96f),
            strongGlassOpacity = safeFloat(KEY_STRONG_GLASS_OPACITY, 0.78f, 0.20f, 0.98f),
            blurRadiusDp = safeFloat(KEY_BLUR_RADIUS_DP, 0f, 0f, 60f),
            barOpacity = safeFloat(KEY_BAR_OPACITY, 0.23f, 0.12f, 0.98f),
            lensEnabled = safeBoolean(KEY_LENS_ENABLED, true),
            lensBendStrength = safeFloat(KEY_LENS_BEND, 1.0f, 0f, 1f),
            glassThickness = safeFloat(KEY_GLASS_THICKNESS, 0.36f, 0f, 1f),
            chromaticDispersion = safeFloat(KEY_CHROMATIC_DISP, 1.0f, 0f, 1f),
            lensMagnification = safeFloat(KEY_LENS_MAG, 1.2f, 0.95f, 1.25f),
            lensOnCardsBevel = safeBoolean(KEY_LENS_CARDS_BEVEL, true),
            iconGlow3d = safeBoolean(KEY_ICON_GLOW_3D, true),
            iconDepth3d = safeFloat(KEY_ICON_DEPTH_3D, 0.72f, 0f, 1f),
            cardDepth3d = safeFloat(KEY_CARD_DEPTH_3D, 0.87f, 0f, 1f),
            barDepth3d = safeFloat(KEY_BAR_DEPTH_3D, 1.0f, 0f, 1f),
            borderGlow = safeFloat(KEY_BORDER_GLOW, 1.5f, 0f, 1.5f),
            iconGlowStrength = safeFloat(KEY_ICON_GLOW_STRENGTH, 0.74f, 0f, 1.5f),
            lightAngleDeg = safeFloat(KEY_LIGHT_ANGLE, 234.24f, 0f, 360f),
            cornerScale = safeFloat(KEY_CORNER_SCALE, 1.4f, 0.45f, 1.45f),
            borderWidthDp = safeFloat(KEY_BORDER_WIDTH_DP, 1.23f, 0.4f, 3.4f),
            customAccentArgb = safeLong(KEY_CUSTOM_ACCENT, -15516054L),
            customBgTopArgb = safeLong(KEY_CUSTOM_BG_TOP, -16184556L),
            customBgMidArgb = safeLong(KEY_CUSTOM_BG_MID, -16777216L),
            customBgBottomArgb = safeLong(KEY_CUSTOM_BG_BOTTOM, -16777216L),
            gradientAngleDeg = safeFloat(KEY_GRADIENT_ANGLE, 347.22f, 0f, 360f),
            gradientCenterStop = safeFloat(KEY_GRADIENT_CENTER, 0.44f, 0.10f, 0.90f),
            gradientIntensity = safeFloat(KEY_GRADIENT_INTENSITY, 0.33f, 0f, 1.5f),
            cardTintMode = CardTintMode.fromKey(safeString(KEY_CARD_TINT_MODE, CardTintMode.SILVER.key)),
            pressMorph = safeFloat("fx_morph", 0.85f, 0f, 1f),
            animSpeed = safeFloat("fx_speed", 1.1f, 0.5f, 2.0f),
            outerGlow = safeFloat("fx_glow", 0.02f, 0f, 1f),
            scrollEdgeEnabled = safeBoolean("se_enabled", true),
            scrollEdgeHorizontal = safeBoolean("se_horiz", false),
            scrollEdgeDirection = safeFloat("se_dir", 0.1f, -1f, 1f),
            scrollEdgeIntensity = safeFloat("se_intensity", 0.52f, 0f, 1f),
            scrollEdgeMorph = safeFloat("se_morph", 0.64f, 0f, 1f),
            scrollEdgeBlur = safeFloat("se_blur", 1.0f, 0f, 1f),
            scrollEdgeBend = safeFloat("se_bend", 0.4f, 0f, 1f),
            scrollEdgeSizeDp = safeFloat("se_size_dp", 54.77f, 18f, 96f),
            scrollEdgeDepth = safeFloat("se_depth", 0.47f, 0f, 1f),
            scrollEdgeFade = safeFloat("se_fade", 1.0f, 0f, 1f),
            selectorStyle = readShapeStyle("sh_sel", def.selectorStyle),
            barStyle = readShapeStyle("sh_bar", def.barStyle),
            boxStyle = readShapeStyle("sh_box", def.boxStyle),
            switchStyle = readShapeStyle("sh_sw", def.switchStyle),
            controlStyle = readShapeStyle("sh_ctl", def.controlStyle),
            widgetStyle = readShapeStyle("sh_wdg", def.widgetStyle),
            liveBgEnabled = safeBoolean(KEY_LIVE_BG_ENABLED, true),
            liveBgStyle = LiveBgStyle.fromKey(safeString(KEY_LIVE_BG_STYLE, LiveBgStyle.MESH.key)),
            liveBgIntensity = safeFloat(KEY_LIVE_BG_INTENSITY, 0f, 0f, 1f),
            liveBgSpeed = safeFloat(KEY_LIVE_BG_SPEED, 0.2f, 0.2f, 2.0f),
            showAmbientOrbs = safeBoolean(KEY_AMBIENT_ORBS, false),
            orbIntensity = safeFloat(KEY_ORB_INTENSITY, 0.35f, 0f, 1f),
            motionStyle = MotionStyle.fromKey(safeString(KEY_MOTION_STYLE, MotionStyle.CINEMATIC.key)),
            tabTransitionStyle = TabTransitionStyle.fromKey(safeString(KEY_TAB_TRANSITION, TabTransitionStyle.FOLD.key)),
            staggerCards = safeBoolean(KEY_STAGGER_CARDS, true),
            tickBurstEnabled = safeBoolean(KEY_TICK_BURST, true),
            rollingDigits = safeBoolean(KEY_ROLLING_DIGITS, true),
            ambientAnimsEnabled = safeBoolean("fx_ambient_anims", false),
            sheenSweepEnabled = safeBoolean("fx_sheen_enabled", false),
            glassSheenSweep = safeFloat(KEY_SHEEN_SWEEP, 0.86f, 0f, 1f),
            densityScale = safeFloat(KEY_DENSITY_SCALE, 1.11f, 0.85f, 1.15f),
            bounceStrength = safeFloat(KEY_BOUNCE_STRENGTH, 1.0f, 0f, 1f),
            barSeparationStyle = BarSeparationStyle.fromKey(
                safeString(KEY_BAR_SEPARATION, BarSeparationStyle.ULTRA_FROST.key)
            ),
            stdFocusMin = safeInt(KEY_STD_FOCUS, 25).coerceIn(5, 180),
            stdShortBreakMin = safeInt(KEY_STD_SHORT, 5).coerceIn(1, 60),
            stdLongBreakMin = safeInt(KEY_STD_LONG, 15).coerceIn(5, 90),
            customFocusMin = safeInt(KEY_CUSTOM_FOCUS, 45).coerceIn(1, 240),
            customShortBreakMin = safeInt(KEY_CUSTOM_SHORT, 10).coerceIn(1, 120),
            customLongBreakMin = safeInt(KEY_CUSTOM_LONG, 20).coerceIn(1, 120),
            cyclesBeforeLong = safeInt(KEY_CYCLES_LONG, 4).coerceIn(1, 12),
            autoStartBreaks = safeBoolean(KEY_AUTO_START_BREAK, false),
            enableHaptics = safeBoolean(KEY_HAPTICS, true),
            enableSound = safeBoolean(KEY_SOUND, true),
            keepScreenOn = safeBoolean(KEY_KEEP_SCREEN_ON, true),
            widgetThemeMode = ThemeMode.fromKey(
                safeString(KEY_WIDGET_THEME, ThemeMode.DARK.key)
            ),
            widgetGlassOpacity = safeFloat(KEY_WIDGET_OPACITY, 0.88f, 0.45f, 1f),
            defaultWidgetCountdownId = safeString(KEY_DEFAULT_WIDGET_COUNTDOWN, null),
            dailyReminderEnabled = safeBoolean(KEY_REMINDER_ENABLED, true),
            dailyReminderHour = safeInt(KEY_REMINDER_HOUR, 22).coerceIn(0, 23),
            dailyReminderMinute = safeInt(KEY_REMINDER_MINUTE, 0).coerceIn(0, 59),
            storageTreeUri = safeString(KEY_STORAGE_TREE_URI, null),
            storageFolderLabel = safeString(KEY_STORAGE_FOLDER_LABEL, null),
            lastSyncedAtMs = safeLong(KEY_LAST_SYNCED_MS, 0L)
        )
    }

    private fun readShapeStyle(p: String, d: ShapeGlassStyle): ShapeGlassStyle = ShapeGlassStyle(
        glassThickness = safeFloat("${p}_th", d.glassThickness, 0f, 1f),
        opacity = safeFloat("${p}_op", d.opacity, 0.08f, 0.98f),
        blurDp = safeFloat("${p}_bl", d.blurDp, 0f, 36f),
        depth3d = safeFloat("${p}_dp", d.depth3d, 0f, 1f),
        innerLight = safeFloat("${p}_lt", d.innerLight, 0f, 1.4f),
        outerGlow = safeFloat("${p}_og", d.outerGlow, 0f, 1f),
        bend = safeFloat("${p}_bd", d.bend, 0f, 1f),
        dispersion = safeFloat("${p}_ds", d.dispersion, 0f, 1f),
        magnification = safeFloat("${p}_mg", d.magnification, 0.95f, 1.25f),
        borderWidthDp = safeFloat("${p}_bw", d.borderWidthDp, 0.4f, 3.4f),
        cornerScale = safeFloat("${p}_cs", d.cornerScale, 0.45f, 1.45f),
        tintMix = safeFloat("${p}_tm", d.tintMix, 0f, 1f),
        bounce = safeFloat("${p}_bn", d.bounce, 0f, 1f),
        pressMorph = safeFloat("${p}_pm", d.pressMorph, 0f, 1f),
        ripple = safeFloat("${p}_rp", d.ripple, 0f, 1f)
    )

    private fun android.content.SharedPreferences.Editor.putShapeStyle(p: String, raw: ShapeGlassStyle): SharedPreferences.Editor {
        val s = raw.sanitized()
        return this
            .putFloat("${p}_th", s.glassThickness)
            .putFloat("${p}_op", s.opacity)
            .putFloat("${p}_bl", s.blurDp)
            .putFloat("${p}_dp", s.depth3d)
            .putFloat("${p}_lt", s.innerLight)
            .putFloat("${p}_og", s.outerGlow)
            .putFloat("${p}_bd", s.bend)
            .putFloat("${p}_ds", s.dispersion)
            .putFloat("${p}_mg", s.magnification)
            .putFloat("${p}_bw", s.borderWidthDp)
            .putFloat("${p}_cs", s.cornerScale)
            .putFloat("${p}_tm", s.tintMix)
            .putFloat("${p}_bn", s.bounce)
            .putFloat("${p}_pm", s.pressMorph)
            .putFloat("${p}_rp", s.ripple)
    }

    fun saveSettings(raw: AppSettings) {
        val s = raw.copy(
            glassOpacity = raw.glassOpacity.safeFinite(0.42f, 0.08f, 0.96f),
            strongGlassOpacity = raw.strongGlassOpacity.safeFinite(0.78f, 0.20f, 0.98f),
            blurRadiusDp = raw.blurRadiusDp.safeFinite(0f, 0f, 60f),
            barOpacity = raw.barOpacity.safeFinite(0.23f, 0.12f, 0.98f),
            lensBendStrength = raw.lensBendStrength.safeFinite(1.0f, 0f, 1f),
            glassThickness = raw.glassThickness.safeFinite(0.36f, 0f, 1f),
            chromaticDispersion = raw.chromaticDispersion.safeFinite(1.0f, 0f, 1f),
            lensMagnification = raw.lensMagnification.safeFinite(1.2f, 0.95f, 1.25f),
            iconDepth3d = raw.iconDepth3d.safeFinite(0.72f, 0f, 1f),
            cardDepth3d = raw.cardDepth3d.safeFinite(0.87f, 0f, 1f),
            barDepth3d = raw.barDepth3d.safeFinite(1.0f, 0f, 1f),
            borderGlow = raw.borderGlow.safeFinite(1.5f, 0f, 1.5f),
            iconGlowStrength = raw.iconGlowStrength.safeFinite(0.74f, 0f, 1.5f),
            lightAngleDeg = raw.lightAngleDeg.safeFinite(234.24f, 0f, 360f),
            cornerScale = raw.cornerScale.safeFinite(1.4f, 0.45f, 1.45f),
            borderWidthDp = raw.borderWidthDp.safeFinite(1.23f, 0.4f, 3.4f),
            gradientAngleDeg = raw.gradientAngleDeg.safeFinite(347.22f, 0f, 360f),
            gradientCenterStop = raw.gradientCenterStop.safeFinite(0.44f, 0.10f, 0.90f),
            gradientIntensity = raw.gradientIntensity.safeFinite(0.33f, 0f, 1.5f),
            pressMorph = raw.pressMorph.safeFinite(0.85f, 0f, 1f),
            animSpeed = raw.animSpeed.safeFinite(1.1f, 0.5f, 2.0f),
            outerGlow = raw.outerGlow.safeFinite(0.02f, 0f, 1f),
            scrollEdgeDirection = raw.scrollEdgeDirection.safeFinite(0.1f, -1f, 1f),
            scrollEdgeIntensity = raw.scrollEdgeIntensity.safeFinite(0.52f, 0f, 1f),
            scrollEdgeMorph = raw.scrollEdgeMorph.safeFinite(0.64f, 0f, 1f),
            scrollEdgeBlur = raw.scrollEdgeBlur.safeFinite(1.0f, 0f, 1f),
            scrollEdgeBend = raw.scrollEdgeBend.safeFinite(0.4f, 0f, 1f),
            scrollEdgeSizeDp = raw.scrollEdgeSizeDp.safeFinite(54.77f, 18f, 96f),
            scrollEdgeDepth = raw.scrollEdgeDepth.safeFinite(0.47f, 0f, 1f),
            scrollEdgeFade = raw.scrollEdgeFade.safeFinite(1.0f, 0f, 1f),
            liveBgIntensity = raw.liveBgIntensity.safeFinite(0f, 0f, 1f),
            liveBgSpeed = raw.liveBgSpeed.safeFinite(0.2f, 0.2f, 2.0f),
            orbIntensity = raw.orbIntensity.safeFinite(0.35f, 0f, 1f),
            glassSheenSweep = raw.glassSheenSweep.safeFinite(0.86f, 0f, 1f),
            densityScale = raw.densityScale.safeFinite(1.11f, 0.85f, 1.15f),
            bounceStrength = raw.bounceStrength.safeFinite(1.0f, 0f, 1f),
            widgetGlassOpacity = raw.widgetGlassOpacity.safeFinite(0.88f, 0.45f, 1f),
            selectorStyle = raw.selectorStyle.sanitized(),
            barStyle = raw.barStyle.sanitized(),
            boxStyle = raw.boxStyle.sanitized(),
            switchStyle = raw.switchStyle.sanitized(),
            controlStyle = raw.controlStyle.sanitized(),
            widgetStyle = raw.widgetStyle.sanitized()
        )
        runCatching {
            prefs.edit()
                .putString(KEY_THEME_MODE, s.themeMode.key)
                .putInt(KEY_ACCENT_INDEX, s.accentIndex)
                .putString(KEY_BLUR_INTENSITY, s.blurIntensity.key)
                .putString(KEY_GLASS_PRESET, s.glassPreset.key)
                .putBoolean(KEY_SYNC_BAR_TO_ALL, s.syncBarToAllUi)
                .putBoolean(KEY_AUTO_CONTRAST_LOCK, s.autoContrastLock)
                .putFloat(KEY_GLASS_OPACITY, s.glassOpacity)
                .putFloat(KEY_STRONG_GLASS_OPACITY, s.strongGlassOpacity)
                .putFloat(KEY_BLUR_RADIUS_DP, s.blurRadiusDp)
                .putFloat(KEY_BAR_OPACITY, s.barOpacity)
                .putBoolean(KEY_LENS_ENABLED, s.lensEnabled)
                .putFloat(KEY_LENS_BEND, s.lensBendStrength)
                .putFloat(KEY_GLASS_THICKNESS, s.glassThickness)
                .putFloat(KEY_CHROMATIC_DISP, s.chromaticDispersion)
                .putFloat(KEY_LENS_MAG, s.lensMagnification)
                .putBoolean(KEY_LENS_CARDS_BEVEL, s.lensOnCardsBevel)
                .putBoolean(KEY_ICON_GLOW_3D, s.iconGlow3d)
                .putFloat(KEY_ICON_DEPTH_3D, s.iconDepth3d)
                .putFloat(KEY_CARD_DEPTH_3D, s.cardDepth3d)
                .putFloat(KEY_BAR_DEPTH_3D, s.barDepth3d)
                .putFloat(KEY_BORDER_GLOW, s.borderGlow)
                .putFloat(KEY_ICON_GLOW_STRENGTH, s.iconGlowStrength)
                .putFloat(KEY_LIGHT_ANGLE, s.lightAngleDeg)
                .putFloat(KEY_CORNER_SCALE, s.cornerScale)
                .putFloat(KEY_BORDER_WIDTH_DP, s.borderWidthDp)
                .putLong(KEY_CUSTOM_ACCENT, s.customAccentArgb)
                .putLong(KEY_CUSTOM_BG_TOP, s.customBgTopArgb)
                .putLong(KEY_CUSTOM_BG_MID, s.customBgMidArgb)
                .putLong(KEY_CUSTOM_BG_BOTTOM, s.customBgBottomArgb)
                .putFloat(KEY_GRADIENT_ANGLE, s.gradientAngleDeg)
                .putFloat(KEY_GRADIENT_CENTER, s.gradientCenterStop)
                .putFloat(KEY_GRADIENT_INTENSITY, s.gradientIntensity)
                .putString(KEY_CARD_TINT_MODE, s.cardTintMode.key)
                .putFloat("fx_morph", s.pressMorph)
                .putFloat("fx_speed", s.animSpeed)
                .putFloat("fx_glow", s.outerGlow)
                .putBoolean("se_enabled", s.scrollEdgeEnabled)
                .putBoolean("se_horiz", s.scrollEdgeHorizontal)
                .putFloat("se_dir", s.scrollEdgeDirection)
                .putFloat("se_intensity", s.scrollEdgeIntensity)
                .putFloat("se_morph", s.scrollEdgeMorph)
                .putFloat("se_blur", s.scrollEdgeBlur)
                .putFloat("se_bend", s.scrollEdgeBend)
                .putFloat("se_size_dp", s.scrollEdgeSizeDp)
                .putFloat("se_depth", s.scrollEdgeDepth)
                .putFloat("se_fade", s.scrollEdgeFade)
                .putShapeStyle("sh_sel", s.selectorStyle)
                .putShapeStyle("sh_bar", s.barStyle)
                .putShapeStyle("sh_box", s.boxStyle)
                .putShapeStyle("sh_sw", s.switchStyle)
                .putShapeStyle("sh_ctl", s.controlStyle)
                .putShapeStyle("sh_wdg", s.widgetStyle)
                .putBoolean(KEY_LIVE_BG_ENABLED, s.liveBgEnabled)
                .putString(KEY_LIVE_BG_STYLE, s.liveBgStyle.key)
                .putFloat(KEY_LIVE_BG_INTENSITY, s.liveBgIntensity)
                .putFloat(KEY_LIVE_BG_SPEED, s.liveBgSpeed)
                .putBoolean(KEY_AMBIENT_ORBS, s.showAmbientOrbs)
                .putFloat(KEY_ORB_INTENSITY, s.orbIntensity)
                .putString(KEY_MOTION_STYLE, s.motionStyle.key)
                .putString(KEY_TAB_TRANSITION, s.tabTransitionStyle.key)
                .putBoolean(KEY_STAGGER_CARDS, s.staggerCards)
                .putBoolean(KEY_TICK_BURST, s.tickBurstEnabled)
                .putBoolean(KEY_ROLLING_DIGITS, s.rollingDigits)
                .putBoolean("fx_ambient_anims", s.ambientAnimsEnabled)
                .putBoolean("fx_sheen_enabled", s.sheenSweepEnabled)
                .putFloat(KEY_SHEEN_SWEEP, s.glassSheenSweep)
                .putFloat(KEY_DENSITY_SCALE, s.densityScale)
                .putFloat(KEY_BOUNCE_STRENGTH, s.bounceStrength)
                .putString(KEY_BAR_SEPARATION, s.barSeparationStyle.key)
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
    }

    fun setDefaultWidgetCountdown(id: String?) {
        runCatching { prefs.edit().putString(KEY_DEFAULT_WIDGET_COUNTDOWN, id).apply() }
    }

    fun getDefaultWidgetCountdown(): String? = safeString(KEY_DEFAULT_WIDGET_COUNTDOWN, null)

    fun setWidgetCountdown(appWidgetId: Int, countdownId: String) {
        runCatching { prefs.edit().putString("$KEY_WIDGET_PREFIX$appWidgetId", countdownId).apply() }
    }

    fun getWidgetCountdown(appWidgetId: Int): String? = safeString("$KEY_WIDGET_PREFIX$appWidgetId", null)

    fun setWidgetTheme(appWidgetId: Int, mode: ThemeMode) {
        runCatching { prefs.edit().putString("$KEY_WIDGET_THEME_PREFIX$appWidgetId", mode.key).apply() }
    }

    fun getWidgetTheme(appWidgetId: Int): ThemeMode {
        val raw = safeString("$KEY_WIDGET_THEME_PREFIX$appWidgetId", null)
        return if (raw != null) ThemeMode.fromKey(raw)
        else ThemeMode.fromKey(safeString(KEY_WIDGET_THEME, ThemeMode.DARK.key))
    }

    fun clearWidget(appWidgetId: Int) {
        runCatching {
            prefs.edit()
                .remove("$KEY_WIDGET_PREFIX$appWidgetId")
                .remove("$KEY_WIDGET_THEME_PREFIX$appWidgetId")
                .remove("$KEY_TASKS_WIDGET_TAB_PREFIX$appWidgetId")
                .apply()
        }
    }

    fun setTasksWidgetTab(appWidgetId: Int, tabIndex: Int) {
        runCatching { prefs.edit().putInt("$KEY_TASKS_WIDGET_TAB_PREFIX$appWidgetId", tabIndex.coerceIn(0, 2)).apply() }
    }

    fun getTasksWidgetTab(appWidgetId: Int): Int =
        safeInt("$KEY_TASKS_WIDGET_TAB_PREFIX$appWidgetId", 0).coerceIn(0, 2)

    fun loadTimerSnapshot(): TimerSnapshot {
        return TimerSnapshot(
            mode = safeInt(KEY_TIMER_MODE, 0).coerceIn(0, 3),
            phase = safeInt(KEY_TIMER_PHASE, 0).coerceIn(0, 3),
            cycle = safeInt(KEY_TIMER_CYCLE, 1).coerceAtLeast(1),
            isRunning = safeBoolean(KEY_TIMER_RUNNING, false),
            targetDurationMs = safeLong(KEY_TIMER_TARGET_MS, 25 * 60_000L).coerceAtLeast(0L),
            accumulatedMs = safeLong(KEY_TIMER_ACCUM_MS, 0L).coerceAtLeast(0L),
            startedAtMs = safeLong(KEY_TIMER_STARTED_MS, 0L).coerceAtLeast(0L),
            activeLabel = safeString(KEY_TIMER_LABEL, "Deep Focus") ?: "Deep Focus"
        )
    }

    fun saveTimerSnapshot(t: TimerSnapshot) {
        runCatching {
            prefs.edit()
                .putInt(KEY_TIMER_MODE, t.mode.coerceIn(0, 3))
                .putInt(KEY_TIMER_PHASE, t.phase.coerceIn(0, 3))
                .putInt(KEY_TIMER_CYCLE, t.cycle.coerceAtLeast(1))
                .putBoolean(KEY_TIMER_RUNNING, t.isRunning)
                .putLong(KEY_TIMER_TARGET_MS, t.targetDurationMs.coerceAtLeast(0L))
                .putLong(KEY_TIMER_ACCUM_MS, t.accumulatedMs.coerceAtLeast(0L))
                .putLong(KEY_TIMER_STARTED_MS, t.startedAtMs.coerceAtLeast(0L))
                .putString(KEY_TIMER_LABEL, t.activeLabel)
                .apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "horizon_prefs"
        private const val KEY_SEEDED = "seeded_v1"

        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ACCENT_INDEX = "accent_index"
        private const val KEY_BLUR_INTENSITY = "blur_intensity"
        private const val KEY_GLASS_PRESET = "glass_preset"
        private const val KEY_SYNC_BAR_TO_ALL = "sync_bar_to_all_ui"
        private const val KEY_AUTO_CONTRAST_LOCK = "auto_contrast_lock"
        private const val KEY_GLASS_OPACITY = "glass_opacity"
        private const val KEY_STRONG_GLASS_OPACITY = "strong_glass_opacity"
        private const val KEY_BLUR_RADIUS_DP = "blur_radius_dp"
        private const val KEY_BAR_OPACITY = "bar_opacity"
        private const val KEY_LENS_ENABLED = "lens_enabled"
        private const val KEY_LENS_BEND = "lens_bend_strength"
        private const val KEY_GLASS_THICKNESS = "glass_thickness"
        private const val KEY_CHROMATIC_DISP = "chromatic_dispersion"
        private const val KEY_LENS_MAG = "lens_magnification"
        private const val KEY_LENS_CARDS_BEVEL = "lens_on_cards_bevel"
        private const val KEY_ICON_GLOW_3D = "icon_glow_3d"
        private const val KEY_ICON_DEPTH_3D = "icon_depth_3d"
        private const val KEY_CARD_DEPTH_3D = "card_depth_3d"
        private const val KEY_BAR_DEPTH_3D = "bar_depth_3d"
        private const val KEY_BORDER_GLOW = "border_glow"
        private const val KEY_ICON_GLOW_STRENGTH = "icon_glow_strength"
        private const val KEY_LIGHT_ANGLE = "light_angle_deg"
        private const val KEY_CORNER_SCALE = "corner_scale"
        private const val KEY_BORDER_WIDTH_DP = "border_width_dp"
        private const val KEY_CUSTOM_ACCENT = "custom_accent_argb"
        private const val KEY_CUSTOM_BG_TOP = "custom_bg_top_argb"
        private const val KEY_CUSTOM_BG_MID = "custom_bg_mid_argb"
        private const val KEY_CUSTOM_BG_BOTTOM = "custom_bg_bottom_argb"
        private const val KEY_GRADIENT_ANGLE = "gradient_angle_deg"
        private const val KEY_GRADIENT_CENTER = "gradient_center_stop"
        private const val KEY_GRADIENT_INTENSITY = "gradient_intensity"
        private const val KEY_CARD_TINT_MODE = "card_tint_mode"
        private const val KEY_LIVE_BG_ENABLED = "live_bg_enabled"
        private const val KEY_LIVE_BG_STYLE = "live_bg_style"
        private const val KEY_LIVE_BG_INTENSITY = "live_bg_intensity"
        private const val KEY_LIVE_BG_SPEED = "live_bg_speed"
        private const val KEY_AMBIENT_ORBS = "ambient_orbs"
        private const val KEY_ORB_INTENSITY = "orb_intensity"
        private const val KEY_MOTION_STYLE = "motion_style"
        private const val KEY_TAB_TRANSITION = "tab_transition_style"
        private const val KEY_STAGGER_CARDS = "stagger_cards"
        private const val KEY_TICK_BURST = "tick_burst_enabled"
        private const val KEY_ROLLING_DIGITS = "rolling_digits"
        private const val KEY_SHEEN_SWEEP = "glass_sheen_sweep"
        private const val KEY_DENSITY_SCALE = "density_scale"
        private const val KEY_BOUNCE_STRENGTH = "bounce_strength"
        private const val KEY_BAR_SEPARATION = "bar_separation"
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
