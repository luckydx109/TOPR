package com.horizon.study.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.horizon.study.service.DailyReviewReminderReceiver

class WidgetBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                CountdownWidgetProvider.refreshAll(context)
                TasksWidgetProvider.refreshAll(context)
                FocusWidgetProvider.refreshAll(context)
                DailyReviewReminderReceiver.scheduleNext(context)
            }
        }
    }
}
