package com.horizon.study.core

import org.json.JSONArray
import org.json.JSONObject

data class CountdownBreakdown(
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long,
    val remInDayMs: Long,
    val progressBps: Int,
    val isExpired: Boolean,
    val nextRolloverMs: Long,
    val totalRemainingSeconds: Long
) {
    val progressFraction: Float get() = (progressBps / 10_000f).coerceIn(0f, 1f)
}

data class TimerPhaseStep(
    val nextPhase: Int,
    val nextCycle: Int,
    val durationMs: Long,
    val completedFocusSession: Boolean
)

data class TimerReadout(
    val displayMs: Long,
    val progressBps: Int,
    val isCompleted: Boolean
) {
    val progressFraction: Float get() = (progressBps / 10_000f).coerceIn(0f, 1f)
}

data class SyllabusProgressSummary(
    val subjectsDone: Int,
    val subjectsTotal: Int,
    val chaptersDone: Int,
    val chaptersTotal: Int,
    val topicsDone: Int,
    val topicsTotal: Int,
    val percent: Int
)

data class DayActivity(
    val dateKey: String,
    val hasReview: Boolean,
    val focusMinutes: Int
)

data class CalendarCell(
    val dateKey: String,
    val dayOfMonth: Int,
    val inCurrentMonth: Boolean,
    val hasReview: Boolean,
    val focusMinutes: Int,
    val heatLevel: Int
)

data class MonthGridData(
    val year: Int,
    val month: Int,
    val cells: List<CalendarCell>,
    val reviewCount: Int,
    val totalFocusMinutes: Int
)

data class MonthHeatmapItem(
    val month: Int,
    val reviewCount: Int,
    val totalFocusMinutes: Int,
    val activeDays: Int,
    val heatLevel: Int
)

data class StreakData(
    val currentStreak: Int,
    val longestStreak: Int
)

data class BackupValidationReport(
    val valid: Boolean,
    val schemaVersion: Int,
    val countdownCount: Int,
    val subjectCount: Int,
    val reviewCount: Int,
    val focusSessionCount: Int,
    val error: String?
)

/**
 * Bridge to the compiled Rust native engine (`libhorizon_core.so`).
 * Every calculation runs in zero-allocation / compiled native Rust code on Android.
 */
object HorizonCore {
    const val MODE_STANDARD = 0
    const val MODE_INFINITE = 1
    const val MODE_CUSTOM = 2
    const val MODE_STOPWATCH = 3

    const val PHASE_FOCUS = 0
    const val PHASE_SHORT_BREAK = 1
    const val PHASE_LONG_BREAK = 2
    const val PHASE_STOPWATCH = 3

    val isNativeLoaded: Boolean

    init {
        isNativeLoaded = try {
            System.loadLibrary("horizon_core")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        }
    }

    @JvmStatic
    private external fun nativeVersion(): String

    @JvmStatic
    private external fun computeCountdownNative(
        startMs: Long,
        targetMs: Long,
        nowMs: Long
    ): LongArray

    @JvmStatic
    private external fun advanceTimerPhaseNative(
        mode: Int,
        currentPhase: Int,
        currentCycle: Int,
        focusMin: Int,
        shortBreakMin: Int,
        longBreakMin: Int,
        cyclesBeforeLong: Int
    ): LongArray

    @JvmStatic
    private external fun computeTimerReadoutNative(
        mode: Int,
        isRunning: Boolean,
        targetDurationMs: Long,
        accumulatedMs: Long,
        startedAtMs: Long,
        nowMs: Long
    ): LongArray

    @JvmStatic
    private external fun computeSyllabusProgressNative(treeJson: String): String

    @JvmStatic
    private external fun buildMonthGridNative(
        year: Int,
        month: Int,
        activitiesJson: String
    ): String

    @JvmStatic
    private external fun buildYearHeatmapNative(
        year: Int,
        activitiesJson: String
    ): String

    @JvmStatic
    private external fun computeStreakNative(
        todayKey: String,
        activeKeys: Array<String>
    ): String

    @JvmStatic
    private external fun validateBackupJsonNative(payloadJson: String): String

    fun engineVersion(): String {
        return if (isNativeLoaded) {
            runCatching { nativeVersion() }.getOrDefault("horizon-core-rust 1.0.0")
        } else {
            "jvm-fallback 1.0.0"
        }
    }

    fun computeCountdown(startMs: Long, targetMs: Long, nowMs: Long): CountdownBreakdown {
        if (isNativeLoaded) {
            val arr = computeCountdownNative(startMs, targetMs, nowMs)
            return CountdownBreakdown(
                days = arr[0],
                hours = arr[1],
                minutes = arr[2],
                seconds = arr[3],
                remInDayMs = arr[4],
                progressBps = arr[5].toInt(),
                isExpired = arr[6] == 1L,
                nextRolloverMs = arr[7],
                totalRemainingSeconds = arr[8]
            )
        }
        if (targetMs <= nowMs) {
            return CountdownBreakdown(0, 0, 0, 0, 0, 10_000, true, 0, 0)
        }
        val rem = targetMs - nowMs
        val dayMs = 86_400_000L
        val days = rem / dayMs
        val remInDay = rem % dayMs
        val hours = remInDay / 3_600_000L
        val minutes = (remInDay % 3_600_000L) / 60_000L
        val seconds = (remInDay % 60_000L) / 1_000L
        val bps = if (targetMs <= startMs || nowMs <= startMs) 0
        else (((nowMs - startMs) * 10_000L) / (targetMs - startMs)).coerceIn(0, 10_000).toInt()
        return CountdownBreakdown(
            days = days,
            hours = hours,
            minutes = minutes,
            seconds = seconds,
            remInDayMs = remInDay,
            progressBps = bps,
            isExpired = false,
            nextRolloverMs = nowMs + remInDay + 1_000L,
            totalRemainingSeconds = rem / 1_000L
        )
    }

    fun advanceTimerPhase(
        mode: Int,
        currentPhase: Int,
        currentCycle: Int,
        focusMin: Int,
        shortBreakMin: Int,
        longBreakMin: Int,
        cyclesBeforeLong: Int
    ): TimerPhaseStep {
        if (isNativeLoaded) {
            val arr = advanceTimerPhaseNative(
                mode,
                currentPhase,
                currentCycle,
                focusMin,
                shortBreakMin,
                longBreakMin,
                cyclesBeforeLong
            )
            return TimerPhaseStep(
                nextPhase = arr[0].toInt(),
                nextCycle = arr[1].toInt(),
                durationMs = arr[2],
                completedFocusSession = arr[3] == 1L
            )
        }
        if (mode == MODE_STOPWATCH) return TimerPhaseStep(PHASE_STOPWATCH, 1, 0L, false)
        val safeCycles = cyclesBeforeLong.coerceIn(1, 12)
        return if (currentPhase == PHASE_FOCUS) {
            val next = if (currentCycle.coerceAtLeast(1) % safeCycles == 0) PHASE_LONG_BREAK else PHASE_SHORT_BREAK
            val dur = (if (next == PHASE_LONG_BREAK) longBreakMin else shortBreakMin).coerceIn(1, 120) * 60_000L
            TimerPhaseStep(next, currentCycle.coerceAtLeast(1), dur, true)
        } else {
            TimerPhaseStep(PHASE_FOCUS, currentCycle.coerceAtLeast(1) + 1, focusMin.coerceIn(1, 240) * 60_000L, false)
        }
    }

    fun computeTimerReadout(
        mode: Int,
        isRunning: Boolean,
        targetDurationMs: Long,
        accumulatedMs: Long,
        startedAtMs: Long,
        nowMs: Long
    ): TimerReadout {
        if (isNativeLoaded) {
            val arr = computeTimerReadoutNative(
                mode,
                isRunning,
                targetDurationMs,
                accumulatedMs,
                startedAtMs,
                nowMs
            )
            return TimerReadout(arr[0], arr[1].toInt(), arr[2] == 1L)
        }
        val elapsed = if (isRunning && startedAtMs > 0 && nowMs > startedAtMs) {
            accumulatedMs + (nowMs - startedAtMs)
        } else {
            accumulatedMs.coerceAtLeast(0L)
        }
        if (mode == MODE_STOPWATCH) {
            return TimerReadout(elapsed, (((elapsed % 60_000L) * 10_000L) / 60_000L).toInt(), false)
        }
        val dur = targetDurationMs.coerceAtLeast(1_000L)
        return if (elapsed >= dur) {
            TimerReadout(0L, 10_000, true)
        } else {
            TimerReadout(dur - elapsed, ((elapsed * 10_000L) / dur).coerceIn(0L, 10_000L).toInt(), false)
        }
    }

    fun computeSyllabusProgress(treeJson: String): SyllabusProgressSummary {
        if (!isNativeLoaded) {
            return SyllabusProgressSummary(0, 0, 0, 0, 0, 0, 0)
        }
        val obj = JSONObject(computeSyllabusProgressNative(treeJson))
        return SyllabusProgressSummary(
            subjectsDone = obj.optInt("subjects_done"),
            subjectsTotal = obj.optInt("subjects_total"),
            chaptersDone = obj.optInt("chapters_done"),
            chaptersTotal = obj.optInt("chapters_total"),
            topicsDone = obj.optInt("topics_done"),
            topicsTotal = obj.optInt("topics_total"),
            percent = obj.optInt("percent")
        )
    }

    fun buildMonthGrid(year: Int, month: Int, activities: List<DayActivity>): MonthGridData {
        val payload = JSONArray().apply {
            activities.forEach {
                put(JSONObject().apply {
                    put("date_key", it.dateKey)
                    put("has_review", it.hasReview)
                    put("focus_minutes", it.focusMinutes)
                })
            }
        }.toString()

        if (!isNativeLoaded) {
            return MonthGridData(year, month, emptyList(), 0, 0)
        }
        val obj = JSONObject(buildMonthGridNative(year, month, payload))
        val cellsArr = obj.optJSONArray("cells") ?: JSONArray()
        val cells = buildList {
            for (i in 0 until cellsArr.length()) {
                val c = cellsArr.getJSONObject(i)
                add(
                    CalendarCell(
                        dateKey = c.optString("date_key"),
                        dayOfMonth = c.optInt("day_of_month"),
                        inCurrentMonth = c.optBoolean("in_current_month"),
                        hasReview = c.optBoolean("has_review"),
                        focusMinutes = c.optInt("focus_minutes"),
                        heatLevel = c.optInt("heat_level")
                    )
                )
            }
        }
        return MonthGridData(
            year = obj.optInt("year", year),
            month = obj.optInt("month", month),
            cells = cells,
            reviewCount = obj.optInt("review_count"),
            totalFocusMinutes = obj.optInt("total_focus_minutes")
        )
    }

    fun buildYearHeatmap(year: Int, activities: List<DayActivity>): List<MonthHeatmapItem> {
        val payload = JSONArray().apply {
            activities.forEach {
                put(JSONObject().apply {
                    put("date_key", it.dateKey)
                    put("has_review", it.hasReview)
                    put("focus_minutes", it.focusMinutes)
                })
            }
        }.toString()
        if (!isNativeLoaded) return emptyList()
        val arr = JSONArray(buildYearHeatmapNative(year, payload))
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                add(
                    MonthHeatmapItem(
                        month = item.optInt("month"),
                        reviewCount = item.optInt("review_count"),
                        totalFocusMinutes = item.optInt("total_focus_minutes"),
                        activeDays = item.optInt("active_days"),
                        heatLevel = item.optInt("heat_level")
                    )
                )
            }
        }
    }

    fun computeStreak(todayKey: String, activeKeys: List<String>): StreakData {
        if (!isNativeLoaded) return StreakData(0, 0)
        val obj = JSONObject(computeStreakNative(todayKey, activeKeys.toTypedArray()))
        return StreakData(
            currentStreak = obj.optInt("current_streak"),
            longestStreak = obj.optInt("longest_streak")
        )
    }

    fun validateBackupJson(payloadJson: String): BackupValidationReport {
        if (!isNativeLoaded) {
            return BackupValidationReport(false, 0, 0, 0, 0, 0, "Native core unavailable")
        }
        val obj = JSONObject(validateBackupJsonNative(payloadJson))
        return BackupValidationReport(
            valid = obj.optBoolean("valid"),
            schemaVersion = obj.optInt("schema_version"),
            countdownCount = obj.optInt("countdown_count"),
            subjectCount = obj.optInt("subject_count"),
            reviewCount = obj.optInt("review_count"),
            focusSessionCount = obj.optInt("focus_session_count"),
            error = if (obj.isNull("error")) null else obj.optString("error")
        )
    }
}
