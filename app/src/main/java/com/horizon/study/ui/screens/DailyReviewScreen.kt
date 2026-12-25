package com.horizon.study.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.horizon.study.core.HorizonCore
import com.horizon.study.data.DailyReviewEntry
import com.horizon.study.data.FocusSessionRecord
import com.horizon.study.data.HorizonRepository
import com.horizon.study.ui.components.GlassCard
import com.horizon.study.ui.components.GlassIconButton
import com.horizon.study.ui.components.GlassSegmentedControl
import com.horizon.study.ui.components.OpticalScrollViewport
import com.horizon.study.ui.components.bottomEdgeStrength
import com.horizon.study.ui.components.topEdgeStrength
import com.horizon.study.ui.theme.LocalGlassPalette
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JavaTextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * Calendar-style Daily Review archive organized by Day / Week / Month / Year.
 * Auto-saves silently on edit debounce, on Back, and on pause/exit — zero "Save?" popups.
 */
@Composable
fun DailyReviewScreen(
    reviews: List<DailyReviewEntry>,
    focusSessions: List<FocusSessionRecord>,
    repository: HorizonRepository,
    bottomPadding: Dp,
    onClose: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var modeIndex by remember { mutableIntStateOf(0) } // 0=Day, 1=Week, 2=Month, 3=Year
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var visibleMonth by remember { mutableStateOf(LocalDate.now().withDayOfMonth(1)) }
    var visibleYear by remember { mutableIntStateOf(LocalDate.now().year) }

    val selectedKey = selectedDate.toString()
    val existingEntry = remember(reviews, selectedKey) {
        reviews.firstOrNull { it.dateKey == selectedKey }
    }

    var draftContent by remember(selectedKey) { mutableStateOf(existingEntry?.content ?: "") }
    var draftMood by remember(selectedKey) { mutableIntStateOf(existingEntry?.mood ?: 0) }
    var savedPulse by remember { mutableStateOf(false) }

    val latestKey by androidx.compose.runtime.rememberUpdatedState(selectedKey)
    val latestContent by androidx.compose.runtime.rememberUpdatedState(draftContent)
    val latestMood by androidx.compose.runtime.rememberUpdatedState(draftMood)

    val latestOriginalContent by androidx.compose.runtime.rememberUpdatedState(existingEntry?.content ?: "")
    val latestOriginalMood by androidx.compose.runtime.rememberUpdatedState(existingEntry?.mood ?: 0)

    val persistCurrent: () -> Unit = {
        if (latestContent != latestOriginalContent || latestMood != latestOriginalMood) {
            repository.saveDailyReviewImmediate(latestKey, latestContent, latestMood)
        }
    }

    // Silent auto-save on typing debounce
    LaunchedEffect(selectedKey, draftContent, draftMood) {
        val originalContent = existingEntry?.content ?: ""
        val originalMood = existingEntry?.mood ?: 0
        if (draftContent != originalContent || draftMood != originalMood) {
            delay(280L)
            repository.saveDailyReviewImmediate(selectedKey, draftContent, draftMood)
            savedPulse = true
            delay(1_100L)
            savedPulse = false
        }
    }

    // Synchronous silent save when app backgrounds or screen disposes
    DisposableEffect(lifecycleOwner, selectedKey) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                persistCurrent()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            persistCurrent()
        }
    }

    BackHandler {
        persistCurrent()
        onClose()
    }

    val activities = remember(reviews, focusSessions) {
        val minsMap = mutableMapOf<String, Int>()
        focusSessions.forEach { minsMap[it.dateKey] = (minsMap[it.dateKey] ?: 0) + it.durationMinutes }
        val rSet = reviews.filter { it.content.isNotBlank() || it.mood > 0 }.map { it.dateKey }.toSet()
        (minsMap.keys + rSet).map { k ->
            com.horizon.study.core.DayActivity(k, k in rSet, minsMap[k] ?: 0)
        }
    }

    val reviewMap = remember(reviews) { reviews.associateBy { it.dateKey } }
    val focusByDay = remember(focusSessions) {
        focusSessions.groupBy { it.dateKey }.mapValues { (_, list) -> list.sumOf { it.durationMinutes } }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                size = 38.dp,
                onClick = {
                    persistCurrent()
                    onClose()
                }
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Daily Review",
                    color = palette.textPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.6).sp
                )
                Text(
                    text = "Auto-saved privately on device",
                    color = palette.textTertiary,
                    fontSize = 12.sp
                )
            }
            AnimatedVisibility(visible = savedPulse, enter = fadeIn(), exit = fadeOut()) {
                Text(
                    text = "Saved",
                    color = palette.success,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        GlassSegmentedControl(
            options = listOf("Day", "Week", "Month", "Year"),
            selectedIndex = modeIndex,
            onSelect = {
                persistCurrent()
                modeIndex = it
                if (it == 2) visibleMonth = selectedDate.withDayOfMonth(1)
                if (it == 3) visibleYear = selectedDate.year
            }
        )

        Spacer(Modifier.height(16.dp))

        val motion = com.horizon.study.ui.theme.LocalMotionConfig.current
        androidx.compose.animation.AnimatedContent(
            targetState = modeIndex,
            transitionSpec = {
                val fwd = targetState >= initialState
                val ms = motion.scaledMs(280, 90)
                androidx.compose.animation.ContentTransform(
                    targetContentEnter = androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(ms, easing = com.horizon.study.ui.theme.HorizonMotion.OvershootEase)) { if (fwd) it / 4 else -it / 4 } +
                        fadeIn(androidx.compose.animation.core.tween(ms)),
                    initialContentExit = androidx.compose.animation.slideOutHorizontally(androidx.compose.animation.core.tween(motion.scaledMs(180, 60))) { if (fwd) -it / 6 else it / 6 } +
                        fadeOut(androidx.compose.animation.core.tween(motion.scaledMs(130, 50)))
                )
            },
            label = "review_mode_switch",
            modifier = Modifier.weight(1f)
        ) { activeMode ->
            val reviewScroll = rememberScrollState()
            OpticalScrollViewport(
                modifier = Modifier.fillMaxSize(),
                topStrength = reviewScroll.topEdgeStrength(),
                bottomStrength = reviewScroll.bottomEdgeStrength(),
                bottomFadeDp = 32.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(reviewScroll)
                        .padding(top = 4.dp, bottom = bottomPadding)
                ) {
                when (activeMode) {
                    0 -> DayJournalView(
                        date = selectedDate,
                        content = draftContent,
                        mood = draftMood,
                        focusMinutes = focusByDay[selectedKey] ?: 0,
                        onContentChange = { draftContent = it },
                        onMoodChange = { draftMood = it },
                        onPrev = {
                            persistCurrent()
                            selectedDate = selectedDate.minusDays(1)
                        },
                        onNext = {
                            persistCurrent()
                            selectedDate = selectedDate.plusDays(1)
                        }
                    )

                    1 -> WeekCalendarView(
                        anchorDate = selectedDate,
                        reviewMap = reviewMap,
                        focusByDay = focusByDay,
                        onSelectDay = { d ->
                            selectedDate = d
                            modeIndex = 0
                        },
                        onShiftWeek = { delta ->
                            selectedDate = selectedDate.plusWeeks(delta.toLong())
                        }
                    )

                    2 -> MonthCalendarView(
                        visibleMonth = visibleMonth,
                        selectedDate = selectedDate,
                        activities = activities,
                        reviewMap = reviewMap,
                        focusByDay = focusByDay,
                        onShiftMonth = { delta -> visibleMonth = visibleMonth.plusMonths(delta.toLong()) },
                        onSelectDay = { d -> selectedDate = d },
                        onOpenDayEditor = { d ->
                            selectedDate = d
                            modeIndex = 0
                        }
                    )

                    else -> YearCalendarHeatmapView(
                        year = visibleYear,
                        activities = activities,
                        onShiftYear = { delta -> visibleYear += delta },
                        onSelectMonth = { m ->
                            visibleMonth = LocalDate.of(visibleYear, m, 1)
                            modeIndex = 2
                        }
                    )
                }
                }
            }
        }
    }
}

@Composable
private fun DayJournalView(
    date: LocalDate,
    content: String,
    mood: Int,
    focusMinutes: Int,
    onContentChange: (String) -> Unit,
    onMoodChange: (Int) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val isToday = date == LocalDate.now()
    val moods = listOf(1 to "Low", 2 to "Steady", 3 to "Focused", 4 to "Peak")

    GlassCard(cornerRadius = 24.dp, strong = true, padding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous day", size = 34.dp, onClick = onPrev)
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = date.format(DateTimeFormatter.ofPattern("d MMMM yyyy")),
                    color = palette.textPrimary,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = (if (isToday) "Today · " else "") +
                        date.dayOfWeek.getDisplayName(JavaTextStyle.FULL, Locale.getDefault()) +
                        if (focusMinutes > 0) " · ${focusMinutes}m" else "",
                    color = palette.textTertiary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            GlassIconButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next day", size = 34.dp, onClick = onNext)
        }

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            moods.forEach { (id, label) ->
                val active = mood == id
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) palette.accent else palette.surfaceGlassSubtle)
                        .border(1.dp, if (active) palette.accent else palette.borderSubtle, RoundedCornerShape(12.dp))
                        .clickable { onMoodChange(if (active) 0 else id) }
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (active) palette.onAccent else palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(14.dp))

    GlassCard(
        cornerRadius = 26.dp,
        padding = PaddingValues(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 280.dp, max = 420.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 240.dp)
        ) {
            if (content.isEmpty()) {
                Text(
                    text = "What went well today?\nWhat needs focus tomorrow?\n\nStart writing — everything saves automatically.",
                    color = palette.textTertiary.copy(alpha = 0.72f),
                    fontSize = 15.sp,
                    lineHeight = 23.sp
                )
            }
            BasicTextField(
                value = content,
                onValueChange = onContentChange,
                textStyle = TextStyle(
                    color = palette.textPrimary,
                    fontSize = 15.5.sp,
                    lineHeight = 24.sp
                ),
                cursorBrush = SolidColor(palette.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp)
            )
        }
    }
}

@Composable
private fun WeekCalendarView(
    anchorDate: LocalDate,
    reviewMap: Map<String, DailyReviewEntry>,
    focusByDay: Map<String, Int>,
    onSelectDay: (LocalDate) -> Unit,
    onShiftWeek: (Int) -> Unit
) {
    val palette = LocalGlassPalette.current
    val weekStart = anchorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val weekEnd = weekStart.plusDays(6)
    val days = (0L..6L).map { weekStart.plusDays(it) }
    val today = LocalDate.now()

    GlassCard(cornerRadius = 24.dp, strong = true, padding = PaddingValues(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Prev week", size = 34.dp, onClick = { onShiftWeek(-1) })
            Text(
                text = "${weekStart.format(DateTimeFormatter.ofPattern("d MMM"))} – ${weekEnd.format(DateTimeFormatter.ofPattern("d MMM yyyy"))}",
                color = palette.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp)
            )
            GlassIconButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next week", size = 34.dp, onClick = { onShiftWeek(1) })
        }
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            days.forEach { d ->
                val key = d.toString()
                val hasEntry = reviewMap[key]?.content?.isNotBlank() == true || (focusByDay[key] ?: 0) > 0
                val isToday = d == today
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isToday) palette.accentSoft else Color.Transparent)
                        .clickable { onSelectDay(d) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = d.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, Locale.getDefault()).take(1),
                        color = palette.textTertiary,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = d.dayOfMonth.toString(),
                        color = if (isToday) palette.accent else palette.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (hasEntry) palette.accent else Color.Transparent)
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    days.forEach { d ->
        val key = d.toString()
        val entry = reviewMap[key]
        val mins = focusByDay[key] ?: 0
        GlassCard(
            cornerRadius = 18.dp,
            padding = PaddingValues(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            onClick = { onSelectDay(d) }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = d.format(DateTimeFormatter.ofPattern("EEE, d MMM")),
                    color = if (d == today) palette.accent else palette.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (mins > 0) {
                    Text(
                        text = "${mins}m",
                        color = palette.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = entry?.content?.takeIf { it.isNotBlank() } ?: "No note yet — tap to write",
                color = if (entry?.content?.isNotBlank() == true) palette.textSecondary else palette.textTertiary,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MonthCalendarView(
    visibleMonth: LocalDate,
    selectedDate: LocalDate,
    activities: List<com.horizon.study.core.DayActivity>,
    reviewMap: Map<String, DailyReviewEntry>,
    focusByDay: Map<String, Int>,
    onShiftMonth: (Int) -> Unit,
    onSelectDay: (LocalDate) -> Unit,
    onOpenDayEditor: (LocalDate) -> Unit
) {
    val palette = LocalGlassPalette.current
    val grid = remember(visibleMonth, activities) {
        HorizonCore.buildMonthGrid(visibleMonth.year, visibleMonth.monthValue, activities)
    }
    val todayKey = LocalDate.now().toString()
    val selectedKey = selectedDate.toString()

    GlassCard(cornerRadius = 24.dp, strong = true, padding = PaddingValues(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Prev month", size = 34.dp, onClick = { onShiftMonth(-1) })
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = visibleMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                    color = palette.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${grid.reviewCount} reviews · ${grid.totalFocusMinutes}m focus",
                    color = palette.textTertiary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            GlassIconButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next month", size = 34.dp, onClick = { onShiftMonth(1) })
        }

        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { wd ->
                Text(
                    text = wd,
                    color = palette.textTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        grid.cells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { cell ->
                    val isSelected = cell.dateKey == selectedKey
                    val isToday = cell.dateKey == todayKey
                    val cellBg = when {
                        isSelected -> palette.accent
                        cell.heatLevel > 0 -> palette.accent.copy(alpha = 0.12f * cell.heatLevel)
                        isToday -> palette.surfaceGlassSubtle
                        else -> Color.Transparent
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(vertical = 2.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(cellBg)
                            .border(
                                width = if (isToday && !isSelected) 1.dp else 0.dp,
                                color = if (isToday && !isSelected) palette.accent else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                runCatching { LocalDate.parse(cell.dateKey) }.getOrNull()?.let(onSelectDay)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = cell.dayOfMonth.toString(),
                                color = when {
                                    isSelected -> palette.onAccent
                                    !cell.inCurrentMonth -> palette.textTertiary.copy(alpha = 0.45f)
                                    else -> palette.textPrimary
                                },
                                fontSize = 13.sp,
                                fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            if (cell.hasReview) {
                                Box(
                                    Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) palette.onAccent else palette.accent)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    val preview = reviewMap[selectedKey]
    val mins = focusByDay[selectedKey] ?: 0
    GlassCard(
        cornerRadius = 20.dp,
        padding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth(),
        onClick = { onOpenDayEditor(selectedDate) }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = selectedDate.format(DateTimeFormatter.ofPattern("d MMM yyyy")),
                color = palette.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (mins > 0) "${mins}m focus · Open" else "Open",
                color = palette.accent,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = preview?.content?.takeIf { it.isNotBlank() } ?: "Tap to write a review for this date.",
            color = palette.textSecondary,
            fontSize = 13.5.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun YearCalendarHeatmapView(
    year: Int,
    activities: List<com.horizon.study.core.DayActivity>,
    onShiftYear: (Int) -> Unit,
    onSelectMonth: (Int) -> Unit
) {
    val palette = LocalGlassPalette.current
    val items = remember(year, activities) { HorizonCore.buildYearHeatmap(year, activities) }

    GlassCard(cornerRadius = 24.dp, strong = true, padding = PaddingValues(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Prev year", size = 34.dp, onClick = { onShiftYear(-1) })
            Text(
                text = year.toString(),
                color = palette.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.weight(1f)
            )
            GlassIconButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next year", size = 34.dp, onClick = { onShiftYear(1) })
        }

        Spacer(Modifier.height(16.dp))
        items.chunked(3).forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { m ->
                    val monthName = Month.of(m.month).getDisplayName(JavaTextStyle.SHORT, Locale.getDefault())
                    val bg = if (m.heatLevel > 0) {
                        palette.accent.copy(alpha = 0.12f * m.heatLevel)
                    } else palette.surfaceGlassSubtle
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(bg)
                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(16.dp))
                            .clickable { onSelectMonth(m.month) }
                            .padding(12.dp)
                    ) {
                        Text(
                            text = monthName,
                            color = palette.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${m.reviewCount} logs",
                            color = palette.textSecondary,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${m.totalFocusMinutes}m",
                            color = if (m.totalFocusMinutes > 0) palette.accent else palette.textTertiary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                repeat((3 - row.size).coerceAtLeast(0)) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
