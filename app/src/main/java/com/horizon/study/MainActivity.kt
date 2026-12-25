package com.horizon.study

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import android.graphics.Color as AndroidColor
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.horizon.study.service.DailyReviewReminderReceiver
import com.horizon.study.service.FocusTimerService
import com.horizon.study.ui.HorizonRoot
import com.horizon.study.widget.FocusWidgetProvider
import com.horizon.study.widget.TasksWidgetProvider

class MainActivity : ComponentActivity() {
    private var requestedTab by mutableIntStateOf(0)
    private var requestedTasksSegment by mutableIntStateOf(0)
    private var requestedFocusMode by mutableIntStateOf(-1)
    private var openReviewSignal by mutableStateOf(false)

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Graceful regardless of decision */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        handleIntent(intent)
        requestNotificationPermissionIfNeeded()

        val repo = (application as HorizonApp).repository
        setContent {
            HorizonRoot(
                repository = repo,
                initialTab = requestedTab,
                initialTasksSegment = requestedTasksSegment,
                requestedFocusMode = requestedFocusMode,
                onFocusModeRequestConsumed = { requestedFocusMode = -1 },
                openDailyReviewRequest = openReviewSignal,
                onDailyReviewRequestConsumed = { openReviewSignal = false }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        runCatching {
            if (intent.getBooleanExtra(DailyReviewReminderReceiver.EXTRA_OPEN_DAILY_REVIEW, false)) {
                openReviewSignal = true
            }
            val tab = intent.getIntExtra(FocusTimerService.EXTRA_OPEN_TAB, -1)
            if (tab in 0..4) requestedTab = tab
            val seg = intent.getIntExtra(TasksWidgetProvider.EXTRA_OPEN_TASKS_SEGMENT, -1)
            if (seg in 0..2) requestedTasksSegment = seg
            val focusMode = intent.getIntExtra(FocusWidgetProvider.EXTRA_OPEN_FOCUS_MODE, -1)
            if (focusMode in 0..3) requestedFocusMode = focusMode
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }
}
