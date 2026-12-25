package com.horizon.study.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Mirrors all TOPR data into a real user-owned folder (`TOPR/`) via Android
 * Storage Access Framework (SAF) so files survive Clear Data & Uninstall across
 * Android 8–15 without invasive permissions.
 *
 * Structure:
 *   TOPR/
 *   ├── Countdowns/countdowns.json
 *   ├── Focus/sessions.json
 *   ├── DailyReview/reviews.json + YYYY-MM-DD.txt
 *   ├── Syllabus/<Subject>/<Chapter>/<Topic>/notes/<title>.txt | <img.png>
 *   │   └── <OptionalSubtopic>/notes/<title>.txt | <img.png>
 *   └── backup/topr_backup.json
 */
object ToprStorageManager {

    private data class ChildEntry(
        val docId: String,
        val name: String,
        val mimeType: String,
        val uri: Uri
    ) {
        val isDir: Boolean get() = mimeType == DocumentsContract.Document.MIME_TYPE_DIR
    }

    fun sanitizeName(raw: String): String {
        val cleaned = raw.trim()
            .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
            .replace(Regex("\\s+"), " ")
            .trim('.')
            .take(64)
        return cleaned.ifEmpty { "Untitled" }
    }

    fun extractFolderLabel(treeUri: Uri): String {
        val id = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrDefault("TOPR")
        val tail = id.substringAfterLast(':').substringAfterLast('/')
        return tail.ifBlank { "TOPR" }
    }

    private fun rootDocUri(treeUri: Uri): Uri {
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        return DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
    }

    private fun listChildren(cr: ContentResolver, treeUri: Uri, parentDocId: String): List<ChildEntry> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        val out = mutableListOf<ChildEntry>()
        runCatching {
            cr.query(childrenUri, projection, null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val docId = c.getString(0)
                    val name = c.getString(1) ?: continue
                    val mime = c.getString(2) ?: ""
                    out.add(
                        ChildEntry(
                            docId = docId,
                            name = name,
                            mimeType = mime,
                            uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        )
                    )
                }
            }
        }
        return out
    }

    private fun ensureDir(cr: ContentResolver, treeUri: Uri, parentDocId: String, name: String): ChildEntry? {
        val safe = sanitizeName(name)
        val existing = listChildren(cr, treeUri, parentDocId).firstOrNull { it.isDir && it.name == safe }
        if (existing != null) return existing
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
        val createdUri = runCatching {
            DocumentsContract.createDocument(cr, parentUri, DocumentsContract.Document.MIME_TYPE_DIR, safe)
        }.getOrNull() ?: return null
        val newDocId = DocumentsContract.getDocumentId(createdUri)
        return ChildEntry(newDocId, safe, DocumentsContract.Document.MIME_TYPE_DIR, createdUri)
    }

    private fun writeFile(
        cr: ContentResolver,
        treeUri: Uri,
        parentDocId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Boolean {
        val safe = sanitizeName(fileName)
        val existing = listChildren(cr, treeUri, parentDocId).firstOrNull { !it.isDir && it.name == safe }
        val targetUri = existing?.uri ?: runCatching {
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
            DocumentsContract.createDocument(cr, parentUri, mimeType, safe)
        }.getOrNull() ?: return false

        return runCatching {
            cr.openOutputStream(targetUri, "wt")?.use { out ->
                out.write(bytes)
            }
            true
        }.getOrDefault(false)
    }

    private fun readFileText(cr: ContentResolver, uri: Uri): String? {
        return runCatching {
            cr.openInputStream(uri)?.use { it.bufferedReader(Charsets.UTF_8).readText() }
        }.getOrNull()
    }

    private fun deleteDocSafe(cr: ContentResolver, uri: Uri) {
        runCatching { DocumentsContract.deleteDocument(cr, uri) }
    }

    private fun humanNoteText(raw: String): String {
        return if (raw.trimStart().startsWith("{")) {
            runCatching { JSONObject(raw).optString("text", raw) }.getOrDefault(raw)
        } else raw
    }

    /**
     * Full deterministic mirror sync so every add, rename, edit, or delete in TOPR
     * matches 1:1 with the real `TOPR/` folder in mobile storage.
     */
    suspend fun syncFullMirror(
        context: Context,
        treeUri: Uri,
        state: HorizonUiState,
        backupJson: String
    ): Boolean = withContext(Dispatchers.IO) {
        val cr = context.contentResolver
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return@withContext false

        runCatching {
            // 1. Unified backup JSON
            val backupDir = ensureDir(cr, treeUri, rootDocId, "backup") ?: return@runCatching false
            writeFile(cr, treeUri, backupDir.docId, "topr_backup.json", "application/json", backupJson.toByteArray(Charsets.UTF_8))

            // 2. Countdowns section mirror
            val countdownDir = ensureDir(cr, treeUri, rootDocId, "Countdowns")
            if (countdownDir != null) {
                val arr = JSONArray().apply {
                    state.countdowns.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id); put("title", c.title); put("category", c.category)
                            put("startEpochMs", c.startEpochMs); put("targetEpochMs", c.targetEpochMs)
                            put("accentIndex", c.accentIndex); put("isPinnedToWidget", c.isPinnedToWidget)
                        })
                    }
                }
                writeFile(cr, treeUri, countdownDir.docId, "countdowns.json", "application/json", arr.toString(2).toByteArray())
            }

            // 3. Focus section mirror
            val focusDir = ensureDir(cr, treeUri, rootDocId, "Focus")
            if (focusDir != null) {
                val arr = JSONArray().apply {
                    state.focusSessions.forEach { f ->
                        put(JSONObject().apply {
                            put("id", f.id); put("dateKey", f.dateKey); put("mode", f.mode)
                            put("durationMinutes", f.durationMinutes); put("label", f.label)
                            put("completedAtMs", f.completedAtMs)
                        })
                    }
                }
                writeFile(cr, treeUri, focusDir.docId, "sessions.json", "application/json", arr.toString(2).toByteArray())
            }

            // 4. Daily Review mirror (readable .txt per date + reviews.json)
            val reviewDir = ensureDir(cr, treeUri, rootDocId, "DailyReview")
            if (reviewDir != null) {
                val activeNames = mutableSetOf("reviews.json")
                val arr = JSONArray()
                state.reviews.forEach { r ->
                    arr.put(JSONObject().apply {
                        put("dateKey", r.dateKey); put("content", r.content)
                        put("mood", r.mood); put("updatedAtMs", r.updatedAtMs)
                    })
                    val fname = sanitizeName("${r.dateKey}.txt")
                    activeNames.add(fname)
                    writeFile(cr, treeUri, reviewDir.docId, fname, "text/plain", r.content.toByteArray(Charsets.UTF_8))
                }
                writeFile(cr, treeUri, reviewDir.docId, "reviews.json", "application/json", arr.toString(2).toByteArray())
                listChildren(cr, treeUri, reviewDir.docId).forEach { child ->
                    if (!child.isDir && child.name !in activeNames) deleteDocSafe(cr, child.uri)
                }
            }

            // 4b. Tasks / To-Do / Quick Notes mirror
            val tasksDir = ensureDir(cr, treeUri, rootDocId, "Tasks")
            if (tasksDir != null) {
                val tasksArr = JSONArray().apply {
                    state.tasks.forEach { t ->
                        put(JSONObject().apply {
                            put("id", t.id); put("kind", t.kind); put("title", t.title)
                            put("isCompleted", t.isCompleted); put("priority", t.priority)
                            put("dueDateKey", t.dueDateKey); put("createdAtMs", t.createdAtMs)
                        })
                    }
                }
                writeFile(cr, treeUri, tasksDir.docId, "tasks.json", "application/json", tasksArr.toString(2).toByteArray(Charsets.UTF_8))

                val notesArr = JSONArray().apply {
                    state.quickNotes.forEach { n ->
                        put(JSONObject().apply {
                            put("id", n.id); put("title", n.title)
                            put("content", n.content); put("updatedAtMs", n.updatedAtMs)
                        })
                    }
                }
                writeFile(cr, treeUri, tasksDir.docId, "quick_notes.json", "application/json", notesArr.toString(2).toByteArray(Charsets.UTF_8))
            }

            // 5. Syllabus section real folder tree mirror (Subject -> Chapter -> Topic -> optional Subtopic)
            val syllabusDir = ensureDir(cr, treeUri, rootDocId, "Syllabus") ?: return@runCatching true
            val desiredSubjectDirs = mutableSetOf<String>()

            state.subjects.forEach { subj ->
                val sName = sanitizeName(subj.name)
                desiredSubjectDirs.add(sName)
                val sDir = ensureDir(cr, treeUri, syllabusDir.docId, sName) ?: return@forEach

                val desiredChapterDirs = mutableSetOf<String>()
                subj.chapters.forEach { ch ->
                    val cName = sanitizeName(ch.name)
                    desiredChapterDirs.add(cName)
                    val cDir = ensureDir(cr, treeUri, sDir.docId, cName) ?: return@forEach

                    val desiredTopicDirs = mutableSetOf<String>()
                    ch.topics.forEach { tp ->
                        val tName = sanitizeName(tp.name)
                        desiredTopicDirs.add(tName)
                        val tDir = ensureDir(cr, treeUri, cDir.docId, tName) ?: return@forEach

                        // Sync Topic's own notes/images/doodles
                        syncOwnerNotes(cr, treeUri, tDir.docId, tp.attachments)

                        // Sync optional Subtopics folders
                        val desiredSubDirs = mutableSetOf("notes")
                        tp.subtopics.forEach { st ->
                            val stName = sanitizeName(st.name)
                            desiredSubDirs.add(stName)
                            val stDir = ensureDir(cr, treeUri, tDir.docId, stName) ?: return@forEach
                            syncOwnerNotes(cr, treeUri, stDir.docId, st.attachments)
                        }
                        listChildren(cr, treeUri, tDir.docId).forEach { child ->
                            if (child.isDir && child.name !in desiredSubDirs) deleteDocSafe(cr, child.uri)
                        }
                    }
                    listChildren(cr, treeUri, cDir.docId).forEach { child ->
                        if (child.isDir && child.name !in desiredTopicDirs) deleteDocSafe(cr, child.uri)
                    }
                }
                listChildren(cr, treeUri, sDir.docId).forEach { child ->
                    if (child.isDir && child.name !in desiredChapterDirs) deleteDocSafe(cr, child.uri)
                }
            }

            // Permanently remove deleted Subject folders from mobile storage
            listChildren(cr, treeUri, syllabusDir.docId).forEach { child ->
                if (child.isDir && child.name !in desiredSubjectDirs) deleteDocSafe(cr, child.uri)
            }
            true
        }.getOrDefault(false)
    }

    private fun syncOwnerNotes(
        cr: ContentResolver,
        treeUri: Uri,
        ownerDocId: String,
        attachments: List<TopicAttachment>
    ) {
        if (attachments.isEmpty()) {
            listChildren(cr, treeUri, ownerDocId).firstOrNull { it.isDir && it.name == "notes" }?.let {
                deleteDocSafe(cr, it.uri)
            }
            return
        }
        val notesDir = ensureDir(cr, treeUri, ownerDocId, "notes") ?: return
        val activeFiles = mutableSetOf<String>()

        val existingFiles = listChildren(cr, treeUri, notesDir.docId)
        attachments.forEach { att ->
            if (att.isImage && att.imagePath.isNotBlank()) {
                val src = File(att.imagePath)
                if (src.exists() && src.length() > 0L) {
                    val fname = sanitizeName("${if (att.isDoodle) "doodle" else "img"}_${att.id.take(8)}.png")
                    activeFiles.add(fname)
                    val alreadyThere = existingFiles.any { !it.isDir && it.name == fname }
                    if (!alreadyThere) {
                        writeFileFromFile(cr, treeUri, notesDir.docId, fname, "image/png", src)
                    }
                }
            } else {
                val fname = sanitizeName("${att.title}_${att.id.take(6)}.txt")
                activeFiles.add(fname)
                writeFile(
                    cr,
                    treeUri,
                    notesDir.docId,
                    fname,
                    "text/plain",
                    humanNoteText(att.textContent).toByteArray(Charsets.UTF_8)
                )
            }
        }

        // Remove deleted notes/images/doodles from storage immediately
        listChildren(cr, treeUri, notesDir.docId).forEach { child ->
            if (!child.isDir && child.name !in activeFiles) deleteDocSafe(cr, child.uri)
        }
    }

    private fun writeFileFromFile(
        cr: ContentResolver,
        treeUri: Uri,
        parentDocId: String,
        fileName: String,
        mimeType: String,
        src: File
    ): Boolean {
        val safe = sanitizeName(fileName)
        val existing = listChildren(cr, treeUri, parentDocId).firstOrNull { !it.isDir && it.name == safe }
        val targetUri = existing?.uri ?: runCatching {
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
            DocumentsContract.createDocument(cr, parentUri, mimeType, safe)
        }.getOrNull() ?: return false
        return runCatching {
            cr.openOutputStream(targetUri, "wt")?.use { out ->
                src.inputStream().use { inp -> inp.copyTo(out) }
            }
            true
        }.getOrDefault(false)
    }

    suspend fun readBackupJsonFromTree(context: Context, treeUri: Uri): String? =
        withContext(Dispatchers.IO) {
            val cr = context.contentResolver
            val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
                ?: return@withContext null
            val backupDir = listChildren(cr, treeUri, rootDocId).firstOrNull { it.isDir && it.name == "backup" }
                ?: return@withContext null
            val file = listChildren(cr, treeUri, backupDir.docId)
                .firstOrNull { !it.isDir && it.name == "topr_backup.json" }
                ?: return@withContext null
            readFileText(cr, file.uri)
        }

    /**
     * Restores PNG images and doodle sketches from `TOPR/Syllabus/.../notes/` back into
     * app internal storage after reinstalling the app or clearing data.
     */
    suspend fun restoreImagesFromTree(
        context: Context,
        treeUri: Uri,
        db: HorizonDatabase,
        attachmentsDir: File
    ): Int = withContext(Dispatchers.IO) {
        val cr = context.contentResolver
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return@withContext 0
        val syllabusDir = listChildren(cr, treeUri, rootDocId).firstOrNull { it.isDir && it.name == "Syllabus" }
            ?: return@withContext 0

        val subjects = runCatching { db.getFullSyllabus() }.getOrDefault(emptyList())
        var restored = 0

        fun restoreIntoOwner(ownerId: String, ownerDocId: String) {
            val notesDir = listChildren(cr, treeUri, ownerDocId).firstOrNull { it.isDir && it.name == "notes" }
                ?: return
            listChildren(cr, treeUri, notesDir.docId).forEach { child ->
                if (!child.isDir && (child.name.endsWith(".png", true) || child.name.endsWith(".jpg", true) || child.name.endsWith(".jpeg", true) || child.name.endsWith(".webp", true))) {
                    val out = File(attachmentsDir, "restored_${UUID.randomUUID()}.png")
                    val copied = runCatching {
                        cr.openInputStream(child.uri)?.use { inp ->
                            out.outputStream().use { dest ->
                                val buf = ByteArray(8192)
                                var total = 0L
                                val maxBytes = 25L * 1024L * 1024L
                                while (true) {
                                    val n = inp.read(buf)
                                    if (n <= 0) break
                                    total += n
                                    if (total > maxBytes) error("Image too large")
                                    dest.write(buf, 0, n)
                                }
                            }
                            true
                        } ?: false
                    }.getOrDefault(false)
                    if (!copied || !out.exists() || out.length() <= 0L) {
                        runCatching { out.delete() }
                        return@forEach
                    }
                    val isDoodle = child.name.startsWith("doodle_")
                    runCatching {
                        db.upsertAttachment(
                            TopicAttachment(
                                id = UUID.randomUUID().toString(),
                                topicId = ownerId,
                                type = if (isDoodle) "doodle" else "image",
                                title = if (isDoodle) "Sketch" else "Image",
                                textContent = "",
                                imagePath = out.absolutePath,
                                createdAtMs = System.currentTimeMillis()
                            )
                        )
                        restored++
                    }
                }
            }
        }

        val sChildren = listChildren(cr, treeUri, syllabusDir.docId)
        subjects.forEach { subj ->
            val sDir = sChildren.firstOrNull { it.isDir && it.name == sanitizeName(subj.name) } ?: return@forEach
            val cChildren = listChildren(cr, treeUri, sDir.docId)
            subj.chapters.forEach { ch ->
                val cDir = cChildren.firstOrNull { it.isDir && it.name == sanitizeName(ch.name) } ?: return@forEach
                val tChildren = listChildren(cr, treeUri, cDir.docId)
                ch.topics.forEach { tp ->
                    val tDir = tChildren.firstOrNull { it.isDir && it.name == sanitizeName(tp.name) } ?: return@forEach
                    restoreIntoOwner(tp.id, tDir.docId)
                    val stChildren = listChildren(cr, treeUri, tDir.docId)
                    tp.subtopics.forEach { st ->
                        val stDir = stChildren.firstOrNull { it.isDir && it.name == sanitizeName(st.name) } ?: return@forEach
                        restoreIntoOwner(st.id, stDir.docId)
                    }
                }
            }
        }
        restored
    }

    /**
     * Permanently deletes all TOPR section folders inside the connected mobile storage folder.
     * Used ONLY by "Clear All Permanently" — normal uninstall never calls this!
     */
    suspend fun wipeAllStorageSections(context: Context, treeUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            val cr = context.contentResolver
            val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
                ?: return@withContext false
            val managedNames = setOf("Countdowns", "Focus", "DailyReview", "Tasks", "Syllabus", "backup")
            runCatching {
                listChildren(cr, treeUri, rootDocId).forEach { child ->
                    if (child.name in managedNames) {
                        deleteDocSafe(cr, child.uri)
                    }
                }
                true
            }.getOrDefault(false)
        }
}
