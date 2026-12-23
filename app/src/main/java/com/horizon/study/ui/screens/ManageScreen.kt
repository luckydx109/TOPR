package com.horizon.study.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Memory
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.horizon.study.core.HorizonCore
import com.horizon.study.data.BlurIntensity
import com.horizon.study.data.HorizonRepository
import com.horizon.study.data.HorizonUiState
import com.horizon.study.data.ThemeMode
import com.horizon.study.ui.components.GlassCard
import com.horizon.study.ui.components.GlassPillButton
import com.horizon.study.ui.components.GlassSegmentedControl
import com.horizon.study.ui.theme.HorizonAccents
import com.horizon.study.ui.theme.LocalGlassPalette
import com.horizon.study.widget.CountdownWidgetProvider
import kotlinx.coroutines.launch
import java.time.LocalDate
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

    val syllabusSummary = remember(state.subjects) { repository.computeSyllabusSummary(state.subjects) }
    val totalFocusMinutes = remember(state.focusSessions) { state.focusSessions.sumOf { it.durationMinutes } }
    val todayKey = remember { LocalDate.now().toString() }
    val todayReview = remember(state.reviews, todayKey) { state.reviews.firstOrNull { it.dateKey == todayKey } }
    val todayFocusMin = remember(state.focusSessions, todayKey) {
        state.focusSessions.filter { it.dateKey == todayKey }.sumOf { it.durationMinutes }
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
                Toast.makeText(context, "Could not save backup", Toast.LENGTH_SHORT).show()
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
                if (report.valid) {
                    Toast.makeText(
                        context,
                        "Imported ${report.countdownCount} timers, ${report.subjectCount} subjects",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        report.error ?: "Invalid backup JSON",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(top = 14.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = "Manage",
                color = palette.textPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.8).sp
            )
            Text(
                text = "Preferences, stats, backup & daily review",
                color = palette.textTertiary,
                fontSize = 13.sp
            )
        }

        // Snapshot Stats Card
        GlassCard(cornerRadius = 24.dp, strong = true, padding = PaddingValues(18.dp)) {
            SectionHeader("SNAPSHOT")
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SnapshotStat("${totalFocusMinutes / 60}h ${totalFocusMinutes % 60}m", "Focused")
                SnapshotStat("${syllabusSummary.percent}%", "Syllabus")
                SnapshotStat("${streakDays}d", "Streak")
                SnapshotStat("${longestStreak}d", "Best")
            }
        }

        // Appearance
        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(18.dp)) {
            SectionHeader("APPEARANCE")
            Spacer(Modifier.height(12.dp))

            val themeModes = ThemeMode.entries
            GlassSegmentedControl(
                options = listOf("System", "Light", "Dark"),
                selectedIndex = themeModes.indexOf(state.settings.themeMode).coerceAtLeast(0),
                onSelect = { idx -> repository.updateSettings { it.copy(themeMode = themeModes[idx]) } }
            )

            Spacer(Modifier.height(16.dp))
            Text("Accent Tint", color = palette.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HorizonAccents.palette.forEachIndexed { idx, color ->
                    val selected = idx == state.settings.accentIndex
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) palette.textPrimary else Color.White.copy(alpha = 0.3f),
                                shape = CircleShape
                            )
                            .clickable { repository.updateSettings { it.copy(accentIndex = idx) } }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("Glass Frost Depth", color = palette.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            val blurs = BlurIntensity.entries
            GlassSegmentedControl(
                options = blurs.map { it.label },
                selectedIndex = blurs.indexOf(state.settings.blurIntensity).coerceAtLeast(1),
                onSelect = { idx -> repository.updateSettings { it.copy(blurIntensity = blurs[idx]) } }
            )
        }

        // Focus Defaults
        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(18.dp)) {
            SectionHeader("FOCUS TIMER")
            Spacer(Modifier.height(10.dp))

            val presets = listOf(Triple(25, 5, 15), Triple(45, 10, 20), Triple(50, 10, 25))
            val currentPreset = presets.indexOfFirst { it.first == state.settings.stdFocusMin }.coerceAtLeast(0)
            Text("Default Pomodoro Preset", color = palette.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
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

            Spacer(Modifier.height(12.dp))
            SettingsToggleRow("Auto-start breaks", state.settings.autoStartBreaks) { checked ->
                repository.updateSettings { it.copy(autoStartBreaks = checked) }
            }
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 4.dp))
            SettingsToggleRow("Completion haptics", state.settings.enableHaptics) { checked ->
                repository.updateSettings { it.copy(enableHaptics = checked) }
            }
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 4.dp))
            SettingsToggleRow("Completion chime", state.settings.enableSound) { checked ->
                repository.updateSettings { it.copy(enableSound = checked) }
            }
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 4.dp))
            SettingsToggleRow("Keep screen on while focusing", state.settings.keepScreenOn) { checked ->
                repository.updateSettings { it.copy(keepScreenOn = checked) }
            }
        }

        // Home Screen Widget
        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(18.dp)) {
            SectionHeader("HOME SCREEN WIDGET")
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Pinned: ${pinnedCountdown?.title ?: "None"}",
                color = palette.textPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "Long-press the widget on your home screen to resize between compact, standard, and large.",
                color = palette.textTertiary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
            Spacer(Modifier.height(12.dp))
            val widgetModes = ThemeMode.entries
            GlassSegmentedControl(
                options = listOf("Auto", "Light", "Dark"),
                selectedIndex = widgetModes.indexOf(state.settings.widgetThemeMode).coerceAtLeast(0),
                onSelect = { idx -> repository.updateSettings { it.copy(widgetThemeMode = widgetModes[idx]) } }
            )
            Spacer(Modifier.height(12.dp))
            GlassPillButton(
                label = "Add Widget to Home Screen",
                icon = Icons.Rounded.Widgets,
                primary = true,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val ok = CountdownWidgetProvider.requestPinWidget(context)
                    if (!ok) {
                        Toast.makeText(
                            context,
                            "Long-press your home screen → Widgets → Horizon",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )
        }

        // Data & Open Source
        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(18.dp)) {
            SectionHeader("DATA & OPEN SOURCE")
            Spacer(Modifier.height(8.dp))

            SettingsActionRow(Icons.Rounded.Upload, "Export Backup (JSON)", "Save timers, syllabus notes & reviews") {
                exportLauncher.launch("horizon-backup-${LocalDate.now()}.json")
            }
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 2.dp))
            SettingsActionRow(Icons.Rounded.Download, "Import Backup (JSON)", "Validated by native Rust core") {
                importLauncher.launch(arrayOf("application/json", "*/*"))
            }
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 2.dp))
            SettingsActionRow(Icons.Rounded.Share, "Share Study Summary", "Clean Markdown progress snapshot") {
                val md = repository.buildMarkdownSummary()
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, md)
                }
                context.startActivity(Intent.createChooser(send, "Share Summary"))
            }
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 2.dp))
            SettingsActionRow(
                icon = Icons.Rounded.DeleteForever,
                title = "Reset All Data",
                subtitle = "Clear timers, syllabus, sessions & reviews",
                tint = palette.danger
            ) { showResetConfirm = true }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surfaceGlassSubtle)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Memory, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Horizon v1.0.0 · MIT Open Source",
                        color = palette.textPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = HorizonCore.engineVersion(),
                        color = palette.textTertiary,
                        fontSize = 11.5.sp
                    )
                }
            }
        }

        // Daily Review anchored prominently at the very bottom of Section 4
        Spacer(Modifier.height(2.dp))
        GlassCard(
            cornerRadius = 26.dp,
            strong = true,
            padding = PaddingValues(18.dp),
            modifier = Modifier.fillMaxWidth(),
            onClick = onOpenDailyReview
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.accentSoft)
                        .border(1.dp, palette.accent.copy(alpha = 0.28f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Book, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Daily Review",
                            color = palette.textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = LocalDate.now().format(DateTimeFormatter.ofPattern("d MMM")),
                            color = palette.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = todayReview?.content?.takeIf { it.isNotBlank() }
                            ?: "Reflect on today · auto-saves silently with calendar archive",
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (todayFocusMin > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${todayFocusMin}m focused today · ${state.reviews.size} total entries",
                            color = palette.textTertiary,
                            fontSize = 11.5.sp
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open Daily Review",
                    tint = palette.textTertiary
                )
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = palette.sheetBackground,
            title = { Text("Reset all data?", color = palette.textPrimary) },
            text = {
                Text(
                    "This removes all countdowns, subjects, attached notes/images, focus history, and daily reviews. Consider exporting a JSON backup first.",
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    repository.resetAllData()
                    showResetConfirm = false
                    Toast.makeText(context, "All data cleared", Toast.LENGTH_SHORT).show()
                }) { Text("Reset", color = palette.danger) }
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
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.sp
    )
}

@Composable
private fun SnapshotStat(value: String, label: String) {
    val palette = LocalGlassPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = palette.textPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        Spacer(Modifier.height(2.dp))
        Text(text = label, color = palette.textTertiary, fontSize = 11.5.sp)
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = palette.textPrimary,
            fontSize = 14.5.sp,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = palette.accent)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val fg = tint ?: palette.textPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint ?: palette.accent, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = fg, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = palette.textTertiary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = palette.textTertiary, modifier = Modifier.size(18.dp))
    }
}
