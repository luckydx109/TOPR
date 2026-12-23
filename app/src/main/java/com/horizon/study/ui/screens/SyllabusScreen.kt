package com.horizon.study.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.horizon.study.data.HorizonRepository
import com.horizon.study.data.SubjectItem
import com.horizon.study.data.TopicAttachment
import com.horizon.study.data.TopicItem
import com.horizon.study.ui.components.GlassCard
import com.horizon.study.ui.components.GlassCheckButton
import com.horizon.study.ui.components.GlassIconButton
import com.horizon.study.ui.components.GlassPillButton
import com.horizon.study.ui.components.GlassProgressBar
import com.horizon.study.ui.theme.HorizonAccents
import com.horizon.study.ui.theme.HorizonMotion
import com.horizon.study.ui.theme.LocalGlassPalette

private enum class ExplorerDialogMode {
    ADD_SUBJECT,
    ADD_CHAPTER,
    ADD_TOPIC,
    RENAME_SUBJECT,
    RENAME_CHAPTER,
    RENAME_TOPIC
}

private data class ExplorerDialogState(
    val mode: ExplorerDialogMode,
    val parentId: String = "",
    val targetId: String = "",
    val initialText: String = "",
    val heading: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyllabusScreen(
    subjects: List<SubjectItem>,
    repository: HorizonRepository,
    bottomPadding: Dp
) {
    val palette = LocalGlassPalette.current

    var selectedSubjectId by remember { mutableStateOf<String?>(null) }
    var selectedChapterId by remember { mutableStateOf<String?>(null) }
    var activeTopicId by remember { mutableStateOf<String?>(null) }
    var quickAttachTopicId by remember { mutableStateOf<String?>(null) }
    var imagePickTargetTopicId by remember { mutableStateOf<String?>(null) }
    var viewerImagePath by remember { mutableStateOf<String?>(null) }

    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    var dialogState by remember { mutableStateOf<ExplorerDialogState?>(null) }
    var noteEditorTopicId by remember { mutableStateOf<String?>(null) }
    var editingNote by remember { mutableStateOf<TopicAttachment?>(null) }

    val selectedSubject = subjects.firstOrNull { it.id == selectedSubjectId }
    val selectedChapter = selectedSubject?.chapters?.firstOrNull { it.id == selectedChapterId }
    val activeTopic: TopicItem? = selectedChapter?.topics?.firstOrNull { it.id == activeTopicId }
        ?: subjects.flatMap { it.chapters }.flatMap { it.topics }.firstOrNull { it.id == activeTopicId }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val tid = imagePickTargetTopicId
        if (uri != null && tid != null) {
            repository.addImageAttachmentFromUri(tid, uri, "Image")
        }
        imagePickTargetTopicId = null
    }

    val depth = when {
        selectedChapter != null -> 2
        selectedSubject != null -> 1
        else -> 0
    }

    BackHandler(enabled = depth > 0 || searchOpen) {
        when {
            searchOpen -> { searchOpen = false; searchQuery = "" }
            selectedChapterId != null -> selectedChapterId = null
            selectedSubjectId != null -> selectedSubjectId = null
        }
    }

    val overallSummary = remember(subjects) { repository.computeSyllabusSummary(subjects) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (depth > 0 && !searchOpen) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    size = 38.dp,
                    onClick = {
                        if (depth == 2) selectedChapterId = null
                        else selectedSubjectId = null
                    }
                )
                Spacer(Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        searchOpen -> "Search"
                        depth == 2 -> selectedChapter?.name ?: "Topics"
                        depth == 1 -> selectedSubject?.name ?: "Chapters"
                        else -> "Syllabus"
                    },
                    color = palette.textPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.7).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!searchOpen) {
                    Text(
                        text = when (depth) {
                            0 -> "${overallSummary.subjectsTotal} subjects · ${overallSummary.percent}% complete"
                            1 -> "${selectedSubject?.chapters?.size ?: 0} chapters"
                            else -> "${selectedChapter?.topics?.size ?: 0} topics"
                        },
                        color = palette.textTertiary,
                        fontSize = 12.5.sp,
                        maxLines = 1
                    )
                }
            }
            GlassIconButton(
                icon = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                contentDescription = "Search syllabus",
                onClick = {
                    searchOpen = !searchOpen
                    if (!searchOpen) searchQuery = ""
                }
            )
            Spacer(Modifier.width(10.dp))
            GlassIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Add item",
                accentFill = true,
                onClick = {
                    dialogState = when (depth) {
                        0 -> ExplorerDialogState(ExplorerDialogMode.ADD_SUBJECT, heading = "Add Subject")
                        1 -> ExplorerDialogState(
                            ExplorerDialogMode.ADD_CHAPTER,
                            parentId = selectedSubject!!.id,
                            heading = "Add Chapter"
                        )
                        else -> ExplorerDialogState(
                            ExplorerDialogMode.ADD_TOPIC,
                            parentId = selectedChapter!!.id,
                            heading = "Add Topic"
                        )
                    }
                }
            )
        }

        // Search Bar
        if (searchOpen) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search subjects, chapters, topics…") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.borderSubtle,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp)
            )
            Spacer(Modifier.height(8.dp))
            SearchResultsList(
                subjects = subjects,
                query = searchQuery,
                bottomPadding = bottomPadding,
                onOpenSubject = { s ->
                    selectedSubjectId = s.id
                    selectedChapterId = null
                    searchOpen = false
                    searchQuery = ""
                },
                onOpenChapter = { s, c ->
                    selectedSubjectId = s.id
                    selectedChapterId = c.id
                    searchOpen = false
                    searchQuery = ""
                },
                onOpenTopic = { s, c, t ->
                    selectedSubjectId = s.id
                    selectedChapterId = c.id
                    activeTopicId = t.id
                    searchOpen = false
                    searchQuery = ""
                }
            )
            return@Column
        }

        // Clean Breadcrumb Bar when drilling inside
        if (depth > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BreadcrumbChip("Syllabus", active = false) {
                    selectedSubjectId = null
                    selectedChapterId = null
                }
                if (selectedSubject != null) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = palette.textTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    BreadcrumbChip(selectedSubject.name, active = depth == 1) {
                        selectedChapterId = null
                    }
                }
                if (selectedChapter != null) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = palette.textTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    BreadcrumbChip(selectedChapter.name, active = true) {}
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        // Smooth non-bouncy explorer content transitions
        AnimatedContent(
            targetState = Triple(depth, selectedSubjectId, selectedChapterId),
            transitionSpec = {
                val forward = targetState.first >= initialState.first
                (slideInHorizontally(HorizonMotion.silky(260)) { if (forward) it / 4 else -it / 4 } +
                    fadeIn(HorizonMotion.silky(200))) togetherWith
                    (slideOutHorizontally(HorizonMotion.silky(220)) { if (forward) -it / 5 else it / 5 } +
                        fadeOut(HorizonMotion.crisp(150)))
            },
            label = "explorer_level",
            modifier = Modifier.weight(1f)
        ) { (lvl, _, _) ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (lvl) {
                    0 -> {
                        if (subjects.isNotEmpty()) {
                            item(key = "overview") {
                                GlassCard(
                                    cornerRadius = 22.dp,
                                    strong = true,
                                    padding = PaddingValues(horizontal = 18.dp, vertical = 15.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Overall Progress",
                                            color = palette.textSecondary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${overallSummary.percent}%",
                                            color = palette.accent,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    GlassProgressBar(progress = overallSummary.percent / 100f, height = 6.dp)
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "${overallSummary.chaptersDone}/${overallSummary.chaptersTotal} chapters · ${overallSummary.topicsDone}/${overallSummary.topicsTotal} topics",
                                        color = palette.textTertiary,
                                        fontSize = 11.5.sp,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                            }
                        } else {
                            item {
                                EmptyExplorerCard(
                                    title = "Your syllabus explorer",
                                    subtitle = "Tap + to add a subject. Organize chapters, topics, notes, and PNG diagrams cleanly.",
                                    cta = "Add Subject",
                                    onAction = {
                                        dialogState = ExplorerDialogState(ExplorerDialogMode.ADD_SUBJECT, heading = "Add Subject")
                                    }
                                )
                            }
                        }

                        items(subjects, key = { it.id }) { subject ->
                            ExplorerRowCard(
                                title = subject.name,
                                subtitle = "${subject.completedChaptersCount}/${subject.chapters.size} chapters · ${subject.completedTopicsCount}/${subject.totalTopicsCount} topics",
                                progress = subject.progressFraction,
                                checked = subject.effectiveCompleted,
                                accentColor = HorizonAccents.forIndex(subject.accentIndex),
                                showFolderIcon = true,
                                addContentDesc = "Add chapter to ${subject.name}",
                                onOpen = { selectedSubjectId = subject.id },
                                onToggleCheck = { repository.toggleSubjectComplete(subject.id, !subject.effectiveCompleted) },
                                onQuickAdd = {
                                    dialogState = ExplorerDialogState(
                                        ExplorerDialogMode.ADD_CHAPTER,
                                        parentId = subject.id,
                                        heading = "Add Chapter"
                                    )
                                },
                                onRename = {
                                    dialogState = ExplorerDialogState(
                                        ExplorerDialogMode.RENAME_SUBJECT,
                                        targetId = subject.id,
                                        initialText = subject.name,
                                        heading = "Rename Subject"
                                    )
                                },
                                onDelete = { repository.deleteSubject(subject.id) }
                            )
                        }
                    }

                    1 -> {
                        val chapters = selectedSubject?.chapters.orEmpty()
                        val accent = HorizonAccents.forIndex(selectedSubject?.accentIndex ?: 0)
                        if (chapters.isEmpty()) {
                            item {
                                EmptyExplorerCard(
                                    title = "No chapters yet",
                                    subtitle = "Tap + to add your first chapter inside ${selectedSubject?.name.orEmpty()}.",
                                    cta = "Add Chapter",
                                    onAction = {
                                        dialogState = ExplorerDialogState(
                                            ExplorerDialogMode.ADD_CHAPTER,
                                            parentId = selectedSubject!!.id,
                                            heading = "Add Chapter"
                                        )
                                    }
                                )
                            }
                        }
                        items(chapters, key = { it.id }) { chapter ->
                            ExplorerRowCard(
                                title = chapter.name,
                                subtitle = "${chapter.completedTopicsCount}/${chapter.totalTopicsCount} topics completed",
                                progress = chapter.progressFraction,
                                checked = chapter.effectiveCompleted,
                                accentColor = accent,
                                showFolderIcon = true,
                                addContentDesc = "Add topic to ${chapter.name}",
                                onOpen = { selectedChapterId = chapter.id },
                                onToggleCheck = { repository.toggleChapterComplete(chapter.id, !chapter.effectiveCompleted) },
                                onQuickAdd = {
                                    dialogState = ExplorerDialogState(
                                        ExplorerDialogMode.ADD_TOPIC,
                                        parentId = chapter.id,
                                        heading = "Add Topic"
                                    )
                                },
                                onRename = {
                                    dialogState = ExplorerDialogState(
                                        ExplorerDialogMode.RENAME_CHAPTER,
                                        targetId = chapter.id,
                                        initialText = chapter.name,
                                        heading = "Rename Chapter"
                                    )
                                },
                                onDelete = { repository.deleteChapter(chapter.id) }
                            )
                        }
                    }

                    else -> {
                        val topics = selectedChapter?.topics.orEmpty()
                        val accent = HorizonAccents.forIndex(selectedSubject?.accentIndex ?: 0)
                        if (topics.isEmpty()) {
                            item {
                                EmptyExplorerCard(
                                    title = "No topics yet",
                                    subtitle = "Add topics and attach text notes or PNG diagrams inside each topic.",
                                    cta = "Add Topic",
                                    onAction = {
                                        dialogState = ExplorerDialogState(
                                            ExplorerDialogMode.ADD_TOPIC,
                                            parentId = selectedChapter!!.id,
                                            heading = "Add Topic"
                                        )
                                    }
                                )
                            }
                        }
                        items(topics, key = { it.id }) { topic ->
                            val badge = buildString {
                                if (topic.textNoteCount > 0) append("${topic.textNoteCount} note${if (topic.textNoteCount > 1) "s" else ""}")
                                if (topic.textNoteCount > 0 && topic.imageCount > 0) append(" · ")
                                if (topic.imageCount > 0) append("${topic.imageCount} img")
                                if (isEmpty()) append("Tap to add notes or PNGs")
                            }
                            ExplorerRowCard(
                                title = topic.name,
                                subtitle = badge,
                                progress = null,
                                checked = topic.isCompleted,
                                accentColor = accent,
                                showFolderIcon = false,
                                addContentDesc = "Attach note or PNG to ${topic.name}",
                                onOpen = { activeTopicId = topic.id },
                                onToggleCheck = { repository.toggleTopicComplete(topic.id, !topic.isCompleted) },
                                onQuickAdd = { quickAttachTopicId = topic.id },
                                onRename = {
                                    dialogState = ExplorerDialogState(
                                        ExplorerDialogMode.RENAME_TOPIC,
                                        targetId = topic.id,
                                        initialText = topic.name,
                                        heading = "Rename Topic"
                                    )
                                },
                                onDelete = { repository.deleteTopic(topic.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Add / Rename Dialog
    dialogState?.let { ds ->
        var text by remember(ds) { mutableStateOf(ds.initialText) }
        AlertDialog(
            onDismissRequest = { dialogState = null },
            containerColor = palette.sheetBackground,
            title = { Text(ds.heading, color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    placeholder = { Text("Enter name") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    when (ds.mode) {
                        ExplorerDialogMode.ADD_SUBJECT -> repository.addSubject(text, subjects.size % HorizonAccents.palette.size)
                        ExplorerDialogMode.ADD_CHAPTER -> repository.addChapter(ds.parentId, text)
                        ExplorerDialogMode.ADD_TOPIC -> repository.addTopic(ds.parentId, text)
                        ExplorerDialogMode.RENAME_SUBJECT -> repository.renameSubject(ds.targetId, text)
                        ExplorerDialogMode.RENAME_CHAPTER -> repository.renameChapter(ds.targetId, text)
                        ExplorerDialogMode.RENAME_TOPIC -> repository.renameTopic(ds.targetId, text)
                    }
                    dialogState = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { dialogState = null }) { Text("Cancel") }
            }
        )
    }

    // Quick Attach Sheet (Text or PNG)
    quickAttachTopicId?.let { tid ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { quickAttachTopicId = null },
            sheetState = sheetState,
            containerColor = palette.sheetBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Add to Topic", color = palette.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                GlassCard(
                    cornerRadius = 18.dp,
                    padding = PaddingValues(16.dp),
                    onClick = {
                        quickAttachTopicId = null
                        editingNote = null
                        noteEditorTopicId = tid
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = palette.accent)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Text Note / Info", color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text("Formulas, summaries, reminders", color = palette.textTertiary, fontSize = 12.sp)
                        }
                    }
                }
                GlassCard(
                    cornerRadius = 18.dp,
                    padding = PaddingValues(16.dp),
                    onClick = {
                        quickAttachTopicId = null
                        imagePickTargetTopicId = tid
                        imagePickerLauncher.launch("image/*")
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = palette.accent)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("PNG / Image Attachment", color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text("Diagrams, handwritten notes, screenshots", color = palette.textTertiary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    // Topic Workspace Sheet (view all notes & PNG attachments)
    activeTopic?.let { topic ->
        TopicDetailSheet(
            topic = topic,
            repository = repository,
            onDismiss = { activeTopicId = null },
            onToggleComplete = { repository.toggleTopicComplete(topic.id, !topic.isCompleted) },
            onAddNote = {
                editingNote = null
                noteEditorTopicId = topic.id
            },
            onEditNote = { note ->
                editingNote = note
                noteEditorTopicId = topic.id
            },
            onAddImage = {
                imagePickTargetTopicId = topic.id
                imagePickerLauncher.launch("image/*")
            },
            onViewImage = { path -> viewerImagePath = path }
        )
    }

    // Text Note Editor Sheet
    noteEditorTopicId?.let { tid ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var nTitle by remember(editingNote) { mutableStateOf(editingNote?.title ?: "") }
        var nBody by remember(editingNote) { mutableStateOf(editingNote?.textContent ?: "") }
        ModalBottomSheet(
            onDismissRequest = { noteEditorTopicId = null; editingNote = null },
            sheetState = sheetState,
            containerColor = palette.sheetBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = if (editingNote == null) "New Note" else "Edit Note",
                    color = palette.textPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = nTitle,
                    onValueChange = { nTitle = it },
                    label = { Text("Heading") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = nBody,
                    onValueChange = { nBody = it },
                    label = { Text("Write formulas, key points, or info…") },
                    minLines = 5,
                    maxLines = 12,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassPillButton(
                        label = "Cancel",
                        modifier = Modifier.weight(1f),
                        onClick = { noteEditorTopicId = null; editingNote = null }
                    )
                    GlassPillButton(
                        label = "Save Note",
                        primary = true,
                        modifier = Modifier.weight(1.3f),
                        onClick = {
                            repository.upsertTextAttachment(tid, nTitle, nBody, editingNote?.id)
                            noteEditorTopicId = null
                            editingNote = null
                        }
                    )
                }
            }
        }
    }

    // Fullscreen Zoomable Image Viewer
    viewerImagePath?.let { path ->
        FullscreenImageDialog(
            path = path,
            repository = repository,
            onDismiss = { viewerImagePath = null }
        )
    }
}

@Composable
private fun BreadcrumbChip(label: String, active: Boolean, onClick: () -> Unit) {
    val palette = LocalGlassPalette.current
    Text(
        text = label,
        color = if (active) palette.textPrimary else palette.textTertiary,
        fontSize = 12.5.sp,
        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = !active, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    )
}

@Composable
private fun ExplorerRowCard(
    title: String,
    subtitle: String,
    progress: Float?,
    checked: Boolean,
    accentColor: Color,
    showFolderIcon: Boolean,
    addContentDesc: String,
    onOpen: () -> Unit,
    onToggleCheck: () -> Unit,
    onQuickAdd: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalGlassPalette.current
    var menuOpen by remember { mutableStateOf(false) }

    GlassCard(
        cornerRadius = 22.dp,
        padding = PaddingValues(start = 14.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpen
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassCheckButton(
                checked = checked,
                onToggle = onToggleCheck,
                accentColor = accentColor,
                checkIcon = Icons.Rounded.Check
            )
            Spacer(Modifier.width(12.dp))
            if (showFolderIcon) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = accentColor.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (checked) palette.textSecondary else palette.textPrimary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = palette.textTertiary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(6.dp))
            GlassIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = addContentDesc,
                size = 34.dp,
                tint = accentColor,
                onClick = onQuickAdd
            )
            Box {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Options",
                    tint = palette.textTertiary,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { menuOpen = true }
                        .padding(7.dp)
                )
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                        onClick = { menuOpen = false; onRename() }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = palette.danger) },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = palette.danger) },
                        onClick = { menuOpen = false; onDelete() }
                    )
                }
            }
        }
        if (progress != null) {
            Spacer(Modifier.height(10.dp))
            GlassProgressBar(
                progress = progress,
                height = 4.dp,
                tint = accentColor,
                modifier = Modifier.padding(end = 6.dp)
            )
        }
    }
}

@Composable
private fun EmptyExplorerCard(
    title: String,
    subtitle: String,
    cta: String,
    onAction: () -> Unit
) {
    val palette = LocalGlassPalette.current
    GlassCard(cornerRadius = 26.dp, padding = PaddingValues(26.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.Folder, null, tint = palette.accent, modifier = Modifier.size(36.dp))
            Spacer(Modifier.height(12.dp))
            Text(title, color = palette.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, color = palette.textSecondary, fontSize = 13.sp)
            Spacer(Modifier.height(16.dp))
            GlassPillButton(label = cta, icon = Icons.Rounded.Add, primary = true, onClick = onAction)
        }
    }
}

@Composable
private fun SearchResultsList(
    subjects: List<SubjectItem>,
    query: String,
    bottomPadding: Dp,
    onOpenSubject: (SubjectItem) -> Unit,
    onOpenChapter: (SubjectItem, com.horizon.study.data.ChapterItem) -> Unit,
    onOpenTopic: (SubjectItem, com.horizon.study.data.ChapterItem, TopicItem) -> Unit
) {
    val palette = LocalGlassPalette.current
    val q = query.trim().lowercase()
    val results = remember(subjects, q) {
        if (q.isEmpty()) emptyList()
        else buildList<Pair<String, Triple<String, () -> Unit, Color>>> {
            subjects.forEach { s ->
                val accent = HorizonAccents.forIndex(s.accentIndex)
                if (s.name.lowercase().contains(q)) {
                    add(s.name to Triple("Subject", { onOpenSubject(s) }, accent))
                }
                s.chapters.forEach { c ->
                    if (c.name.lowercase().contains(q)) {
                        add(c.name to Triple("${s.name} › Chapter", { onOpenChapter(s, c) }, accent))
                    }
                    c.topics.forEach { t ->
                        if (t.name.lowercase().contains(q)) {
                            add(t.name to Triple("${s.name} › ${c.name}", { onOpenTopic(s, c, t) }, accent))
                        }
                    }
                }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (q.isEmpty()) {
            item {
                Text(
                    text = "Type to find any subject, chapter, or topic.",
                    color = palette.textTertiary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(8.dp)
                )
            }
        } else if (results.isEmpty()) {
            item {
                Text(
                    text = "No matches for \"$query\".",
                    color = palette.textTertiary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(8.dp)
                )
            }
        } else {
            items(results) { (title, meta) ->
                val (pathLabel, action, color) = meta
                GlassCard(
                    cornerRadius = 18.dp,
                    padding = PaddingValues(14.dp),
                    onClick = action
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(pathLabel, color = palette.textTertiary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopicDetailSheet(
    topic: TopicItem,
    repository: HorizonRepository,
    onDismiss: () -> Unit,
    onToggleComplete: () -> Unit,
    onAddNote: () -> Unit,
    onEditNote: (TopicAttachment) -> Unit,
    onAddImage: () -> Unit,
    onViewImage: (String) -> Unit
) {
    val palette = LocalGlassPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val notes = topic.attachments.filter { !it.isImage }
    val images = topic.attachments.filter { it.isImage }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.sheetBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassCheckButton(
                    checked = topic.isCompleted,
                    onToggle = onToggleComplete,
                    checkIcon = Icons.Rounded.Check
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = topic.name,
                    color = palette.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassPillButton(
                    label = "Add Note",
                    icon = Icons.Rounded.Description,
                    primary = true,
                    modifier = Modifier.weight(1f),
                    onClick = onAddNote
                )
                GlassPillButton(
                    label = "Add PNG",
                    icon = Icons.Rounded.Image,
                    modifier = Modifier.weight(1f),
                    onClick = onAddImage
                )
            }

            Spacer(Modifier.height(20.dp))
            if (notes.isEmpty() && images.isEmpty()) {
                Text(
                    text = "No attachments yet. Add formulas, summaries, or PNG diagrams above.",
                    color = palette.textTertiary,
                    fontSize = 13.5.sp
                )
            }

            if (notes.isNotEmpty()) {
                Text(
                    text = "NOTES",
                    color = palette.textTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
                Spacer(Modifier.height(8.dp))
                notes.forEach { note ->
                    GlassCard(
                        cornerRadius = 18.dp,
                        padding = PaddingValues(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        onClick = { onEditNote(note) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = note.title,
                                color = palette.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete note",
                                tint = palette.textTertiary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { repository.deleteAttachment(note) }
                            )
                        }
                        if (note.textContent.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = note.textContent,
                                color = palette.textSecondary,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }

            if (images.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "IMAGES",
                    color = palette.textTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
                Spacer(Modifier.height(8.dp))
                images.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { img ->
                            AttachmentThumbnail(
                                attachment = img,
                                repository = repository,
                                modifier = Modifier.weight(1f),
                                onOpen = { onViewImage(img.imagePath) },
                                onDelete = { repository.deleteAttachment(img) }
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentThumbnail(
    attachment: TopicAttachment,
    repository: HorizonRepository,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    var bitmap by remember(attachment.imagePath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(attachment.imagePath) {
        bitmap = repository.loadBitmap(attachment.imagePath, 600)
    }
    Box(
        modifier = modifier
            .aspectRatio(1.15f)
            .clip(RoundedCornerShape(16.dp))
            .background(LocalGlassPalette.current.surfaceGlassSubtle)
            .border(1.dp, LocalGlassPalette.current.borderSubtle, RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
    ) {
        bitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = attachment.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.DeleteOutline, "Remove", tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun FullscreenImageDialog(
    path: String,
    repository: HorizonRepository,
    onDismiss: () -> Unit
) {
    var bitmap by remember(path) { mutableStateOf<Bitmap?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(path) { bitmap = repository.loadBitmap(path, 2048) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 5f)
                        offset = if (scale > 1f) offset + pan else Offset.Zero
                    }
                }
        ) {
            bitmap?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = "Attachment preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(24.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Close, "Close", tint = Color.White)
            }
        }
    }
}
