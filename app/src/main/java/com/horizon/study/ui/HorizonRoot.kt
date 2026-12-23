package com.horizon.study.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.horizon.study.data.HorizonRepository
import com.horizon.study.ui.components.AmbientGlassBackground
import com.horizon.study.ui.components.GlassBottomBar
import com.horizon.study.ui.components.NavTabItem
import com.horizon.study.ui.screens.CountdownScreen
import com.horizon.study.ui.screens.DailyReviewScreen
import com.horizon.study.ui.screens.FocusScreen
import com.horizon.study.ui.screens.ManageScreen
import com.horizon.study.ui.screens.SyllabusScreen
import com.horizon.study.ui.theme.HorizonMotion
import com.horizon.study.ui.theme.HorizonTheme

@Composable
fun HorizonRoot(
    repository: HorizonRepository,
    initialTab: Int = 0
) {
    val state by repository.state.collectAsState()
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    var showDailyReview by remember { mutableStateOf(false) }

    val streak = remember(state.reviews, state.focusSessions) {
        repository.computeStreak(state)
    }

    val navItems = remember {
        listOf(
            NavTabItem("Dates", Icons.Rounded.Schedule),
            NavTabItem("Syllabus", Icons.Rounded.FolderCopy),
            NavTabItem("Focus", Icons.Rounded.Timer),
            NavTabItem("Manage", Icons.Rounded.Tune)
        )
    }

    HorizonTheme(
        themeMode = state.settings.themeMode,
        accentIndex = state.settings.accentIndex,
        blurIntensity = state.settings.blurIntensity
    ) {
        AmbientGlassBackground {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                val listBottomPad = 104.dp

                AnimatedContent(
                    targetState = if (showDailyReview) 99 else selectedTab,
                    transitionSpec = {
                        if (targetState == 99) {
                            (slideInHorizontally(HorizonMotion.silky(280)) { it / 3 } +
                                fadeIn(HorizonMotion.silky(200))) togetherWith
                                fadeOut(HorizonMotion.crisp(160))
                        } else if (initialState == 99) {
                            fadeIn(HorizonMotion.silky(200)) togetherWith
                                (slideOutHorizontally(HorizonMotion.silky(240)) { it / 3 } +
                                    fadeOut(HorizonMotion.crisp(160)))
                        } else {
                            fadeIn(HorizonMotion.silky(220)) togetherWith
                                fadeOut(HorizonMotion.crisp(140))
                        }
                    },
                    label = "root_navigation",
                    modifier = Modifier.fillMaxSize()
                ) { destination ->
                    when (destination) {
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

                        1 -> SyllabusScreen(
                            subjects = state.subjects,
                            repository = repository,
                            bottomPadding = listBottomPad
                        )

                        2 -> FocusScreen(
                            timer = state.timer,
                            settings = state.settings,
                            sessions = state.focusSessions,
                            streakDays = streak.currentStreak,
                            repository = repository,
                            bottomPadding = listBottomPad
                        )

                        else -> ManageScreen(
                            state = state,
                            streakDays = streak.currentStreak,
                            longestStreak = streak.longestStreak,
                            repository = repository,
                            bottomPadding = listBottomPad,
                            onOpenDailyReview = { showDailyReview = true }
                        )
                    }
                }

                if (!showDailyReview) {
                    GlassBottomBar(
                        items = navItems,
                        selectedIndex = selectedTab,
                        onSelect = { selectedTab = it },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                    )
                }
            }
        }
    }
}
