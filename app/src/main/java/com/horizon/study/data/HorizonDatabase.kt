package com.horizon.study.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class HorizonDatabase(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        runCatching { db.setForeignKeyConstraintsEnabled(true) }
        runCatching { db.enableWriteAheadLogging() }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE countdowns (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                category TEXT NOT NULL,
                start_ms INTEGER NOT NULL,
                target_ms INTEGER NOT NULL,
                accent_index INTEGER NOT NULL DEFAULT 0,
                is_pinned INTEGER NOT NULL DEFAULT 0,
                created_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE subjects (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                accent_index INTEGER NOT NULL DEFAULT 0,
                is_completed INTEGER NOT NULL DEFAULT 0,
                order_index INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE chapters (
                id TEXT PRIMARY KEY,
                subject_id TEXT NOT NULL,
                name TEXT NOT NULL,
                is_completed INTEGER NOT NULL DEFAULT 0,
                order_index INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(subject_id) REFERENCES subjects(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE topics (
                id TEXT PRIMARY KEY,
                chapter_id TEXT NOT NULL,
                name TEXT NOT NULL,
                is_completed INTEGER NOT NULL DEFAULT 0,
                order_index INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(chapter_id) REFERENCES chapters(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE subtopics (
                id TEXT PRIMARY KEY,
                topic_id TEXT NOT NULL,
                name TEXT NOT NULL,
                is_completed INTEGER NOT NULL DEFAULT 0,
                order_index INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(topic_id) REFERENCES topics(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        // Notes/images/doodles can attach to either a Topic OR an optional Subtopic.
        db.execSQL(
            """
            CREATE TABLE attachments (
                id TEXT PRIMARY KEY,
                topic_id TEXT NOT NULL,
                type TEXT NOT NULL,
                title TEXT NOT NULL,
                text_content TEXT NOT NULL,
                image_path TEXT NOT NULL,
                created_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE daily_reviews (
                date_key TEXT PRIMARY KEY,
                content TEXT NOT NULL,
                mood INTEGER NOT NULL DEFAULT 0,
                updated_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE focus_sessions (
                id TEXT PRIMARY KEY,
                date_key TEXT NOT NULL,
                mode INTEGER NOT NULL,
                duration_minutes INTEGER NOT NULL,
                label TEXT NOT NULL,
                completed_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE tasks (
                id TEXT PRIMARY KEY,
                kind TEXT NOT NULL,
                title TEXT NOT NULL,
                is_completed INTEGER NOT NULL DEFAULT 0,
                priority INTEGER NOT NULL DEFAULT 1,
                due_date_key TEXT NOT NULL DEFAULT '',
                created_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE quick_notes (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                content TEXT NOT NULL,
                updated_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL("CREATE INDEX idx_chapters_subject ON chapters(subject_id)")
        db.execSQL("CREATE INDEX idx_topics_chapter ON topics(chapter_id)")
        db.execSQL("CREATE INDEX idx_subtopics_topic ON subtopics(topic_id)")
        db.execSQL("CREATE INDEX idx_attachments_topic ON attachments(topic_id)")
        db.execSQL("CREATE INDEX idx_focus_date ON focus_sessions(date_key)")
        db.execSQL("CREATE INDEX idx_tasks_kind ON tasks(kind)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS subtopics (
                    id TEXT PRIMARY KEY,
                    topic_id TEXT NOT NULL,
                    name TEXT NOT NULL,
                    is_completed INTEGER NOT NULL DEFAULT 0,
                    order_index INTEGER NOT NULL DEFAULT 0,
                    FOREIGN KEY(topic_id) REFERENCES topics(id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_subtopics_topic ON subtopics(topic_id)")

            // Rebuild attachments without strict FK on topics so subtopics can share the same notes engine.
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS attachments_v2 (
                    id TEXT PRIMARY KEY,
                    topic_id TEXT NOT NULL,
                    type TEXT NOT NULL,
                    title TEXT NOT NULL,
                    text_content TEXT NOT NULL,
                    image_path TEXT NOT NULL,
                    created_at_ms INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT OR REPLACE INTO attachments_v2 (id, topic_id, type, title, text_content, image_path, created_at_ms)
                SELECT id, topic_id, type, title, text_content, image_path, created_at_ms FROM attachments
                """.trimIndent()
            )
            db.execSQL("DROP TABLE attachments")
            db.execSQL("ALTER TABLE attachments_v2 RENAME TO attachments")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_attachments_topic ON attachments(topic_id)")
        }
        if (oldVersion < 3) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS tasks (
                    id TEXT PRIMARY KEY,
                    kind TEXT NOT NULL,
                    title TEXT NOT NULL,
                    is_completed INTEGER NOT NULL DEFAULT 0,
                    priority INTEGER NOT NULL DEFAULT 1,
                    due_date_key TEXT NOT NULL DEFAULT '',
                    created_at_ms INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS quick_notes (
                    id TEXT PRIMARY KEY,
                    title TEXT NOT NULL,
                    content TEXT NOT NULL,
                    updated_at_ms INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_tasks_kind ON tasks(kind)")
        }
    }

    // ---- Countdowns ----

    fun getAllCountdowns(): List<CountdownItem> {
        val list = mutableListOf<CountdownItem>()
        readableDatabase.rawQuery(
            "SELECT id, title, category, start_ms, target_ms, accent_index, is_pinned, created_at_ms FROM countdowns ORDER BY is_pinned DESC, target_ms ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    CountdownItem(
                        id = c.getString(0),
                        title = c.getString(1),
                        category = c.getString(2),
                        startEpochMs = c.getLong(3),
                        targetEpochMs = c.getLong(4),
                        accentIndex = c.getInt(5),
                        isPinnedToWidget = c.getInt(6) == 1,
                        createdAtMs = c.getLong(7)
                    )
                )
            }
        }
        return list
    }

    fun upsertCountdown(item: CountdownItem) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            if (item.isPinnedToWidget) {
                db.execSQL("UPDATE countdowns SET is_pinned = 0")
            }
            val cv = ContentValues().apply {
                put("id", item.id)
                put("title", item.title)
                put("category", item.category)
                put("start_ms", item.startEpochMs)
                put("target_ms", item.targetEpochMs)
                put("accent_index", item.accentIndex)
                put("is_pinned", if (item.isPinnedToWidget) 1 else 0)
                put("created_at_ms", item.createdAtMs)
            }
            db.insertWithOnConflict("countdowns", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun pinCountdown(id: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("UPDATE countdowns SET is_pinned = 0")
            db.execSQL("UPDATE countdowns SET is_pinned = 1 WHERE id = ?", arrayOf(id))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteCountdown(id: String) {
        writableDatabase.delete("countdowns", "id = ?", arrayOf(id))
    }

    // ---- Syllabus Hierarchy (Subject -> Chapter -> Topic -> Optional Subtopic) ----

    fun getFullSyllabus(): List<SubjectItem> {
        val db = readableDatabase
        val attachmentsByOwner = mutableMapOf<String, MutableList<TopicAttachment>>()
        db.rawQuery(
            "SELECT id, topic_id, type, title, text_content, image_path, created_at_ms FROM attachments ORDER BY created_at_ms DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val a = TopicAttachment(
                    id = c.getString(0),
                    topicId = c.getString(1),
                    type = c.getString(2),
                    title = c.getString(3),
                    textContent = c.getString(4),
                    imagePath = c.getString(5),
                    createdAtMs = c.getLong(6)
                )
                attachmentsByOwner.getOrPut(a.topicId) { mutableListOf() }.add(a)
            }
        }

        val subtopicsByTopic = mutableMapOf<String, MutableList<SubtopicItem>>()
        db.rawQuery(
            "SELECT id, topic_id, name, is_completed, order_index FROM subtopics ORDER BY order_index ASC, name COLLATE NOCASE ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val stId = c.getString(0)
                val st = SubtopicItem(
                    id = stId,
                    topicId = c.getString(1),
                    name = c.getString(2),
                    isCompleted = c.getInt(3) == 1,
                    orderIndex = c.getInt(4),
                    attachments = attachmentsByOwner[stId] ?: emptyList()
                )
                subtopicsByTopic.getOrPut(st.topicId) { mutableListOf() }.add(st)
            }
        }

        val topicsByChapter = mutableMapOf<String, MutableList<TopicItem>>()
        db.rawQuery(
            "SELECT id, chapter_id, name, is_completed, order_index FROM topics ORDER BY order_index ASC, name COLLATE NOCASE ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val tid = c.getString(0)
                val t = TopicItem(
                    id = tid,
                    chapterId = c.getString(1),
                    name = c.getString(2),
                    isCompleted = c.getInt(3) == 1,
                    orderIndex = c.getInt(4),
                    attachments = attachmentsByOwner[tid] ?: emptyList(),
                    subtopics = subtopicsByTopic[tid] ?: emptyList()
                )
                topicsByChapter.getOrPut(t.chapterId) { mutableListOf() }.add(t)
            }
        }

        val chaptersBySubject = mutableMapOf<String, MutableList<ChapterItem>>()
        db.rawQuery(
            "SELECT id, subject_id, name, is_completed, order_index FROM chapters ORDER BY order_index ASC, name COLLATE NOCASE ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val cid = c.getString(0)
                val ch = ChapterItem(
                    id = cid,
                    subjectId = c.getString(1),
                    name = c.getString(2),
                    isCompleted = c.getInt(3) == 1,
                    orderIndex = c.getInt(4),
                    topics = topicsByChapter[cid] ?: emptyList()
                )
                chaptersBySubject.getOrPut(ch.subjectId) { mutableListOf() }.add(ch)
            }
        }

        val subjects = mutableListOf<SubjectItem>()
        db.rawQuery(
            "SELECT id, name, accent_index, is_completed, order_index FROM subjects ORDER BY order_index ASC, name COLLATE NOCASE ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val sid = c.getString(0)
                subjects.add(
                    SubjectItem(
                        id = sid,
                        name = c.getString(1),
                        accentIndex = c.getInt(2),
                        isCompleted = c.getInt(3) == 1,
                        orderIndex = c.getInt(4),
                        chapters = chaptersBySubject[sid] ?: emptyList()
                    )
                )
            }
        }
        return subjects
    }

    fun upsertSubject(id: String, name: String, accentIndex: Int, isCompleted: Boolean, orderIndex: Int) {
        val cv = ContentValues().apply {
            put("id", id)
            put("name", name)
            put("accent_index", accentIndex)
            put("is_completed", if (isCompleted) 1 else 0)
            put("order_index", orderIndex)
        }
        writableDatabase.insertWithOnConflict("subjects", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun renameSubject(id: String, name: String) {
        writableDatabase.update("subjects", ContentValues().apply { put("name", name) }, "id = ?", arrayOf(id))
    }

    fun setSubjectCompletedCascade(subjectId: String, completed: Boolean) {
        val flag = if (completed) 1 else 0
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("UPDATE subjects SET is_completed = ? WHERE id = ?", arrayOf(flag, subjectId))
            db.execSQL("UPDATE chapters SET is_completed = ? WHERE subject_id = ?", arrayOf(flag, subjectId))
            db.execSQL(
                "UPDATE topics SET is_completed = ? WHERE chapter_id IN (SELECT id FROM chapters WHERE subject_id = ?)",
                arrayOf(flag, subjectId)
            )
            db.execSQL(
                "UPDATE subtopics SET is_completed = ? WHERE topic_id IN (SELECT id FROM topics WHERE chapter_id IN (SELECT id FROM chapters WHERE subject_id = ?))",
                arrayOf(flag, subjectId)
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteSubject(id: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL(
                "DELETE FROM attachments WHERE topic_id IN (SELECT id FROM topics WHERE chapter_id IN (SELECT id FROM chapters WHERE subject_id = ?))",
                arrayOf(id)
            )
            db.execSQL(
                "DELETE FROM attachments WHERE topic_id IN (SELECT id FROM subtopics WHERE topic_id IN (SELECT id FROM topics WHERE chapter_id IN (SELECT id FROM chapters WHERE subject_id = ?)))",
                arrayOf(id)
            )
            db.delete("subjects", "id = ?", arrayOf(id))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun upsertChapter(id: String, subjectId: String, name: String, isCompleted: Boolean, orderIndex: Int) {
        val cv = ContentValues().apply {
            put("id", id)
            put("subject_id", subjectId)
            put("name", name)
            put("is_completed", if (isCompleted) 1 else 0)
            put("order_index", orderIndex)
        }
        writableDatabase.insertWithOnConflict("chapters", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun renameChapter(id: String, name: String) {
        writableDatabase.update("chapters", ContentValues().apply { put("name", name) }, "id = ?", arrayOf(id))
    }

    fun setChapterCompletedCascade(chapterId: String, completed: Boolean) {
        val flag = if (completed) 1 else 0
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("UPDATE chapters SET is_completed = ? WHERE id = ?", arrayOf(flag, chapterId))
            db.execSQL("UPDATE topics SET is_completed = ? WHERE chapter_id = ?", arrayOf(flag, chapterId))
            db.execSQL(
                "UPDATE subtopics SET is_completed = ? WHERE topic_id IN (SELECT id FROM topics WHERE chapter_id = ?)",
                arrayOf(flag, chapterId)
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteChapter(id: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("DELETE FROM attachments WHERE topic_id IN (SELECT id FROM topics WHERE chapter_id = ?)", arrayOf(id))
            db.execSQL(
                "DELETE FROM attachments WHERE topic_id IN (SELECT id FROM subtopics WHERE topic_id IN (SELECT id FROM topics WHERE chapter_id = ?))",
                arrayOf(id)
            )
            db.delete("chapters", "id = ?", arrayOf(id))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun upsertTopic(id: String, chapterId: String, name: String, isCompleted: Boolean, orderIndex: Int) {
        val cv = ContentValues().apply {
            put("id", id)
            put("chapter_id", chapterId)
            put("name", name)
            put("is_completed", if (isCompleted) 1 else 0)
            put("order_index", orderIndex)
        }
        writableDatabase.insertWithOnConflict("topics", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun renameTopic(id: String, name: String) {
        writableDatabase.update("topics", ContentValues().apply { put("name", name) }, "id = ?", arrayOf(id))
    }

    fun setTopicCompletedCascade(id: String, completed: Boolean) {
        val flag = if (completed) 1 else 0
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("UPDATE topics SET is_completed = ? WHERE id = ?", arrayOf(flag, id))
            db.execSQL("UPDATE subtopics SET is_completed = ? WHERE topic_id = ?", arrayOf(flag, id))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteTopic(id: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("DELETE FROM attachments WHERE topic_id = ?", arrayOf(id))
            db.execSQL(
                "DELETE FROM attachments WHERE topic_id IN (SELECT id FROM subtopics WHERE topic_id = ?)",
                arrayOf(id)
            )
            db.delete("topics", "id = ?", arrayOf(id))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun upsertSubtopic(id: String, topicId: String, name: String, isCompleted: Boolean, orderIndex: Int) {
        val cv = ContentValues().apply {
            put("id", id)
            put("topic_id", topicId)
            put("name", name)
            put("is_completed", if (isCompleted) 1 else 0)
            put("order_index", orderIndex)
        }
        writableDatabase.insertWithOnConflict("subtopics", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun renameSubtopic(id: String, name: String) {
        writableDatabase.update("subtopics", ContentValues().apply { put("name", name) }, "id = ?", arrayOf(id))
    }

    fun setSubtopicCompleted(id: String, completed: Boolean) {
        writableDatabase.update(
            "subtopics",
            ContentValues().apply { put("is_completed", if (completed) 1 else 0) },
            "id = ?",
            arrayOf(id)
        )
    }

    fun deleteSubtopic(id: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("DELETE FROM attachments WHERE topic_id = ?", arrayOf(id))
            db.delete("subtopics", "id = ?", arrayOf(id))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun upsertAttachment(a: TopicAttachment) {
        val cv = ContentValues().apply {
            put("id", a.id)
            put("topic_id", a.topicId)
            put("type", a.type)
            put("title", a.title)
            put("text_content", a.textContent)
            put("image_path", a.imagePath)
            put("created_at_ms", a.createdAtMs)
        }
        writableDatabase.insertWithOnConflict("attachments", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteAttachment(id: String) {
        writableDatabase.delete("attachments", "id = ?", arrayOf(id))
    }

    fun getAllImagePaths(): Set<String> {
        val paths = mutableSetOf<String>()
        readableDatabase.rawQuery(
            "SELECT image_path FROM attachments WHERE (type = 'image' OR type = 'doodle') AND image_path != ''",
            null
        ).use { c ->
            while (c.moveToNext()) paths.add(c.getString(0))
        }
        return paths
    }

    // ---- Daily Reviews ----

    fun getAllReviews(): List<DailyReviewEntry> {
        val list = mutableListOf<DailyReviewEntry>()
        readableDatabase.rawQuery(
            "SELECT date_key, content, mood, updated_at_ms FROM daily_reviews ORDER BY date_key DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    DailyReviewEntry(
                        dateKey = c.getString(0),
                        content = c.getString(1),
                        mood = c.getInt(2),
                        updatedAtMs = c.getLong(3)
                    )
                )
            }
        }
        return list
    }

    fun upsertReview(entry: DailyReviewEntry) {
        if (entry.content.isBlank() && entry.mood == 0) {
            writableDatabase.delete("daily_reviews", "date_key = ?", arrayOf(entry.dateKey))
            return
        }
        val cv = ContentValues().apply {
            put("date_key", entry.dateKey)
            put("content", entry.content)
            put("mood", entry.mood)
            put("updated_at_ms", entry.updatedAtMs)
        }
        writableDatabase.insertWithOnConflict("daily_reviews", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    // ---- Focus Sessions ----

    fun getAllFocusSessions(): List<FocusSessionRecord> {
        val list = mutableListOf<FocusSessionRecord>()
        readableDatabase.rawQuery(
            "SELECT id, date_key, mode, duration_minutes, label, completed_at_ms FROM focus_sessions ORDER BY completed_at_ms DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    FocusSessionRecord(
                        id = c.getString(0),
                        dateKey = c.getString(1),
                        mode = c.getInt(2),
                        durationMinutes = c.getInt(3),
                        label = c.getString(4),
                        completedAtMs = c.getLong(5)
                    )
                )
            }
        }
        return list
    }

    fun insertFocusSession(session: FocusSessionRecord) {
        val cv = ContentValues().apply {
            put("id", session.id)
            put("date_key", session.dateKey)
            put("mode", session.mode)
            put("duration_minutes", session.durationMinutes)
            put("label", session.label)
            put("completed_at_ms", session.completedAtMs)
        }
        writableDatabase.insertWithOnConflict("focus_sessions", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    // ---- Tasks & To-Do ----

    fun getAllTasks(): List<TaskItem> {
        val list = mutableListOf<TaskItem>()
        readableDatabase.rawQuery(
            "SELECT id, kind, title, is_completed, priority, due_date_key, created_at_ms FROM tasks ORDER BY is_completed ASC, priority DESC, created_at_ms DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    TaskItem(
                        id = c.getString(0),
                        kind = c.getString(1),
                        title = c.getString(2),
                        isCompleted = c.getInt(3) == 1,
                        priority = c.getInt(4),
                        dueDateKey = c.getString(5),
                        createdAtMs = c.getLong(6)
                    )
                )
            }
        }
        return list
    }

    fun upsertTask(item: TaskItem) {
        val cv = ContentValues().apply {
            put("id", item.id)
            put("kind", item.kind)
            put("title", item.title)
            put("is_completed", if (item.isCompleted) 1 else 0)
            put("priority", item.priority.coerceIn(0, 2))
            put("due_date_key", item.dueDateKey)
            put("created_at_ms", item.createdAtMs)
        }
        writableDatabase.insertWithOnConflict("tasks", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun toggleTaskCompleted(id: String): Boolean {
        val db = writableDatabase
        var next = false
        db.beginTransaction()
        try {
            db.rawQuery("SELECT is_completed FROM tasks WHERE id = ?", arrayOf(id)).use { c ->
                if (c.moveToFirst()) next = c.getInt(0) == 0
            }
            db.update(
                "tasks",
                ContentValues().apply { put("is_completed", if (next) 1 else 0) },
                "id = ?",
                arrayOf(id)
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return next
    }

    fun deleteTask(id: String) {
        writableDatabase.delete("tasks", "id = ?", arrayOf(id))
    }

    fun clearCompletedTasks(kind: String) {
        writableDatabase.delete("tasks", "kind = ? AND is_completed = 1", arrayOf(kind))
    }

    // ---- Daily Quick Notes ----

    fun getAllQuickNotes(): List<QuickNoteItem> {
        val list = mutableListOf<QuickNoteItem>()
        readableDatabase.rawQuery(
            "SELECT id, title, content, updated_at_ms FROM quick_notes ORDER BY updated_at_ms DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    QuickNoteItem(
                        id = c.getString(0),
                        title = c.getString(1),
                        content = c.getString(2),
                        updatedAtMs = c.getLong(3)
                    )
                )
            }
        }
        return list
    }

    fun upsertQuickNote(note: QuickNoteItem) {
        if (note.title.isBlank() && note.content.isBlank()) {
            writableDatabase.delete("quick_notes", "id = ?", arrayOf(note.id))
            return
        }
        val cv = ContentValues().apply {
            put("id", note.id)
            put("title", note.title)
            put("content", note.content)
            put("updated_at_ms", note.updatedAtMs)
        }
        writableDatabase.insertWithOnConflict("quick_notes", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteQuickNote(id: String) {
        writableDatabase.delete("quick_notes", "id = ?", arrayOf(id))
    }

    fun resetSyllabusProgressOnly() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("UPDATE subjects SET is_completed = 0")
            db.execSQL("UPDATE chapters SET is_completed = 0")
            db.execSQL("UPDATE topics SET is_completed = 0")
            db.execSQL("UPDATE subtopics SET is_completed = 0")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun clearAllData() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("attachments", null, null)
            db.delete("subtopics", null, null)
            db.delete("topics", null, null)
            db.delete("chapters", null, null)
            db.delete("subjects", null, null)
            db.delete("countdowns", null, null)
            db.delete("daily_reviews", null, null)
            db.delete("focus_sessions", null, null)
            db.delete("tasks", null, null)
            db.delete("quick_notes", null, null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    companion object {
        private const val DB_NAME = "horizon.db"
        private const val DB_VERSION = 3
    }
}
