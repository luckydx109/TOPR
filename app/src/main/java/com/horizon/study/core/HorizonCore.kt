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
        isNativeLoaded = runCatching {
            System.loadLibrary("horizon_core")
            true
        }.getOrDefault(false)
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
            val nativeRes = runCatching {
                val arr = computeCountdownNative(startMs, targetMs, nowMs)
                if (arr.size >= 9) {
                    CountdownBreakdown(
                        days = arr[0].coerceAtLeast(0L),
                        hours = arr[1].coerceIn(0L, 23L),
                        minutes = arr[2].coerceIn(0L, 59L),
                        seconds = arr[3].coerceIn(0L, 59L),
                        remInDayMs = arr[4].coerceAtLeast(0L),
                        progressBps = arr[5].toInt().coerceIn(0, 10_000),
                        isExpired = arr[6] == 1L,
                        nextRolloverMs = arr[7],
                        totalRemainingSeconds = arr[8].coerceAtLeast(0L)
                    )
                } else null
            }.getOrNull()
            if (nativeRes != null) return nativeRes
        }
        if (targetMs <= nowMs) {
            return CountdownBreakdown(0, 0, 0, 0, 0, 10_000, true, 0, 0)
        }
        val rem = (targetMs - nowMs).coerceAtLeast(0L)
        val dayMs = 86_400_000L
        val days = rem / dayMs
        val remInDay = rem % dayMs
        val hours = remInDay / 3_600_000L
        val minutes = (remInDay % 3_600_000L) / 60_000L
        val seconds = (remInDay % 60_000L) / 1_000L
        val totalSpan = (targetMs - startMs).toDouble()
        val bps = if (totalSpan <= 0.0 || nowMs <= startMs) 0
        else (((nowMs - startMs).toDouble() / totalSpan) * 10_000.0).toInt().coerceIn(0, 10_000)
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
            val nativeRes = runCatching {
                val arr = advanceTimerPhaseNative(
                    mode, currentPhase, currentCycle, focusMin, shortBreakMin, longBreakMin, cyclesBeforeLong
                )
                if (arr.size >= 4) {
                    TimerPhaseStep(
                        nextPhase = arr[0].toInt(),
                        nextCycle = arr[1].toInt().coerceAtLeast(1),
                        durationMs = arr[2].coerceAtLeast(0L),
                        completedFocusSession = arr[3] == 1L
                    )
                } else null
            }.getOrNull()
            if (nativeRes != null) return nativeRes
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
            val nativeRes = runCatching {
                val arr = computeTimerReadoutNative(
                    mode, isRunning, targetDurationMs, accumulatedMs, startedAtMs, nowMs
                )
                if (arr.size >= 3) {
                    TimerReadout(arr[0].coerceAtLeast(0L), arr[1].toInt().coerceIn(0, 10_000), arr[2] == 1L)
                } else null
            }.getOrNull()
            if (nativeRes != null) return nativeRes
        }
        val elapsed = if (isRunning && startedAtMs > 0 && nowMs > startedAtMs) {
            accumulatedMs.coerceAtLeast(0L) + (nowMs - startedAtMs)
        } else {
            accumulatedMs.coerceAtLeast(0L)
        }
        if (mode == MODE_STOPWATCH) {
            return TimerReadout(elapsed, (((elapsed % 60_000L) * 10_000L) / 60_000L).toInt().coerceIn(0, 10_000), false)
        }
        val dur = targetDurationMs.coerceAtLeast(1_000L)
        return if (elapsed >= dur) {
            TimerReadout(0L, 10_000, true)
        } else {
            val bps = ((elapsed.toDouble() / dur.toDouble()) * 10_000.0).toInt().coerceIn(0, 10_000)
            TimerReadout(dur - elapsed, bps, false)
        }
    }

    fun computeSyllabusProgress(treeJson: String): SyllabusProgressSummary {
        if (isNativeLoaded) {
            val nativeRes = runCatching {
                val obj = JSONObject(computeSyllabusProgressNative(treeJson))
                SyllabusProgressSummary(
                    subjectsDone = obj.optInt("subjects_done"),
                    subjectsTotal = obj.optInt("subjects_total"),
                    chaptersDone = obj.optInt("chapters_done"),
                    chaptersTotal = obj.optInt("chapters_total"),
                    topicsDone = obj.optInt("topics_done"),
                    topicsTotal = obj.optInt("topics_total"),
                    percent = obj.optInt("percent").coerceIn(0, 100)
                )
            }.getOrNull()
            if (nativeRes != null) return nativeRes
        }
        return runCatching {
            val subjects = JSONArray(treeJson)
            var sDone = 0; var cDone = 0; var cTotal = 0; var tDone = 0; var tTotal = 0
            for (i in 0 until subjects.length()) {
                val s = subjects.getJSONObject(i)
                val chs = s.optJSONArray("chapters") ?: JSONArray()
                var sAllDone = if (chs.length() == 0) s.optBoolean("completed") else true
                for (j in 0 until chs.length()) {
                    val c = chs.getJSONObject(j)
                    cTotal++
                    val tps = c.optJSONArray("topics") ?: JSONArray()
                    var cAllDone = if (tps.length() == 0) c.optBoolean("completed") else true
                    for (k in 0 until tps.length()) {
                        val t = tps.getJSONObject(k)
                        tTotal++
                        val subs = t.optJSONArray("subtopics") ?: JSONArray()
                        val tCompleted = if (subs.length() == 0) {
                            t.optBoolean("completed")
                        } else {
                            (0 until subs.length()).all { subs.getJSONObject(it).optBoolean("completed") }
                        }
                        if (tCompleted) tDone++ else cAllDone = false
                    }
                    if (cAllDone) cDone++ else sAllDone = false
                }
                if (sAllDone) sDone++
            }
            val pct = when {
                tTotal > 0 -> ((tDone * 100f) / tTotal).toInt()
                cTotal > 0 -> ((cDone * 100f) / cTotal).toInt()
                subjects.length() > 0 -> ((sDone * 100f) / subjects.length()).toInt()
                else -> 0
            }.coerceIn(0, 100)
            SyllabusProgressSummary(sDone, subjects.length(), cDone, cTotal, tDone, tTotal, pct)
        }.getOrDefault(SyllabusProgressSummary(0, 0, 0, 0, 0, 0, 0))
    }

    fun buildMonthGrid(year: Int, month: Int, activities: List<DayActivity>): MonthGridData {
        val safeMonth = month.coerceIn(1, 12)
        val safeYear = year.coerceIn(1970, 2200)
        val payload = runCatching {
            JSONArray().apply {
                activities.forEach {
                    put(JSONObject().apply {
                        put("date_key", it.dateKey)
                        put("has_review", it.hasReview)
                        put("focus_minutes", it.focusMinutes)
                    })
                }
            }.toString()
        }.getOrDefault("[]")

        if (isNativeLoaded) {
            val nativeRes = runCatching {
                val obj = JSONObject(buildMonthGridNative(safeYear, safeMonth, payload))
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
                                heatLevel = c.optInt("heat_level").coerceIn(0, 4)
                            )
                        )
                    }
                }
                if (cells.isNotEmpty()) {
                    MonthGridData(
                        year = obj.optInt("year", safeYear),
                        month = obj.optInt("month", safeMonth),
                        cells = cells,
                        reviewCount = obj.optInt("review_count"),
                        totalFocusMinutes = obj.optInt("total_focus_minutes")
                    )
                } else null
            }.getOrNull()
            if (nativeRes != null) return nativeRes
        }
        return runCatching {
            val byKey = activities.associateBy { it.dateKey }
            val first = java.time.LocalDate.of(safeYear, safeMonth, 1)
            val lead = (first.dayOfWeek.value - 1).coerceIn(0, 6)
            val gridStart = first.minusDays(lead.toLong())
            var revCount = 0
            var totalMins = 0
            val cells = (0 until 42).map { i ->
                val d = gridStart.plusDays(i.toLong())
                val key = d.toString()
                val act = byKey[key]
                val inMonth = d.monthValue == safeMonth
                val hasRev = act?.hasReview == true
                val mins = (act?.focusMinutes ?: 0).coerceAtLeast(0)
                if (inMonth) {
                    if (hasRev) revCount++
                    totalMins += mins
                }
                val heat = when {
                    mins >= 120 -> 4
                    mins >= 60 -> 3
                    mins >= 25 || hasRev -> 2
                    mins > 0 -> 1
                    else -> 0
                }
                CalendarCell(key, d.dayOfMonth, inMonth, hasRev, mins, heat)
            }
            MonthGridData(safeYear, safeMonth, cells, revCount, totalMins)
        }.getOrDefault(MonthGridData(safeYear, safeMonth, emptyList(), 0, 0))
    }

    fun buildYearHeatmap(year: Int, activities: List<DayActivity>): List<MonthHeatmapItem> {
        val safeYear = year.coerceIn(1970, 2200)
        val payload = runCatching {
            JSONArray().apply {
                activities.forEach {
                    put(JSONObject().apply {
                        put("date_key", it.dateKey)
                        put("has_review", it.hasReview)
                        put("focus_minutes", it.focusMinutes)
                    })
                }
            }.toString()
        }.getOrDefault("[]")
        if (isNativeLoaded) {
            val nativeRes = runCatching {
                val arr = JSONArray(buildYearHeatmapNative(safeYear, payload))
                val items = buildList {
                    for (i in 0 until arr.length()) {
                        val item = arr.getJSONObject(i)
                        add(
                            MonthHeatmapItem(
                                month = item.optInt("month").coerceIn(1, 12),
                                reviewCount = item.optInt("review_count"),
                                totalFocusMinutes = item.optInt("total_focus_minutes"),
                                activeDays = item.optInt("active_days"),
                                heatLevel = item.optInt("heat_level").coerceIn(0, 4)
                            )
                        )
                    }
                }
                if (items.size == 12) items else null
            }.getOrNull()
            if (nativeRes != null) return nativeRes
        }
        return (1..12).map { m ->
            val prefix = String.format(java.util.Locale.US, "%04d-%02d-", safeYear, m)
            val matching = activities.filter { it.dateKey.startsWith(prefix) }
            val revs = matching.count { it.hasReview }
            val mins = matching.sumOf { it.focusMinutes.coerceAtLeast(0) }
            val active = matching.count { it.hasReview || it.focusMinutes > 0 }
            val heat = when {
                mins >= 600 || active >= 18 -> 4
                mins >= 300 || active >= 10 -> 3
                mins >= 90 || active >= 4 -> 2
                mins > 0 || revs > 0 -> 1
                else -> 0
            }
            MonthHeatmapItem(m, revs, mins, active, heat)
        }
    }

    fun computeStreak(todayKey: String, activeKeys: List<String>): StreakData {
        if (isNativeLoaded) {
            val nativeRes = runCatching {
                val obj = JSONObject(computeStreakNative(todayKey, activeKeys.toTypedArray()))
                StreakData(
                    currentStreak = obj.optInt("current_streak").coerceAtLeast(0),
                    longestStreak = obj.optInt("longest_streak").coerceAtLeast(0)
                )
            }.getOrNull()
            if (nativeRes != null) return nativeRes
        }
        return runCatching {
            val parsed = activeKeys.mapNotNull { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }.toSortedSet()
            if (parsed.isEmpty()) return@runCatching StreakData(0, 0)
            val today = java.time.LocalDate.parse(todayKey)
            var cur = 0
            var cursor = if (today in parsed) today else today.minusDays(1)
            while (cursor in parsed) {
                cur++
                cursor = cursor.minusDays(1)
            }
            var best = 0
            var runLen = 0
            var prev: java.time.LocalDate? = null
            for (d in parsed) {
                runLen = if (prev != null && prev.plusDays(1) == d) runLen + 1 else 1
                if (runLen > best) best = runLen
                prev = d
            }
            StreakData(cur, best)
        }.getOrDefault(StreakData(0, 0))
    }

    fun validateBackupJson(payloadJson: String): BackupValidationReport {
        if (isNativeLoaded) {
            val nativeRes = runCatching {
                val obj = JSONObject(validateBackupJsonNative(payloadJson))
                BackupValidationReport(
                    valid = obj.optBoolean("valid"),
                    schemaVersion = obj.optInt("schema_version"),
                    countdownCount = obj.optInt("countdown_count"),
                    subjectCount = obj.optInt("subject_count"),
                    reviewCount = obj.optInt("review_count"),
                    focusSessionCount = obj.optInt("focus_session_count"),
                    error = if (obj.isNull("error")) null else obj.optString("error")
                )
            }.getOrNull()
            if (nativeRes != null) return nativeRes
        }
        return runCatching {
            val root = JSONObject(payloadJson)
            val schema = root.optInt("schemaVersion", 0)
            if (schema < 1) {
                return@runCatching BackupValidationReport(false, schema, 0, 0, 0, 0, "Invalid backup format")
            }
            BackupValidationReport(
                valid = true,
                schemaVersion = schema,
                countdownCount = root.optJSONArray("countdowns")?.length() ?: 0,
                subjectCount = root.optJSONArray("subjects")?.length() ?: 0,
                reviewCount = root.optJSONArray("reviews")?.length() ?: 0,
                focusSessionCount = root.optJSONArray("focusSessions")?.length() ?: 0,
                error = null
            )
        }.getOrElse { err ->
            BackupValidationReport(false, 0, 0, 0, 0, 0, err.message ?: "Invalid backup JSON")
        }
    }
}
