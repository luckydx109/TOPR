package com.horizon.study.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.horizon.study.core.HorizonCore
import com.horizon.study.data.CountdownItem
import com.horizon.study.data.HorizonRepository
import com.horizon.study.ui.components.Glass3DIconBadge
import com.horizon.study.ui.components.GlassCard
import com.horizon.study.ui.components.GlassIconButton
import com.horizon.study.ui.components.GlassPillButton
import com.horizon.study.ui.components.GlassProgressBar
import com.horizon.study.ui.components.HorizonDatePickerDialog
import com.horizon.study.ui.components.HorizonTimePickerDialog
import com.horizon.study.ui.theme.HorizonAccents
import com.horizon.study.ui.theme.LocalGlassPalette
import com.horizon.study.widget.CountdownWidgetProvider
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountdownScreen(
    countdowns: List<CountdownItem>,
    defaultWidgetId: String?,
    repository: HorizonRepository,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    val palette = LocalGlassPalette.current
    val context = LocalContext.current

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            val delayMs = 1_000L - (nowMs % 1_000L)
            delay(delayMs.coerceIn(100L, 1_000L))
        }
    }

    var editingItem by remember { mutableStateOf<CountdownItem?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var showWidgetPicker by remember { mutableStateOf(false) }

    val heroItem = remember(countdowns, defaultWidgetId) {
        countdowns.firstOrNull { it.id == defaultWidgetId }
            ?: countdowns.firstOrNull { it.isPinnedToWidget }
            ?: countdowns.firstOrNull()
    }
    val secondaryItems = remember(countdowns, heroItem) {
        countdowns.filterNot { it.id == heroItem?.id }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Minimal Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Glass3DIconBadge(
                icon = Icons.Rounded.Schedule,
                size = 38.dp,
                cornerRadius = 12.dp,
                emphasized = true
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "TOPR",
                    color = palette.textPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d MMM")),
                    color = palette.textTertiary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
            if (countdowns.isNotEmpty()) {
                GlassIconButton(
                    icon = Icons.Rounded.Widgets,
                    contentDescription = "Choose widget countdown",
                    onClick = { showWidgetPicker = true }
                )
                Spacer(Modifier.width(10.dp))
            }
            GlassIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Add countdown",
                accentFill = true,
                onClick = {
                    editingItem = null
                    showEditorSheet = true
                }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (heroItem == null) {
                item {
                    GlassCard(
                        cornerRadius = 28.dp,
                        padding = PaddingValues(28.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Glass3DIconBadge(
                                icon = Icons.Rounded.Schedule,
                                size = 54.dp,
                                cornerRadius = 17.dp,
                                emphasized = true
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Set your next milestone",
                                color = palette.textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Track exact days, hours, minutes, and seconds for exams, deadlines, or personal goals.",
                                color = palette.textSecondary,
                                fontSize = 13.5.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(18.dp))
                            GlassPillButton(
                                label = "Add Countdown",
                                icon = Icons.Rounded.Add,
                                primary = true,
                                onClick = {
                                    editingItem = null
                                    showEditorSheet = true
                                }
                            )
                        }
                    }
                }
            } else {
                item(key = "hero_${heroItem.id}") {
                    HeroCountdownCard(
                        item = heroItem,
                        nowMs = nowMs,
                        onEdit = {
                            editingItem = heroItem
                            showEditorSheet = true
                        },
                        onPinWidget = {
                            showWidgetPicker = true
                        }
                    )
                }

                if (secondaryItems.isNotEmpty()) {
                    item {
                        Text(
                            text = "ALL TIMERS",
                            color = palette.textTertiary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(start = 6.dp, top = 6.dp)
                        )
                    }

                    items(secondaryItems, key = { it.id }) { item ->
                        SecondaryCountdownRow(
                            item = item,
                            nowMs = nowMs,
                            onEdit = {
                                editingItem = item
                                showEditorSheet = true
                            },
                            onPin = {
                                repository.pinCountdownToWidget(item.id)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showEditorSheet) {
        CountdownEditorSheet(
            initial = editingItem,
            onDismiss = { showEditorSheet = false },
            onSave = { item ->
                repository.upsertCountdown(item)
                showEditorSheet = false
            },
            onDelete = { id ->
                repository.deleteCountdown(id)
                showEditorSheet = false
            }
        )
    }

    if (showWidgetPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showWidgetPicker = false },
            sheetState = sheetState,
            containerColor = palette.sheetBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "Home Screen Widget",
                    color = palette.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Pick which countdown displays on your widget.",
                    color = palette.textSecondary,
                    fontSize = 13.5.sp
                )
                Spacer(Modifier.height(16.dp))

                countdowns.forEach { item ->
                    val active = item.id == heroItem?.id
                    val b = HorizonCore.computeCountdown(item.startEpochMs, item.targetEpochMs, nowMs)
                    val accent = HorizonAccents.forIndex(item.accentIndex)
                    GlassCard(
                        cornerRadius = 18.dp,
                        strong = active,
                        padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        onClick = {
                            repository.pinCountdownToWidget(item.id)
                            showWidgetPicker = false
                        }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    color = palette.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${b.days}d ${String.format("%02d:%02d:%02d", b.hours, b.minutes, b.seconds)}",
                                    color = palette.textSecondary,
                                    fontSize = 12.5.sp,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                            if (active) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "Active",
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                GlassPillButton(
                    label = "Add Widget to Home Screen",
                    icon = Icons.Rounded.Widgets,
                    primary = true,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        CountdownWidgetProvider.requestPinWidget(context)
                        showWidgetPicker = false
                    }
                )
            }
        }
    }
}

@Composable
private fun HeroCountdownCard(
    item: CountdownItem,
    nowMs: Long,
    onEdit: () -> Unit,
    onPinWidget: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val accent = HorizonAccents.forIndex(item.accentIndex)
    val b = HorizonCore.computeCountdown(item.startEpochMs, item.targetEpochMs, nowMs)
    val zone = ZoneId.systemDefault()
    val startText = remember(item.startEpochMs) {
        Instant.ofEpochMilli(item.startEpochMs).atZone(zone)
            .format(DateTimeFormatter.ofPattern("d MMM, h:mm a"))
    }
    val targetText = remember(item.targetEpochMs) {
        Instant.ofEpochMilli(item.targetEpochMs).atZone(zone)
            .format(DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a"))
    }

    GlassCard(
        cornerRadius = 30.dp,
        strong = true,
        padding = PaddingValues(22.dp),
        modifier = Modifier.fillMaxWidth(),
        onClick = onEdit
    ) {
        // Top row: label + widget badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = item.title,
                color = palette.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.accentSoft)
                    .border(1.dp, palette.accent.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
                    .clickable(onClick = onPinWidget)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Widget",
                    color = palette.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        // Giant Days readout + smaller HH:MM:SS underneath
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = b.days.toString(),
                color = palette.textPrimary,
                fontSize = 76.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-2.5).sp,
                lineHeight = 78.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1
            )
            Text(
                text = when {
                    b.isExpired -> "DATE REACHED"
                    b.days == 1L -> "DAY REMAINING"
                    else -> "DAYS REMAINING"
                },
                color = palette.accentBright.takeIf { palette.isDark } ?: palette.accent,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp
            )

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surfaceGlassSubtle)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(18.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TimeUnitBlock(value = b.hours, label = "HRS")
                Text(":", color = palette.textTertiary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                TimeUnitBlock(value = b.minutes, label = "MIN")
                Text(":", color = palette.textTertiary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                TimeUnitBlock(value = b.seconds, label = "SEC")
            }
        }

        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.category.ifBlank { "Milestone" },
                color = palette.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${(b.progressFraction * 100).toInt()}% elapsed",
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
        Spacer(Modifier.height(7.dp))
        GlassProgressBar(progress = b.progressFraction, height = 6.dp, tint = accent)

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = startText,
                color = palette.textTertiary,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = targetText,
                color = palette.textSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TimeUnitBlock(value: Long, label: String) {
    val palette = LocalGlassPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = String.format("%02d", value),
            color = palette.textPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1
        )
        Text(
            text = label,
            color = palette.textTertiary,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
    }
}

@Composable
private fun SecondaryCountdownRow(
    item: CountdownItem,
    nowMs: Long,
    onEdit: () -> Unit,
    onPin: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val accent = HorizonAccents.forIndex(item.accentIndex)
    val b = HorizonCore.computeCountdown(item.startEpochMs, item.targetEpochMs, nowMs)
    val dateLabel = remember(item.targetEpochMs) {
        Instant.ofEpochMilli(item.targetEpochMs)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("d MMM yyyy · h:mm a"))
    }

    GlassCard(
        cornerRadius = 22.dp,
        padding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth(),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent)
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = palette.textPrimary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = dateLabel,
                    color = palette.textTertiary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${b.days}d",
                    color = palette.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1
                )
                Text(
                    text = String.format("%02d:%02d:%02d", b.hours, b.minutes, b.seconds),
                    color = palette.accentBright.takeIf { palette.isDark } ?: accent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(8.dp))
            GlassIconButton(
                icon = Icons.Rounded.PushPin,
                contentDescription = "Pin to widget",
                size = 34.dp,
                tint = palette.textTertiary,
                onClick = onPin
            )
        }
        Spacer(Modifier.height(10.dp))
        GlassProgressBar(progress = b.progressFraction, height = 4.dp, tint = accent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountdownEditorSheet(
    initial: CountdownItem?,
    onDismiss: () -> Unit,
    onSave: (CountdownItem) -> Unit,
    onDelete: (String) -> Unit
) {
    val palette = LocalGlassPalette.current
    val zone = ZoneId.systemDefault()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initStart = remember(initial) {
        if (initial != null) Instant.ofEpochMilli(initial.startEpochMs).atZone(zone).toLocalDateTime()
        else LocalDateTime.now().withSecond(0).withNano(0)
    }
    val initTarget = remember(initial) {
        if (initial != null) Instant.ofEpochMilli(initial.targetEpochMs).atZone(zone).toLocalDateTime()
        else LocalDateTime.of(LocalDate.now().plusDays(30), LocalTime.of(9, 0))
    }

    var title by remember { mutableStateOf(initial?.title ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Academic") }
    var startDate by remember { mutableStateOf(initStart.toLocalDate()) }
    var startTime by remember { mutableStateOf(initStart.toLocalTime()) }
    var targetDate by remember { mutableStateOf(initTarget.toLocalDate()) }
    var targetTime by remember { mutableStateOf(initTarget.toLocalTime()) }
    var accentIndex by remember { mutableIntStateOf(initial?.accentIndex ?: 0) }
    var pinToWidget by remember { mutableStateOf(initial?.isPinnedToWidget ?: false) }

    var activePicker by remember { mutableStateOf<String?>(null) }

    val categories = listOf("Academic", "Exam", "Project", "Contest", "Personal")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.sheetBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initial == null) "New Countdown" else "Edit Countdown",
                    color = palette.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (initial != null) {
                    GlassIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete countdown",
                        tint = palette.danger,
                        size = 38.dp,
                        onClick = { onDelete(initial.id) }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title (e.g., Final Exams, Thesis)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.borderSubtle,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val selected = category == cat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) palette.accent else palette.surfaceGlassSubtle)
                            .border(
                                1.dp,
                                if (selected) palette.accent else palette.borderSubtle,
                                RoundedCornerShape(999.dp)
                            )
                            .clickable { category = cat }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = cat,
                            color = if (selected) Color.White else palette.textSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = "START DATE & TIME",
                color = palette.textTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PickerChip(
                    icon = Icons.Rounded.CalendarToday,
                    text = startDate.format(DateTimeFormatter.ofPattern("d MMM yyyy")),
                    modifier = Modifier.weight(1.2f),
                    onClick = { activePicker = "start_date" }
                )
                PickerChip(
                    icon = Icons.Rounded.Schedule,
                    text = startTime.format(DateTimeFormatter.ofPattern("h:mm a")),
                    modifier = Modifier.weight(1f),
                    onClick = { activePicker = "start_time" }
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "FINAL DATE & TIME",
                color = palette.textTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PickerChip(
                    icon = Icons.Rounded.CalendarToday,
                    text = targetDate.format(DateTimeFormatter.ofPattern("d MMM yyyy")),
                    modifier = Modifier.weight(1.2f),
                    onClick = { activePicker = "target_date" }
                )
                PickerChip(
                    icon = Icons.Rounded.Schedule,
                    text = targetTime.format(DateTimeFormatter.ofPattern("h:mm a")),
                    modifier = Modifier.weight(1f),
                    onClick = { activePicker = "target_time" }
                )
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = "ACCENT TINT",
                color = palette.textTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HorizonAccents.palette.forEachIndexed { idx, color ->
                    val selected = idx == accentIndex
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) palette.textPrimary else Color.White.copy(alpha = 0.35f),
                                shape = CircleShape
                            )
                            .clickable { accentIndex = idx }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Show on Home Widget",
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Pins this date as your default widget",
                        color = palette.textTertiary,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = pinToWidget,
                    onCheckedChange = { pinToWidget = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = palette.accent)
                )
            }

            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassPillButton(
                    label = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                GlassPillButton(
                    label = if (initial == null) "Save Timer" else "Update",
                    primary = true,
                    modifier = Modifier.weight(1.4f),
                    onClick = {
                        val startMs = LocalDateTime.of(startDate, startTime).atZone(zone).toInstant().toEpochMilli()
                        val targetMs = LocalDateTime.of(targetDate, targetTime).atZone(zone).toInstant().toEpochMilli()
                        val safeTitle = title.trim().ifEmpty { "Upcoming Milestone" }
                        onSave(
                            CountdownItem(
                                id = initial?.id ?: UUID.randomUUID().toString(),
                                title = safeTitle,
                                category = category,
                                startEpochMs = startMs,
                                targetEpochMs = targetMs,
                                accentIndex = accentIndex,
                                isPinnedToWidget = pinToWidget || (initial?.isPinnedToWidget == true),
                                createdAtMs = initial?.createdAtMs ?: System.currentTimeMillis()
                            )
                        )
                    }
                )
            }
        }
    }

    when (activePicker) {
        "start_date" -> HorizonDatePickerDialog(
            initialDate = startDate,
            onDismiss = { activePicker = null },
            onConfirm = { startDate = it; activePicker = null }
        )
        "start_time" -> HorizonTimePickerDialog(
            initialHour = startTime.hour,
            initialMinute = startTime.minute,
            onDismiss = { activePicker = null },
            onConfirm = { h, m -> startTime = LocalTime.of(h, m); activePicker = null }
        )
        "target_date" -> HorizonDatePickerDialog(
            initialDate = targetDate,
            onDismiss = { activePicker = null },
            onConfirm = { targetDate = it; activePicker = null }
        )
        "target_time" -> HorizonTimePickerDialog(
            initialHour = targetTime.hour,
            initialMinute = targetTime.minute,
            onDismiss = { activePicker = null },
            onConfirm = { h, m -> targetTime = LocalTime.of(h, m); activePicker = null }
        )
    }
}

@Composable
private fun PickerChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceGlassSubtle)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            color = palette.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
