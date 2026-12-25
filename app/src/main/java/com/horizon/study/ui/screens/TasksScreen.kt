package com.horizon.study.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.horizon.study.data.HorizonRepository
import com.horizon.study.data.QuickNoteItem
import com.horizon.study.data.TaskItem
import com.horizon.study.ui.components.EmptyStateOrb
import com.horizon.study.ui.components.Glass3DIconBadge
import com.horizon.study.ui.components.GlassCard
import com.horizon.study.ui.components.GlassCheckButton
import com.horizon.study.ui.components.GlassIconButton
import androidx.compose.foundation.lazy.rememberLazyListState
import com.horizon.study.ui.components.GlassPillButton
import com.horizon.study.ui.components.OpticalScrollViewport
import com.horizon.study.ui.components.bottomEdgeStrength
import com.horizon.study.ui.components.topEdgeStrength
import com.horizon.study.ui.components.GlassSegmentedControl
import com.horizon.study.ui.components.staggeredEntrance
import com.horizon.study.ui.theme.LocalGlassPalette
import com.horizon.study.widget.TasksWidgetProvider
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Unified Tasks · To-Do · Notes hub.
 * Every edit mirrors live to TOPR/Tasks/ and refreshes the interactive Tasks Home Screen Widget.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    tasks: List<TaskItem>,
    quickNotes: List<QuickNoteItem>,
    initialSegment: Int = 0,
    repository: HorizonRepository,
    bottomPadding: Dp
) {
    val palette = LocalGlassPalette.current
    val context = LocalContext.current

    var segment by remember(initialSegment) { mutableIntStateOf(initialSegment.coerceIn(0, 2)) }
    var quickInput by remember { mutableStateOf("") }
    var quickPriority by remember { mutableIntStateOf(1) } // 0=Low, 1=Normal, 2=High
    var showCompleted by remember { mutableStateOf(false) }

    var editingNote by remember { mutableStateOf<QuickNoteItem?>(null) }
    var showNoteSheet by remember { mutableStateOf(false) }

    val currentKind = if (segment == 1) "todo" else "task"
    val filteredActive = remember(tasks, segment) {
        if (segment == 2) emptyList()
        else tasks.filter { it.kind == currentKind && !it.isCompleted }
    }
    val filteredDone = remember(tasks, segment) {
        if (segment == 2) emptyList()
        else tasks.filter { it.kind == currentKind && it.isCompleted }
    }

    val headerCountText = when (segment) {
        0 -> "${filteredActive.size} left"
        1 -> "${filteredActive.size} to-do"
        else -> "${quickNotes.size} notes"
    }

    fun submitQuickItem() {
        val text = quickInput.trim()
        if (text.isEmpty()) return
        val due = if (segment == 0) LocalDate.now().toString() else ""
        repository.addTask(
            kind = currentKind,
            title = text,
            priority = if (segment == 0) quickPriority else 1,
            dueDateKey = due
        )
        quickInput = ""
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Uniform symmetrical header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Glass3DIconBadge(
                icon = Icons.Rounded.CheckCircle,
                size = 38.dp,
                cornerRadius = 12.dp,
                emphasized = true
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tasks",
                    color = palette.textPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = headerCountText,
                    color = palette.textTertiary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            GlassIconButton(
                icon = Icons.Rounded.Widgets,
                contentDescription = "Pin Tasks Widget",
                size = 38.dp,
                onClick = {
                    if (!TasksWidgetProvider.requestPinWidget(context)) {
                        android.widget.Toast.makeText(
                            context,
                            "Long-press home screen → Widgets → TOPR Tasks",
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )
            if (segment == 2) {
                Spacer(Modifier.width(10.dp))
                GlassIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "New Note",
                    size = 38.dp,
                    accentFill = true,
                    onClick = {
                        editingNote = QuickNoteItem(
                            id = UUID.randomUUID().toString(),
                            title = "",
                            content = "",
                            updatedAtMs = System.currentTimeMillis()
                        )
                        showNoteSheet = true
                    }
                )
            }
        }

        // Unified Segmented Bar: Tasks | To-Do | Notes (aligned 20.dp)
        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
            GlassSegmentedControl(
                options = listOf("Tasks", "To-Do", "Notes"),
                selectedIndex = segment,
                onSelect = { segment = it }
            )
        }

        Spacer(Modifier.height(12.dp))

        // Fast Inline Add Bar for Tasks & To-Do (aligned 20.dp)
        if (segment < 2) {
            GlassCard(
                cornerRadius = 20.dp,
                strong = true,
                padding = PaddingValues(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (segment == 0) {
                        val pColor = priorityColor(quickPriority, palette.accent)
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(pColor.copy(alpha = 0.22f))
                                .border(1.5.dp, pColor, CircleShape)
                                .clickable { quickPriority = (quickPriority + 1) % 3 },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(pColor))
                        }
                        Spacer(Modifier.width(10.dp))
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        if (quickInput.isEmpty()) {
                            Text(
                                text = if (segment == 0) "Add a task…" else "Quick to-do item…",
                                color = palette.textTertiary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        BasicTextField(
                            value = quickInput,
                            onValueChange = { quickInput = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = palette.textPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            cursorBrush = SolidColor(palette.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submitQuickItem() }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    GlassIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Add",
                        size = 34.dp,
                        accentFill = true,
                        onClick = { submitQuickItem() }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        val gap = (10f * palette.densityScale).dp
        val listState = rememberLazyListState()
        OpticalScrollViewport(
            modifier = Modifier.weight(1f),
            topStrength = listState.topEdgeStrength(),
            bottomStrength = listState.bottomEdgeStrength(),
            bottomFadeDp = 88.dp
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 2.dp, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(gap)
            ) {
            if (segment < 2) {
                if (filteredActive.isEmpty() && filteredDone.isEmpty()) {
                    item {
                        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(26.dp), sheenSweep = true) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                EmptyStateOrb(icon = Icons.Rounded.CheckCircle, size = 48.dp)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = if (segment == 0) "All clear" else "No to-dos",
                                    color = palette.textPrimary,
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                items(filteredActive.size, key = { filteredActive[it].id }) { idx ->
                    val item = filteredActive[idx]
                    TaskRowCard(
                        item = item,
                        modifier = Modifier.staggeredEntrance(idx, "task_${segment}_${item.id}"),
                        onToggle = { repository.toggleTask(item.id) },
                        onSwitchKind = {
                            repository.updateTask(
                                item.copy(kind = if (item.isTodo) "task" else "todo")
                            )
                        },
                        onDelete = { repository.deleteTask(item.id) }
                    )
                }

                if (filteredDone.isNotEmpty()) {
                    item(key = "completed_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showCompleted = !showCompleted }
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (showCompleted) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = palette.textTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Done (${filteredDone.size})",
                                color = palette.textTertiary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Clear",
                                color = palette.danger,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier
                                    .clickable { repository.clearCompletedTasks(currentKind) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (showCompleted) {
                        items(filteredDone.size, key = { filteredDone[it].id }) { idx ->
                            val item = filteredDone[idx]
                            TaskRowCard(
                                item = item,
                                modifier = Modifier.staggeredEntrance(idx, "done_${segment}_${item.id}"),
                                onToggle = { repository.toggleTask(item.id) },
                                onSwitchKind = {
                                    repository.updateTask(
                                        item.copy(kind = if (item.isTodo) "task" else "todo")
                                    )
                                },
                                onDelete = { repository.deleteTask(item.id) }
                            )
                        }
                    }
                }
            } else {
                // Daily Notes Tab
                if (quickNotes.isEmpty()) {
                    item {
                        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(26.dp), sheenSweep = true) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                EmptyStateOrb(icon = Icons.Rounded.Description, size = 48.dp)
                                Spacer(Modifier.height(8.dp))
                                Text("Quick Notes", color = palette.textPrimary, fontSize = 16.5.sp, fontWeight = FontWeight.ExtraBold)
                                Spacer(Modifier.height(14.dp))
                                GlassPillButton(
                                    label = "New Note",
                                    icon = Icons.Rounded.Add,
                                    primary = true,
                                    onClick = {
                                        editingNote = QuickNoteItem(
                                            id = UUID.randomUUID().toString(),
                                            title = "",
                                            content = "",
                                            updatedAtMs = System.currentTimeMillis()
                                        )
                                        showNoteSheet = true
                                    }
                                )
                            }
                        }
                    }
                }

                items(quickNotes.size, key = { quickNotes[it].id }) { idx ->
                    val note = quickNotes[idx]
                    val timeStr = remember(note.updatedAtMs) {
                        Instant.ofEpochMilli(note.updatedAtMs)
                            .atZone(ZoneId.systemDefault())
                            .format(DateTimeFormatter.ofPattern("d MMM · h:mm a"))
                    }
                    GlassCard(
                        cornerRadius = 20.dp,
                        padding = PaddingValues(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .staggeredEntrance(idx, "note_${note.id}"),
                        onClick = {
                            editingNote = note
                            showNoteSheet = true
                        }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = note.title.ifBlank { "Untitled" },
                                color = palette.textPrimary,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.ExtraBold,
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
                                    .clickable { repository.deleteQuickNote(note.id) }
                            )
                        }
                        if (note.content.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = note.content,
                                color = palette.textSecondary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 19.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(text = timeStr, color = palette.textTertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            }
        }
    }

    if (showNoteSheet) {
        editingNote?.let { activeNote ->
            QuickNoteEditorSheet(
                note = activeNote,
                repository = repository,
                onDismiss = {
                    showNoteSheet = false
                    editingNote = null
                }
            )
        }
    }
}

@Composable
private fun TaskRowCard(
    item: TaskItem,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit,
    onSwitchKind: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val pColor = if (!item.isTodo) priorityColor(item.priority, palette.accent) else palette.accent

    GlassCard(
        cornerRadius = 18.dp,
        padding = PaddingValues(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassCheckButton(
                checked = item.isCompleted,
                onToggle = onToggle,
                accentColor = pColor,
                checkIcon = Icons.Rounded.Check
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = if (item.isCompleted) palette.textTertiary else palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!item.isTodo) {
                    val pLabel = when (item.priority) { 2 -> "High"; 0 -> "Low"; else -> "Normal" }
                    Text(
                        text = pLabel + if (item.dueDateKey.isNotBlank()) " · ${item.dueDateKey}" else "",
                        color = if (item.priority == 2 && !item.isCompleted) Color(0xFFFF6B6B) else palette.textTertiary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.SwapHoriz,
                contentDescription = "Move between Task and To-Do",
                tint = palette.textTertiary,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSwitchKind)
                    .padding(6.dp)
            )
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete",
                tint = palette.textTertiary,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDelete)
                    .padding(6.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickNoteEditorSheet(
    note: QuickNoteItem,
    repository: HorizonRepository,
    onDismiss: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(note.id) { mutableStateOf(note.title) }
    var content by remember(note.id) { mutableStateOf(note.content) }
    var savedPulse by remember { mutableStateOf(false) }

    val latestTitle by rememberUpdatedState(title)
    val latestContent by rememberUpdatedState(content)

    LaunchedEffect(note.id, title, content) {
        if (title != note.title || content != note.content) {
            delay(260L)
            repository.upsertQuickNote(note.id, title, content)
            savedPulse = true
            delay(900L)
            savedPulse = false
        }
    }

    DisposableEffect(note.id) {
        onDispose {
            if (latestTitle.isNotBlank() || latestContent.isNotBlank()) {
                repository.upsertQuickNote(note.id, latestTitle, latestContent)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.sheetBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Quick Note",
                    color = palette.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                AnimatedVisibility(visible = savedPulse, enter = fadeIn(), exit = fadeOut()) {
                    Text("Saved", color = palette.success, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(12.dp))
            BasicTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                textStyle = TextStyle(color = palette.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                cursorBrush = SolidColor(palette.accent),
                decorationBox = { inner ->
                    Box {
                        if (title.isEmpty()) Text("Title", color = palette.textTertiary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        inner()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(palette.divider))
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 200.dp, max = 380.dp)
            ) {
                if (content.isEmpty()) {
                    Text("Write a quick daily note — saves silently…", color = palette.textTertiary, fontSize = 14.5.sp)
                }
                BasicTextField(
                    value = content,
                    onValueChange = { content = it },
                    textStyle = TextStyle(color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 22.sp),
                    cursorBrush = SolidColor(palette.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 200.dp)
                )
            }
        }
    }
}

private fun priorityColor(priority: Int, defaultEmerald: Color): Color = when (priority) {
    2 -> Color(0xFFFF6B6B) // High
    0 -> Color(0xFF7CA899) // Low
    else -> defaultEmerald // Normal
}
