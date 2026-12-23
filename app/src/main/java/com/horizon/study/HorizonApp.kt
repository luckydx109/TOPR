package com.horizon.study

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.horizon.study.data.HorizonRepository

class HorizonApp : Application() {
    lateinit var repository: HorizonRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = HorizonRepository(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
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
        nm.createNotificationChannel(focusChannel)
        nm.createNotificationChannel(alertsChannel)
    }

    companion object {
        const val CHANNEL_FOCUS = "horizon_focus_timer"
        const val CHANNEL_ALERTS = "horizon_focus_alerts"
    }
}
