package com.horizon.study.ui

import android.app.Activity
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsPadding
import com.horizon.study.ui.components.opticalSectionBarShapeMask
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.horizon.study.data.HorizonRepository
import com.horizon.study.data.ThemeMode
import com.horizon.study.ui.components.AmbientGlassBackground
import com.horizon.study.ui.components.GlassBottomBar
import com.horizon.study.ui.components.NavTabItem
import com.horizon.study.ui.screens.AppearanceStudioScreen
import com.horizon.study.ui.screens.CountdownScreen
import com.horizon.study.ui.screens.DailyReviewScreen
import com.horizon.study.ui.screens.FocusScreen
import com.horizon.study.ui.screens.ManageScreen
import com.horizon.study.ui.screens.NotesStudioScreen
import com.horizon.study.ui.screens.SyllabusScreen
import com.horizon.study.ui.screens.TasksScreen
import com.horizon.study.ui.theme.HorizonMotion
import com.horizon.study.ui.theme.HorizonTheme

@Composable
fun HorizonRoot(
    repository: HorizonRepository,
    initialTab: Int = 0,
    initialTasksSegment: Int = 0,
    requestedFocusMode: Int = -1,
    onFocusModeRequestConsumed: () -> Unit = {},
    openDailyReviewRequest: Boolean = false,
    onDailyReviewRequestConsumed: () -> Unit = {}
) {
    val state by repository.state.collectAsState()
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    var showDailyReview by remember { mutableStateOf(false) }
    var showAppearanceStudio by remember { mutableStateOf(false) }
    var notesOwnerPair by remember { mutableStateOf<Pair<String, String>?>(null) }

    val systemDark = isSystemInDarkTheme()
    val effectiveDark = when (state.settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !effectiveDark
            controller.isAppearanceLightNavigationBars = !effectiveDark
        }
    }

    LaunchedEffect(openDailyReviewRequest) {
        if (openDailyReviewRequest) {
            notesOwnerPair = null
            showAppearanceStudio = false
            showDailyReview = true
            onDailyReviewRequestConsumed()
        }
    }

    val streak = remember(state.reviews, state.focusSessions) {
        repository.computeStreak(state)
    }

    val navItems = remember {
        listOf(
            NavTabItem("Dates", Icons.Rounded.Schedule),
            NavTabItem("Tasks", Icons.Rounded.CheckCircle),
            NavTabItem("Syllabus", Icons.Rounded.FolderCopy),
            NavTabItem("Focus", Icons.Rounded.Timer),
            NavTabItem("Manage", Icons.Rounded.Tune)
        )
    }

    val destinationId = when {
        notesOwnerPair != null -> 100
        showAppearanceStudio -> 101
        showDailyReview -> 99
        else -> selectedTab
    }

    // Only record sibling backdrop GraphicsLayer when hardware blur/AGSL lens is genuinely active on API 31+
    val needsBarBackdrop = state.settings.barStyle.blurDp > 0.7f ||
        (state.settings.lensEnabled && (state.settings.barStyle.bend > 0.02f || state.settings.barStyle.dispersion > 0.02f || state.settings.barStyle.magnification > 1.015f))
    val needsSelBackdrop = state.settings.selectorStyle.blurDp > 0.7f ||
        (state.settings.lensEnabled && (state.settings.selectorStyle.bend > 0.03f || state.settings.selectorStyle.dispersion > 0.03f || state.settings.selectorStyle.magnification > 1.015f))
    val captureBackdrop = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        destinationId < 99 &&
        (needsBarBackdrop || needsSelBackdrop)
    val backdropLayer = rememberGraphicsLayer()
    var backdropOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    HorizonTheme(settings = state.settings) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Sibling content container recorded cleanly into backdropLayer (ZERO cyclic recursion!)
            val recorderMod = if (captureBackdrop) {
                Modifier
                    .onGloballyPositioned { coords -> backdropOriginInRoot = coords.positionInRoot() }
                    .drawWithContent {
                        backdropLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(backdropLayer)
                    }
            } else Modifier

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(recorderMod)
            ) {
                AmbientGlassBackground {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    ) {
                        val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                        val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
                        val liveBarHeight = com.horizon.study.ui.components.opticalBottomBarHeightDp(
                            barStyle = state.settings.barStyle,
                            selStyle = state.settings.selectorStyle,
                            fontScale = fontScale
                        )
                        val listBottomPad = liveBarHeight + 38.dp + navBarBottom

                        // Preserves BackHandler priority (nested screens register later so theirs win)
                        BackHandler(enabled = destinationId >= 99) {
                            when (destinationId) {
                                100 -> notesOwnerPair = null
                                101 -> showAppearanceStudio = false
                                else -> showDailyReview = false
                            }
                        }
                        val screenStates = rememberSaveableStateHolder()

                        val motionConfig = com.horizon.study.ui.theme.LocalMotionConfig.current
                        AnimatedContent(
                            targetState = destinationId,
                            transitionSpec = {
                                com.horizon.study.ui.components.toprDestinationTransition(
                                    style = state.settings.tabTransitionStyle,
                                    initialId = initialState,
                                    targetId = targetState,
                                    motion = motionConfig
                                )
                            },
                            label = "topr_root_nav",
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (destinationId < 99) {
                                        Modifier.opticalSectionBarShapeMask(
                                            navBarBottomDp = navBarBottom,
                                            cornerScale = state.settings.barStyle.cornerScale,
                                            barHeightDp = liveBarHeight
                                        )
                                    } else Modifier
                                )
                        ) { destination ->
                            screenStates.SaveableStateProvider(destination) {
                                when (destination) {
                                    101 -> AppearanceStudioScreen(
                                        settings = state.settings,
                                        repository = repository,
                                        onClose = { showAppearanceStudio = false }
                                    )

                                    100 -> {
                                        val shown = notesOwnerPair ?: return@SaveableStateProvider
                                        val (ownerId, ownerTitle) = shown
                                        androidx.compose.runtime.key(ownerId) {
                                            val liveAttachments = remember(state.subjects, ownerId) {
                                                state.subjects.flatMap { it.chapters }.flatMap { c ->
                                                    c.topics.flatMap { t ->
                                                        if (t.id == ownerId) t.attachments
                                                        else t.subtopics.firstOrNull { it.id == ownerId }?.attachments.orEmpty()
                                                    }
                                                }
                                            }
                                            NotesStudioScreen(
                                                ownerId = ownerId,
                                                ownerTitle = ownerTitle,
                                                attachments = liveAttachments,
                                                repository = repository,
                                                onClose = { notesOwnerPair = null }
                                            )
                                        }
                                    }

                                    99 -> DailyReviewScreen(
                                        reviews = state.reviews,
                                        focusSessions = state.focusSessions,
                                        repository = repository,
                                        bottomPadding = 28.dp,
                                        onClose = { showDailyReview = false }
                                    )

                                    0 -> CountdownScreen(
                                        countdowns = state.countdowns,
                                        defaultWidgetId = state.settings.defaultWidgetCountdownId,
                                        repository = repository,
                                        bottomPadding = listBottomPad
                                    )

                                    1 -> TasksScreen(
                                        tasks = state.tasks,
                                        quickNotes = state.quickNotes,
                                        initialSegment = initialTasksSegment,
                                        repository = repository,
                                        bottomPadding = listBottomPad
                                    )

                                    2 -> SyllabusScreen(
                                        subjects = state.subjects,
                                        isStorageConnected = !state.settings.storageTreeUri.isNullOrBlank(),
                                        repository = repository,
                                        bottomPadding = listBottomPad,
                                        onOpenNotesStudio = { id, title -> notesOwnerPair = id to title }
                                    )

                                    3 -> FocusScreen(
                                        timer = state.timer,
                                        settings = state.settings,
                                        sessions = state.focusSessions,
                                        streakDays = streak.currentStreak,
                                        repository = repository,
                                        bottomPadding = listBottomPad,
                                        requestedMode = requestedFocusMode,
                                        onRequestedModeConsumed = onFocusModeRequestConsumed
                                    )

                                    else -> ManageScreen(
                                        state = state,
                                        streakDays = streak.currentStreak,
                                        longestStreak = streak.longestStreak,
                                        repository = repository,
                                        bottomPadding = listBottomPad,
                                        onOpenDailyReview = { showDailyReview = true },
                                        onOpenAppearanceStudio = { showAppearanceStudio = true }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating sibling bottom bar sits OUTSIDE backdropLayer -> real refraction with ZERO recursion!
            if (destinationId < 99) {
                GlassBottomBar(
                    items = navItems,
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                    backdropLayer = if (captureBackdrop) backdropLayer else null,
                    backdropOriginInRoot = backdropOriginInRoot,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}
