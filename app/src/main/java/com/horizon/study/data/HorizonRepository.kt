package com.horizon.study.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.LruCache
import com.horizon.study.core.BackupValidationReport
import com.horizon.study.core.DayActivity
import com.horizon.study.core.HorizonCore
import com.horizon.study.core.StreakData
import com.horizon.study.core.SyllabusProgressSummary
import com.horizon.study.service.DailyReviewReminderReceiver
import com.horizon.study.widget.CountdownWidgetProvider
import com.horizon.study.widget.FocusWidgetProvider
import com.horizon.study.widget.TasksWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.UUID

class HorizonRepository(private val context: Context) {
    private val appContext = context.applicationContext
    private val db = HorizonDatabase(appContext)
    val prefs = PreferencesStore(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var mirrorJob: Job? = null

    private val attachmentsDir: File by lazy {
        File(appContext.filesDir, "attachments").apply { if (!exists()) mkdirs() }
    }

    private val bitmapCache = object : LruCache<String, Bitmap>(20) {}

    private val _state = MutableStateFlow(HorizonUiState())
    val state: StateFlow<HorizonUiState> = _state.asStateFlow()

    init {
        scope.launch {
            runCatching { SampleDataSeeder.seedIfNeeded(db, prefs) }
                .onFailure { android.util.Log.e("TOPR", "Seeding failed", it) }
            reloadAll()
        }
    }

    @Synchronized
    fun reloadAll(triggerMirror: Boolean = false) {
        val countdowns = runCatching { db.getAllCountdowns() }.getOrDefault(_state.value.countdowns)
        val subjects = runCatching { db.getFullSyllabus() }.getOrDefault(_state.value.subjects)
        val reviews = runCatching { db.getAllReviews() }.getOrDefault(_state.value.reviews)
        val sessions = runCatching { db.getAllFocusSessions() }.getOrDefault(_state.value.focusSessions)
        val tasks = runCatching { db.getAllTasks() }.getOrDefault(_state.value.tasks)
        val quickNotes = runCatching { db.getAllQuickNotes() }.getOrDefault(_state.value.quickNotes)
        val settings = runCatching { prefs.loadSettings() }.getOrDefault(_state.value.settings)
        val todayKey = LocalDate.now().toString()
        val todayCount = sessions.count { it.dateKey == todayKey }
        val timer = runCatching { prefs.loadTimerSnapshot() }.getOrDefault(_state.value.timer)
            .copy(completedSessionsToday = todayCount)

        val validDefaultId = settings.defaultWidgetCountdownId?.takeIf { id ->
            countdowns.any { it.id == id }
        } ?: countdowns.firstOrNull { it.isPinnedToWidget }?.id ?: countdowns.firstOrNull()?.id

        val normalizedSettings = if (validDefaultId != settings.defaultWidgetCountdownId) {
            settings.copy(defaultWidgetCountdownId = validDefaultId).also { prefs.saveSettings(it) }
        } else settings

        val nextState = HorizonUiState(
            countdowns = countdowns,
            subjects = subjects,
            reviews = reviews,
            focusSessions = sessions,
            tasks = tasks,
            quickNotes = quickNotes,
            settings = normalizedSettings,
            timer = timer,
            isLoaded = true
        )
        _state.value = nextState

        if (triggerMirror) {
            scheduleStorageMirror(nextState)
        }
    }

    private fun refreshWidgets() {
        runCatching { CountdownWidgetProvider.refreshAll(appContext) }
        runCatching { TasksWidgetProvider.refreshAll(appContext) }
        runCatching { FocusWidgetProvider.refreshAll(appContext) }
    }

    // ---- Tasks / To-Do / Quick Notes (mirrored to TOPR/Tasks/ & live widget) ----

    fun addTask(kind: String, title: String, priority: Int = 1, dueDateKey: String = "") {
        val clean = title.trim()
        if (clean.isEmpty()) return
        scope.launch {
            db.upsertTask(
                TaskItem(
                    id = UUID.randomUUID().toString(),
                    kind = if (kind == "todo") "todo" else "task",
                    title = clean,
                    isCompleted = false,
                    priority = priority.coerceIn(0, 2),
                    dueDateKey = dueDateKey,
                    createdAtMs = System.currentTimeMillis()
                )
            )
            reloadAll(triggerMirror = true)
            TasksWidgetProvider.refreshAll(appContext)
        }
    }

    fun updateTask(item: TaskItem) {
        scope.launch {
            db.upsertTask(item)
            reloadAll(triggerMirror = true)
            TasksWidgetProvider.refreshAll(appContext)
        }
    }

    fun toggleTask(id: String) {
        scope.launch {
            db.toggleTaskCompleted(id)
            reloadAll(triggerMirror = true)
            TasksWidgetProvider.refreshAll(appContext)
        }
    }

    fun deleteTask(id: String) {
        scope.launch {
            db.deleteTask(id)
            reloadAll(triggerMirror = true)
            TasksWidgetProvider.refreshAll(appContext)
        }
    }

    fun clearCompletedTasks(kind: String) {
        scope.launch {
            db.clearCompletedTasks(if (kind == "todo") "todo" else "task")
            reloadAll(triggerMirror = true)
            TasksWidgetProvider.refreshAll(appContext)
        }
    }

    fun upsertQuickNote(id: String?, title: String, content: String) {
        val noteId = id ?: UUID.randomUUID().toString()
        scope.launch {
            db.upsertQuickNote(
                QuickNoteItem(
                    id = noteId,
                    title = title.trim(),
                    content = content,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            reloadAll(triggerMirror = true)
            TasksWidgetProvider.refreshAll(appContext)
        }
    }

    fun deleteQuickNote(id: String) {
        scope.launch {
            db.deleteQuickNote(id)
            reloadAll(triggerMirror = true)
            TasksWidgetProvider.refreshAll(appContext)
        }
    }

    // ---- Connected Mobile Storage (`TOPR/`) Live Mirror ----

    private fun scheduleStorageMirror(snapshot: HorizonUiState = _state.value) {
        val rawUri = snapshot.settings.storageTreeUri ?: return
        mirrorJob?.cancel()
        mirrorJob = scope.launch {
            delay(450L)
            val treeUri = runCatching { Uri.parse(rawUri) }.getOrNull() ?: return@launch
            val json = buildBackupJson(snapshot)
            val ok = ToprStorageManager.syncFullMirror(appContext, treeUri, snapshot, json)
            if (ok) {
                val ts = System.currentTimeMillis()
                val updated = _state.value.settings.copy(lastSyncedAtMs = ts)
                prefs.saveSettings(updated)
                _state.update { it.copy(settings = updated) }
            }
        }
    }

    suspend fun connectStorageFolder(treeUri: Uri): String = withContext(Dispatchers.IO) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { appContext.contentResolver.takePersistableUriPermission(treeUri, flags) }

        val label = ToprStorageManager.extractFolderLabel(treeUri)
        val updated = _state.value.settings.copy(
            storageTreeUri = treeUri.toString(),
            storageFolderLabel = label
        )
        prefs.saveSettings(updated)
        _state.update { it.copy(settings = updated) }

        // If an existing TOPR backup lives in that folder, inform caller so UI can offer 1-tap restore!
        val existingBackup = ToprStorageManager.readBackupJsonFromTree(appContext, treeUri)
        if (existingBackup != null) {
            return@withContext "BACKUP_FOUND"
        }

        // Otherwise mirror current app contents into TOPR/ immediately.
        val ok = ToprStorageManager.syncFullMirror(
            appContext, treeUri, _state.value, buildBackupJson(_state.value)
        )
        if (ok) {
            val ts = System.currentTimeMillis()
            val synced = _state.value.settings.copy(lastSyncedAtMs = ts)
            prefs.saveSettings(synced)
            _state.update { it.copy(settings = synced) }
        }
        if (ok) "SYNCED" else "FAILED"
    }

    suspend fun syncStorageNow(): Boolean = withContext(Dispatchers.IO) {
        val rawUri = _state.value.settings.storageTreeUri ?: return@withContext false
        val treeUri = runCatching { Uri.parse(rawUri) }.getOrNull() ?: return@withContext false
        val snap = _state.value
        val ok = ToprStorageManager.syncFullMirror(appContext, treeUri, snap, buildBackupJson(snap))
        if (ok) {
            val ts = System.currentTimeMillis()
            val synced = _state.value.settings.copy(lastSyncedAtMs = ts)
            prefs.saveSettings(synced)
            _state.update { it.copy(settings = synced) }
        }
        ok
    }

    suspend fun restoreFromConnectedStorage(): BackupValidationReport = withContext(Dispatchers.IO) {
        val rawUri = _state.value.settings.storageTreeUri
            ?: return@withContext BackupValidationReport(false, 0, 0, 0, 0, 0, "No TOPR folder connected")
        val treeUri = runCatching { Uri.parse(rawUri) }.getOrNull()
            ?: return@withContext BackupValidationReport(false, 0, 0, 0, 0, 0, "Invalid TOPR folder link")
        val rawJson = ToprStorageManager.readBackupJsonFromTree(appContext, treeUri)
            ?: return@withContext BackupValidationReport(false, 0, 0, 0, 0, 0, "No backup found in TOPR/backup")
        val report = importBackupJson(rawJson, syncAfter = false)
        if (report.valid) {
            ToprStorageManager.restoreImagesFromTree(appContext, treeUri, db, attachmentsDir)
            reloadAll(triggerMirror = false)
            refreshWidgets()
        }
        report
    }

    // ---- Countdowns ----

    fun upsertCountdown(item: CountdownItem) {
        scope.launch {
            val shouldBeDefault = item.isPinnedToWidget ||
                _state.value.countdowns.isEmpty() ||
                prefs.getDefaultWidgetCountdown() == null
            val finalItem = if (shouldBeDefault) item.copy(isPinnedToWidget = true) else item
            db.upsertCountdown(finalItem)
            if (finalItem.isPinnedToWidget) {
                prefs.setDefaultWidgetCountdown(finalItem.id)
            }
            reloadAll(triggerMirror = true)
            refreshWidgets()
        }
    }

    fun pinCountdownToWidget(id: String) {
        scope.launch {
            db.pinCountdown(id)
            prefs.setDefaultWidgetCountdown(id)
            reloadAll(triggerMirror = true)
            refreshWidgets()
        }
    }

    fun deleteCountdown(id: String) {
        scope.launch {
            db.deleteCountdown(id)
            if (prefs.getDefaultWidgetCountdown() == id) {
                val fallback = db.getAllCountdowns().firstOrNull()?.id
                prefs.setDefaultWidgetCountdown(fallback)
                if (fallback != null) db.pinCountdown(fallback)
            }
            reloadAll(triggerMirror = true)
            refreshWidgets()
        }
    }

    // ---- Syllabus (mirrored live to TOPR/Syllabus/) ----

    fun addSubject(name: String, accentIndex: Int = 0) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        scope.launch {
            val nextOrder = (_state.value.subjects.maxOfOrNull { it.orderIndex } ?: -1) + 1
            db.upsertSubject(UUID.randomUUID().toString(), clean, accentIndex, false, nextOrder)
            reloadAll(triggerMirror = true)
        }
    }

    fun renameSubject(id: String, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        scope.launch {
            db.renameSubject(id, clean)
            reloadAll(triggerMirror = true)
        }
    }

    fun toggleSubjectComplete(id: String, completed: Boolean) {
        scope.launch {
            db.setSubjectCompletedCascade(id, completed)
            reloadAll(triggerMirror = true)
        }
    }

    fun deleteSubject(id: String) {
        scope.launch {
            db.deleteSubject(id)
            pruneOrphanImages()
            reloadAll(triggerMirror = true)
        }
    }

    fun addChapter(subjectId: String, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        scope.launch {
            val existing = _state.value.subjects.firstOrNull { it.id == subjectId }?.chapters.orEmpty()
            val nextOrder = (existing.maxOfOrNull { it.orderIndex } ?: -1) + 1
            db.upsertChapter(UUID.randomUUID().toString(), subjectId, clean, false, nextOrder)
            reloadAll(triggerMirror = true)
        }
    }

    fun renameChapter(id: String, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        scope.launch {
            db.renameChapter(id, clean)
            reloadAll(triggerMirror = true)
        }
    }

    fun toggleChapterComplete(id: String, completed: Boolean) {
        scope.launch {
            db.setChapterCompletedCascade(id, completed)
            reloadAll(triggerMirror = true)
        }
    }

    fun deleteChapter(id: String) {
        scope.launch {
            db.deleteChapter(id)
            pruneOrphanImages()
            reloadAll(triggerMirror = true)
        }
    }

    fun addTopic(chapterId: String, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        scope.launch {
            val existing = _state.value.subjects
                .flatMap { it.chapters }
                .firstOrNull { it.id == chapterId }
                ?.topics.orEmpty()
            val nextOrder = (existing.maxOfOrNull { it.orderIndex } ?: -1) + 1
            db.upsertTopic(UUID.randomUUID().toString(), chapterId, clean, false, nextOrder)
            reloadAll(triggerMirror = true)
        }
    }

    fun renameTopic(id: String, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        scope.launch {
            db.renameTopic(id, clean)
            reloadAll(triggerMirror = true)
        }
    }

    fun toggleTopicComplete(id: String, completed: Boolean) {
        scope.launch {
            db.setTopicCompletedCascade(id, completed)
            reloadAll(triggerMirror = true)
        }
    }

    fun deleteTopic(id: String) {
        scope.launch {
            db.deleteTopic(id)
            pruneOrphanImages()
            reloadAll(triggerMirror = true)
        }
    }

    fun addSubtopic(topicId: String, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        scope.launch {
            val existing = _state.value.subjects
                .flatMap { it.chapters }
                .flatMap { it.topics }
                .firstOrNull { it.id == topicId }
                ?.subtopics.orEmpty()
            val nextOrder = (existing.maxOfOrNull { it.orderIndex } ?: -1) + 1
            db.upsertSubtopic(UUID.randomUUID().toString(), topicId, clean, false, nextOrder)
            reloadAll(triggerMirror = true)
        }
    }

    fun renameSubtopic(id: String, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        scope.launch {
            db.renameSubtopic(id, clean)
            reloadAll(triggerMirror = true)
        }
    }

    fun toggleSubtopicComplete(id: String, completed: Boolean) {
        scope.launch {
            db.setSubtopicCompleted(id, completed)
            reloadAll(triggerMirror = true)
        }
    }

    fun deleteSubtopic(id: String) {
        scope.launch {
            db.deleteSubtopic(id)
            pruneOrphanImages()
            reloadAll(triggerMirror = true)
        }
    }

    // ---- Notes Studio Attachments ----

    fun upsertTextAttachment(ownerId: String, title: String, content: String, existingId: String? = null) {
        val cleanTitle = title.trim().ifEmpty { "Note" }
        val isEmptyRich = runCatching {
            if (content.trimStart().startsWith("{")) {
                JSONObject(content).optString("text").isBlank()
            } else content.isBlank()
        }.getOrDefault(content.isBlank())

        if (isEmptyRich && title.trim().isEmpty()) {
            if (existingId != null) {
                scope.launch {
                    db.deleteAttachment(existingId)
                    reloadAll(triggerMirror = true)
                }
            }
            return
        }
        val attachmentId = existingId ?: UUID.randomUUID().toString()
        scope.launch {
            db.upsertAttachment(
                TopicAttachment(
                    id = attachmentId,
                    topicId = ownerId,
                    type = "text",
                    title = cleanTitle,
                    textContent = content,
                    imagePath = "",
                    createdAtMs = System.currentTimeMillis()
                )
            )
            reloadAll(triggerMirror = true)
        }
    }

    fun addImageAttachmentFromUri(ownerId: String, uri: Uri, title: String = "Image") {
        scope.launch {
            runCatching {
                val tmpFile = File(attachmentsDir, "tmp_${UUID.randomUUID()}.img")
                val copied = appContext.contentResolver.openInputStream(uri)?.use { inp ->
                    FileOutputStream(tmpFile).use { out -> inp.copyTo(out) }
                    true
                } ?: false
                if (!copied || !tmpFile.exists()) return@runCatching

                val fileName = "${UUID.randomUUID()}.png"
                val outFile = File(attachmentsDir, fileName)
                try {
                    val ok = PngCompressor.compressToPngFile(tmpFile, outFile)
                    if (!ok && tmpFile.exists()) {
                        tmpFile.copyTo(outFile, overwrite = true)
                    }
                } finally {
                    runCatching { tmpFile.delete() }
                }

                db.upsertAttachment(
                    TopicAttachment(
                        id = UUID.randomUUID().toString(),
                        topicId = ownerId,
                        type = "image",
                        title = title.trim().ifEmpty { "Image" },
                        textContent = "",
                        imagePath = outFile.absolutePath,
                        createdAtMs = System.currentTimeMillis()
                    )
                )
                reloadAll(triggerMirror = true)
            }
        }
    }

    suspend fun exportImageToGallery(path: String, title: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val src = File(path)
            require(src.exists() && src.length() > 0L) { "Image file not found" }
            val safeName = title.trim()
                .replace(Regex("[^A-Za-z0-9._-]+"), "_")
                .trim('_')
                .ifEmpty { "TOPR_Note" }
            val displayName = "TOPR_${safeName}_${System.currentTimeMillis() / 1000L}.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/TOPR")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = appContext.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create gallery entry")
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        src.inputStream().use { inp -> inp.copyTo(out) }
                    } ?: error("Could not open gallery stream")
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } catch (t: Throwable) {
                    runCatching { resolver.delete(uri, null, null) }
                    throw t
                }
                "Pictures/TOPR/$displayName"
            } else {
                val baseDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val targetDir = File(baseDir, "TOPR").apply { mkdirs() }
                val dest = File(targetDir, displayName)
                src.copyTo(dest, overwrite = true)
                MediaScannerConnection.scanFile(appContext, arrayOf(dest.absolutePath), arrayOf("image/png"), null)
                "Pictures/TOPR/$displayName"
            }
        }
    }

    fun saveDoodleAttachment(ownerId: String, bitmap: Bitmap, title: String = "Sketch") {
        scope.launch {
            runCatching {
                val fileName = "doodle_${UUID.randomUUID()}.png"
                val outFile = File(attachmentsDir, fileName)
                FileOutputStream(outFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
                }
                db.upsertAttachment(
                    TopicAttachment(
                        id = UUID.randomUUID().toString(),
                        topicId = ownerId,
                        type = "doodle",
                        title = title.trim().ifEmpty { "Sketch" },
                        textContent = "",
                        imagePath = outFile.absolutePath,
                        createdAtMs = System.currentTimeMillis()
                    )
                )
                reloadAll(triggerMirror = true)
            }
        }
    }

    fun deleteAttachment(attachment: TopicAttachment) {
        scope.launch {
            db.deleteAttachment(attachment.id)
            if (attachment.isImage && attachment.imagePath.isNotBlank()) {
                bitmapCache.evictAll()
                runCatching { File(attachment.imagePath).delete() }
            }
            reloadAll(triggerMirror = true)
        }
    }

    suspend fun loadBitmap(path: String, reqMaxPx: Int = 1024): Bitmap? = withContext(Dispatchers.IO) {
        if (path.isBlank()) return@withContext null
        val safeReqPx = reqMaxPx.coerceIn(32, 2048)
        val cacheKey = "$path@$safeReqPx"
        bitmapCache.get(cacheKey)?.let { if (!it.isRecycled) return@withContext it }
        runCatching {
            val file = File(path)
            if (!file.exists() || file.length() <= 0L) return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while (bounds.outWidth / sample > safeReqPx || bounds.outHeight / sample > safeReqPx) {
                sample *= 2
            }
            val bmp = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            if (bmp != null) bitmapCache.put(cacheKey, bmp)
            bmp
        }.getOrNull()
    }

    private fun pruneOrphanImages() {
        runCatching {
            val active = db.getAllImagePaths()
            attachmentsDir.listFiles()?.forEach { file ->
                if (file.absolutePath !in active) {
                    bitmapCache.evictAll()
                    runCatching { file.delete() }
                }
            }
        }
    }

    // ---- Daily Reviews ----

    fun saveDailyReviewImmediate(dateKey: String, content: String, mood: Int) {
        val entry = DailyReviewEntry(
            dateKey = dateKey,
            content = content,
            mood = mood,
            updatedAtMs = System.currentTimeMillis()
        )
        _state.update { current ->
            val filtered = current.reviews.filterNot { it.dateKey == dateKey }
            val next = if (content.isBlank() && mood == 0) filtered
            else (filtered + entry).sortedByDescending { it.dateKey }
            current.copy(reviews = next)
        }
        scope.launch {
            runCatching { db.upsertReview(entry) }
            scheduleStorageMirror(_state.value)
        }
    }

    // ---- Focus Timer ----

    fun persistTimer(snapshot: TimerSnapshot) {
        prefs.saveTimerSnapshot(snapshot)
        _state.update { it.copy(timer = snapshot) }
        scope.launch {
            runCatching { FocusWidgetProvider.refreshAll(appContext) }
        }
    }

    fun recordFocusSession(mode: Int, durationMinutes: Int, label: String) {
        if (durationMinutes <= 0) return
        val record = FocusSessionRecord(
            id = UUID.randomUUID().toString(),
            dateKey = LocalDate.now().toString(),
            mode = mode,
            durationMinutes = durationMinutes,
            label = label.ifBlank { "Focus Session" },
            completedAtMs = System.currentTimeMillis()
        )
        scope.launch {
            runCatching { db.insertFocusSession(record) }
            reloadAll(triggerMirror = true)
        }
    }

    // ---- Settings ----

    // Sliders fire many updates a second; refresh widgets and alarms off the main thread once settled.
    private val settingsLock = Any()
    private var settingsRefreshJob: Job? = null

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        synchronized(settingsLock) {
            val next = runCatching { transform(_state.value.settings) }.getOrNull() ?: return
            prefs.saveSettings(next)
            _state.update { it.copy(settings = next) }
        }
        settingsRefreshJob?.cancel()
        settingsRefreshJob = scope.launch {
            delay(400L)
            refreshWidgets()
            DailyReviewReminderReceiver.scheduleNext(appContext)
        }
    }

    // ---- Rust Aggregations ----

    fun computeSyllabusSummary(subjects: List<SubjectItem>): SyllabusProgressSummary {
        val json = JSONArray().apply {
            subjects.forEach { s ->
                put(JSONObject().apply {
                    put("completed", s.isCompleted)
                    put("chapters", JSONArray().apply {
                        s.chapters.forEach { c ->
                            put(JSONObject().apply {
                                put("completed", c.isCompleted)
                                put("topics", JSONArray().apply {
                                    c.topics.forEach { t ->
                                        put(JSONObject().apply {
                                            put("completed", t.isCompleted)
                                            put("subtopics", JSONArray().apply {
                                                t.subtopics.forEach { st ->
                                                    put(JSONObject().put("completed", st.isCompleted))
                                                }
                                            })
                                        })
                                    }
                                })
                            })
                        }
                    })
                })
            }
        }.toString()
        return HorizonCore.computeSyllabusProgress(json)
    }

    fun buildDayActivities(state: HorizonUiState): List<DayActivity> {
        val minutesByDate = mutableMapOf<String, Int>()
        state.focusSessions.forEach {
            minutesByDate[it.dateKey] = (minutesByDate[it.dateKey] ?: 0) + it.durationMinutes
        }
        val reviewDates = state.reviews.filter { it.content.isNotBlank() || it.mood > 0 }
            .map { it.dateKey }.toSet()
        val allDates = minutesByDate.keys + reviewDates
        return allDates.map { key ->
            DayActivity(
                dateKey = key,
                hasReview = key in reviewDates,
                focusMinutes = minutesByDate[key] ?: 0
            )
        }
    }

    fun computeStreak(state: HorizonUiState): StreakData {
        val todayKey = LocalDate.now().toString()
        val activeKeys = buildDayActivities(state)
            .filter { it.hasReview || it.focusMinutes > 0 }
            .map { it.dateKey }
        return HorizonCore.computeStreak(todayKey, activeKeys)
    }

    // ---- Backup & Export ----

    fun buildBackupJson(s: HorizonUiState = _state.value): String {
        val root = JSONObject()
        root.put("schemaVersion", 2)
        root.put("exportedAtMs", System.currentTimeMillis())

        root.put("countdowns", JSONArray().apply {
            s.countdowns.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("title", c.title)
                    put("category", c.category)
                    put("startEpochMs", c.startEpochMs)
                    put("targetEpochMs", c.targetEpochMs)
                    put("accentIndex", c.accentIndex)
                    put("isPinnedToWidget", c.isPinnedToWidget)
                    put("createdAtMs", c.createdAtMs)
                })
            }
        })

        root.put("subjects", JSONArray().apply {
            s.subjects.forEach { subj ->
                put(JSONObject().apply {
                    put("id", subj.id)
                    put("name", subj.name)
                    put("accentIndex", subj.accentIndex)
                    put("isCompleted", subj.isCompleted)
                    put("orderIndex", subj.orderIndex)
                    put("chapters", JSONArray().apply {
                        subj.chapters.forEach { ch ->
                            put(JSONObject().apply {
                                put("id", ch.id)
                                put("name", ch.name)
                                put("isCompleted", ch.isCompleted)
                                put("orderIndex", ch.orderIndex)
                                put("topics", JSONArray().apply {
                                    ch.topics.forEach { tp ->
                                        put(JSONObject().apply {
                                            put("id", tp.id)
                                            put("name", tp.name)
                                            put("isCompleted", tp.isCompleted)
                                            put("orderIndex", tp.orderIndex)
                                            put("notes", JSONArray().apply {
                                                tp.attachments.filter { !it.isImage }.forEach { note ->
                                                    put(JSONObject().apply {
                                                        put("id", note.id)
                                                        put("title", note.title)
                                                        put("content", note.textContent)
                                                        put("createdAtMs", note.createdAtMs)
                                                    })
                                                }
                                            })
                                            put("subtopics", JSONArray().apply {
                                                tp.subtopics.forEach { st ->
                                                    put(JSONObject().apply {
                                                        put("id", st.id)
                                                        put("name", st.name)
                                                        put("isCompleted", st.isCompleted)
                                                        put("orderIndex", st.orderIndex)
                                                        put("notes", JSONArray().apply {
                                                            st.attachments.filter { !it.isImage }.forEach { note ->
                                                                put(JSONObject().apply {
                                                                    put("id", note.id)
                                                                    put("title", note.title)
                                                                    put("content", note.textContent)
                                                                    put("createdAtMs", note.createdAtMs)
                                                                })
                                                            }
                                                        })
                                                    })
                                                }
                                            })
                                        })
                                    }
                                })
                            })
                        }
                    })
                })
            }
        })

        root.put("reviews", JSONArray().apply {
            s.reviews.forEach { r ->
                put(JSONObject().apply {
                    put("dateKey", r.dateKey)
                    put("content", r.content)
                    put("mood", r.mood)
                    put("updatedAtMs", r.updatedAtMs)
                })
            }
        })

        root.put("focusSessions", JSONArray().apply {
            s.focusSessions.forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id)
                    put("dateKey", f.dateKey)
                    put("mode", f.mode)
                    put("durationMinutes", f.durationMinutes)
                    put("label", f.label)
                    put("completedAtMs", f.completedAtMs)
                })
            }
        })

        root.put("tasks", JSONArray().apply {
            s.tasks.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("kind", t.kind)
                    put("title", t.title)
                    put("isCompleted", t.isCompleted)
                    put("priority", t.priority)
                    put("dueDateKey", t.dueDateKey)
                    put("createdAtMs", t.createdAtMs)
                })
            }
        })

        root.put("quickNotes", JSONArray().apply {
            s.quickNotes.forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id)
                    put("title", n.title)
                    put("content", n.content)
                    put("updatedAtMs", n.updatedAtMs)
                })
            }
        })

        return root.toString(2)
    }

    suspend fun importBackupJson(rawJson: String, syncAfter: Boolean = true): BackupValidationReport =
        withContext(Dispatchers.IO) {
            val report = HorizonCore.validateBackupJson(rawJson)
            if (!report.valid) return@withContext report

            runCatching {
                // Parse entire backup before wiping existing data so malformed JSON cannot erase user data.
                val root = JSONObject(rawJson)
                val countdowns = root.optJSONArray("countdowns") ?: JSONArray()
                val subjects = root.optJSONArray("subjects") ?: JSONArray()
                val reviews = root.optJSONArray("reviews") ?: JSONArray()
                val sessions = root.optJSONArray("focusSessions") ?: JSONArray()
                val tasksArr = root.optJSONArray("tasks") ?: JSONArray()
                val quickNotesArr = root.optJSONArray("quickNotes") ?: JSONArray()

                val parsedCountdowns = buildList {
                    for (i in 0 until countdowns.length()) {
                        val c = countdowns.optJSONObject(i) ?: continue
                        add(
                            CountdownItem(
                                id = c.optString("id").ifBlank { UUID.randomUUID().toString() },
                                title = c.optString("title", "Countdown").ifBlank { "Countdown" },
                                category = c.optString("category", "General"),
                                startEpochMs = c.optLong("startEpochMs"),
                                targetEpochMs = c.optLong("targetEpochMs"),
                                accentIndex = c.optInt("accentIndex", 0).coerceIn(0, 7),
                                isPinnedToWidget = c.optBoolean("isPinnedToWidget", false),
                                createdAtMs = c.optLong("createdAtMs", System.currentTimeMillis())
                            )
                        )
                    }
                }
                val parsedReviews = buildList {
                    for (i in 0 until reviews.length()) {
                        val r = reviews.optJSONObject(i) ?: continue
                        val dk = r.optString("dateKey")
                        if (dk.isNotBlank()) {
                            add(DailyReviewEntry(dk, r.optString("content"), r.optInt("mood", 0), r.optLong("updatedAtMs", System.currentTimeMillis())))
                        }
                    }
                }
                val parsedSessions = buildList {
                    for (i in 0 until sessions.length()) {
                        val f = sessions.optJSONObject(i) ?: continue
                        add(
                            FocusSessionRecord(
                                id = f.optString("id").ifBlank { UUID.randomUUID().toString() },
                                dateKey = f.optString("dateKey"),
                                mode = f.optInt("mode", 0).coerceIn(0, 3),
                                durationMinutes = f.optInt("durationMinutes", 0).coerceAtLeast(0),
                                label = f.optString("label", "Focus Session"),
                                completedAtMs = f.optLong("completedAtMs", System.currentTimeMillis())
                            )
                        )
                    }
                }
                val parsedTasks = buildList {
                    for (i in 0 until tasksArr.length()) {
                        val t = tasksArr.optJSONObject(i) ?: continue
                        add(
                            TaskItem(
                                id = t.optString("id").ifBlank { UUID.randomUUID().toString() },
                                kind = if (t.optString("kind") == "todo") "todo" else "task",
                                title = t.optString("title", "Task").ifBlank { "Task" },
                                isCompleted = t.optBoolean("isCompleted", false),
                                priority = t.optInt("priority", 1).coerceIn(0, 2),
                                dueDateKey = t.optString("dueDateKey", ""),
                                createdAtMs = t.optLong("createdAtMs", System.currentTimeMillis())
                            )
                        )
                    }
                }
                val parsedNotes = buildList {
                    for (i in 0 until quickNotesArr.length()) {
                        val n = quickNotesArr.optJSONObject(i) ?: continue
                        add(
                            QuickNoteItem(
                                id = n.optString("id").ifBlank { UUID.randomUUID().toString() },
                                title = n.optString("title", ""),
                                content = n.optString("content", ""),
                                updatedAtMs = n.optLong("updatedAtMs", System.currentTimeMillis())
                            )
                        )
                    }
                }

                db.clearAllData()

                parsedCountdowns.forEach { db.upsertCountdown(it) }

                for (i in 0 until subjects.length()) {
                    val subj = subjects.optJSONObject(i) ?: continue
                    val sid = subj.optString("id").ifBlank { UUID.randomUUID().toString() }
                    db.upsertSubject(sid, subj.optString("name", "Subject"), subj.optInt("accentIndex", 0).coerceIn(0, 7), subj.optBoolean("isCompleted", false), subj.optInt("orderIndex", i))
                    val chapters = subj.optJSONArray("chapters") ?: JSONArray()
                    for (j in 0 until chapters.length()) {
                        val ch = chapters.optJSONObject(j) ?: continue
                        val cid = ch.optString("id").ifBlank { UUID.randomUUID().toString() }
                        db.upsertChapter(cid, sid, ch.optString("name", "Chapter"), ch.optBoolean("isCompleted", false), ch.optInt("orderIndex", j))
                        val topics = ch.optJSONArray("topics") ?: JSONArray()
                        for (k in 0 until topics.length()) {
                            val tp = topics.optJSONObject(k) ?: continue
                            val tid = tp.optString("id").ifBlank { UUID.randomUUID().toString() }
                            db.upsertTopic(tid, cid, tp.optString("name", "Topic"), tp.optBoolean("isCompleted", false), tp.optInt("orderIndex", k))
                            val notes = tp.optJSONArray("notes") ?: JSONArray()
                            for (m in 0 until notes.length()) {
                                val n = notes.optJSONObject(m) ?: continue
                                db.upsertAttachment(
                                    TopicAttachment(
                                        id = n.optString("id").ifBlank { UUID.randomUUID().toString() },
                                        topicId = tid,
                                        type = "text",
                                        title = n.optString("title", "Note"),
                                        textContent = n.optString("content", ""),
                                        imagePath = "",
                                        createdAtMs = n.optLong("createdAtMs", System.currentTimeMillis())
                                    )
                                )
                            }
                            val subtopics = tp.optJSONArray("subtopics") ?: JSONArray()
                            for (p in 0 until subtopics.length()) {
                                val st = subtopics.optJSONObject(p) ?: continue
                                val stId = st.optString("id").ifBlank { UUID.randomUUID().toString() }
                                db.upsertSubtopic(stId, tid, st.optString("name", "Subtopic"), st.optBoolean("isCompleted", false), st.optInt("orderIndex", p))
                                val stNotes = st.optJSONArray("notes") ?: JSONArray()
                                for (q in 0 until stNotes.length()) {
                                    val n = stNotes.optJSONObject(q) ?: continue
                                    db.upsertAttachment(
                                        TopicAttachment(
                                            id = n.optString("id").ifBlank { UUID.randomUUID().toString() },
                                            topicId = stId,
                                            type = "text",
                                            title = n.optString("title", "Note"),
                                            textContent = n.optString("content", ""),
                                            imagePath = "",
                                            createdAtMs = n.optLong("createdAtMs", System.currentTimeMillis())
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                parsedReviews.forEach { db.upsertReview(it) }
                parsedSessions.forEach { db.insertFocusSession(it) }
                parsedTasks.forEach { db.upsertTask(it) }
                parsedNotes.forEach { db.upsertQuickNote(it) }

                reloadAll(triggerMirror = syncAfter)
                refreshWidgets()
                report
            }.getOrElse { err ->
                report.copy(valid = false, error = err.message ?: "Import failed")
            }
        }

    fun buildMarkdownSummary(): String {
        val s = _state.value
        val summary = computeSyllabusSummary(s.subjects)
        val totalFocusMin = s.focusSessions.sumOf { it.durationMinutes }
        val streak = computeStreak(s)
        return buildString {
            appendLine("# TOPR Study Summary")
            appendLine()
            appendLine("- **Syllabus Progress:** ${summary.percent}% (${summary.topicsDone}/${summary.topicsTotal} topics)")
            appendLine("- **Total Focus Time:** ${totalFocusMin / 60}h ${totalFocusMin % 60}m")
            appendLine("- **Current Streak:** ${streak.currentStreak} days (Longest: ${streak.longestStreak})")
            appendLine("- **Daily Reviews Logged:** ${s.reviews.size}")
            appendLine()
            appendLine("*Made by luckyXdevelopers*")
        }
    }

    /**
     * Resets syllabus completion checkmarks in BOTH the app AND the connected TOPR/ storage backup,
     * while preserving every Subject, Chapter, Topic, Subtopic, note, image, and doodle!
     */
    fun resetProgressOnly() {
        scope.launch {
            db.resetSyllabusProgressOnly()
            reloadAll(triggerMirror = true)
        }
    }

    /**
     * Permanently deletes everything inside the app AND wipes all mirrored TOPR/ storage folders.
     * Note: normal app uninstall NEVER touches the user-owned TOPR/ storage folder.
     */
    fun clearAllPermanently() {
        scope.launch {
            mirrorJob?.cancel()
            val rawUri = _state.value.settings.storageTreeUri
            if (!rawUri.isNullOrBlank()) {
                runCatching { Uri.parse(rawUri) }.getOrNull()?.let { uri ->
                    ToprStorageManager.wipeAllStorageSections(appContext, uri)
                }
            }
            db.clearAllData()
            bitmapCache.evictAll()
            attachmentsDir.listFiles()?.forEach { runCatching { it.delete() } }
            prefs.setDefaultWidgetCountdown(null)
            reloadAll(triggerMirror = false)
            refreshWidgets()
        }
    }
}
