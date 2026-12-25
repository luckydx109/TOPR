package com.horizon.study.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.horizon.study.R
import com.horizon.study.core.HorizonCore
import com.horizon.study.data.HorizonRepository
import com.horizon.study.data.HorizonUiState
import com.horizon.study.data.ThemeMode
import com.horizon.study.ui.components.Glass3DIconBadge
import com.horizon.study.ui.components.GlassCard
import com.horizon.study.ui.components.GlassPillButton
import com.horizon.study.ui.components.GlassSegmentedControl
import com.horizon.study.ui.components.HorizonTimePickerDialog
import com.horizon.study.ui.components.OpticalScrollViewport
import com.horizon.study.ui.components.bottomEdgeStrength
import com.horizon.study.ui.components.opticalHorizontalScrollEdges
import com.horizon.study.ui.components.topEdgeStrength
import com.horizon.study.ui.components.wateryPress
import com.horizon.study.ui.theme.LocalGlassPalette
import com.horizon.study.widget.CountdownWidgetProvider
import com.horizon.study.widget.FocusWidgetProvider
import com.horizon.study.widget.TasksWidgetProvider
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.rounded.Tune
import com.horizon.study.data.GlassPreset
import com.horizon.study.ui.components.staggeredEntrance
import com.horizon.study.ui.theme.LocalMotionConfig
import com.horizon.study.ui.theme.applyGlassPreset
import com.horizon.study.ui.theme.presetPreviewColors

@Composable
fun ManageScreen(
    state: HorizonUiState,
    streakDays: Int,
    longestStreak: Int,
    repository: HorizonRepository,
    bottomPadding: Dp,
    onOpenDailyReview: () -> Unit,
    onOpenAppearanceStudio: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showResetProgressConfirm by remember { mutableStateOf(false) }
    var showClearAllConfirm by remember { mutableStateOf(false) }
    var showRestoreOffer by remember { mutableStateOf(false) }
    var showReminderTimePicker by remember { mutableStateOf(false) }

    val syllabusSummary = remember(state.subjects) { repository.computeSyllabusSummary(state.subjects) }
    val totalFocusMinutes = remember(state.focusSessions) { state.focusSessions.sumOf { it.durationMinutes } }
    val today = remember { LocalDate.now() }
    val todayKey = remember(today) { today.toString() }
    val todayReview = remember(state.reviews, todayKey) { state.reviews.firstOrNull { it.dateKey == todayKey } }
    val weeklyBars = remember(state.focusSessions, today) {
        val byDay = state.focusSessions.groupBy { it.dateKey }.mapValues { (_, list) -> list.sumOf { it.durationMinutes } }
        (6L downTo 0L).map { ago ->
            val d = today.minusDays(ago)
            Triple(d.dayOfWeek.name.take(1), byDay[d.toString()] ?: 0, ago == 0L)
        }
    }
    val weeklyMax = remember(weeklyBars) { (weeklyBars.maxOfOrNull { it.second } ?: 0).coerceAtLeast(30) }
    val reminderTimeLabel = remember(state.settings.dailyReminderHour, state.settings.dailyReminderMinute) {
        LocalTime.of(
            state.settings.dailyReminderHour.coerceIn(0, 23),
            state.settings.dailyReminderMinute.coerceIn(0, 59)
        ).format(DateTimeFormatter.ofPattern("h:mm a"))
    }
    val pinnedCountdown = remember(state.countdowns, state.settings.defaultWidgetCountdownId) {
        state.countdowns.firstOrNull { it.id == state.settings.defaultWidgetCountdownId }
            ?: state.countdowns.firstOrNull { it.isPinnedToWidget }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                when (repository.connectStorageFolder(uri)) {
                    "BACKUP_FOUND" -> showRestoreOffer = true
                    "SYNCED" -> Toast.makeText(context, "TOPR folder connected & synced", Toast.LENGTH_SHORT).show()
                    else -> Toast.makeText(context, "Folder connected", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val json = repository.buildBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "Backup saved", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { inp ->
                        inp.bufferedReader(Charsets.UTF_8).readText()
                    }
                }.getOrNull()
                if (raw == null) {
                    Toast.makeText(context, "Could not read file", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val report = repository.importBackupJson(raw)
                Toast.makeText(
                    context,
                    if (report.valid) "Backup restored" else (report.error ?: "Invalid backup"),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val gap = (12f * palette.densityScale).dp
    val scrollState = rememberScrollState()
    val tplScroll = rememberScrollState()
    Column(modifier = Modifier.fillMaxSize()) {
        // Pinned symmetrical header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Glass3DIconBadge(
                icon = Icons.Rounded.Tune,
                size = 38.dp,
                cornerRadius = 12.dp,
                emphasized = true
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Manage",
                    color = palette.textPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "${state.settings.glassPreset.label} · ${state.settings.tabTransitionStyle.label}",
                    color = palette.textTertiary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        OpticalScrollViewport(
            modifier = Modifier.weight(1f),
            topStrength = scrollState.topEdgeStrength(),
            bottomStrength = scrollState.bottomEdgeStrength(),
            bottomFadeDp = 88.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp)
                    .padding(top = 6.dp, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(gap)
            ) {
        // Symmetrical Snapshot + 7-Day Focus Rhythm Bar Chart
        GlassCard(
            cornerRadius = 26.dp,
            strong = true,
            sheenSweep = true,
            padding = PaddingValues(16.dp),
            modifier = Modifier.staggeredEntrance(0, "manage_stats")
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                SnapshotStat("${totalFocusMinutes / 60}h ${totalFocusMinutes % 60}m", "Focused", Modifier.weight(1f))
                SnapshotStat("${syllabusSummary.percent}%", "Syllabus", Modifier.weight(1f))
                SnapshotStat("${streakDays}d", "Streak", Modifier.weight(1f))
                SnapshotStat("${longestStreak}d", "Best", Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = palette.divider)
            Spacer(Modifier.height(12.dp))
            val motion = LocalMotionConfig.current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                weeklyBars.forEach { (dayChar, mins, isToday) ->
                    val frac by animateFloatAsState(
                        targetValue = (mins.toFloat() / weeklyMax.toFloat()).coerceIn(0.08f, 1f),
                        animationSpec = motion.floatSpring(),
                        label = "week_bar_$dayChar"
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.56f)
                                .height((34f * frac).dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isToday) palette.accent
                                    else if (mins > 0) palette.accent.copy(alpha = 0.55f)
                                    else palette.surfaceGlassSubtle
                                )
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = dayChar,
                            color = if (isToday) palette.accentText else palette.textTertiary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Theme, Quick Templates & Appearance Studio
        GlassCard(
            cornerRadius = 24.dp,
            padding = PaddingValues(16.dp),
            modifier = Modifier.staggeredEntrance(1, "manage_appearance")
        ) {
            SectionHeader("APPEARANCE")
            Spacer(Modifier.height(10.dp))
            val themeModes = ThemeMode.entries
            GlassSegmentedControl(
                options = listOf("System", "Light", "Dark"),
                selectedIndex = themeModes.indexOf(state.settings.themeMode).coerceAtLeast(0),
                onSelect = { idx -> repository.updateSettings { it.copy(themeMode = themeModes[idx]) } }
            )
            Spacer(Modifier.height(10.dp))
            // Quick 1-Tap Template Swatches (Default + Minimal + Dark + Light)
            val quickPresets = listOf(
                GlassPreset.DEFAULT_TOPR,
                GlassPreset.MINIMAL,
                GlassPreset.LOGO_GRAPHITE,
                GlassPreset.DEEP_OBSIDIAN,
                GlassPreset.NEBULA_INDIGO,
                GlassPreset.FROSTED_MIST,
                GlassPreset.IOS_DAYLIGHT,
                GlassPreset.WARM_SAND
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .opticalHorizontalScrollEdges(tplScroll)
                    .horizontalScroll(tplScroll)
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPresets.forEach { preset ->
                    val pv = presetPreviewColors(preset)
                    val selected = state.settings.glassPreset == preset
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .wateryPress(scaleDown = 0.90f) {
                                repository.updateSettings { applyGlassPreset(preset, it) }
                            }
                            .background(if (selected) palette.accentSoft else palette.surfaceGlassSubtle)
                            .border(
                                if (selected) 1.4.dp else 1.dp,
                                if (selected) palette.accent else palette.borderSubtle,
                                RoundedCornerShape(999.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(listOf(pv.bgTop, pv.accent))
                                )
                                .border(0.8.dp, Color.White.copy(alpha = 0.5f), androidx.compose.foundation.shape.CircleShape)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = preset.label,
                            color = if (selected) palette.accentText else palette.textPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = palette.divider)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .wateryPress(scaleDown = 0.96f, onClick = onOpenAppearanceStudio)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Glass3DIconBadge(
                    icon = Icons.Rounded.AutoAwesome,
                    size = 34.dp,
                    cornerRadius = 11.dp,
                    emphasized = true
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Appearance Studio",
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Templates · Lens · Live Bg · Motion",
                        color = palette.textTertiary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Customize Appearance",
                    tint = palette.textTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Live Mobile Storage Sync (`TOPR/` folder)
        val connectedLabel = state.settings.storageFolderLabel
        val isStorageLinked = !state.settings.storageTreeUri.isNullOrBlank()
        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
            SectionHeader("BACKUP FOLDER")
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.FolderOpen, null, tint = palette.accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isStorageLinked) "Connected: ${connectedLabel ?: "TOPR"}" else "Not connected",
                        color = palette.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Auto-mirrors folders, notes & images.",
                        color = palette.textTertiary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassPillButton(
                    label = if (isStorageLinked) "Change" else "Connect Folder",
                    icon = Icons.Rounded.FolderOpen,
                    primary = !isStorageLinked,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        runCatching { folderPickerLauncher.launch(null) }.onFailure {
                            Toast.makeText(context, "Could not open folder picker", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
                if (isStorageLinked) {
                    GlassPillButton(
                        label = "Sync",
                        icon = Icons.Rounded.Sync,
                        primary = true,
                        modifier = Modifier.weight(0.75f),
                        onClick = {
                            scope.launch {
                                val ok = repository.syncStorageNow()
                                Toast.makeText(context, if (ok) "Synced to TOPR folder" else "Sync failed", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }
            if (isStorageLinked) {
                Spacer(Modifier.height(8.dp))
                SettingsActionRow(Icons.Rounded.Download, "Restore Folder") {
                    scope.launch {
                        val r = repository.restoreFromConnectedStorage()
                        Toast.makeText(
                            context,
                            if (r.valid) "Restored from TOPR folder" else (r.error ?: "No backup found"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }

        // Focus & Nightly 10 PM Reminder
        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
            SectionHeader("FOCUS & REMINDERS")
            Spacer(Modifier.height(10.dp))
            val presets = listOf(Triple(25, 5, 15), Triple(45, 10, 20), Triple(50, 10, 25))
            val currentPreset = presets.indexOfFirst { it.first == state.settings.stdFocusMin }.coerceAtLeast(0)
            GlassSegmentedControl(
                options = presets.map { "${it.first}/${it.second}" },
                selectedIndex = currentPreset,
                onSelect = { idx ->
                    val p = presets[idx]
                    repository.updateSettings {
                        it.copy(stdFocusMin = p.first, stdShortBreakMin = p.second, stdLongBreakMin = p.third)
                    }
                    if (!state.timer.isRunning &&
                        state.timer.accumulatedMs == 0L &&
                        state.timer.phase == HorizonCore.PHASE_FOCUS &&
                        (state.timer.mode == HorizonCore.MODE_STANDARD || state.timer.mode == HorizonCore.MODE_INFINITE)
                    ) {
                        repository.persistTimer(state.timer.copy(targetDurationMs = p.first * 60_000L))
                    }
                }
            )
            Spacer(Modifier.height(8.dp))
            SettingsToggleRow("Auto breaks", state.settings.autoStartBreaks) { checked ->
                repository.updateSettings { it.copy(autoStartBreaks = checked) }
            }
            HorizontalDivider(color = palette.divider)
            SettingsToggleRow("Keep screen on", state.settings.keepScreenOn) { checked ->
                repository.updateSettings { it.copy(keepScreenOn = checked) }
            }
            HorizontalDivider(color = palette.divider)
            SettingsToggleRow("Haptics", state.settings.enableHaptics) { checked ->
                repository.updateSettings { it.copy(enableHaptics = checked) }
            }
            HorizontalDivider(color = palette.divider)
            SettingsToggleRow("Sound", state.settings.enableSound) { checked ->
                repository.updateSettings { it.copy(enableSound = checked) }
            }
            HorizontalDivider(color = palette.divider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showReminderTimePicker = true }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.NotificationsActive, null, tint = palette.accentText, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Nightly review",
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        reminderTimeLabel,
                        color = palette.textTertiary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(12.dp))
                com.horizon.study.ui.components.GlassLiquidSwitch(
                    checked = state.settings.dailyReminderEnabled,
                    onCheckedChange = { enabled ->
                        repository.updateSettings { it.copy(dailyReminderEnabled = enabled) }
                    }
                )
            }
        }

        // Widget (Auto / Light / Dark switch bar)
        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
            SectionHeader("WIDGETS")
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = pinnedCountdown?.title ?: "None pinned",
                    color = palette.textPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = state.settings.widgetThemeMode.label,
                    color = palette.accentText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(10.dp))
            val widgetModes = ThemeMode.entries
            GlassSegmentedControl(
                options = listOf("Auto", "Light", "Dark"),
                selectedIndex = widgetModes.indexOf(state.settings.widgetThemeMode).coerceAtLeast(0),
                onSelect = { idx -> repository.updateSettings { it.copy(widgetThemeMode = widgetModes[idx]) } }
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WidgetPinTile(
                    icon = Icons.Rounded.Schedule,
                    label = "Dates",
                    emphasized = true,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (!CountdownWidgetProvider.requestPinWidget(context)) {
                            Toast.makeText(context, "Long-press home screen → Widgets → TOPR", Toast.LENGTH_LONG).show()
                        }
                    }
                )
                WidgetPinTile(
                    icon = Icons.Rounded.CheckCircle,
                    label = "Tasks",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (!TasksWidgetProvider.requestPinWidget(context)) {
                            Toast.makeText(context, "Long-press home screen → Widgets → TOPR Tasks & Notes", Toast.LENGTH_LONG).show()
                        }
                    }
                )
                WidgetPinTile(
                    icon = Icons.Rounded.Timer,
                    label = "Focus",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (!FocusWidgetProvider.requestPinWidget(context)) {
                            Toast.makeText(context, "Long-press home screen → Widgets → TOPR Focus Timer", Toast.LENGTH_LONG).show()
                        }
                    }
                )
            }
        }

        // Data, Reset Progress, Clear All Permanently & About TOPR
        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
            SectionHeader("DATA & ABOUT")
            Spacer(Modifier.height(6.dp))
            SettingsActionRow(Icons.Rounded.Upload, "Export JSON") {
                runCatching { exportLauncher.launch("topr-backup-${LocalDate.now()}.json") }.onFailure {
                    Toast.makeText(context, "Could not open file saver", Toast.LENGTH_SHORT).show()
                }
            }
            HorizontalDivider(color = palette.divider)
            SettingsActionRow(Icons.Rounded.Download, "Import JSON") {
                runCatching { importLauncher.launch(arrayOf("application/json", "*/*")) }.onFailure {
                    Toast.makeText(context, "Could not open file picker", Toast.LENGTH_SHORT).show()
                }
            }
            HorizontalDivider(color = palette.divider)
            SettingsActionRow(Icons.Rounded.Share, "Share Summary") {
                runCatching {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, repository.buildMarkdownSummary())
                    }
                    context.startActivity(Intent.createChooser(send, "Share Summary"))
                }.onFailure {
                    Toast.makeText(context, "No share app available", Toast.LENGTH_SHORT).show()
                }
            }
            HorizontalDivider(color = palette.divider)
            SettingsActionRow(Icons.Rounded.Refresh, "Reset Progress") {
                showResetProgressConfirm = true
            }
            HorizontalDivider(color = palette.divider)
            SettingsActionRow(Icons.Rounded.DeleteForever, "Clear All", tint = palette.danger) {
                showClearAllConfirm = true
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surfaceGlassSubtle)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_topr_logo),
                    contentDescription = "TOPR logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "TOPR v2.8.0",
                        color = palette.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Made by luckyXdevelopers",
                        color = palette.accentText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "MIT / Apache-2.0",
                        color = palette.textTertiary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        // Daily Review anchored at bottom
        GlassCard(
            cornerRadius = 24.dp,
            strong = true,
            padding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth(),
            onClick = onOpenDailyReview
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Glass3DIconBadge(
                    icon = Icons.Rounded.Book,
                    size = 42.dp,
                    cornerRadius = 13.dp,
                    emphasized = true
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Daily Review",
                            color = palette.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = LocalDate.now().format(DateTimeFormatter.ofPattern("d MMM")),
                            color = palette.accentText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = todayReview?.content?.takeIf { it.isNotBlank() } ?: "Review your day",
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Open", tint = palette.textTertiary)
            }
        }
            }
        }
    }

    if (showReminderTimePicker) {
        HorizonTimePickerDialog(
            initialHour = state.settings.dailyReminderHour,
            initialMinute = state.settings.dailyReminderMinute,
            onDismiss = { showReminderTimePicker = false },
            onConfirm = { h, m ->
                repository.updateSettings {
                    it.copy(dailyReminderEnabled = true, dailyReminderHour = h, dailyReminderMinute = m)
                }
                showReminderTimePicker = false
            }
        )
    }

    if (showRestoreOffer) {
        AlertDialog(
            onDismissRequest = { showRestoreOffer = false },
            containerColor = palette.sheetBackground,
            title = { Text("Existing TOPR backup found", color = palette.textPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("Restore your saved countdowns, syllabus folders, notes, images, and reviews from this folder?", color = palette.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showRestoreOffer = false
                    scope.launch {
                        val r = repository.restoreFromConnectedStorage()
                        Toast.makeText(context, if (r.valid) "All data restored!" else (r.error ?: "Restore failed"), Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Restore", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showRestoreOffer = false
                    scope.launch { repository.syncStorageNow() }
                }) { Text("Sync current") }
            }
        )
    }

    if (showResetProgressConfirm) {
        AlertDialog(
            onDismissRequest = { showResetProgressConfirm = false },
            containerColor = palette.sheetBackground,
            title = { Text("Reset progress?", color = palette.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Resets all completion checkmarks to 0% in both the app and TOPR storage. Your syllabus folders, notes, doodles, and images remain safe.",
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    repository.resetProgressOnly()
                    showResetProgressConfirm = false
                    Toast.makeText(context, "Progress reset", Toast.LENGTH_SHORT).show()
                }) { Text("Reset Progress", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showResetProgressConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            containerColor = palette.sheetBackground,
            title = { Text("Clear all permanently?", color = palette.danger, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This permanently deletes ALL data inside TOPR AND wipes the connected TOPR storage folder. (Normally, uninstalling the app keeps your TOPR folder safe.)",
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    repository.clearAllPermanently()
                    showClearAllConfirm = false
                    Toast.makeText(context, "Cleared permanently", Toast.LENGTH_SHORT).show()
                }) { Text("Delete Forever", color = palette.danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        color = LocalGlassPalette.current.textTertiary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp
    )
}

@Composable
private fun SnapshotStat(value: String, label: String, modifier: Modifier = Modifier) {
    val palette = LocalGlassPalette.current
    Column(
        modifier = modifier.padding(horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            value,
            color = palette.textPrimary,
            fontSize = 16.5.sp,
            fontWeight = FontWeight.ExtraBold,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            label,
            color = palette.textTertiary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val palette = LocalGlassPalette.current
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            color = palette.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(12.dp))
        com.horizon.study.ui.components.GlassLiquidSwitch(
            checked = checked,
            onCheckedChange = onChange
        )
    }
}

@Composable
private fun SettingsActionRow(icon: ImageVector, title: String, tint: Color? = null, onClick: () -> Unit) {
    val palette = LocalGlassPalette.current
    val fg = tint ?: palette.textPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .wateryPress(scaleDown = 0.97f, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Glass3DIconBadge(
            icon = icon,
            size = 32.dp,
            cornerRadius = 10.dp,
            tint = tint ?: palette.accent
        )
        Spacer(Modifier.width(12.dp))
        Text(
            title,
            color = fg,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = palette.textTertiary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun WidgetPinTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .wateryPress(scaleDown = 0.90f, onClick = onClick)
            .clip(shape)
            .background(palette.surfaceGlassSubtle)
            .border(1.dp, if (emphasized) palette.borderRimGlow else palette.borderSubtle, shape)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Glass3DIconBadge(
            icon = icon,
            size = 38.dp,
            cornerRadius = 12.dp,
            emphasized = emphasized
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = label,
            color = palette.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
