package com.example.timerapp.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.timerapp.data.RepositoryProvider
import com.example.timerapp.data.TimerEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    rescheduleAllNotifications(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private suspend fun rescheduleAllNotifications(context: Context) {
        val repository = RepositoryProvider.getRepository(context.applicationContext as android.app.Application)
        val now = System.currentTimeMillis()

        // Reschedule active timers
        repository.getActiveTimersList().forEach { timer ->
            if (timer.isRunning) {
                timer.lastStartedAt?.let { lastStarted ->
                    val elapsed = maxOf(0L, now - lastStarted)
                    if (timer.timerType == TimerEntity.TimerType.COUNTUP) {
                        val updatedTimer = timer.copy(
                            remainingDuration = timer.remainingDuration + elapsed,
                            lastStartedAt = now,
                            updatedAt = now
                        )
                        repository.updateTimer(updatedTimer)
                    } else {
                        val remaining = maxOf(0L, timer.remainingDuration - elapsed)
                        if (remaining > 0) {
                            val updatedTimer = timer.copy(
                                remainingDuration = remaining,
                                lastStartedAt = now,
                                updatedAt = now
                            )
                            repository.updateTimer(updatedTimer)
                            NotificationManager.scheduleTimerCompletion(context, updatedTimer)
                            NotificationManager.scheduleTimerWarning(context, updatedTimer, 3_600_000)
                            NotificationManager.scheduleTimerWarning(context, updatedTimer, 300_000)
                        } else {
                            val completedTimer = timer.copy(
                                remainingDuration = 0,
                                isRunning = false,
                                completedAt = now,
                                updatedAt = now
                            )
                            repository.updateTimer(completedTimer)
                            NotificationManager.showTimerCompleteNotification(context, completedTimer)
                        }
                    }
                }
            } else if (timer.isPaused) {
                NotificationManager.cancelTimerNotifications(context, timer.id)
            }
        }

        // Reschedule running stopwatches
        repository.getRunningStopwatchesList().forEach { stopwatch ->
            stopwatch.lastStartedAt?.let { lastStarted ->
                val elapsed = maxOf(0L, now - lastStarted)
                val updatedStopwatch = stopwatch.copy(
                    elapsedTime = stopwatch.elapsedTime + elapsed,
                    lastStartedAt = now,
                    updatedAt = now
                )
                repository.updateStopwatch(updatedStopwatch)
            }
        }

        // Reschedule checklist reminders
        repository.getPendingItemsList().forEach { item ->
            val shouldSchedule = (!item.isCompleted && item.dueDate != null && item.dueDate > now)
            if (shouldSchedule) {
                NotificationManager.scheduleChecklistReminders(context, item)
            }
        }
    }
}