package com.horizon.study.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

/**
 * Seeds a clean, general-purpose starter set on first launch so any student
 * can immediately experience the countdown, widget, syllabus explorer, and calendar review.
 * Every seeded item is fully editable or removable.
 */
object SampleDataSeeder {
    fun seedIfNeeded(db: HorizonDatabase, prefs: PreferencesStore) {
        if (prefs.isSeeded()) return
        prefs.markSeeded()

        if (db.getAllCountdowns().isNotEmpty() || db.getFullSyllabus().isNotEmpty()) return

        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()

        val startPrimary = LocalDateTime.of(LocalDate.now(), LocalTime.of(0, 0))
            .atZone(zone).toInstant().toEpochMilli()
        val targetPrimary = LocalDateTime.of(LocalDate.now().plusDays(46), LocalTime.of(9, 0))
            .atZone(zone).toInstant().toEpochMilli()

        val primaryId = UUID.randomUUID().toString()
        db.upsertCountdown(
            CountdownItem(
                id = primaryId,
                title = "Final Exams",
                category = "Academic",
                startEpochMs = startPrimary,
                targetEpochMs = targetPrimary,
                accentIndex = 0,
                isPinnedToWidget = true,
                createdAtMs = now
            )
        )
        prefs.setDefaultWidgetCountdown(primaryId)

        val secondaryTarget = LocalDateTime.of(LocalDate.now().plusDays(18), LocalTime.of(23, 59))
            .atZone(zone).toInstant().toEpochMilli()
        db.upsertCountdown(
            CountdownItem(
                id = UUID.randomUUID().toString(),
                title = "Project Submission",
                category = "Milestone",
                startEpochMs = startPrimary,
                targetEpochMs = secondaryTarget,
                accentIndex = 1,
                isPinnedToWidget = false,
                createdAtMs = now + 1
            )
        )

        val sMath = UUID.randomUUID().toString()
        db.upsertSubject(sMath, "Mathematics", accentIndex = 0, isCompleted = false, orderIndex = 0)
        val cCalc = UUID.randomUUID().toString()
        db.upsertChapter(cCalc, sMath, "Core Foundations", isCompleted = false, orderIndex = 0)
        val t1 = UUID.randomUUID().toString()
        db.upsertTopic(t1, cCalc, "Key Formulas & Identities", isCompleted = true, orderIndex = 0)
        db.upsertAttachment(
            TopicAttachment(
                id = UUID.randomUUID().toString(),
                topicId = t1,
                type = "text",
                title = "Quick Note",
                textContent = "Keep concise formula sheets, solved steps, or PNG diagrams attached directly inside any topic.",
                imagePath = "",
                createdAtMs = now
            )
        )
        db.upsertTopic(UUID.randomUUID().toString(), cCalc, "Practice Problem Set", isCompleted = false, orderIndex = 1)

        val sCs = UUID.randomUUID().toString()
        db.upsertSubject(sCs, "Core Study", accentIndex = 2, isCompleted = false, orderIndex = 1)
        val cNotes = UUID.randomUUID().toString()
        db.upsertChapter(cNotes, sCs, "Revision Sprint", isCompleted = false, orderIndex = 0)
        db.upsertTopic(UUID.randomUUID().toString(), cNotes, "Summary Notes", isCompleted = false, orderIndex = 0)
        db.upsertTopic(UUID.randomUUID().toString(), cNotes, "Mock Test Review", isCompleted = false, orderIndex = 1)

        val todayKey = LocalDate.now().toString()
        db.upsertReview(
            DailyReviewEntry(
                dateKey = todayKey,
                content = "Day 1 — Mapped out my key deadlines and syllabus chapters. Everything written here auto-saves when you navigate back.",
                mood = 3,
                updatedAtMs = now
            )
        )
    }
}
