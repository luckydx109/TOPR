package com.horizon.study

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.horizon.study.service.DailyReviewReminderReceiver
import com.horizon.study.service.FocusTimerService
import com.horizon.study.ui.HorizonRoot

class MainActivity : ComponentActivity() {
    private var requestedTab by mutableIntStateOf(0)
    private var openReviewSignal by mutableStateOf(false)

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Graceful regardless of decision */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        requestNotificationPermissionIfNeeded()

        val repo = (application as HorizonApp).repository
        setContent {
            HorizonRoot(
                repository = repo,
                initialTab = requestedTab,
                openDailyReviewRequest = openReviewSignal,
                onDailyReviewRequestConsumed = { openReviewSignal = false }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(DailyReviewReminderReceiver.EXTRA_OPEN_DAILY_REVIEW, false)) {
            openReviewSignal = true
        }
        val tab = intent.getIntExtra(FocusTimerService.EXTRA_OPEN_TAB, -1)
        if (tab in 0..3) requestedTab = tab
    }

    private fun requestNotificationPermissionIfNeeded() {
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
