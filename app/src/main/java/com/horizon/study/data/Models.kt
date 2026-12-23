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

@Immutable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentIndex: Int = 0,
    val blurIntensity: BlurIntensity = BlurIntensity.STANDARD,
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
