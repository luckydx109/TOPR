package com.horizon.study.service

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.horizon.study.HorizonApp
import com.horizon.study.MainActivity
import com.horizon.study.R
import com.horizon.study.data.PreferencesStore
import java.util.Calendar

/**
 * Fires every night at 10:00 PM (or user-configured reminder time)
 * to remind the student to review their day in TOPR.
 */
class DailyReviewReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        runCatching {
            val prefs = PreferencesStore(context)
            if (!prefs.loadSettings().dailyReminderEnabled) return

            showNotification(context)
            scheduleNext(context)
        }
    }

    private fun showNotification(context: Context) {
        runCatching {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_DAILY_REVIEW, true)
            }
            val pi = PendingIntent.getActivity(
                context,
                NOTIF_REQ_CODE,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, HorizonApp.CHANNEL_REVIEW)
                .setSmallIcon(R.drawable.ic_notif_horizon)
                .setContentTitle("Review your day")
                .setContentText("Take a minute to log today's progress and reflection in TOPR.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build()

            context.getSystemService(NotificationManager::class.java)?.notify(NOTIF_ID, notification)
        }
    }

    companion object {
        const val ACTION_DAILY_REVIEW_REMINDER = "com.horizon.study.ACTION_DAILY_REVIEW_REMINDER"
        const val EXTRA_OPEN_DAILY_REVIEW = "open_daily_review"
        private const val ALARM_REQ_CODE = 9201
        private const val NOTIF_REQ_CODE = 9202
        private const val NOTIF_ID = 5101

        fun scheduleNext(context: Context) {
            runCatching {
                val prefs = PreferencesStore(context)
                val settings = prefs.loadSettings()
                val am = context.getSystemService(AlarmManager::class.java) ?: return

                val intent = Intent(context, DailyReviewReminderReceiver::class.java).apply {
                    action = ACTION_DAILY_REVIEW_REMINDER
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    ALARM_REQ_CODE,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                if (!settings.dailyReminderEnabled) {
                    runCatching { am.cancel(pi) }
                    return
                }

                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, settings.dailyReminderHour.coerceIn(0, 23))
                    set(Calendar.MINUTE, settings.dailyReminderMinute.coerceIn(0, 59))
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                }

                val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    am.canScheduleExactAlarms()
                } else true

                if (canExact) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
                }
            }
        }
    }
}
