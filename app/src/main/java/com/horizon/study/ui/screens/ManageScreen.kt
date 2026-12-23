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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Share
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
import com.horizon.study.data.BlurIntensity
import com.horizon.study.data.HorizonRepository
import com.horizon.study.data.HorizonUiState
import com.horizon.study.data.ThemeMode
import com.horizon.study.ui.components.GlassCard
import com.horizon.study.ui.components.GlassPillButton
import com.horizon.study.ui.components.GlassSegmentedControl
import com.horizon.study.ui.components.HorizonTimePickerDialog
import com.horizon.study.ui.theme.HorizonAccents
import com.horizon.study.ui.theme.LocalGlassPalette
import com.horizon.study.widget.CountdownWidgetProvider
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun ManageScreen(
    state: HorizonUiState,
    streakDays: Int,
    longestStreak: Int,
    repository: HorizonRepository,
    bottomPadding: Dp,
    onOpenDailyReview: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showResetConfirm by remember { mutableStateOf(false) }
    var showReminderTimePicker by remember { mutableStateOf(false) }

    val syllabusSummary = remember(state.subjects) { repository.computeSyllabusSummary(state.subjects) }
    val totalFocusMinutes = remember(state.focusSessions) { state.focusSessions.sumOf { it.durationMinutes } }
    val todayKey = remember { LocalDate.now().toString() }
    val todayReview = remember(state.reviews, todayKey) { state.reviews.firstOrNull { it.dateKey == todayKey } }
    val reminderTimeLabel = remember(state.settings.dailyReminderHour, state.settings.dailyReminderMinute) {
        LocalTime.of(state.settings.dailyReminderHour, state.settings.dailyReminderMinute)
            .format(DateTimeFormatter.ofPattern("h:mm a"))
    }
    val pinnedCountdown = remember(state.countdowns, state.settings.defaultWidgetCountdownId) {
        state.countdowns.firstOrNull { it.id == state.settings.defaultWidgetCountdownId }
            ?: state.countdowns.firstOrNull { it.isPinnedToWidget }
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Manage",
            color = palette.textPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.6).sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        // Compact Snapshot Stats
        GlassCard(cornerRadius = 24.dp, strong = true, padding = PaddingValues(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SnapshotStat("${totalFocusMinutes / 60}h ${totalFocusMinutes % 60}m", "Focused")
                SnapshotStat("${syllabusSummary.percent}%", "Syllabus")
                SnapshotStat("${streakDays}d", "Streak")
                SnapshotStat("${longestStreak}d", "Best")
            }
        }

        // Appearance
        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
            SectionHeader("THEME")
            Spacer(Modifier.height(10.dp))
            val themeModes = ThemeMode.entries
            GlassSegmentedControl(
                options = listOf("System", "Light", "Dark"),
                selectedIndex = themeModes.indexOf(state.settings.themeMode).coerceAtLeast(2),
                onSelect = { idx -> repository.updateSettings { it.copy(themeMode = themeModes[idx]) } }
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HorizonAccents.palette.forEachIndexed { idx, color ->
                    val selected = idx == state.settings.accentIndex
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) palette.textPrimary else Color.White.copy(alpha = 0.35f),
                                shape = CircleShape
                            )
                            .clickable { repository.updateSettings { it.copy(accentIndex = idx) } }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            val blurs = BlurIntensity.entries
            GlassSegmentedControl(
                options = blurs.map { it.label },
                selectedIndex = blurs.indexOf(state.settings.blurIntensity).coerceAtLeast(1),
                onSelect = { idx -> repository.updateSettings { it.copy(blurIntensity = blurs[idx]) } }
            )
        }

        // Focus & Reminders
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
            SettingsToggleRow("Auto-start breaks", state.settings.autoStartBreaks) { checked ->
                repository.updateSettings { it.copy(autoStartBreaks = checked) }
            }
            HorizontalDivider(color = palette.divider)
            SettingsToggleRow("Haptics & sound", state.settings.enableSound) { checked ->
                repository.updateSettings { it.copy(enableSound = checked, enableHaptics = checked) }
            }
            HorizontalDivider(color = palette.divider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showReminderTimePicker = true }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.NotificationsActive, null, tint = palette.accent, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Review your day reminder", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Daily at $reminderTimeLabel", color = palette.textTertiary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
                Switch(
                    checked = state.settings.dailyReminderEnabled,
                    onCheckedChange = { enabled ->
                        repository.updateSettings { it.copy(dailyReminderEnabled = enabled) }
                    },
                    colors = SwitchDefaults.colors(checkedTrackColor = palette.accent)
                )
            }
        }

        // Widget
        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
            SectionHeader("WIDGET")
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = pinnedCountdown?.title ?: "None selected",
                    color = palette.textPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                val widgetModes = ThemeMode.entries
                Text(
                    text = state.settings.widgetThemeMode.label,
                    color = palette.accentBright.takeIf { palette.isDark } ?: palette.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(10.dp))
            val widgetModes = ThemeMode.entries
            GlassSegmentedControl(
                options = listOf("Auto", "Light", "Dark"),
                selectedIndex = widgetModes.indexOf(state.settings.widgetThemeMode).coerceAtLeast(2),
                onSelect = { idx -> repository.updateSettings { it.copy(widgetThemeMode = widgetModes[idx]) } }
            )
            Spacer(Modifier.height(10.dp))
            GlassPillButton(
                label = "Add Widget",
                icon = Icons.Rounded.Widgets,
                primary = true,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (!CountdownWidgetProvider.requestPinWidget(context)) {
                        Toast.makeText(context, "Long-press home screen → Widgets → TOPR", Toast.LENGTH_LONG).show()
                    }
                }
            )
        }

        // Backup & About TOPR (Made by luckyXdevelopers)
        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
            SectionHeader("DATA & ABOUT")
            Spacer(Modifier.height(6.dp))
            SettingsActionRow(Icons.Rounded.Upload, "Export Backup (JSON)") {
                exportLauncher.launch("topr-backup-${LocalDate.now()}.json")
            }
            HorizontalDivider(color = palette.divider)
            SettingsActionRow(Icons.Rounded.Download, "Import Backup (JSON)") {
                importLauncher.launch(arrayOf("application/json", "*/*"))
            }
            HorizontalDivider(color = palette.divider)
            SettingsActionRow(Icons.Rounded.Share, "Share Summary") {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, repository.buildMarkdownSummary())
                }
                context.startActivity(Intent.createChooser(send, "Share Summary"))
            }
            HorizontalDivider(color = palette.divider)
            SettingsActionRow(Icons.Rounded.DeleteForever, "Reset All Data", tint = palette.danger) {
                showResetConfirm = true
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
                        text = "TOPR v1.1.0",
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Made by luckyXdevelopers",
                        color = palette.accentBright.takeIf { palette.isDark } ?: palette.accent,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = HorizonCore.engineVersion(),
                        color = palette.textTertiary,
                        fontSize = 10.5.sp
                    )
                }
            }
        }

        // Daily Review anchored cleanly at the very bottom
        GlassCard(
            cornerRadius = 24.dp,
            strong = true,
            padding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth(),
            onClick = onOpenDailyReview
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(palette.accentSoft)
                        .border(1.dp, palette.accent.copy(alpha = 0.32f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Book, contentDescription = null, tint = palette.accentBright.takeIf { palette.isDark } ?: palette.accent, modifier = Modifier.size(21.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Daily Review", color = palette.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = LocalDate.now().format(DateTimeFormatter.ofPattern("d MMM")),
                            color = palette.accentBright.takeIf { palette.isDark } ?: palette.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = todayReview?.content?.takeIf { it.isNotBlank() } ?: "Review your day",
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Open", tint = palette.textTertiary)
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

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = palette.sheetBackground,
            title = { Text("Reset all data?", color = palette.textPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("This clears all timers, syllabus, notes, and reviews.", color = palette.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    repository.resetAllData()
                    showResetConfirm = false
                    Toast.makeText(context, "Cleared", Toast.LENGTH_SHORT).show()
                }) { Text("Reset", color = palette.danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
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
private fun SnapshotStat(value: String, label: String) {
    val palette = LocalGlassPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = palette.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, style = TextStyle(fontFeatureSettings = "tnum"))
        Text(label, color = palette.textTertiary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SettingsToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val palette = LocalGlassPalette.current
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedTrackColor = palette.accent))
    }
}

@Composable
private fun SettingsActionRow(icon: ImageVector, title: String, tint: Color? = null, onClick: () -> Unit) {
    val palette = LocalGlassPalette.current
    val fg = tint ?: palette.textPrimary
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint ?: palette.accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(title, color = fg, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = palette.textTertiary, modifier = Modifier.size(18.dp))
    }
}
