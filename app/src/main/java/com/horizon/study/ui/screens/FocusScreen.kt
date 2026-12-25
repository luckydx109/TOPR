package com.horizon.study.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.horizon.study.core.HorizonCore
import com.horizon.study.data.AppSettings
import com.horizon.study.data.FocusSessionRecord
import com.horizon.study.data.HorizonRepository
import com.horizon.study.data.TimerSnapshot
import com.horizon.study.service.FocusTimerService
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import com.horizon.study.ui.components.Glass3DIconBadge
import com.horizon.study.ui.components.GlassCard
import com.horizon.study.ui.components.GlassIconButton
import com.horizon.study.ui.components.GlassPillButton
import com.horizon.study.ui.components.GlassSegmentedControl
import com.horizon.study.ui.components.OpticalScrollViewport
import com.horizon.study.ui.components.OrbitHaloRing
import com.horizon.study.ui.components.RollingDigitText
import com.horizon.study.ui.components.bottomEdgeStrength
import com.horizon.study.ui.components.drawOpticalGlassBevel
import com.horizon.study.ui.components.drawOuterOnlyShadow
import com.horizon.study.ui.components.drawShapeOuterGlow
import com.horizon.study.ui.components.liquidTouchRipple
import com.horizon.study.ui.components.shapeSafeInset
import com.horizon.study.ui.components.staggeredEntrance
import com.horizon.study.ui.components.topEdgeStrength
import com.horizon.study.ui.components.wateryPress
import com.horizon.study.ui.theme.HorizonMotion
import com.horizon.study.ui.theme.LocalFx
import com.horizon.study.ui.theme.LocalGlassPalette
import com.horizon.study.ui.theme.bestOnColor
import com.horizon.study.ui.theme.ensureReadable
import com.horizon.study.widget.FocusWidgetProvider
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.util.Locale

@Composable
fun FocusScreen(
    timer: TimerSnapshot,
    settings: AppSettings,
    sessions: List<FocusSessionRecord>,
    streakDays: Int,
    repository: HorizonRepository,
    bottomPadding: Dp,
    requestedMode: Int = -1,
    onRequestedModeConsumed: () -> Unit = {}
) {
    val palette = LocalGlassPalette.current
    val context = LocalContext.current

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val laps = remember { mutableStateListOf<Long>() }

    // Keep screen awake cleanly while actively focusing when preference is enabled
    DisposableEffect(timer.isRunning, settings.keepScreenOn) {
        val window = (context as? Activity)?.window
        if (timer.isRunning && settings.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(timer.isRunning) {
        while (timer.isRunning) {
            nowMs = System.currentTimeMillis()
            delay(100L)
        }
        nowMs = System.currentTimeMillis()
    }

    val readout = HorizonCore.computeTimerReadout(
        mode = timer.mode,
        isRunning = timer.isRunning,
        targetDurationMs = timer.targetDurationMs,
        accumulatedMs = timer.accumulatedMs,
        startedAtMs = timer.startedAtMs,
        nowMs = nowMs
    )

    val todayKey = remember { LocalDate.now().toString() }
    val todayMinutes = remember(sessions, todayKey) {
        sessions.filter { it.dateKey == todayKey }.sumOf { it.durationMinutes }
    }
    val todaySessionsCount = remember(sessions, todayKey) {
        sessions.count { it.dateKey == todayKey }
    }

    fun focusMinFor(mode: Int): Int =
        if (mode == HorizonCore.MODE_CUSTOM) settings.customFocusMin else settings.stdFocusMin

    fun switchMode(newMode: Int) {
        FocusTimerService.stop(context)
        laps.clear()
        val dur = if (newMode == HorizonCore.MODE_STOPWATCH) 0L
        else focusMinFor(newMode) * 60_000L
        repository.persistTimer(
            TimerSnapshot(
                mode = newMode,
                phase = if (newMode == HorizonCore.MODE_STOPWATCH) HorizonCore.PHASE_STOPWATCH else HorizonCore.PHASE_FOCUS,
                cycle = 1,
                isRunning = false,
                targetDurationMs = dur,
                accumulatedMs = 0L,
                startedAtMs = 0L,
                activeLabel = when (newMode) {
                    HorizonCore.MODE_INFINITE -> "Infinite Flow"
                    HorizonCore.MODE_CUSTOM -> "Custom Focus"
                    HorizonCore.MODE_STOPWATCH -> "Open Study"
                    else -> "Deep Focus"
                },
                completedSessionsToday = todaySessionsCount
            )
        )
    }

    LaunchedEffect(requestedMode) {
        if (requestedMode in 0..3) {
            if (!timer.isRunning && timer.mode != requestedMode) {
                switchMode(requestedMode)
            } else if (timer.mode != requestedMode && requestedMode == HorizonCore.MODE_CUSTOM) {
                switchMode(requestedMode)
            }
            onRequestedModeConsumed()
        }
    }

    fun toggleStartPause() {
        val t = System.currentTimeMillis()
        if (timer.isRunning) {
            val elapsed = timer.accumulatedMs + (t - timer.startedAtMs).coerceAtLeast(0L)
            repository.persistTimer(timer.copy(isRunning = false, accumulatedMs = elapsed, startedAtMs = 0L))
            FocusTimerService.stop(context)
        } else {
            val safeTarget = if (timer.mode != HorizonCore.MODE_STOPWATCH && timer.targetDurationMs <= 0L) {
                focusMinFor(timer.mode).coerceAtLeast(1) * 60_000L
            } else timer.targetDurationMs
            repository.persistTimer(timer.copy(isRunning = true, targetDurationMs = safeTarget, startedAtMs = t))
            FocusTimerService.sync(context)
        }
        nowMs = t
    }

    fun resetTimer() {
        FocusTimerService.stop(context)
        val loggedStopwatchMin = if (timer.mode == HorizonCore.MODE_STOPWATCH) {
            (readout.displayMs / 60_000L).toInt()
        } else 0
        if (loggedStopwatchMin >= 1) {
            repository.recordFocusSession(HorizonCore.MODE_STOPWATCH, loggedStopwatchMin, "Stopwatch Study")
        }
        laps.clear()
        val dur = if (timer.mode == HorizonCore.MODE_STOPWATCH) 0L
        else focusMinFor(timer.mode) * 60_000L
        repository.persistTimer(
            timer.copy(
                phase = if (timer.mode == HorizonCore.MODE_STOPWATCH) HorizonCore.PHASE_STOPWATCH else HorizonCore.PHASE_FOCUS,
                cycle = 1,
                isRunning = false,
                targetDurationMs = dur,
                accumulatedMs = 0L,
                startedAtMs = 0L
            )
        )
    }

    fun skipPhase() {
        if (timer.mode == HorizonCore.MODE_STOPWATCH) {
            laps.add(0, readout.displayMs)
            return
        }
        FocusTimerService.stop(context)
        val sMin = if (timer.mode == HorizonCore.MODE_CUSTOM) settings.customShortBreakMin else settings.stdShortBreakMin
        val lMin = if (timer.mode == HorizonCore.MODE_CUSTOM) settings.customLongBreakMin else settings.stdLongBreakMin
        val step = HorizonCore.advanceTimerPhase(
            mode = timer.mode,
            currentPhase = timer.phase,
            currentCycle = timer.cycle,
            focusMin = focusMinFor(timer.mode),
            shortBreakMin = sMin,
            longBreakMin = lMin,
            cyclesBeforeLong = settings.cyclesBeforeLong
        )
        repository.persistTimer(
            timer.copy(
                phase = step.nextPhase,
                cycle = step.nextCycle,
                isRunning = false,
                targetDurationMs = step.durationMs,
                accumulatedMs = 0L,
                startedAtMs = 0L
            )
        )
    }

    val phaseText = when {
        timer.mode == HorizonCore.MODE_STOPWATCH -> "STOPWATCH"
        timer.phase == HorizonCore.PHASE_SHORT_BREAK -> "SHORT BREAK"
        timer.phase == HorizonCore.PHASE_LONG_BREAK -> "LONG BREAK"
        timer.mode == HorizonCore.MODE_INFINITE -> "INFINITE · ${timer.cycle}"
        else -> "FOCUS · ${timer.cycle}"
    }

    val formattedTime = formatTimerMs(readout.displayMs, showHoursIfZero = false)

    val ringColor = when {
        timer.phase == HorizonCore.PHASE_SHORT_BREAK -> palette.success
        timer.phase == HorizonCore.PHASE_LONG_BREAK -> Color(0xFF5E5CE6)
        else -> palette.accent
    }
    val ringTextColor = ensureReadable(ringColor, palette.bgMid, 3.8f)

    val scrollState = rememberScrollState()
    Column(modifier = Modifier.fillMaxSize()) {
        // Pinned symmetrical header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Glass3DIconBadge(
                icon = Icons.Rounded.Timer,
                size = 38.dp,
                cornerRadius = 12.dp,
                emphasized = true
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Focus",
                    color = palette.textPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = phaseText.lowercase().replaceFirstChar { it.uppercase() },
                    color = palette.textTertiary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            GlassIconButton(
                icon = Icons.Rounded.Widgets,
                contentDescription = "Pin Focus Widget",
                size = 38.dp,
                onClick = {
                    if (!FocusWidgetProvider.requestPinWidget(context)) {
                        android.widget.Toast.makeText(
                            context,
                            "Long-press home screen → Widgets → TOPR Focus Timer",
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )
        }

        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
            GlassSegmentedControl(
                options = listOf("Standard", "Infinite", "Custom", "Watch"),
                selectedIndex = timer.mode.coerceIn(0, 3),
                onSelect = { switchMode(it) }
            )
        }

        Spacer(Modifier.height(10.dp))

        OpticalScrollViewport(
            modifier = Modifier.weight(1f),
            topStrength = scrollState.topEdgeStrength(),
            bottomStrength = scrollState.bottomEdgeStrength(),
            bottomFadeDp = 84.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp, bottom = bottomPadding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
        // Main Liquid Glass Dial with Orbit Halo & Rolling Clock Digits
        val controlStyle = LocalFx.current.controlStyle
        val playSafeInset = shapeSafeInset(controlStyle, scale = 0.55f)
        GlassCard(
            cornerRadius = 34.dp,
            strong = true,
            sheenSweep = timer.isRunning,
            padding = PaddingValues(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .staggeredEntrance(0, "focus_dial")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val dialSize = minOf(248.dp, maxWidth)
                    val timeFontSp = when {
                        formattedTime.length > 5 && dialSize < 220.dp -> 32.sp
                        formattedTime.length > 5 -> 40.sp
                        dialSize < 220.dp -> 44.sp
                        else -> 54.sp
                    }
                    Box(
                        modifier = Modifier.size(dialSize),
                        contentAlignment = Alignment.Center
                    ) {
                        OrbitHaloRing(isRunning = timer.isRunning, ringColor = ringColor)

                        val trackColor = if (palette.isDark) Color.White.copy(alpha = 0.10f)
                        else Color(0xFF0F172A).copy(alpha = 0.08f)

                        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                            if (size.width <= 4f) return@Canvas
                            val strokePx = 11.dp.toPx()
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                            val sweep = (readout.progressFraction * 360f).coerceIn(0f, 360f)
                            if (sweep > 0.5f) {
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        listOf(ringColor.copy(alpha = 0.55f), ringColor, ringColor.copy(alpha = 0.92f))
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        ) {
                            Text(
                                text = phaseText,
                                color = ringTextColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.4.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            RollingDigitText(
                                text = formattedTime,
                                color = palette.textPrimary,
                                fontSize = timeFontSp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-1.2).sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = when {
                                    timer.isRunning -> "Running"
                                    readout.displayMs == 0L && timer.mode != HorizonCore.MODE_STOPWATCH -> "Done"
                                    timer.accumulatedMs > 0L -> "Paused"
                                    else -> "Ready"
                                },
                                color = palette.textTertiary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Symmetrical 3-button glass control bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = if (timer.mode == HorizonCore.MODE_STOPWATCH) "Save & Reset" else "Reset",
                        size = 52.dp,
                        onClick = { resetTimer() }
                    )

                    val playSize = (74.dp + playSafeInset).coerceIn(74.dp, 82.dp)
                    Box(
                        modifier = Modifier
                            .size(playSize)
                            .wateryPress(
                                scaleDown = 0.88f,
                                onClick = { toggleStartPause() }
                            )
                            .drawBehind {
                                if (size.width <= 1f || size.height <= 1f) return@drawBehind
                                val rPx = size.minDimension / 2f
                                drawShapeOuterGlow(rPx, controlStyle.outerGlow, ringColor)
                                if (palette.iconGlow3d && controlStyle.depth3d > 0.04f) {
                                    drawOuterOnlyShadow(
                                        cornerRadiusPx = rPx,
                                        elevationDp = 4f + controlStyle.depth3d * 8f,
                                        lightAngleDeg = palette.lightAngleDeg,
                                        alphaStrength = if (palette.isDark) 0.95f else 0.48f
                                    )
                                }
                            }
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colorStops = arrayOf(
                                        0f to androidx.compose.ui.graphics.lerp(ringColor, Color.White, 0.16f),
                                        0.52f to ringColor,
                                        1f to androidx.compose.ui.graphics.lerp(ringColor, Color.Black, 0.24f)
                                    )
                                )
                            )
                            .drawBehind {
                                if (size.width <= 1f || size.height <= 1f) return@drawBehind
                                drawOpticalGlassBevel(
                                    cornerRadiusPx = size.minDimension / 2f,
                                    thickness = controlStyle.glassThickness,
                                    innerLight = controlStyle.innerLight,
                                    bend = controlStyle.bend,
                                    magnification = controlStyle.magnification,
                                    lightAngleDeg = palette.lightAngleDeg,
                                    isDark = false,
                                    dispersion = controlStyle.dispersion,
                                    blurHint = controlStyle.blurDp / 36f,
                                    tintMix = controlStyle.tintMix,
                                    accentColor = ringColor
                                )
                            }
                            .liquidTouchRipple(controlStyle.ripple, Color.White)
                            .border(
                                controlStyle.borderWidthDp.coerceIn(0.6f, 3.0f).dp,
                                Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.50f), ringColor.copy(alpha = 0.28f))
                                ),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = timer.isRunning,
                            transitionSpec = {
                                (scaleIn(HorizonMotion.playful(220), initialScale = 0.6f) + fadeIn()) togetherWith
                                    (scaleOut(HorizonMotion.crisp(120), targetScale = 0.6f) + fadeOut())
                            },
                            label = "play_pause_morph"
                        ) { running ->
                            Icon(
                                imageVector = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (running) "Pause" else "Start",
                                tint = bestOnColor(ringColor),
                                modifier = Modifier.size((36.dp - playSafeInset * 0.45f).coerceIn(26.dp, 36.dp))
                            )
                        }
                    }

                    GlassIconButton(
                        icon = if (timer.mode == HorizonCore.MODE_STOPWATCH) Icons.Rounded.Flag else Icons.Rounded.SkipNext,
                        contentDescription = if (timer.mode == HorizonCore.MODE_STOPWATCH) "Lap" else "Next phase",
                        size = 52.dp,
                        onClick = { skipPhase() }
                    )
                }

                if (timer.mode == HorizonCore.MODE_STOPWATCH && readout.displayMs >= 60_000L && !timer.isRunning) {
                    Spacer(Modifier.height(14.dp))
                    GlassPillButton(
                        label = "Save ${(readout.displayMs / 60_000L)}m",
                        primary = true,
                        onClick = { resetTimer() }
                    )
                }
            }
        }

        // Custom Duration Steppers when in Custom mode and idle
        if (timer.mode == HorizonCore.MODE_CUSTOM && !timer.isRunning && timer.accumulatedMs == 0L) {
            Spacer(Modifier.height(12.dp))
            GlassCard(
                cornerRadius = 24.dp,
                padding = PaddingValues(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(1, "custom_intervals")
            ) {
                Text(
                    text = "INTERVALS",
                    color = palette.textTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp
                )
                Spacer(Modifier.height(12.dp))
                DurationStepperRow("Focus", settings.customFocusMin, "m", onChange = { v ->
                    val next = v.coerceIn(1, 240)
                    repository.updateSettings { it.copy(customFocusMin = next) }
                    if (timer.phase == HorizonCore.PHASE_FOCUS) {
                        repository.persistTimer(timer.copy(targetDurationMs = next * 60_000L))
                    }
                })
                Spacer(Modifier.height(10.dp))
                DurationStepperRow("Short Break", settings.customShortBreakMin, "m", onChange = { v ->
                    val next = v.coerceIn(1, 120)
                    repository.updateSettings { it.copy(customShortBreakMin = next) }
                })
                Spacer(Modifier.height(10.dp))
                DurationStepperRow("Long Break", settings.customLongBreakMin, "m", onChange = { v ->
                    val next = v.coerceIn(1, 120)
                    repository.updateSettings { it.copy(customLongBreakMin = next) }
                })
                Spacer(Modifier.height(10.dp))
                DurationStepperRow("Cycles", settings.cyclesBeforeLong, "x", step = 1, onChange = { v ->
                    repository.updateSettings { it.copy(cyclesBeforeLong = v.coerceIn(1, 12)) }
                })
            }
        }

        // Stopwatch Laps
        if (timer.mode == HorizonCore.MODE_STOPWATCH && laps.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "LAPS",
                    color = palette.textTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp
                )
                Spacer(Modifier.height(8.dp))
                laps.take(8).forEachIndexed { idx, lapMs ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Lap ${laps.size - idx}",
                            color = palette.textSecondary,
                            fontSize = 13.5.sp
                        )
                        Text(
                            text = formatTimerMs(lapMs, showHoursIfZero = false),
                            color = palette.textPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Today's symmetrical summary strip
        GlassCard(
            cornerRadius = 24.dp,
            padding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .staggeredEntrance(2, "focus_stats")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniStat(value = "${todayMinutes / 60}h ${todayMinutes % 60}m", label = "Today", modifier = Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(26.dp).background(palette.divider))
                MiniStat(value = todaySessionsCount.toString(), label = "Sessions", modifier = Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(26.dp).background(palette.divider))
                MiniStat(value = "${streakDays}d", label = "Streak", modifier = Modifier.weight(1f))
            }
        }
            }
        }
    }
}

@Composable
private fun DurationStepperRow(
    label: String,
    value: Int,
    unit: String,
    step: Int = 5,
    onChange: (Int) -> Unit
) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = palette.textPrimary,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        GlassIconButton(
            icon = Icons.Rounded.Remove,
            contentDescription = "Decrease $label",
            size = 32.dp,
            onClick = { onChange(value - step) }
        )
        Text(
            text = "$value$unit",
            color = palette.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            style = TextStyle(fontFeatureSettings = "tnum"),
            modifier = Modifier.width(56.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 1
        )
        GlassIconButton(
            icon = Icons.Rounded.Add,
            contentDescription = "Increase $label",
            size = 32.dp,
            onClick = { onChange(value + step) }
        )
    }
}

@Composable
private fun MiniStat(value: String, label: String, modifier: Modifier = Modifier) {
    val palette = LocalGlassPalette.current
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            color = palette.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            color = palette.textTertiary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatTimerMs(ms: Long, showHoursIfZero: Boolean): String {
    val totalSec = (ms / 1_000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0 || showHoursIfZero) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}
