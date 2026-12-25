package com.horizon.study.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.horizon.study.HorizonApp
import com.horizon.study.MainActivity
import com.horizon.study.R
import com.horizon.study.data.HorizonDatabase
import com.horizon.study.data.PreferencesStore
import com.horizon.study.data.ThemeMode
import com.horizon.study.service.FocusTimerService

/**
 * Interactive emerald liquid-glass widget letting users switch directly between
 * Tasks, To-Do, and Quick Notes tabs AND tick/complete items right from the home screen!
 */
class TasksWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        updateWidgets(context, mgr, ids)
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        val prefs = PreferencesStore(context)
        ids.forEach { prefs.clearWidget(it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        runCatching {
            val prefs = PreferencesStore(context)
            when (intent.action) {
                ACTION_SWITCH_TAB -> {
                    val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                    val tab = intent.getIntExtra(EXTRA_TAB, 0)
                    if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                        prefs.setTasksWidgetTab(widgetId, tab)
                        updateWidgets(context, AppWidgetManager.getInstance(context), intArrayOf(widgetId))
                    }
                }

                ACTION_TOGGLE_TASK -> {
                    val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
                    val pending = goAsync()
                    Thread {
                        try {
                            runCatching {
                                HorizonDatabase(context).use { it.toggleTaskCompleted(taskId) }
                                (context.applicationContext as? HorizonApp)?.repository?.reloadAll(triggerMirror = true)
                            }
                            refreshAll(context)
                        } finally {
                            runCatching { pending.finish() }
                        }
                    }.start()
                }

                ACTION_REFRESH_ALL -> refreshAll(context)
            }
        }
    }

    companion object {
        const val ACTION_SWITCH_TAB = "com.horizon.study.ACTION_TASKS_WIDGET_TAB"
        const val ACTION_TOGGLE_TASK = "com.horizon.study.ACTION_TASKS_WIDGET_TOGGLE"
        const val ACTION_REFRESH_ALL = "com.horizon.study.ACTION_TASKS_WIDGET_REFRESH"
        const val EXTRA_TAB = "extra_tab"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_OPEN_TASKS_SEGMENT = "open_tasks_segment"

        private val ROW_IDS = intArrayOf(
            R.id.tw_row_0, R.id.tw_row_1, R.id.tw_row_2,
            R.id.tw_row_3, R.id.tw_row_4, R.id.tw_row_5
        )
        private val CHK_IDS = intArrayOf(
            R.id.tw_chk_0, R.id.tw_chk_1, R.id.tw_chk_2,
            R.id.tw_chk_3, R.id.tw_chk_4, R.id.tw_chk_5
        )
        private val TXT_IDS = intArrayOf(
            R.id.tw_txt_0, R.id.tw_txt_1, R.id.tw_txt_2,
            R.id.tw_txt_3, R.id.tw_txt_4, R.id.tw_txt_5
        )
        private val NOTE_IDS = intArrayOf(R.id.tw_note_0, R.id.tw_note_1, R.id.tw_note_2)
        private val NOTE_TITLE_IDS = intArrayOf(R.id.tw_ntitle_0, R.id.tw_ntitle_1, R.id.tw_ntitle_2)
        private val NOTE_BODY_IDS = intArrayOf(R.id.tw_nbody_0, R.id.tw_nbody_1, R.id.tw_nbody_2)

        fun refreshAll(context: Context) {
            runCatching {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, TasksWidgetProvider::class.java))
                if (ids.isNotEmpty()) updateWidgets(context, mgr, ids)
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            val mgr = AppWidgetManager.getInstance(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && mgr.isRequestPinAppWidgetSupported) {
                return mgr.requestPinAppWidget(ComponentName(context, TasksWidgetProvider::class.java), null, null)
            }
            return false
        }

        private fun isDark(context: Context, mode: ThemeMode): Boolean = when (mode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> {
                val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                night == Configuration.UI_MODE_NIGHT_YES
            }
        }

        fun updateWidgets(context: Context, mgr: AppWidgetManager, ids: IntArray) {
            val prefs = PreferencesStore(context)
            val pair = runCatching {
                HorizonDatabase(context).use { db ->
                    db.getAllTasks() to db.getAllQuickNotes()
                }
            }.getOrDefault(emptyList<com.horizon.study.data.TaskItem>() to emptyList())
            val allTasks = pair.first
            val allNotes = pair.second
            val dark = resolveWidgetDark(context, prefs.loadSettings().widgetThemeMode)

            val bgRes = if (dark) R.drawable.widget_bg_dark else R.drawable.widget_bg_light
            val idleTabRes = if (dark) R.drawable.widget_tab_idle_dark else R.drawable.widget_tab_idle_light
            val textPrimary = if (dark) 0xFFFFFFFF.toInt() else 0xFF04251B.toInt()
            val textMuted = if (dark) 0x99B7EED6.toInt() else 0x993B6B5B.toInt()
            val idleText = if (dark) 0xCCFFFFFF.toInt() else 0xCC053023.toInt()
            val checkOffRes = if (dark) R.drawable.ic_widget_check_off_dark else R.drawable.ic_widget_check_off_light

            for (widgetId in ids) {
                runCatching {
                    val activeTab = prefs.getTasksWidgetTab(widgetId) // 0=Tasks, 1=To-Do, 2=Notes
                    val views = RemoteViews(context.packageName, R.layout.widget_tasks_notes)
                    views.setInt(R.id.tw_root, "setBackgroundResource", bgRes)

                    // Configure 3 switchable pill tabs
                    val tabIds = intArrayOf(R.id.tw_tab_tasks, R.id.tw_tab_todo, R.id.tw_tab_notes)
                    tabIds.forEachIndexed { idx, viewId ->
                        val selected = idx == activeTab
                        views.setInt(viewId, "setBackgroundResource", if (selected) R.drawable.widget_tab_active else idleTabRes)
                        views.setTextColor(viewId, if (selected) 0xFFFFFFFF.toInt() else idleText)
                        val switchIntent = Intent(context, TasksWidgetProvider::class.java).apply {
                            action = ACTION_SWITCH_TAB
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                            putExtra(EXTRA_TAB, idx)
                        }
                        val pi = PendingIntent.getBroadcast(
                            context,
                            widgetId * 100 + idx,
                            switchIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(viewId, pi)
                    }

                    // + Button opens TOPR straight onto active tab inside Tasks hub
                    views.setInt(R.id.tw_add_btn, "setBackgroundResource", idleTabRes)
                    views.setTextColor(R.id.tw_add_btn, textPrimary)
                    val openIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(FocusTimerService.EXTRA_OPEN_TAB, 1)
                        putExtra(EXTRA_OPEN_TASKS_SEGMENT, activeTab)
                    }
                    val openPi = PendingIntent.getActivity(
                        context,
                        widgetId * 100 + 9,
                        openIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.tw_add_btn, openPi)

                    views.setTextColor(R.id.tw_empty, textMuted)
                    views.setTextColor(R.id.tw_footer, textMuted)

                    if (activeTab == 2) {
                        // Notes mode
                        views.setViewVisibility(R.id.tw_list_container, View.GONE)
                        if (allNotes.isEmpty()) {
                            views.setViewVisibility(R.id.tw_notes_container, View.GONE)
                            views.setViewVisibility(R.id.tw_empty, View.VISIBLE)
                            views.setTextViewText(R.id.tw_empty, "No daily notes · tap +")
                            views.setTextViewText(R.id.tw_footer, "")
                        } else {
                            views.setViewVisibility(R.id.tw_empty, View.GONE)
                            views.setViewVisibility(R.id.tw_notes_container, View.VISIBLE)
                            for (i in 0..2) {
                                val note = allNotes.getOrNull(i)
                                if (note == null) {
                                    views.setViewVisibility(NOTE_IDS[i], View.GONE)
                                } else {
                                    views.setViewVisibility(NOTE_IDS[i], View.VISIBLE)
                                    views.setInt(NOTE_IDS[i], "setBackgroundResource", idleTabRes)
                                    views.setTextViewText(NOTE_TITLE_IDS[i], note.title.ifBlank { "Note" })
                                    views.setTextViewText(NOTE_BODY_IDS[i], note.content.ifBlank { " " })
                                    views.setTextColor(NOTE_TITLE_IDS[i], textPrimary)
                                    views.setTextColor(NOTE_BODY_IDS[i], textMuted)
                                    views.setOnClickPendingIntent(NOTE_IDS[i], openPi)
                                }
                            }
                            views.setTextViewText(R.id.tw_footer, "${allNotes.size} note${if (allNotes.size == 1) "" else "s"}")
                        }
                    } else {
                        // Tasks (0) or To-Do (1) interactive checkable rows
                        val kind = if (activeTab == 1) "todo" else "task"
                        val items = allTasks.filter { it.kind == kind }
                        val remaining = items.count { !it.isCompleted }
                        views.setViewVisibility(R.id.tw_notes_container, View.GONE)

                        if (items.isEmpty()) {
                            views.setViewVisibility(R.id.tw_list_container, View.GONE)
                            views.setViewVisibility(R.id.tw_empty, View.VISIBLE)
                            views.setTextViewText(
                                R.id.tw_empty,
                                if (activeTab == 1) "Clear to-do list · tap +" else "No tasks yet · tap +"
                            )
                            views.setTextViewText(R.id.tw_footer, "")
                        } else {
                            views.setViewVisibility(R.id.tw_empty, View.GONE)
                            views.setViewVisibility(R.id.tw_list_container, View.VISIBLE)
                            for (i in ROW_IDS.indices) {
                                val item = items.getOrNull(i)
                                if (item == null) {
                                    views.setViewVisibility(ROW_IDS[i], View.GONE)
                                } else {
                                    views.setViewVisibility(ROW_IDS[i], View.VISIBLE)
                                    val displayText: CharSequence = if (item.isCompleted) {
                                        android.text.SpannableString(item.title).apply {
                                            setSpan(
                                                android.text.style.StrikethroughSpan(),
                                                0,
                                                length,
                                                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                                            )
                                        }
                                    } else {
                                        item.title
                                    }
                                    views.setTextViewText(TXT_IDS[i], displayText)
                                    views.setTextColor(TXT_IDS[i], if (item.isCompleted) textMuted else textPrimary)
                                    views.setImageViewResource(
                                        CHK_IDS[i],
                                        if (item.isCompleted) R.drawable.ic_widget_check_on else checkOffRes
                                    )

                                    val toggleIntent = Intent(context, TasksWidgetProvider::class.java).apply {
                                        action = ACTION_TOGGLE_TASK
                                        putExtra(EXTRA_TASK_ID, item.id)
                                    }
                                    val togglePi = PendingIntent.getBroadcast(
                                        context,
                                        widgetId * 100 + 20 + i,
                                        toggleIntent,
                                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                                    )
                                    views.setOnClickPendingIntent(ROW_IDS[i], togglePi)
                                    views.setOnClickPendingIntent(CHK_IDS[i], togglePi)
                                }
                            }
                            val extra = (items.size - ROW_IDS.size).coerceAtLeast(0)
                            views.setTextViewText(
                                R.id.tw_footer,
                                if (extra > 0) "$remaining left · +$extra more" else "$remaining left"
                            )
                        }
                    }

                    views.glassTint(context, R.id.tw_root, mgr, widgetId)
                    mgr.updateAppWidget(widgetId, views)
                }
            }
        }
    }
}
