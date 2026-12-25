package com.horizon.study.ui.screens

import android.graphics.Bitmap
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.horizon.study.data.HorizonRepository
import com.horizon.study.data.TopicAttachment
import com.horizon.study.ui.components.GlassCard
import com.horizon.study.ui.components.GlassIconButton
import com.horizon.study.ui.components.GlassPillButton
import com.horizon.study.ui.components.OpticalScrollViewport
import com.horizon.study.ui.components.bottomEdgeStrength
import com.horizon.study.ui.components.opticalHorizontalScrollEdges
import com.horizon.study.ui.components.topEdgeStrength
import com.horizon.study.ui.theme.LocalGlassPalette
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private data class RichSpan(
    val start: Int,
    val end: Int,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val colorArgb: Int = 0
)

private data class RichDocPayload(
    val text: String,
    val fontSizeSp: Float = 16f,
    val align: Int = 0, // 0=Left, 1=Center, 2=Right
    val spans: List<RichSpan> = emptyList()
)

private fun parseRichPayload(raw: String): RichDocPayload {
    if (!raw.trimStart().startsWith("{")) {
        return RichDocPayload(text = raw)
    }
    return runCatching {
        val obj = JSONObject(raw)
        val spansArr = obj.optJSONArray("spans") ?: JSONArray()
        val spans = buildList {
            for (i in 0 until spansArr.length()) {
                val s = spansArr.getJSONObject(i)
                add(
                    RichSpan(
                        start = s.optInt("s"),
                        end = s.optInt("e"),
                        bold = s.optBoolean("b"),
                        italic = s.optBoolean("i"),
                        underline = s.optBoolean("u"),
                        colorArgb = s.optInt("c", 0)
                    )
                )
            }
        }
        RichDocPayload(
            text = obj.optString("text", ""),
            fontSizeSp = obj.optDouble("fs", 16.0).toFloat().coerceIn(13f, 26f),
            align = obj.optInt("al", 0).coerceIn(0, 2),
            spans = spans
        )
    }.getOrElse { RichDocPayload(text = raw) }
}

private fun encodeRichPayload(doc: RichDocPayload): String {
    val obj = JSONObject()
    obj.put("v", 2)
    obj.put("text", doc.text)
    obj.put("fs", doc.fontSizeSp.toDouble())
    obj.put("al", doc.align)
    obj.put("spans", JSONArray().apply {
        doc.spans.filter { it.end > it.start && it.start < doc.text.length }.forEach { sp ->
            put(JSONObject().apply {
                put("s", sp.start.coerceAtLeast(0))
                put("e", sp.end.coerceAtMost(doc.text.length))
                if (sp.bold) put("b", true)
                if (sp.italic) put("i", true)
                if (sp.underline) put("u", true)
                if (sp.colorArgb != 0) put("c", sp.colorArgb)
            })
        }
    })
    return obj.toString()
}

private fun shiftSpansForTextEdit(
    spans: List<RichSpan>,
    oldText: String,
    newText: String,
    activeBold: Boolean,
    activeItalic: Boolean,
    activeUnderline: Boolean,
    activeColorArgb: Int
): List<RichSpan> {
    if (oldText == newText) return spans
    var prefix = 0
    val minLen = minOf(oldText.length, newText.length)
    while (prefix < minLen && oldText[prefix] == newText[prefix]) prefix++

    var oldSuffix = oldText.length
    var newSuffix = newText.length
    while (oldSuffix > prefix && newSuffix > prefix && oldText[oldSuffix - 1] == newText[newSuffix - 1]) {
        oldSuffix--
        newSuffix--
    }

    val delta = newText.length - oldText.length
    val out = mutableListOf<RichSpan>()
    for (sp in spans) {
        val ns = when {
            sp.end <= prefix -> sp.start
            sp.start >= oldSuffix -> sp.start + delta
            else -> sp.start.coerceAtMost(prefix)
        }
        val ne = when {
            sp.end <= prefix -> sp.end
            sp.start >= oldSuffix -> sp.end + delta
            else -> (sp.end + delta).coerceAtLeast(prefix)
        }
        if (ne > ns) out.add(sp.copy(start = ns.coerceAtLeast(0), end = ne.coerceAtMost(newText.length)))
    }

    val insertedStart = prefix
    val insertedEnd = newSuffix
    if (insertedEnd > insertedStart && (activeBold || activeItalic || activeUnderline || activeColorArgb != 0)) {
        out.add(
            RichSpan(
                start = insertedStart,
                end = insertedEnd,
                bold = activeBold,
                italic = activeItalic,
                underline = activeUnderline,
                colorArgb = activeColorArgb
            )
        )
    }
    return out
}

/**
 * All-in-one Rich Notes Studio opened by the single "Notes" button
 * on any Topic or optional Subtopic.
 * Includes live formatting toolbar (B/I/U/Size/Color/Align/Lists/Undo/Redo),
 * multi-page notes, embedded Doodle Sketch Canvas, and any-image insertion.
 */
@Composable
fun NotesStudioScreen(
    ownerId: String,
    ownerTitle: String,
    attachments: List<TopicAttachment>,
    repository: HorizonRepository,
    onClose: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val textNotes = remember(attachments) {
        attachments.filter { !it.isImage }.sortedBy { it.createdAtMs }
    }
    val visualAttachments = remember(attachments) {
        attachments.filter { it.isImage }.sortedByDescending { it.createdAtMs }
    }

    var activeNoteId by remember(ownerId) {
        mutableStateOf(textNotes.firstOrNull()?.id ?: UUID.randomUUID().toString())
    }
    val currentNote = textNotes.firstOrNull { it.id == activeNoteId }
    val initialParsed = remember(activeNoteId) {
        parseRichPayload(currentNote?.textContent ?: "")
    }

    var noteTitle by remember(activeNoteId) {
        mutableStateOf(currentNote?.title ?: ownerTitle)
    }
    var fieldValue by remember(activeNoteId) {
        mutableStateOf(TextFieldValue(initialParsed.text, TextRange(initialParsed.text.length)))
    }
    var spans by remember(activeNoteId) { mutableStateOf(initialParsed.spans) }
    var fontSizeSp by remember(activeNoteId) { mutableFloatStateOf(initialParsed.fontSizeSp) }
    var textAlignIdx by remember(activeNoteId) { mutableIntStateOf(initialParsed.align) }

    var boldOn by remember { mutableStateOf(false) }
    var italicOn by remember { mutableStateOf(false) }
    var underlineOn by remember { mutableStateOf(false) }
    var activeColorArgb by remember { mutableIntStateOf(0) }
    var showColorRow by remember { mutableStateOf(false) }

    val undoStack = remember(activeNoteId) { mutableStateListOf<Pair<String, List<RichSpan>>>() }
    val redoStack = remember(activeNoteId) { mutableStateListOf<Pair<String, List<RichSpan>>>() }

    var showDoodlePad by remember { mutableStateOf(false) }
    var viewerImagePath by remember { mutableStateOf<String?>(null) }
    var savedPulse by remember { mutableStateOf(false) }

    val latestNoteId by rememberUpdatedState(activeNoteId)
    val latestTitle by rememberUpdatedState(noteTitle)
    val latestText by rememberUpdatedState(fieldValue.text)
    val latestSpans by rememberUpdatedState(spans)
    val latestFontSize by rememberUpdatedState(fontSizeSp)
    val latestAlign by rememberUpdatedState(textAlignIdx)

    val persistNow: () -> Unit = {
        val payload = encodeRichPayload(
            RichDocPayload(
                text = latestText,
                fontSizeSp = latestFontSize,
                align = latestAlign,
                spans = latestSpans
            )
        )
        repository.upsertTextAttachment(ownerId, latestTitle, payload, latestNoteId)
    }

    LaunchedEffect(activeNoteId, noteTitle, fieldValue.text, spans, fontSizeSp, textAlignIdx) {
        if (fieldValue.text.isNotBlank() || currentNote != null) {
            delay(320L)
            persistNow()
            savedPulse = true
            delay(900L)
            savedPulse = false
        }
    }

    DisposableEffect(lifecycleOwner, activeNoteId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                if (latestText.isNotBlank()) persistNow()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (latestText.isNotBlank()) persistNow()
        }
    }

    BackHandler {
        if (latestText.isNotBlank()) persistNow()
        onClose()
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            repository.addImageAttachmentFromUri(ownerId, uri, "Image")
        }
    }

    fun applySpanToggleToSelection(
        toggleBold: Boolean = false,
        toggleItalic: Boolean = false,
        toggleUnderline: Boolean = false,
        setColor: Int? = null
    ) {
        val sel = fieldValue.selection
        val s = minOf(sel.start, sel.end)
        val e = maxOf(sel.start, sel.end)
        if (toggleBold) boldOn = !boldOn
        if (toggleItalic) italicOn = !italicOn
        if (toggleUnderline) underlineOn = !underlineOn
        if (setColor != null) activeColorArgb = setColor

        if (e > s) {
            undoStack.add(fieldValue.text to spans)
            redoStack.clear()
            spans = spans + RichSpan(
                start = s,
                end = e,
                bold = if (toggleBold) boldOn else false,
                italic = if (toggleItalic) italicOn else false,
                underline = if (toggleUnderline) underlineOn else false,
                colorArgb = setColor ?: 0
            )
        }
    }

    fun insertPrefixAtCursor(prefix: String) {
        val txt = fieldValue.text
        val cur = fieldValue.selection.end.coerceIn(0, txt.length)
        val needsNewline = cur > 0 && txt[cur - 1] != '\n'
        val insertion = (if (needsNewline) "\n" else "") + prefix
        undoStack.add(txt to spans)
        redoStack.clear()
        val updated = txt.substring(0, cur) + insertion + txt.substring(cur)
        spans = shiftSpansForTextEdit(spans, txt, updated, boldOn, italicOn, underlineOn, activeColorArgb)
        fieldValue = TextFieldValue(updated, TextRange(cur + insertion.length))
    }

    val visualTransformation = remember(spans, palette.textPrimary) {
        VisualTransformation { raw ->
            val annotated: AnnotatedString = buildAnnotatedString {
                append(raw.text)
                spans.forEach { sp ->
                    val s = sp.start.coerceIn(0, raw.text.length)
                    val e = sp.end.coerceIn(0, raw.text.length)
                    if (e > s) {
                        addStyle(
                            style = SpanStyle(
                                fontWeight = if (sp.bold) FontWeight.ExtraBold else null,
                                fontStyle = if (sp.italic) FontStyle.Italic else null,
                                textDecoration = if (sp.underline) TextDecoration.Underline else null,
                                color = if (sp.colorArgb != 0) Color(sp.colorArgb) else Color.Unspecified
                            ),
                            start = s,
                            end = e
                        )
                    }
                }
            }
            TransformedText(annotated, OffsetMapping.Identity)
        }
    }

    val alignValue = when (textAlignIdx) {
        1 -> TextAlign.Center
        2 -> TextAlign.End
        else -> TextAlign.Start
    }

    val swatchColors = remember(palette.isDark) {
        listOf(
            0 to palette.textPrimary,
            Color(0xFF2DA87A).toArgb() to Color(0xFF2DA87A),
            Color(0xFF38BDF8).toArgb() to Color(0xFF38BDF8),
            Color(0xFFF59E0B).toArgb() to Color(0xFFF59E0B),
            Color(0xFFF43F5E).toArgb() to Color(0xFFF43F5E),
            Color(0xFFA78BFA).toArgb() to Color(0xFFA78BFA)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                size = 38.dp,
                onClick = {
                    if (latestText.isNotBlank()) persistNow()
                    onClose()
                }
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Notes",
                    color = palette.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = ownerTitle,
                    color = palette.textTertiary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AnimatedVisibility(visible = savedPulse, enter = fadeIn(), exit = fadeOut()) {
                Text(
                    text = "Saved",
                    color = palette.success,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
            GlassIconButton(
                icon = Icons.AutoMirrored.Rounded.Undo,
                contentDescription = "Undo",
                size = 34.dp,
                tint = if (undoStack.isNotEmpty()) palette.textPrimary else palette.textTertiary.copy(alpha = 0.4f),
                onClick = {
                    if (undoStack.isNotEmpty()) {
                        redoStack.add(fieldValue.text to spans)
                        val prev = undoStack.removeAt(undoStack.lastIndex)
                        spans = prev.second
                        fieldValue = TextFieldValue(prev.first, TextRange(prev.first.length))
                    }
                }
            )
            Spacer(Modifier.width(6.dp))
            GlassIconButton(
                icon = Icons.AutoMirrored.Rounded.Redo,
                contentDescription = "Redo",
                size = 34.dp,
                tint = if (redoStack.isNotEmpty()) palette.textPrimary else palette.textTertiary.copy(alpha = 0.4f),
                onClick = {
                    if (redoStack.isNotEmpty()) {
                        undoStack.add(fieldValue.text to spans)
                        val nxt = redoStack.removeAt(redoStack.lastIndex)
                        spans = nxt.second
                        fieldValue = TextFieldValue(nxt.first, TextRange(nxt.first.length))
                    }
                }
            )
        }

        // Optional multi-page tabs if > 1 note page exists (with optical side fade)
        val pageChipsScroll = rememberScrollState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .opticalHorizontalScrollEdges(pageChipsScroll, edgeFadeDp = 20.dp)
                .horizontalScroll(pageChipsScroll)
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            textNotes.forEachIndexed { idx, page ->
                val selected = page.id == activeNoteId
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) palette.accent else palette.surfaceGlassSubtle)
                        .border(1.dp, if (selected) palette.accent else palette.borderSubtle, RoundedCornerShape(999.dp))
                        .clickable {
                            if (latestText.isNotBlank()) persistNow()
                            activeNoteId = page.id
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = page.title.ifBlank { "Page ${idx + 1}" },
                        color = if (selected) palette.onAccent else palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
            if (textNotes.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surfaceGlassSubtle)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(999.dp))
                        .clickable {
                            if (latestText.isNotBlank()) persistNow()
                            activeNoteId = UUID.randomUUID().toString()
                            noteTitle = "Page ${textNotes.size + 1}"
                            fieldValue = TextFieldValue("")
                            spans = emptyList()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Add, null, tint = palette.accent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Page", color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Main Rich Editor + Visual Media Canvas with optical glass scroll edges
        val editorScroll = rememberScrollState()
        OpticalScrollViewport(
            modifier = Modifier.weight(1f),
            topStrength = editorScroll.topEdgeStrength(),
            bottomStrength = editorScroll.bottomEdgeStrength(),
            bottomFadeDp = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(editorScroll)
                    .padding(horizontal = 16.dp)
            ) {
            GlassCard(
                cornerRadius = 24.dp,
                strong = true,
                padding = PaddingValues(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BasicTextField(
                    value = noteTitle,
                    onValueChange = { noteTitle = it },
                    textStyle = TextStyle(
                        color = palette.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(palette.accent),
                    decorationBox = { inner ->
                        Box {
                            if (noteTitle.isEmpty()) {
                                Text("Note title", color = palette.textTertiary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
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
                        .heightIn(min = 240.dp)
                ) {
                    if (fieldValue.text.isEmpty()) {
                        Text(
                            text = "Start writing your notes…\nUse the toolbar below for bold, colors, lists, doodle sketches, or images.",
                            color = palette.textTertiary.copy(alpha = 0.72f),
                            fontSize = fontSizeSp.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = (fontSizeSp + 7f).sp
                        )
                    }
                    BasicTextField(
                        value = fieldValue,
                        onValueChange = { next ->
                            if (next.text != fieldValue.text) {
                                if (undoStack.size > 30) undoStack.removeAt(0)
                                undoStack.add(fieldValue.text to spans)
                                redoStack.clear()
                                spans = shiftSpansForTextEdit(
                                    spans, fieldValue.text, next.text,
                                    boldOn, italicOn, underlineOn, activeColorArgb
                                )
                            }
                            fieldValue = next
                        },
                        textStyle = TextStyle(
                            color = palette.textPrimary,
                            fontSize = fontSizeSp.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = (fontSizeSp + 7f).sp,
                            textAlign = alignValue
                        ),
                        visualTransformation = visualTransformation,
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp)
                    )
                }
            }

            if (visualAttachments.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "IMAGES & SKETCHES",
                    color = palette.textTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )
                visualAttachments.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { att ->
                            StudioMediaCard(
                                attachment = att,
                                repository = repository,
                                modifier = Modifier.weight(1f),
                                onOpen = { viewerImagePath = att.imagePath },
                                onDelete = { repository.deleteAttachment(att) }
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            }
        }

        // Optional Color Picker Strip
        AnimatedVisibility(visible = showColorRow) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.surfaceGlassStrong)
                    .border(1.dp, palette.borderHighlight, RoundedCornerShape(999.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                swatchColors.forEach { (argb, color) ->
                    val active = activeColorArgb == argb
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                if (active) 2.5.dp else 1.dp,
                                if (active) palette.accentBright else Color.White.copy(alpha = 0.4f),
                                CircleShape
                            )
                            .clickable {
                                applySpanToggleToSelection(setColor = argb)
                                showColorRow = false
                            }
                    )
                }
            }
        }

        // Bottom Liquid Glass Rich Toolbar (Text Controls + Doodle + Insert Image)
        val toolbarScroll = rememberScrollState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(palette.barBackground)
                .border(1.dp, palette.borderHighlight, RoundedCornerShape(24.dp))
                .opticalHorizontalScrollEdges(toolbarScroll, edgeFadeDp = 22.dp)
                .horizontalScroll(toolbarScroll)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToolbarChip(Icons.Rounded.FormatBold, "Bold", boldOn) {
                applySpanToggleToSelection(toggleBold = true)
            }
            ToolbarChip(Icons.Rounded.FormatItalic, "Italic", italicOn) {
                applySpanToggleToSelection(toggleItalic = true)
            }
            ToolbarChip(Icons.Rounded.FormatUnderlined, "Underline", underlineOn) {
                applySpanToggleToSelection(toggleUnderline = true)
            }
            ToolbarChip(Icons.Rounded.FormatColorText, "Color", showColorRow || activeColorArgb != 0) {
                showColorRow = !showColorRow
            }
            ToolbarChip(Icons.Rounded.FormatSize, "Size", false) {
                fontSizeSp = when {
                    fontSizeSp < 15.5f -> 16f
                    fontSizeSp < 18.5f -> 19f
                    fontSizeSp < 22f -> 23f
                    else -> 14f
                }
            }
            ToolbarChip(
                icon = when (textAlignIdx) {
                    1 -> Icons.Rounded.FormatAlignCenter
                    2 -> Icons.AutoMirrored.Rounded.FormatAlignRight
                    else -> Icons.AutoMirrored.Rounded.FormatAlignLeft
                },
                desc = "Align",
                active = textAlignIdx != 0
            ) {
                textAlignIdx = (textAlignIdx + 1) % 3
            }
            ToolbarChip(Icons.AutoMirrored.Rounded.FormatListBulleted, "Bullet", false) {
                insertPrefixAtCursor("• ")
            }
            ToolbarChip(Icons.Rounded.FormatListNumbered, "Number", false) {
                insertPrefixAtCursor("1. ")
            }
            ToolbarChip(Icons.Rounded.CheckBox, "Check", false) {
                insertPrefixAtCursor("☐ ")
            }
            Box(Modifier.width(1.dp).height(22.dp).background(palette.divider))
            // Doodle Pad trigger
            Row(
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.accentSoft)
                    .border(1.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .clickable { showDoodlePad = true }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Brush, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Doodle", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            // Insert ANY image type (PNG, JPG, WEBP, GIF, etc.)
            val notesCtx = LocalContext.current
            Row(
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.accent)
                    .clickable {
                        runCatching { imagePicker.launch("image/*") }.onFailure {
                            Toast.makeText(notesCtx, "Could not open image picker", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Image, null, tint = palette.onAccent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Image", color = palette.onAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }

    if (showDoodlePad) {
        DoodlePadDialog(
            onDismiss = { showDoodlePad = false },
            onSaveBitmap = { bmp ->
                repository.saveDoodleAttachment(ownerId, bmp, "Sketch")
                showDoodlePad = false
            }
        )
    }

    viewerImagePath?.let { path ->
        val imgTitle = visualAttachments.firstOrNull { it.imagePath == path }?.title ?: "TOPR_Note"
        StudioImageViewerDialog(
            path = path,
            title = imgTitle,
            repository = repository,
            onDismiss = { viewerImagePath = null }
        )
    }
}

@Composable
private fun ToolbarChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalGlassPalette.current
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (active) palette.accent else palette.surfaceGlassSubtle)
            .border(1.dp, if (active) palette.accent else palette.borderSubtle, RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (active) palette.onAccent else palette.textPrimary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun StudioMediaCard(
    attachment: TopicAttachment,
    repository: HorizonRepository,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    var bmp by remember(attachment.imagePath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(attachment.imagePath) { bmp = repository.loadBitmap(attachment.imagePath, 700) }
    val palette = LocalGlassPalette.current

    Box(
        modifier = modifier
            .aspectRatio(1.1f)
            .clip(RoundedCornerShape(18.dp))
            .background(palette.surfaceGlassSubtle)
            .border(1.dp, palette.borderHighlight, RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
    ) {
        bmp?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = attachment.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = if (attachment.isDoodle) "Doodle" else "Image",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.DeleteOutline, "Remove", tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}

private data class DoodleStroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float,
    val isEraser: Boolean
)

@Composable
private fun DoodlePadDialog(
    onDismiss: () -> Unit,
    onSaveBitmap: (Bitmap) -> Unit
) {
    val palette = LocalGlassPalette.current
    val strokes = remember { mutableStateListOf<DoodleStroke>() }
    val undone = remember { mutableStateListOf<DoodleStroke>() }
    var currentPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var brushColor by remember { mutableStateOf(if (palette.isDark) Color.White else Color(0xFF052219)) }
    var strokeWidth by remember { mutableFloatStateOf(7f) }
    var eraserOn by remember { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize(1080, 1200)) }
    var lightPaper by remember { mutableStateOf(!palette.isDark) }

    val paperBg = if (lightPaper) Color(0xFFF6FAF8) else Color(0xFF041D15)
    val inkSwatches = listOf(
        if (lightPaper) Color(0xFF052219) else Color.White,
        Color(0xFF2DA87A),
        Color(0xFF38BDF8),
        Color(0xFFF59E0B),
        Color(0xFFF43F5E),
        Color(0xFFA78BFA)
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val dlgCtx = LocalContext.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgTop)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(Icons.Rounded.Close, "Close", size = 38.dp, onClick = onDismiss)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Doodle Pad",
                    color = palette.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(4.dp))
                GlassIconButton(Icons.AutoMirrored.Rounded.Undo, "Undo", size = 34.dp, onClick = {
                    if (strokes.isNotEmpty()) undone.add(strokes.removeAt(strokes.lastIndex))
                })
                Spacer(Modifier.width(6.dp))
                GlassIconButton(Icons.AutoMirrored.Rounded.Redo, "Redo", size = 34.dp, onClick = {
                    if (undone.isNotEmpty()) strokes.add(undone.removeAt(undone.lastIndex))
                })
                Spacer(Modifier.width(8.dp))
                GlassPillButton(
                    label = "Save",
                    icon = Icons.Rounded.Check,
                    primary = true,
                    onClick = {
                        val srcW = canvasSize.width.coerceAtLeast(1)
                        val srcH = canvasSize.height.coerceAtLeast(1)
                        val maxSide = maxOf(srcW, srcH)
                        val scale = if (maxSide > 1600) 1600f / maxSide.toFloat() else if (maxSide < 400) 400f / maxSide.toFloat() else 1f
                        val w = (srcW * scale).toInt().coerceIn(400, 1600)
                        val h = (srcH * scale).toInt().coerceIn(400, 1600)
                        val sx = w.toFloat() / srcW.toFloat()
                        val sy = h.toFloat() / srcH.toFloat()
                        val bmp = runCatching {
                            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { out ->
                                val androidCanvas = android.graphics.Canvas(out)
                                androidCanvas.drawColor(paperBg.toArgb())
                                strokes.forEach { st ->
                                    if (st.points.size >= 2) {
                                        val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                                            style = AndroidPaint.Style.STROKE
                                            strokeCap = AndroidPaint.Cap.ROUND
                                            strokeJoin = AndroidPaint.Join.ROUND
                                            strokeWidth = (st.widthPx * ((sx + sy) * 0.5f)).coerceAtLeast(1f)
                                            color = if (st.isEraser) paperBg.toArgb() else st.color.toArgb()
                                        }
                                        val path = AndroidPath().apply {
                                            moveTo(st.points.first().x * sx, st.points.first().y * sy)
                                            for (i in 1 until st.points.size) {
                                                lineTo(st.points[i].x * sx, st.points[i].y * sy)
                                            }
                                        }
                                        androidCanvas.drawPath(path, p)
                                    }
                                }
                            }
                        }.getOrNull()
                        if (bmp != null) {
                            onSaveBitmap(bmp)
                        } else {
                            Toast.makeText(dlgCtx, "Could not save doodle (low memory)", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

            Spacer(Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(paperBg)
                    .border(1.dp, palette.borderHighlight, RoundedCornerShape(24.dp))
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(brushColor, strokeWidth, eraserOn) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                currentPoints = listOf(offset)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                currentPoints = currentPoints + change.position
                            },
                            onDragEnd = {
                                if (currentPoints.size >= 2) {
                                    strokes.add(DoodleStroke(currentPoints, brushColor, strokeWidth, eraserOn))
                                    undone.clear()
                                }
                                currentPoints = emptyList()
                            },
                            onDragCancel = { currentPoints = emptyList() }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Subtle dot-grid paper feel
                    val step = 52f
                    val dotColor = if (lightPaper) Color(0x18052219) else Color(0x18FFFFFF)
                    var y = step
                    while (y < size.height) {
                        var x = step
                        while (x < size.width) {
                            drawCircle(dotColor, radius = 1.6f, center = Offset(x, y))
                            x += step
                        }
                        y += step
                    }

                    fun drawOne(st: DoodleStroke) {
                        if (st.points.size < 2) return
                        val path = Path().apply {
                            moveTo(st.points.first().x, st.points.first().y)
                            for (i in 1 until st.points.size) lineTo(st.points[i].x, st.points[i].y)
                        }
                        drawPath(
                            path = path,
                            color = if (st.isEraser) paperBg else st.color,
                            style = Stroke(width = st.widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    strokes.forEach(::drawOne)
                    if (currentPoints.size >= 2) {
                        drawOne(DoodleStroke(currentPoints, brushColor, strokeWidth, eraserOn))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            val inkScroll = rememberScrollState()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .opticalHorizontalScrollEdges(inkScroll, edgeFadeDp = 16.dp)
                        .horizontalScroll(inkScroll),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    inkSwatches.forEach { c ->
                        val active = !eraserOn && brushColor == c
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(if (active) 2.5.dp else 1.dp, palette.accentBright, CircleShape)
                                .clickable { eraserOn = false; brushColor = c }
                        )
                    }
                }
                ToolbarChip(Icons.Rounded.AutoFixHigh, "Eraser", eraserOn) { eraserOn = !eraserOn }
                ToolbarChip(Icons.Rounded.DeleteOutline, "Clear", false) {
                    strokes.clear(); undone.clear()
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Size", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Slider(
                    value = strokeWidth,
                    onValueChange = { strokeWidth = it },
                    valueRange = 3f..28f,
                    colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surfaceGlassStrong)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(10.dp))
                        .clickable { lightPaper = !lightPaper }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(if (lightPaper) "Light" else "Dark", color = palette.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StudioImageViewerDialog(
    path: String,
    title: String,
    repository: HorizonRepository,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmap by remember(path) { mutableStateOf<Bitmap?>(null) }
    var loadDone by remember(path) { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(path) {
        bitmap = repository.loadBitmap(path, 2048)
        loadDone = true
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .onSizeChanged { containerSize = it }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 5f)
                        scale = nextScale
                        if (nextScale <= 1.01f) {
                            offset = Offset.Zero
                        } else {
                            val maxX = containerSize.width * (nextScale - 1f) * 0.5f
                            val maxY = containerSize.height * (nextScale - 1f) * 0.5f
                            offset = Offset(
                                (offset.x + pan.x).coerceIn(-maxX, maxX),
                                (offset.y + pan.y).coerceIn(-maxY, maxY)
                            )
                        }
                    }
                }
        ) {
            val loaded = bitmap
            if (loaded != null && !loaded.isRecycled) {
                Image(
                    bitmap = loaded.asImageBitmap(),
                    contentDescription = title,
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
            } else if (loadDone) {
                Text(
                    text = "Image unavailable",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (saving || loaded == null) 0.10f else 0.18f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        .clickable(enabled = !saving && loaded != null) {
                            saving = true
                            scope.launch {
                                val res = repository.exportImageToGallery(path, title)
                                saving = false
                                res.onSuccess { savedAt ->
                                    Toast.makeText(context, "Saved PNG to $savedAt", Toast.LENGTH_LONG).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, "Save failed: ${err.message ?: "error"}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Download, "Download PNG", tint = Color.White, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (saving) "Saving…" else "Download",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, "Close", tint = Color.White)
                }
            }
        }
    }
}
