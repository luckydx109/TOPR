package com.horizon.study

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.horizon.study.data.HorizonRepository
import com.horizon.study.service.DailyReviewReminderReceiver

class HorizonApp : Application() {
    lateinit var repository: HorizonRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = HorizonRepository(this)
        createNotificationChannels()
        // A reminder scheduling failure must not stop the app from opening.
        runCatching { DailyReviewReminderReceiver.scheduleNext(this) }
            .onFailure { android.util.Log.e("TOPR", "Reminder scheduling failed", it) }
    }

    private fun createNotificationChannels() {
        runCatching {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val focusChannel = NotificationChannel(
                CHANNEL_FOCUS,
                getString(R.string.notification_channel_focus),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_focus_desc)
                setShowBadge(false)
            }
            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS,
                getString(R.string.notification_channel_alerts),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.notification_channel_alerts_desc)
            }
            val reviewChannel = NotificationChannel(
                CHANNEL_REVIEW,
                getString(R.string.notification_channel_review),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.notification_channel_review_desc)
            }
            nm.createNotificationChannel(focusChannel)
            nm.createNotificationChannel(alertsChannel)
            nm.createNotificationChannel(reviewChannel)
        }.onFailure { android.util.Log.e("TOPR", "Notification channel creation failed", it) }
    }

    companion object {
        const val CHANNEL_FOCUS = "horizon_focus_timer"
        const val CHANNEL_ALERTS = "horizon_focus_alerts"
        const val CHANNEL_REVIEW = "topr_daily_review"
    }
}
