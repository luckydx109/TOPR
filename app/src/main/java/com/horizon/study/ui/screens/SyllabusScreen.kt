package com.horizon.study.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.horizon.study.data.HorizonRepository
import com.horizon.study.data.SubjectItem
import com.horizon.study.data.TopicAttachment
import com.horizon.study.ui.components.EmptyStateOrb
import com.horizon.study.ui.components.Glass3DIconBadge
import com.horizon.study.ui.components.GlassCard
import com.horizon.study.ui.components.GlassCheckButton
import com.horizon.study.ui.components.GlassIconButton
import com.horizon.study.ui.components.GlassPillButton
import androidx.compose.foundation.lazy.rememberLazyListState
import com.horizon.study.ui.components.GlassProgressBar
import com.horizon.study.ui.components.OpticalScrollViewport
import com.horizon.study.ui.components.bottomEdgeStrength
import com.horizon.study.ui.components.opticalHorizontalScrollEdges
import com.horizon.study.ui.components.topEdgeStrength
import com.horizon.study.ui.components.staggeredEntrance
import com.horizon.study.ui.theme.HorizonAccents
import com.horizon.study.ui.theme.HorizonMotion
import com.horizon.study.ui.theme.LocalGlassPalette
import kotlinx.coroutines.launch

private enum class ExplorerDialogMode {
    ADD_SUBJECT, ADD_CHAPTER, ADD_TOPIC, ADD_SUBTOPIC,
    RENAME_SUBJECT, RENAME_CHAPTER, RENAME_TOPIC, RENAME_SUBTOPIC
}

private data class ExplorerDialogState(
    val mode: ExplorerDialogMode,
    val parentId: String = "",
    val targetId: String = "",
    val initialText: String = "",
    val heading: String = ""
)

data class NotesStudioTarget(
    val ownerId: String,
    val ownerTitle: String,
    val attachments: List<TopicAttachment>
)

@Composable
fun SyllabusScreen(
    subjects: List<SubjectItem>,
    isStorageConnected: Boolean,
    repository: HorizonRepository,
    bottomPadding: Dp,
    onOpenNotesStudio: (ownerId: String, ownerTitle: String) -> Unit
) {
    val palette = LocalGlassPalette.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val folderPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = repository.connectStorageFolder(uri)
                val msg = when (res) {
                    "BACKUP_FOUND" -> "Backup found — restore from Manage"
                    "SYNCED" -> "TOPR folder connected & synced"
                    else -> "TOPR folder connected"
                }
                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    var selectedSubjectId by remember { mutableStateOf<String?>(null) }
    var selectedChapterId by remember { mutableStateOf<String?>(null) }
    var selectedTopicId by remember { mutableStateOf<String?>(null) }

    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var dialogState by remember { mutableStateOf<ExplorerDialogState?>(null) }

    val selectedSubject = subjects.firstOrNull { it.id == selectedSubjectId }
    val selectedChapter = selectedSubject?.chapters?.firstOrNull { it.id == selectedChapterId }
    val selectedTopic = selectedChapter?.topics?.firstOrNull { it.id == selectedTopicId }

    val depth = when {
        selectedTopic != null -> 3
        selectedChapter != null -> 2
        selectedSubject != null -> 1
        else -> 0
    }

    BackHandler(enabled = depth > 0 || searchOpen) {
        when {
            searchOpen -> { searchOpen = false; searchQuery = "" }
            selectedTopicId != null -> selectedTopicId = null
            selectedChapterId != null -> selectedChapterId = null
            selectedSubjectId != null -> selectedSubjectId = null
        }
    }

    val overallSummary = remember(subjects) { repository.computeSyllabusSummary(subjects) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Clean compact header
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
                        when (depth) {
                            3 -> selectedTopicId = null
                            2 -> selectedChapterId = null
                            else -> selectedSubjectId = null
                        }
                    }
                )
                Spacer(Modifier.width(12.dp))
            } else if (!searchOpen) {
                Glass3DIconBadge(
                    icon = Icons.Rounded.Folder,
                    size = 38.dp,
                    cornerRadius = 12.dp,
                    emphasized = true
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        searchOpen -> "Search"
                        depth == 3 -> selectedTopic?.name ?: "Subtopics"
                        depth == 2 -> selectedChapter?.name ?: "Topics"
                        depth == 1 -> selectedSubject?.name ?: "Chapters"
                        else -> "Syllabus"
                    },
                    color = palette.textPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!searchOpen) {
                    Text(
                        text = when (depth) {
                            0 -> "${overallSummary.percent}% done"
                            1 -> "${selectedSubject?.chapters?.size ?: 0} chapters"
                            2 -> "${selectedChapter?.topics?.size ?: 0} topics"
                            else -> "${selectedTopic?.subtopics?.size ?: 0} subtopics"
                        },
                        color = palette.textTertiary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
            if (!isStorageConnected && depth == 0 && !searchOpen) {
                GlassIconButton(
                    icon = Icons.Rounded.CreateNewFolder,
                    contentDescription = "Connect TOPR folder",
                    size = 38.dp,
                    tint = palette.accentText,
                    onClick = {
                        runCatching { folderPicker.launch(null) }.onFailure {
                            android.widget.Toast.makeText(context, "Could not open folder picker", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                )
                Spacer(Modifier.width(10.dp))
            }
            GlassIconButton(
                icon = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                contentDescription = "Search",
                size = 38.dp,
                onClick = {
                    searchOpen = !searchOpen
                    if (!searchOpen) searchQuery = ""
                }
            )
            Spacer(Modifier.width(10.dp))
            GlassIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Add",
                size = 38.dp,
                accentFill = true,
                onClick = {
                    dialogState = when (depth) {
                        0 -> ExplorerDialogState(ExplorerDialogMode.ADD_SUBJECT, heading = "Add Subject")
                        1 -> selectedSubject?.let { ExplorerDialogState(ExplorerDialogMode.ADD_CHAPTER, parentId = it.id, heading = "Add Chapter") }
                        2 -> selectedChapter?.let { ExplorerDialogState(ExplorerDialogMode.ADD_TOPIC, parentId = it.id, heading = "Add Topic") }
                        else -> selectedTopic?.let { ExplorerDialogState(ExplorerDialogMode.ADD_SUBTOPIC, parentId = it.id, heading = "Add Subtopic") }
                    }
                }
            )
        }

        if (searchOpen) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search syllabus…") },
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
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            )
            Spacer(Modifier.height(6.dp))
            SearchResultsList(
                subjects = subjects,
                query = searchQuery,
                bottomPadding = bottomPadding,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                onOpenSubject = { s ->
                    selectedSubjectId = s.id; selectedChapterId = null; selectedTopicId = null; searchOpen = false; searchQuery = ""
                },
                onOpenChapter = { s, c ->
                    selectedSubjectId = s.id; selectedChapterId = c.id; selectedTopicId = null; searchOpen = false; searchQuery = ""
                },
                onOpenTopic = { s, c, t ->
                    selectedSubjectId = s.id; selectedChapterId = c.id; selectedTopicId = t.id; searchOpen = false; searchQuery = ""
                },
                onOpenSubtopicNotes = { st ->
                    searchOpen = false; searchQuery = ""
                    onOpenNotesStudio(st.id, st.name)
                }
            )
            return@Column
        }

        // Breadcrumb bar (aligned 20.dp) with optical side fade
        if (depth > 0) {
            val crumbScroll = rememberScrollState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .opticalHorizontalScrollEdges(crumbScroll, edgeFadeDp = 20.dp)
                    .horizontalScroll(crumbScroll)
                    .padding(horizontal = 20.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BreadcrumbChip("Syllabus", active = false) {
                    selectedSubjectId = null; selectedChapterId = null; selectedTopicId = null
                }
                if (selectedSubject != null) {
                    CrumbSep()
                    BreadcrumbChip(selectedSubject.name, active = depth == 1) {
                        selectedChapterId = null; selectedTopicId = null
                    }
                }
                if (selectedChapter != null) {
                    CrumbSep()
                    BreadcrumbChip(selectedChapter.name, active = depth == 2) {
                        selectedTopicId = null
                    }
                }
                if (selectedTopic != null) {
                    CrumbSep()
                    BreadcrumbChip(selectedTopic.name, active = true) {}
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        val motion = com.horizon.study.ui.theme.LocalMotionConfig.current
        AnimatedContent(
            targetState = listOf(depth, selectedSubjectId, selectedChapterId, selectedTopicId),
            transitionSpec = {
                val forward = (targetState[0] as Int) >= (initialState[0] as Int)
                val ms = motion.scaledMs(290, 90)
                (slideInHorizontally(androidx.compose.animation.core.tween(ms, easing = HorizonMotion.OvershootEase)) { if (forward) it / 3 else -it / 3 } +
                    androidx.compose.animation.scaleIn(
                        androidx.compose.animation.core.tween(ms, easing = HorizonMotion.WaterEase),
                        initialScale = if (forward) 0.90f else 1.04f
                    ) + fadeIn(androidx.compose.animation.core.tween(motion.scaledMs(200, 60)))) togetherWith
                    (slideOutHorizontally(androidx.compose.animation.core.tween(motion.scaledMs(190, 60))) { if (forward) -it / 6 else it / 6 } +
                        fadeOut(androidx.compose.animation.core.tween(motion.scaledMs(130, 50))))
            },
            label = "explorer_depth",
            modifier = Modifier.weight(1f)
        ) { stateKey ->
            val lvl = stateKey[0] as Int
            val gap = (12f * palette.densityScale).dp
            val listState = rememberLazyListState()
            OpticalScrollViewport(
                modifier = Modifier.fillMaxSize(),
                topStrength = listState.topEdgeStrength(),
                bottomStrength = listState.bottomEdgeStrength(),
                bottomFadeDp = 88.dp
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(gap)
                ) {
                when (lvl) {
                    0 -> {
                        if (subjects.isNotEmpty()) {
                            item(key = "overview") {
                                GlassCard(cornerRadius = 24.dp, strong = true, sheenSweep = true, padding = PaddingValues(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Overall", color = palette.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                                        Text("${overallSummary.percent}%", color = palette.accentText, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, style = TextStyle(fontFeatureSettings = "tnum"))
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    GlassProgressBar(progress = overallSummary.percent / 100f, height = 6.dp)
                                }
                            }
                        } else {
                            item {
                                EmptyExplorerCard("No subjects", "Tap + to add.") {
                                    dialogState = ExplorerDialogState(ExplorerDialogMode.ADD_SUBJECT, heading = "Add Subject")
                                }
                            }
                        }
                        items(subjects.size, key = { subjects[it].id }) { idx ->
                            val subject = subjects[idx]
                            ExplorerRowCard(
                                title = subject.name,
                                subtitle = "${subject.completedChaptersCount}/${subject.chapters.size} chapters",
                                progress = subject.progressFraction,
                                checked = subject.effectiveCompleted,
                                accentColor = HorizonAccents.forIndex(subject.accentIndex),
                                showFolderIcon = true,
                                modifier = Modifier.staggeredEntrance(idx, subject.id),
                                onOpen = { selectedSubjectId = subject.id },
                                onToggleCheck = { repository.toggleSubjectComplete(subject.id, !subject.effectiveCompleted) },
                                onQuickAdd = {
                                    dialogState = ExplorerDialogState(ExplorerDialogMode.ADD_CHAPTER, parentId = subject.id, heading = "Add Chapter")
                                },
                                onRename = {
                                    dialogState = ExplorerDialogState(ExplorerDialogMode.RENAME_SUBJECT, targetId = subject.id, initialText = subject.name, heading = "Rename Subject")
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
                                EmptyExplorerCard("No chapters", "Tap + to add a chapter.") {
                                    selectedSubject?.let {
                                        dialogState = ExplorerDialogState(ExplorerDialogMode.ADD_CHAPTER, parentId = it.id, heading = "Add Chapter")
                                    }
                                }
                            }
                        }
                        items(chapters, key = { it.id }) { chapter ->
                            ExplorerRowCard(
                                title = chapter.name,
                                subtitle = "${chapter.completedTopicsCount}/${chapter.totalTopicsCount} topics",
                                progress = chapter.progressFraction,
                                checked = chapter.effectiveCompleted,
                                accentColor = accent,
                                showFolderIcon = true,
                                onOpen = { selectedChapterId = chapter.id },
                                onToggleCheck = { repository.toggleChapterComplete(chapter.id, !chapter.effectiveCompleted) },
                                onQuickAdd = {
                                    dialogState = ExplorerDialogState(ExplorerDialogMode.ADD_TOPIC, parentId = chapter.id, heading = "Add Topic")
                                },
                                onRename = {
                                    dialogState = ExplorerDialogState(ExplorerDialogMode.RENAME_CHAPTER, targetId = chapter.id, initialText = chapter.name, heading = "Rename Chapter")
                                },
                                onDelete = { repository.deleteChapter(chapter.id) }
                            )
                        }
                    }

                    2 -> {
                        val topics = selectedChapter?.topics.orEmpty()
                        val accent = HorizonAccents.forIndex(selectedSubject?.accentIndex ?: 0)
                        if (topics.isEmpty()) {
                            item {
                                EmptyExplorerCard("No topics", "Tap + to add a topic.") {
                                    selectedChapter?.let {
                                        dialogState = ExplorerDialogState(ExplorerDialogMode.ADD_TOPIC, parentId = it.id, heading = "Add Topic")
                                    }
                                }
                            }
                        }
                        items(topics, key = { it.id }) { topic ->
                            val subCount = topic.subtopics.size
                            val noteCount = topic.attachments.size
                            val subtitle = buildString {
                                if (subCount > 0) append("${topic.completedSubtopicsCount}/$subCount subtopics")
                                if (subCount > 0 && noteCount > 0) append(" · ")
                                if (noteCount > 0) append("$noteCount note${if (noteCount > 1) "s" else ""}")
                                if (isEmpty()) append("Tap for optional subtopics")
                            }
                            ExplorerRowCard(
                                title = topic.name,
                                subtitle = subtitle,
                                progress = if (subCount > 0) topic.progressFraction else null,
                                checked = topic.effectiveCompleted,
                                accentColor = accent,
                                showFolderIcon = subCount > 0,
                                onOpen = { selectedTopicId = topic.id },
                                onToggleCheck = { repository.toggleTopicComplete(topic.id, !topic.effectiveCompleted) },
                                onNotesClick = { onOpenNotesStudio(topic.id, topic.name) },
                                onQuickAdd = {
                                    dialogState = ExplorerDialogState(ExplorerDialogMode.ADD_SUBTOPIC, parentId = topic.id, heading = "Add Subtopic")
                                },
                                onRename = {
                                    dialogState = ExplorerDialogState(ExplorerDialogMode.RENAME_TOPIC, targetId = topic.id, initialText = topic.name, heading = "Rename Topic")
                                },
                                onDelete = { repository.deleteTopic(topic.id) }
                            )
                        }
                    }

                    else -> {
                        val topic = selectedTopic
                        val accent = HorizonAccents.forIndex(selectedSubject?.accentIndex ?: 0)
                        if (topic != null) {
                            // Single prominent Notes card for the Topic itself too!
                            item(key = "topic_notes_banner") {
                                GlassCard(
                                    cornerRadius = 20.dp,
                                    strong = true,
                                    padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                    onClick = { onOpenNotesStudio(topic.id, topic.name) }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.EditNote, null, tint = accent, modifier = Modifier.size(22.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "Notes",
                                            color = palette.textPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (topic.attachments.isNotEmpty()) "${topic.attachments.size} saved" else "Open",
                                            color = accent,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            val subs = topic.subtopics
                            if (subs.isEmpty()) {
                                item {
                                    EmptyExplorerCard("Subtopics are optional", "Tap + to break this topic down further.") {
                                        dialogState = ExplorerDialogState(ExplorerDialogMode.ADD_SUBTOPIC, parentId = topic.id, heading = "Add Subtopic")
                                    }
                                }
                            }
                            items(subs, key = { it.id }) { sub ->
                                ExplorerRowCard(
                                    title = sub.name,
                                    subtitle = if (sub.noteCount > 0) "${sub.noteCount} saved" else "Tap Notes to write or draw",
                                    progress = null,
                                    checked = sub.isCompleted,
                                    accentColor = accent,
                                    showFolderIcon = false,
                                    onOpen = { onOpenNotesStudio(sub.id, sub.name) },
                                    onToggleCheck = { repository.toggleSubtopicComplete(sub.id, !sub.isCompleted) },
                                    onNotesClick = { onOpenNotesStudio(sub.id, sub.name) },
                                    onQuickAdd = null,
                                    onRename = {
                                        dialogState = ExplorerDialogState(ExplorerDialogMode.RENAME_SUBTOPIC, targetId = sub.id, initialText = sub.name, heading = "Rename Subtopic")
                                    },
                                    onDelete = { repository.deleteSubtopic(sub.id) }
                                )
                            }
                        }
                    }
                }
                }
            }
        }
    }

    dialogState?.let { ds ->
        var text by remember(ds) { mutableStateOf(ds.initialText) }
        AlertDialog(
            onDismissRequest = { dialogState = null },
            containerColor = palette.sheetBackground,
            title = { Text(ds.heading, color = palette.textPrimary, fontWeight = FontWeight.Bold) },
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
                val trimmed = text.trim()
                TextButton(
                    enabled = trimmed.isNotEmpty(),
                    onClick = {
                        if (trimmed.isEmpty()) return@TextButton
                        when (ds.mode) {
                            ExplorerDialogMode.ADD_SUBJECT -> repository.addSubject(trimmed, subjects.size % HorizonAccents.palette.size)
                            ExplorerDialogMode.ADD_CHAPTER -> repository.addChapter(ds.parentId, trimmed)
                            ExplorerDialogMode.ADD_TOPIC -> repository.addTopic(ds.parentId, trimmed)
                            ExplorerDialogMode.ADD_SUBTOPIC -> repository.addSubtopic(ds.parentId, trimmed)
                            ExplorerDialogMode.RENAME_SUBJECT -> repository.renameSubject(ds.targetId, trimmed)
                            ExplorerDialogMode.RENAME_CHAPTER -> repository.renameChapter(ds.targetId, trimmed)
                            ExplorerDialogMode.RENAME_TOPIC -> repository.renameTopic(ds.targetId, trimmed)
                            ExplorerDialogMode.RENAME_SUBTOPIC -> repository.renameSubtopic(ds.targetId, trimmed)
                        }
                        dialogState = null
                    }
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { dialogState = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CrumbSep() {
    Icon(
        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = LocalGlassPalette.current.textTertiary,
        modifier = Modifier.size(16.dp)
    )
}

@Composable
private fun BreadcrumbChip(label: String, active: Boolean, onClick: () -> Unit) {
    val palette = LocalGlassPalette.current
    Text(
        text = label,
        color = if (active) palette.textPrimary else palette.textTertiary,
        fontSize = 12.5.sp,
        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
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
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
    onToggleCheck: () -> Unit,
    onNotesClick: (() -> Unit)? = null,
    onQuickAdd: (() -> Unit)? = null,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalGlassPalette.current
    var menuOpen by remember { mutableStateOf(false) }

    GlassCard(
        cornerRadius = 24.dp,
        padding = PaddingValues(start = 14.dp, end = 6.dp, top = 13.dp, bottom = 13.dp),
        modifier = modifier.fillMaxWidth(),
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
                    tint = accentColor.copy(alpha = 0.9f),
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(9.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (checked) palette.textSecondary else palette.textPrimary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = palette.textTertiary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onNotesClick != null) {
                Spacer(Modifier.width(6.dp))
                Row(
                    modifier = Modifier
                        .heightIn(min = 32.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accentSoft)
                        .border(1.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                        .clickable(onClick = onNotesClick)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.EditNote, null, tint = palette.accentText, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "Notes",
                        color = palette.accentText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
            if (onQuickAdd != null) {
                Spacer(Modifier.width(5.dp))
                GlassIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Add",
                    size = 32.dp,
                    tint = accentColor,
                    onClick = onQuickAdd
                )
            }
            Box {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "More",
                    tint = palette.textTertiary,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable { menuOpen = true }
                        .padding(5.dp)
                )
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Rename", fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                        onClick = { menuOpen = false; onRename() }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = palette.danger, fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = palette.danger) },
                        onClick = { menuOpen = false; onDelete() }
                    )
                }
            }
        }
        if (progress != null) {
            Spacer(Modifier.height(9.dp))
            GlassProgressBar(progress = progress, height = 4.5.dp, tint = accentColor, modifier = Modifier.padding(end = 8.dp))
        }
    }
}

@Composable
private fun EmptyExplorerCard(title: String, subtitle: String, onAction: () -> Unit) {
    val palette = LocalGlassPalette.current
    GlassCard(cornerRadius = 24.dp, sheenSweep = true, padding = PaddingValues(26.dp)) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            EmptyStateOrb(icon = Icons.Rounded.Folder, size = 48.dp)
            Spacer(Modifier.height(8.dp))
            Text(title, color = palette.textPrimary, fontSize = 16.5.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, color = palette.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(14.dp))
            GlassPillButton(label = "Add", icon = Icons.Rounded.Add, primary = true, onClick = onAction)
        }
    }
}

@Composable
private fun SearchResultsList(
    subjects: List<SubjectItem>,
    query: String,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    onOpenSubject: (SubjectItem) -> Unit,
    onOpenChapter: (SubjectItem, com.horizon.study.data.ChapterItem) -> Unit,
    onOpenTopic: (SubjectItem, com.horizon.study.data.ChapterItem, com.horizon.study.data.TopicItem) -> Unit,
    onOpenSubtopicNotes: (com.horizon.study.data.SubtopicItem) -> Unit
) {
    val palette = LocalGlassPalette.current
    val q = query.trim().lowercase()
    val results = remember(subjects, q) {
        if (q.isEmpty()) emptyList()
        else buildList<Triple<String, String, Pair<() -> Unit, Color>>> {
            subjects.forEach { s ->
                val accent = HorizonAccents.forIndex(s.accentIndex)
                if (s.name.lowercase().contains(q)) add(Triple(s.name, "Subject", { onOpenSubject(s) } to accent))
                s.chapters.forEach { c ->
                    if (c.name.lowercase().contains(q)) add(Triple(c.name, s.name, { onOpenChapter(s, c) } to accent))
                    c.topics.forEach { t ->
                        if (t.name.lowercase().contains(q)) add(Triple(t.name, "${s.name} › ${c.name}", { onOpenTopic(s, c, t) } to accent))
                        t.subtopics.forEach { st ->
                            if (st.name.lowercase().contains(q)) add(Triple(st.name, "${c.name} › ${t.name}", { onOpenSubtopicNotes(st) } to accent))
                        }
                    }
                }
            }
        }
    }

    val searchListState = rememberLazyListState()
    OpticalScrollViewport(
        modifier = modifier,
        topStrength = searchListState.topEdgeStrength(),
        bottomStrength = searchListState.bottomEdgeStrength(),
        bottomFadeDp = 88.dp
    ) {
        LazyColumn(
            state = searchListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(results) { (title, pathLabel, meta) ->
                GlassCard(cornerRadius = 18.dp, padding = PaddingValues(14.dp), onClick = meta.first) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(meta.second))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(pathLabel, color = palette.textTertiary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
