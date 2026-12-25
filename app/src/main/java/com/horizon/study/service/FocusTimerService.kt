package com.horizon.study.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.horizon.study.HorizonApp
import com.horizon.study.MainActivity
import com.horizon.study.R
import com.horizon.study.core.HorizonCore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class FocusTimerService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_SYNC
        if (action == ACTION_STOP) {
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        val app = (application as? HorizonApp) ?: run {
            stopSelf()
            return START_NOT_STICKY
        }
        val repo = app.repository
        val snap = runCatching { repo.prefs.loadTimerSnapshot() }.getOrNull()
        val notif = buildOngoingNotification(
            phase = snap?.phase ?: HorizonCore.PHASE_FOCUS,
            mode = snap?.mode ?: HorizonCore.MODE_STANDARD,
            displayMs = if (snap != null) {
                computeDisplayMs(snap.mode, snap.isRunning, snap.targetDurationMs, snap.accumulatedMs, snap.startedAtMs)
            } else 0L
        )
        // Always satisfy startForeground() on Android 8+ if launched via startForegroundService.
        val fgStarted = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIF_ID, notif)
            }
        }.isSuccess
        if (!fgStarted || snap == null || !snap.isRunning) {
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        tickJob?.cancel()
        tickJob = serviceScope.launch {
            val nm = getSystemService(NotificationManager::class.java)
            while (isActive) {
                val current = runCatching { repo.prefs.loadTimerSnapshot() }.getOrNull()
                if (current == null || !current.isRunning) {
                    stopForegroundCompat()
                    stopSelf()
                    break
                }
                val readout = HorizonCore.computeTimerReadout(
                    mode = current.mode,
                    isRunning = true,
                    targetDurationMs = current.targetDurationMs,
                    accumulatedMs = current.accumulatedMs,
                    startedAtMs = current.startedAtMs,
                    nowMs = System.currentTimeMillis()
                )
                runCatching {
                    nm?.notify(NOTIF_ID, buildOngoingNotification(current.phase, current.mode, readout.displayMs))
                }

                if (readout.isCompleted && current.mode != HorizonCore.MODE_STOPWATCH) {
                    runCatching {
                        val settings = repo.prefs.loadSettings()
                        val focusMin = if (current.mode == HorizonCore.MODE_CUSTOM) settings.customFocusMin else settings.stdFocusMin
                        val shortMin = if (current.mode == HorizonCore.MODE_CUSTOM) settings.customShortBreakMin else settings.stdShortBreakMin
                        val longMin = if (current.mode == HorizonCore.MODE_CUSTOM) settings.customLongBreakMin else settings.stdLongBreakMin

                        val step = HorizonCore.advanceTimerPhase(
                            mode = current.mode,
                            currentPhase = current.phase,
                            currentCycle = current.cycle,
                            focusMin = focusMin,
                            shortBreakMin = shortMin,
                            longBreakMin = longMin,
                            cyclesBeforeLong = settings.cyclesBeforeLong
                        )
                        if (step.completedFocusSession) {
                            val loggedMin = (current.targetDurationMs.coerceAtLeast(60_000L) / 60_000L).toInt().coerceAtLeast(1)
                            repo.recordFocusSession(current.mode, loggedMin, current.activeLabel)
                        }

                        val autoRun = settings.autoStartBreaks && step.nextPhase != HorizonCore.PHASE_FOCUS
                        val nextSnap = current.copy(
                            phase = step.nextPhase,
                            cycle = step.nextCycle,
                            targetDurationMs = step.durationMs.coerceAtLeast(60_000L),
                            accumulatedMs = 0L,
                            startedAtMs = if (autoRun) System.currentTimeMillis() else 0L,
                            isRunning = autoRun
                        )
                        repo.persistTimer(nextSnap)
                        fireCompletionAlert(settings.enableHaptics, settings.enableSound, current.phase)
                        if (!autoRun) {
                            stopForegroundCompat()
                            stopSelf()
                            return@launch
                        }
                    }.onFailure {
                        stopForegroundCompat()
                        stopSelf()
                        return@launch
                    }
                }
                delay(1_000L)
            }
        }
        return START_STICKY
    }

    private fun computeDisplayMs(
        mode: Int,
        running: Boolean,
        targetMs: Long,
        accumMs: Long,
        startedMs: Long
    ): Long {
        return HorizonCore.computeTimerReadout(
            mode, running, targetMs, accumMs, startedMs, System.currentTimeMillis()
        ).displayMs
    }

    private fun buildOngoingNotification(phase: Int, mode: Int, displayMs: Long): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, 3)
        }
        val pi = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val phaseLabel = when {
            mode == HorizonCore.MODE_STOPWATCH -> "Stopwatch"
            phase == HorizonCore.PHASE_SHORT_BREAK -> "Short Break"
            phase == HorizonCore.PHASE_LONG_BREAK -> "Long Break"
            else -> "Focus Session"
        }

        val totalSec = (displayMs / 1_000L).coerceAtLeast(0L)
        val hh = totalSec / 3600
        val mm = (totalSec % 3600) / 60
        val ss = totalSec % 60
        val formatted = if (hh > 0) String.format(java.util.Locale.US, "%d:%02d:%02d", hh, mm, ss)
        else String.format(java.util.Locale.US, "%02d:%02d", mm, ss)

        return NotificationCompat.Builder(this, HorizonApp.CHANNEL_FOCUS)
            .setSmallIcon(R.drawable.ic_notif_horizon)
            .setContentTitle(phaseLabel)
            .setContentText(formatted)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(pi)
            .build()
    }

    private fun fireCompletionAlert(haptics: Boolean, sound: Boolean, finishedPhase: Int) {
        if (haptics) {
            runCatching {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    getSystemService(VibratorManager::class.java)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                vibrator?.vibrate(VibrationEffect.createOneShot(220, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
        if (sound) {
            runCatching {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                RingtoneManager.getRingtone(this, uri)?.play()
            }
        }
        val title = if (finishedPhase == HorizonCore.PHASE_FOCUS) "Focus complete" else "Break finished"
        val body = if (finishedPhase == HorizonCore.PHASE_FOCUS) "Session saved to your daily stats." else "Ready for your next cycle."
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_TAB, 3)
        }
        runCatching {
            val pi = PendingIntent.getActivity(
                this, 10, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val nm = getSystemService(NotificationManager::class.java)
            nm?.notify(
                ALERT_NOTIF_ID,
                NotificationCompat.Builder(this, HorizonApp.CHANNEL_ALERTS)
                    .setSmallIcon(R.drawable.ic_notif_horizon)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setAutoCancel(true)
                    .setContentIntent(pi)
                    .build()
            )
        }
    }

    private fun stopForegroundCompat() {
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
    }

    override fun onDestroy() {
        tickJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_SYNC = "com.horizon.study.TIMER_SYNC"
        const val ACTION_STOP = "com.horizon.study.TIMER_STOP"
        const val EXTRA_OPEN_TAB = "open_tab"
        private const val NOTIF_ID = 4101
        private const val ALERT_NOTIF_ID = 4102

        fun sync(context: Context) {
            runCatching {
                val snap = (context.applicationContext as? HorizonApp)?.repository?.prefs?.loadTimerSnapshot()
                if (snap != null && !snap.isRunning) return
                val intent = Intent(context, FocusTimerService::class.java).setAction(ACTION_SYNC)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                val intent = Intent(context, FocusTimerService::class.java).setAction(ACTION_STOP)
                context.stopService(intent)
            }
        }
    }
}
