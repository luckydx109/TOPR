package com.horizon.study.data

import androidx.compose.runtime.Immutable

@Immutable
data class CountdownItem(
    val id: String,
    val title: String,
    val category: String,
    val startEpochMs: Long,
    val targetEpochMs: Long,
    val accentIndex: Int,
    val isPinnedToWidget: Boolean,
    val createdAtMs: Long
)

@Immutable
data class TopicAttachment(
    val id: String,
    val topicId: String, // Owner ID (topic ID or subtopic ID)
    val type: String, // "text", "image", or "doodle"
    val title: String,
    val textContent: String,
    val imagePath: String,
    val createdAtMs: Long
) {
    val isImage: Boolean get() = type == "image" || type == "doodle"
    val isDoodle: Boolean get() = type == "doodle"
}

@Immutable
data class SubtopicItem(
    val id: String,
    val topicId: String,
    val name: String,
    val isCompleted: Boolean,
    val orderIndex: Int,
    val attachments: List<TopicAttachment> = emptyList()
) {
    val noteCount: Int get() = attachments.size
}

@Immutable
data class TopicItem(
    val id: String,
    val chapterId: String,
    val name: String,
    val isCompleted: Boolean,
    val orderIndex: Int,
    val attachments: List<TopicAttachment> = emptyList(),
    val subtopics: List<SubtopicItem> = emptyList()
) {
    val effectiveCompleted: Boolean
        get() = if (subtopics.isEmpty()) isCompleted else subtopics.all { it.isCompleted }
    val completedSubtopicsCount: Int get() = subtopics.count { it.isCompleted }
    val progressFraction: Float
        get() = if (subtopics.isEmpty()) {
            if (isCompleted) 1f else 0f
        } else {
            completedSubtopicsCount.toFloat() / subtopics.size.toFloat()
        }
    val textNoteCount: Int get() = attachments.count { !it.isImage }
    val imageCount: Int get() = attachments.count { it.isImage }
}

@Immutable
data class ChapterItem(
    val id: String,
    val subjectId: String,
    val name: String,
    val isCompleted: Boolean,
    val orderIndex: Int,
    val topics: List<TopicItem> = emptyList()
) {
    val completedTopicsCount: Int get() = topics.count { it.effectiveCompleted }
    val totalTopicsCount: Int get() = topics.size
    val effectiveCompleted: Boolean
        get() = if (topics.isEmpty()) isCompleted else topics.all { it.effectiveCompleted }
    val progressFraction: Float
        get() = if (topics.isEmpty()) {
            if (isCompleted) 1f else 0f
        } else {
            completedTopicsCount.toFloat() / totalTopicsCount.toFloat()
        }
}

@Immutable
data class SubjectItem(
    val id: String,
    val name: String,
    val accentIndex: Int,
    val isCompleted: Boolean,
    val orderIndex: Int,
    val chapters: List<ChapterItem> = emptyList()
) {
    val totalTopicsCount: Int get() = chapters.sumOf { it.totalTopicsCount }
    val completedTopicsCount: Int get() = chapters.sumOf { it.completedTopicsCount }
    val completedChaptersCount: Int get() = chapters.count { it.effectiveCompleted }
    val effectiveCompleted: Boolean
        get() = if (chapters.isEmpty()) isCompleted else chapters.all { it.effectiveCompleted }
    val progressFraction: Float
        get() = when {
            chapters.isEmpty() -> if (isCompleted) 1f else 0f
            totalTopicsCount > 0 -> completedTopicsCount.toFloat() / totalTopicsCount.toFloat()
            else -> completedChaptersCount.toFloat() / chapters.size.toFloat()
        }
}

@Immutable
data class DailyReviewEntry(
    val dateKey: String,
    val content: String,
    val mood: Int,
    val updatedAtMs: Long
)

@Immutable
data class FocusSessionRecord(
    val id: String,
    val dateKey: String,
    val mode: Int,
    val durationMinutes: Int,
    val label: String,
    val completedAtMs: Long
)

@Immutable
data class TimerSnapshot(
    val mode: Int = 0,
    val phase: Int = 0,
    val cycle: Int = 1,
    val isRunning: Boolean = false,
    val targetDurationMs: Long = 25 * 60_000L,
    val accumulatedMs: Long = 0L,
    val startedAtMs: Long = 0L,
    val activeLabel: String = "Deep Focus",
    val completedSessionsToday: Int = 0
)

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light Glass"),
    DARK("dark", "Dark Glass");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: DARK
    }
}

enum class BlurIntensity(val key: String, val label: String, val radiusDp: Float) {
    SUBTLE("subtle", "Subtle", 22f),
    STANDARD("standard", "Standard", 38f),
    RICH("rich", "Rich", 56f);

    companion object {
        fun fromKey(key: String?): BlurIntensity = entries.firstOrNull { it.key == key } ?: STANDARD
    }
}

enum class GlassPreset(val key: String, val label: String, val isLightTemplate: Boolean = false) {
    DEFAULT_TOPR("default_topr", "Default", false),
    MINIMAL("minimal", "Minimal", false),
    LOGO_GRAPHITE("logo", "Logo", false),
    DEEP_OBSIDIAN("deep_obsidian", "Obsidian", false),
    EMERALD_CLEAR("emerald_clear", "Crystal", false),
    THICK_LENS("thick_lens", "Lens", false),
    NEBULA_INDIGO("nebula_indigo", "Nebula", false),
    FROSTED_MIST("frosted_mist", "Frost", true),
    IOS_DAYLIGHT("ios_daylight", "Daylight", true),
    PEARL_SAGE("pearl_sage", "Pearl", true),
    WARM_SAND("warm_sand", "Sand", true);

    companion object {
        fun fromKey(key: String?): GlassPreset = entries.firstOrNull { it.key == key } ?: DEFAULT_TOPR
    }
}

enum class MotionStyle(val key: String, val label: String) {
    CRISP("crisp", "Snappy"),
    FLUID("fluid", "Fluid"),
    WATERY_BOUNCE("watery", "Liquid"),
    CINEMATIC("cinematic", "Cinematic");

    companion object {
        fun fromKey(key: String?): MotionStyle = entries.firstOrNull { it.key == key } ?: WATERY_BOUNCE
    }
}

enum class TabTransitionStyle(val key: String, val label: String) {
    CREATIVE("creative", "Unique"),
    MORPH("morph", "Morph"),
    FOLD("fold", "3D Fold"),
    SLIDE("slide", "Slide");

    companion object {
        fun fromKey(key: String?): TabTransitionStyle = entries.firstOrNull { it.key == key } ?: CREATIVE
    }
}

enum class BarSeparationStyle(val key: String, val label: String) {
    FROSTED_FLOAT("float", "Float"),
    ELEVATED_PILL("elevated", "Elevated"),
    ULTRA_FROST("ultra", "Ultra");

    companion object {
        fun fromKey(key: String?): BarSeparationStyle = entries.firstOrNull { it.key == key } ?: FROSTED_FLOAT
    }
}

enum class CardTintMode(val key: String, val label: String) {
    MATCH_THEME("match", "Theme"),
    PURE_GLASS("pure", "Clear"),
    EMERALD("emerald", "Tint"),
    SILVER("silver", "Silver");

    companion object {
        fun fromKey(key: String?): CardTintMode = entries.firstOrNull { it.key == key } ?: MATCH_THEME
    }
}

enum class LiveBgStyle(val key: String, val label: String) {
    AURORA("aurora", "Aurora"),
    MESH("mesh", "Mesh"),
    BOKEH("bokeh", "Bokeh"),
    SILK("silk", "Silk");

    companion object {
        fun fromKey(key: String?): LiveBgStyle = entries.firstOrNull { it.key == key } ?: AURORA
    }
}

@Immutable
data class ShapeGlassStyle(
    val glassThickness: Float = 0.62f, // 0..1: thick vs thin sculpted glass bevel
    val opacity: Float = 0.64f,        // 0.08..0.98: clear translucent vs heavy slab
    val blurDp: Float = 14f,           // 0..36: frosted backdrop blur / haze
    val depth3d: Float = 0.66f,        // 0..1: exterior shadow & underside depth
    val innerLight: Float = 0.72f,     // 0..1.4: top/directional specular inner glow
    val outerGlow: Float = 0.0f,       // 0..1: progressive outer rim halo (0 = OFF)
    val bend: Float = 0.48f,           // 0..1: optical edge light bend (NO waves!)
    val dispersion: Float = 0.25f,     // 0..1: subtle prism cyan/amber edge split
    val magnification: Float = 1.06f,  // 0.95..1.25: convex lens magnification factor
    val borderWidthDp: Float = 1.15f,  // 0.4..3.4: outer crisp glass border thickness
    val cornerScale: Float = 1.0f,     // 0.45..1.45: corner roundness multiplier
    val tintMix: Float = 0.12f,        // 0..1: neutral frost vs accent-tinted glass
    val bounce: Float = 0.60f,         // 0..1: progressive spring elasticity (0 = instant)
    val pressMorph: Float = 0.35f,     // 0..1: press squash/stretch deformation
    val ripple: Float = 0.42f          // 0..1: progressive touch ripple (low=off/soft, high=harsh)
)

private val DEFAULT_SHAPE_STYLE = ShapeGlassStyle(
    glassThickness = 0.5f,
    opacity = 0.08f,
    blurDp = 0f,
    depth3d = 1.0f,
    innerLight = 0f,
    outerGlow = 0f,
    bend = 0.01f,
    dispersion = 0.78f,
    magnification = 1.04f,
    borderWidthDp = 0.76f,
    cornerScale = 1.45f,
    tintMix = 0.98f,
    bounce = 0.61f,
    pressMorph = 0.61f,
    ripple = 0f
)

enum class ShapeCategory(val key: String, val label: String) {
    ALL("all", "All"),
    SELECTOR("selector", "Selector"),
    BARS("bars", "Bars"),
    BOXES("boxes", "Boxes"),
    SWITCHES("switches", "Switches"),
    CONTROLS("controls", "Controls"),
    WIDGETS("widgets", "Widgets")
}

@Immutable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentIndex: Int = 0,
    val blurIntensity: BlurIntensity = BlurIntensity.STANDARD,
    val glassPreset: GlassPreset = GlassPreset.DEFAULT_TOPR,
    // Master unified material switch: when true, Section Bar settings apply cleanly to ALL cards, buttons & icons
    val syncBarToAllUi: Boolean = true,
    // Automatic WCAG contrast protection so text never hides in dark or light mode
    val autoContrastLock: Boolean = true,
    // Surface & opacity controls
    val glassOpacity: Float = 0.42f,
    val strongGlassOpacity: Float = 0.78f,
    val blurRadiusDp: Float = 0f,
    val barOpacity: Float = 0.23f,
    // Real Optical Lens / Refraction controls (bottom section bar & preview)
    val lensEnabled: Boolean = true,
    val lensBendStrength: Float = 1.0f,
    val glassThickness: Float = 0.36f,
    val chromaticDispersion: Float = 1.0f,
    val lensMagnification: Float = 1.2f,
    val lensOnCardsBevel: Boolean = true,
    // Real 3D Depth, Edge Glow & Lighting Angle (soft seamless, zero fake circle)
    val iconGlow3d: Boolean = true,
    val iconDepth3d: Float = 0.72f,
    val cardDepth3d: Float = 0.87f,
    val barDepth3d: Float = 1.0f,
    val borderGlow: Float = 1.5f,
    val iconGlowStrength: Float = 0.74f,
    val lightAngleDeg: Float = 234.24f,
    val cornerScale: Float = 1.4f,
    val borderWidthDp: Float = 1.23f,
    // Background, Gradient, Custom Colors & Live Animated Backgrounds
    val customAccentArgb: Long = -15516054L,
    val customBgTopArgb: Long = -16184556L,
    val customBgMidArgb: Long = -16777216L,
    val customBgBottomArgb: Long = -16777216L,
    val gradientAngleDeg: Float = 347.22f,
    val gradientCenterStop: Float = 0.44f,
    val gradientIntensity: Float = 0.33f,
    val cardTintMode: CardTintMode = CardTintMode.SILVER,
    val liveBgEnabled: Boolean = true,
    val liveBgStyle: LiveBgStyle = LiveBgStyle.MESH,
    val liveBgIntensity: Float = 0f,
    val liveBgSpeed: Float = 0.2f,
    val showAmbientOrbs: Boolean = false,
    val orbIntensity: Float = 0.35f,
    // Motion, Creative Animations & Bar separation
    val motionStyle: MotionStyle = MotionStyle.CINEMATIC,
    val tabTransitionStyle: TabTransitionStyle = TabTransitionStyle.FOLD,
    val staggerCards: Boolean = true,
    val tickBurstEnabled: Boolean = true,
    val rollingDigits: Boolean = true,
    val ambientAnimsEnabled: Boolean = false,
    val sheenSweepEnabled: Boolean = false,
    val glassSheenSweep: Float = 0.86f,
    val densityScale: Float = 1.11f,
    val bounceStrength: Float = 1.0f,
    val pressMorph: Float = 0.85f,
    val animSpeed: Float = 1.1f,
    val outerGlow: Float = 0.02f,
    // Independent Scroll & Slide Liquid Glass settings (disconnected from bottom section bar)
    val scrollEdgeEnabled: Boolean = true,
    val scrollEdgeHorizontal: Boolean = false,
    val scrollEdgeDirection: Float = 0.1f,
    val scrollEdgeIntensity: Float = 0.52f,
    val scrollEdgeMorph: Float = 0.64f,
    val scrollEdgeBlur: Float = 1.0f,
    val scrollEdgeBend: Float = 0.4f,
    val scrollEdgeSizeDp: Float = 54.77f,
    val scrollEdgeDepth: Float = 0.47f,
    val scrollEdgeFade: Float = 1.0f,
    // Common Shape Material Categories (exact user-tuned Default profile)
    val selectorStyle: ShapeGlassStyle = DEFAULT_SHAPE_STYLE,
    val barStyle: ShapeGlassStyle = DEFAULT_SHAPE_STYLE,
    val boxStyle: ShapeGlassStyle = DEFAULT_SHAPE_STYLE,
    val switchStyle: ShapeGlassStyle = DEFAULT_SHAPE_STYLE,
    val controlStyle: ShapeGlassStyle = DEFAULT_SHAPE_STYLE,
    val widgetStyle: ShapeGlassStyle = DEFAULT_SHAPE_STYLE,
    val barSeparationStyle: BarSeparationStyle = BarSeparationStyle.ULTRA_FROST,
    // Study timer & app prefs
    val stdFocusMin: Int = 25,
    val stdShortBreakMin: Int = 5,
    val stdLongBreakMin: Int = 15,
    val customFocusMin: Int = 45,
    val customShortBreakMin: Int = 10,
    val customLongBreakMin: Int = 20,
    val cyclesBeforeLong: Int = 4,
    val autoStartBreaks: Boolean = false,
    val enableHaptics: Boolean = true,
    val enableSound: Boolean = true,
    val keepScreenOn: Boolean = true,
    val widgetThemeMode: ThemeMode = ThemeMode.DARK,
    val widgetGlassOpacity: Float = 0.88f,
    val defaultWidgetCountdownId: String? = null,
    val dailyReminderEnabled: Boolean = true,
    val dailyReminderHour: Int = 22,
    val dailyReminderMinute: Int = 0,
    val storageTreeUri: String? = null,
    val storageFolderLabel: String? = null,
    val lastSyncedAtMs: Long = 0L
)

@Immutable
data class TaskItem(
    val id: String,
    val kind: String, // "task" or "todo"
    val title: String,
    val isCompleted: Boolean,
    val priority: Int = 1, // 0=Low, 1=Normal, 2=High
    val dueDateKey: String = "", // optional YYYY-MM-DD
    val createdAtMs: Long
) {
    val isTodo: Boolean get() = kind == "todo"
}

@Immutable
data class QuickNoteItem(
    val id: String,
    val title: String,
    val content: String,
    val updatedAtMs: Long
)

@Immutable
data class HorizonUiState(
    val countdowns: List<CountdownItem> = emptyList(),
    val subjects: List<SubjectItem> = emptyList(),
    val reviews: List<DailyReviewEntry> = emptyList(),
    val focusSessions: List<FocusSessionRecord> = emptyList(),
    val tasks: List<TaskItem> = emptyList(),
    val quickNotes: List<QuickNoteItem> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val timer: TimerSnapshot = TimerSnapshot(),
    val isLoaded: Boolean = false
)

/** Ensures NaN or Infinite floats never leak into Compose layout or AGSL shaders. */
fun Float.safeFinite(default: Float, min: Float, max: Float): Float =
    if (isFinite()) coerceIn(min, max) else default.coerceIn(min, max)

fun ShapeGlassStyle.sanitized(): ShapeGlassStyle = copy(
    glassThickness = glassThickness.safeFinite(0.5f, 0f, 1f),
    opacity = opacity.safeFinite(0.5f, 0.08f, 0.98f),
    blurDp = blurDp.safeFinite(0f, 0f, 36f),
    depth3d = depth3d.safeFinite(0.5f, 0f, 1f),
    innerLight = innerLight.safeFinite(0.5f, 0f, 1.4f),
    outerGlow = outerGlow.safeFinite(0f, 0f, 1f),
    bend = bend.safeFinite(0.3f, 0f, 1f),
    dispersion = dispersion.safeFinite(0.2f, 0f, 1f),
    magnification = magnification.safeFinite(1.04f, 0.95f, 1.25f),
    borderWidthDp = borderWidthDp.safeFinite(1.1f, 0.4f, 3.4f),
    cornerScale = cornerScale.safeFinite(1.0f, 0.45f, 1.45f),
    tintMix = tintMix.safeFinite(0.12f, 0f, 1f),
    bounce = bounce.safeFinite(0.5f, 0f, 1f),
    pressMorph = pressMorph.safeFinite(0.3f, 0f, 1f),
    ripple = ripple.safeFinite(0.3f, 0f, 1f)
)

/** Master glass controls must reach every shape style, because the UI draws from these styles. */
fun AppSettings.applyGlassToShapes(edit: (ShapeGlassStyle) -> ShapeGlassStyle): AppSettings = copy(
    selectorStyle = edit(selectorStyle).sanitized(),
    barStyle = edit(barStyle).sanitized(),
    boxStyle = edit(boxStyle).sanitized(),
    switchStyle = edit(switchStyle).sanitized(),
    controlStyle = edit(controlStyle).sanitized(),
    widgetStyle = edit(widgetStyle).sanitized()
)

/** Updates interactive (non-widget) shape styles while preserving widgets' zero-motion profile. */
fun AppSettings.applyMotionToShapes(edit: (ShapeGlassStyle) -> ShapeGlassStyle): AppSettings = copy(
    selectorStyle = edit(selectorStyle).sanitized(),
    barStyle = edit(barStyle).sanitized(),
    boxStyle = edit(boxStyle).sanitized(),
    switchStyle = edit(switchStyle).sanitized(),
    controlStyle = edit(controlStyle).sanitized()
)
