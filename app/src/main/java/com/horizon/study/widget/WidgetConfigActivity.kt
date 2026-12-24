package com.horizon.study.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.horizon.study.HorizonApp
import com.horizon.study.core.HorizonCore
import com.horizon.study.data.ThemeMode
import com.horizon.study.ui.components.AmbientGlassBackground
import com.horizon.study.ui.components.GlassCard
import com.horizon.study.ui.components.GlassCheckButton
import com.horizon.study.ui.components.GlassPillButton
import com.horizon.study.ui.components.GlassSegmentedControl
import com.horizon.study.ui.components.OpticalScrollViewport
import com.horizon.study.ui.components.bottomEdgeStrength
import com.horizon.study.ui.components.topEdgeStrength
import com.horizon.study.ui.theme.HorizonAccents
import com.horizon.study.ui.theme.HorizonTheme
import com.horizon.study.ui.theme.LocalGlassPalette

class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        setResult(RESULT_CANCELED)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val repo = (application as HorizonApp).repository
        setContent {
            val state by repo.state.collectAsState()
            HorizonTheme(
                themeMode = state.settings.themeMode,
                accentIndex = state.settings.accentIndex,
                blurIntensity = state.settings.blurIntensity
            ) {
                val palette = LocalGlassPalette.current
                var selectedId by remember(state.countdowns) {
                    mutableStateOf(
                        repo.prefs.getWidgetCountdown(appWidgetId)
                            ?: state.settings.defaultWidgetCountdownId
                            ?: state.countdowns.firstOrNull()?.id
                    )
                }
                var selectedTheme by remember {
                    mutableStateOf(repo.prefs.getWidgetTheme(appWidgetId))
                }

                AmbientGlassBackground {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        Text(
                            text = "Widget Setup",
                            color = palette.textPrimary,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Choose which countdown appears on this widget.",
                            color = palette.textSecondary,
                            fontSize = 14.sp
                        )

                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = "GLASS STYLE",
                            color = palette.textTertiary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        val themeOptions = ThemeMode.entries
                        GlassSegmentedControl(
                            options = listOf("Auto", "Light", "Dark"),
                            selectedIndex = themeOptions.indexOf(selectedTheme).coerceAtLeast(0),
                            onSelect = { selectedTheme = themeOptions[it] }
                        )

                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = "COUNTDOWN",
                            color = palette.textTertiary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(Modifier.height(10.dp))

                        val listState = rememberLazyListState()
                        OpticalScrollViewport(
                            modifier = Modifier.weight(1f),
                            topStrength = listState.topEdgeStrength(),
                            bottomStrength = listState.bottomEdgeStrength(),
                            bottomFadeDp = 32.dp
                        ) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(state.countdowns, key = { it.id }) { item ->
                                    val now = System.currentTimeMillis()
                                    val b = HorizonCore.computeCountdown(item.startEpochMs, item.targetEpochMs, now)
                                    val checked = selectedId == item.id
                                    GlassCard(
                                        cornerRadius = 20.dp,
                                        padding = PaddingValues(16.dp),
                                        strong = checked,
                                        onClick = { selectedId = item.id }
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            GlassCheckButton(
                                                checked = checked,
                                                onToggle = { selectedId = item.id },
                                                accentColor = HorizonAccents.forIndex(item.accentIndex),
                                                checkIcon = Icons.Rounded.Check
                                            )
                                            Spacer(Modifier.width(14.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.title,
                                                    color = palette.textPrimary,
                                                    fontSize = 15.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${b.days} days remaining",
                                                    color = palette.textSecondary,
                                                    fontSize = 13.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            GlassPillButton(
                                label = "Cancel",
                                onClick = { finish() },
                                modifier = Modifier.weight(1f)
                            )
                            GlassPillButton(
                                label = "Apply Widget",
                                primary = true,
                                modifier = Modifier.weight(1.4f),
                                onClick = {
                                    selectedId?.let { repo.prefs.setWidgetCountdown(appWidgetId, it) }
                                    repo.prefs.setWidgetTheme(appWidgetId, selectedTheme)
                                    val mgr = AppWidgetManager.getInstance(this@WidgetConfigActivity)
                                    CountdownWidgetProvider.updateWidgets(
                                        this@WidgetConfigActivity,
                                        mgr,
                                        intArrayOf(appWidgetId)
                                    )
                                    val result = Intent().putExtra(
                                        AppWidgetManager.EXTRA_APPWIDGET_ID,
                                        appWidgetId
                                    )
                                    setResult(RESULT_OK, result)
                                    finish()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
