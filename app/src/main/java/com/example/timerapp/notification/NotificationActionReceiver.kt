package com.example.timerapp.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.timerapp.data.RepositoryProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val notificationId = intent.getStringExtra("notification_id") ?: return

        when (action) {
            "TIMER_COMPLETE_ACTION" -> {
                // Timer completed - notification tapped
                // App will handle via MainActivity
            }
            "TIMER_SNOOZE" -> {
                // Snooze for 5 minutes
                scheduleSnooze(context, notificationId)
            }
            "CHECKLIST_COMPLETE" -> {
                // Mark checklist item as complete
                markChecklistComplete(context, notificationId)
            }
            "TIMER_COMPLETE", "TIMER_WARNING", "CHECKLIST_CRITICAL", "CHECKLIST_WARNING", "CHECKLIST_REMINDER", "CHECKLIST_DUE" -> {
                // Alarm fired - show notification
                handleAlarmNotification(context, action, notificationId)
            }
        }
    }

    private fun scheduleSnooze(context: Context, timerId: String) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = RepositoryProvider.getRepository(context.applicationContext as android.app.Application)
                val cleanId = timerId.replace("timer_complete_", "").replace("snooze_", "")
                repository.getTimerById(cleanId)?.let { timer ->
                    val snoozeDuration = 5L * 60 * 1000 // 5 minutes
                    val now = System.currentTimeMillis()
                    val newTimer = timer.copy(
                        remainingDuration = snoozeDuration,
                        isRunning = true,
                        isPaused = false,
                        lastStartedAt = now,
                        completedAt = null,
                        updatedAt = now
                    )
                    repository.updateTimer(newTimer)
                    NotificationManager.scheduleTimerCompletion(context, newTimer)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun markChecklistComplete(context: Context, itemId: String) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = RepositoryProvider.getRepository(context.applicationContext as android.app.Application)
                val cleanId = itemId.replace("checklist_", "").replace("complete_", "").replace("_COMPLETE", "").replace("_complete", "")
                repository.getChecklistItemById(cleanId)?.let { item ->
                    val now = System.currentTimeMillis()
                    val updated = item.copy(isCompleted = true, completedAt = now, updatedAt = now)
                    repository.updateChecklistItem(updated)
                    NotificationManager.cancelChecklistNotifications(context, cleanId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleAlarmNotification(context: Context, action: String, notificationId: String) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = RepositoryProvider.getRepository(context.applicationContext as android.app.Application)

                when {
                    action.startsWith("TIMER") -> {
                        val timerId = notificationId
                            .replace("timer_complete_", "")
                            .replace("timer_warning_", "")
                            .substringBeforeLast("_")
                        val lookupId = if (notificationId.startsWith("timer_complete_")) {
                            notificationId.removePrefix("timer_complete_")
                        } else {
                            timerId
                        }
                        repository.getTimerById(lookupId)?.let { timer ->
                            if (action == "TIMER_COMPLETE") {
                                NotificationManager.showTimerCompleteNotification(context, timer)
                            } else {
                                NotificationManager.showTimerWarningNotification(context, timer)
                            }
                        }
                    }
                    action.startsWith("CHECKLIST") -> {
                        val itemId = notificationId
                            .removePrefix("checklist_")
                            .removeSuffix("_CRITICAL")
                            .removeSuffix("_WARNING")
                            .removeSuffix("_REMINDER")
                            .removeSuffix("_DUE")
                        repository.getChecklistItemById(itemId)?.let { item ->
                            val urgency = when (action) {
                                "CHECKLIST_CRITICAL" -> "CRITICAL"
                                "CHECKLIST_WARNING" -> "WARNING"
                                else -> "NORMAL"
                            }
                            NotificationManager.showChecklistReminderNotification(context, item, urgency)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}