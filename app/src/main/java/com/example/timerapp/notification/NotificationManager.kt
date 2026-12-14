package com.example.timerapp.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.timerapp.R
import com.example.timerapp.data.ChecklistItem
import com.example.timerapp.data.TimerEntity
import com.example.timerapp.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object NotificationManager {
    const val CHANNEL_TIMER = "timer_channel"
    private const val CHANNEL_TIMER_WARNING = "timer_warning_channel"
    private const val CHANNEL_CHECKLIST = "checklist_channel"
    private const val CHANNEL_CHECKLIST_CRITICAL = "checklist_critical_channel"

    private var notificationManagerInstance: android.app.NotificationManager? = null

    fun initialize(context: Context) {
        notificationManagerInstance = ContextCompat.getSystemService(context, NotificationManager::class.java)
        createChannels(context)
    }

    private fun createChannels(context: Context) {
        val manager = notificationManagerInstance ?: return

        // Timer completion channel
        val timerChannel = NotificationChannel(
            CHANNEL_TIMER,
            "Timer Completion",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifications when timers complete"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 200, 500)
            // Sound will use default notification sound
            // setSound(
            //     Uri.parse("android.resource://${context.packageName}/${R.raw.timer_complete}"),
            //     AudioAttributes.Builder()
            //         .setUsage(AudioAttributes.USAGE_ALARM)
            //         .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            //         .build()
            // )
        }
        manager.createNotificationChannel(timerChannel)

        // Timer warning channel
        val warningChannel = NotificationChannel(
            CHANNEL_TIMER_WARNING,
            "Timer Warnings",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Warning notifications before timer completion"
            enableVibration(true)
        }
        manager.createNotificationChannel(warningChannel)

        // Checklist channel
        val checklistChannel = NotificationChannel(
            CHANNEL_CHECKLIST,
            "Checklist Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Reminders for upcoming checklist items"
            enableVibration(true)
        }
        manager.createNotificationChannel(checklistChannel)

        // Critical checklist channel
        val criticalChannel = NotificationChannel(
            CHANNEL_CHECKLIST_CRITICAL,
            "Critical Checklist Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Urgent reminders (1 hour left)"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 1000, 500, 1000)
            // Sound will use default notification sound
            // setSound(
            //     Uri.parse("android.resource://${context.packageName}/${R.raw.critical_alert}"),
            //     AudioAttributes.Builder()
            //         .setUsage(AudioAttributes.USAGE_ALARM)
            //         .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            //         .build()
            // )
        }
        manager.createNotificationChannel(criticalChannel)
    }

    private fun getPendingIntent(context: Context, action: String, id: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            this.action = action
            putExtra("notification_id", id)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        return PendingIntent.getActivity(
            context,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun getAlarmPendingIntent(context: Context, action: String, id: String): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra("notification_id", id)
        }
        return PendingIntent.getBroadcast(
            context,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun getActionPendingIntent(context: Context, action: String, id: String): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra("notification_id", id)
        }
        return PendingIntent.getBroadcast(
            context,
            id.hashCode() + 1,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    // Timer Notifications
    fun scheduleTimerCompletion(context: Context, timer: TimerEntity) {
        val delayMillis = timer.remainingDuration
        if (delayMillis <= 0) return

        CoroutineScope(Dispatchers.IO).launch {
            val triggerAt = System.currentTimeMillis() + delayMillis
            scheduleExactAlarm(context, triggerAt) { alarmManager ->
                val pendingIntent = getAlarmPendingIntent(
                    context,
                    "TIMER_COMPLETE",
                    "timer_complete_${timer.id}"
                )
                alarmManager.setExactAndAllowWhileIdle(
                    android.app.AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        }
    }

    fun scheduleTimerWarning(context: Context, timer: TimerEntity, warningMillis: Long) {
        val delayMillis = timer.remainingDuration - warningMillis
        if (delayMillis <= 0) return

        CoroutineScope(Dispatchers.IO).launch {
            val triggerAt = System.currentTimeMillis() + delayMillis
            scheduleExactAlarm(context, triggerAt) { alarmManager ->
                val pendingIntent = getAlarmPendingIntent(
                    context,
                    "TIMER_WARNING",
                    "timer_warning_${timer.id}_$warningMillis"
                )
                alarmManager.setExactAndAllowWhileIdle(
                    android.app.AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        }
    }

    fun cancelTimerNotifications(context: Context, timerId: String) {
        cancelAlarm(context, "TIMER_COMPLETE", "timer_complete_$timerId")
        cancelAlarm(context, "TIMER_WARNING", "timer_warning_${timerId}_3600000") // 1 hour
        cancelAlarm(context, "TIMER_WARNING", "timer_warning_${timerId}_300000") // 5 min
    }

    // Checklist Notifications
    fun scheduleChecklistReminders(context: Context, item: ChecklistItem) {
        item.dueDate?.let { dueMillis ->
            val now = System.currentTimeMillis()

            // Critical: 1 hour before
            scheduleChecklistNotification(
                context, item, dueMillis - 3_600_000, now,
                "CRITICAL", CHANNEL_CHECKLIST_CRITICAL,
                "⚠️ Critical: 1 Hour Left!",
                "'${item.title}' is due in 1 hour"
            )

            // Warning: 1 day before
            scheduleChecklistNotification(
                context, item, dueMillis - 86_400_000, now,
                "WARNING", CHANNEL_CHECKLIST,
                "📅 Reminder: 1 Day Left",
                "'${item.title}' is due tomorrow"
            )

            // Custom reminder offset
            if (item.reminderOffset != ChecklistItem.ReminderOffset.NONE) {
                scheduleChecklistNotification(
                    context, item, dueMillis - item.reminderOffset.millis, now,
                    "REMINDER", CHANNEL_CHECKLIST,
                    "📋 Upcoming: ${item.title}",
                    "Due in ${item.reminderOffset.label}"
                )
            }

            // At due time
            scheduleChecklistNotification(
                context, item, dueMillis, now,
                "DUE", CHANNEL_CHECKLIST,
                "⏰ Due Now: ${item.title}",
                "This item is due now"
            )
        }
    }

    private fun scheduleChecklistNotification(
        context: Context,
        item: ChecklistItem,
        triggerMillis: Long,
        now: Long,
        suffix: String,
        channelId: String,
        title: String,
        body: String
    ) {
        if (triggerMillis <= now) return

        CoroutineScope(Dispatchers.IO).launch {
            scheduleExactAlarm(context, triggerMillis) { alarmManager ->
                val pendingIntent = getAlarmPendingIntent(
                    context,
                    "CHECKLIST_$suffix",
                    "checklist_${item.id}_$suffix"
                )
                alarmManager.setExactAndAllowWhileIdle(
                    android.app.AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            }
        }
    }

    fun cancelChecklistNotifications(context: Context, itemId: String) {
        ChecklistItem.ReminderOffset.values().forEach { offset ->
            cancelAlarm(context, "CHECKLIST_${offset.name}", "checklist_${itemId}_${offset.name}")
        }
        cancelAlarm(context, "CHECKLIST_CRITICAL", "checklist_${itemId}_CRITICAL")
        cancelAlarm(context, "CHECKLIST_WARNING", "checklist_${itemId}_WARNING")
        cancelAlarm(context, "CHECKLIST_REMINDER", "checklist_${itemId}_REMINDER")
        cancelAlarm(context, "CHECKLIST_DUE", "checklist_${itemId}_DUE")
    }

    private fun hasNotificationPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun showTimerCompleteNotification(context: Context, timer: TimerEntity) {
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val completeAction = getActionPendingIntent(context, "TIMER_COMPLETE_ACTION", "complete_${timer.id}")
        val snoozeAction = getActionPendingIntent(context, "TIMER_SNOOZE", "snooze_${timer.id}")

        val builder = NotificationCompat.Builder(context, CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle("Timer Complete")
            .setContentText("'${timer.name}' has finished!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(R.drawable.ic_check, "Done", completeAction)
            .addAction(R.drawable.ic_snooze, "Snooze 5min", snoozeAction)
            .setFullScreenIntent(pendingIntent, true)

        NotificationManagerCompat.from(context).notify("timer_complete_${timer.id}".hashCode(), builder.build())
    }

    @SuppressLint("MissingPermission")
    fun showTimerWarningNotification(context: Context, timer: TimerEntity) {
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_TIMER_WARNING)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle("Timer Warning")
            .setContentText("'${timer.name}' has ${timer.formattedDuration} remaining")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        NotificationManagerCompat.from(context).notify("timer_warning_${timer.id}".hashCode(), builder.build())
    }

    @SuppressLint("MissingPermission")
    fun showChecklistReminderNotification(context: Context, item: ChecklistItem, urgency: String) {
        if (!hasNotificationPermission(context)) return

        val channelId = when (urgency) {
            "CRITICAL" -> CHANNEL_CHECKLIST_CRITICAL
            else -> CHANNEL_CHECKLIST
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val completeAction = getActionPendingIntent(context, "CHECKLIST_COMPLETE", "complete_${item.id}")

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_checklist_notification)
            .setContentTitle(urgency)
            .setContentText("'${item.title}'${if (item.dueDate != null) " is due" else ""}")
            .setPriority(if (urgency == "CRITICAL") NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(R.drawable.ic_check, "Mark Done", completeAction)

        NotificationManagerCompat.from(context).notify("checklist_${item.id}_$urgency".hashCode(), builder.build())
    }

    private fun scheduleExactAlarm(context: Context, triggerAt: Long, action: (android.app.AlarmManager) -> Unit) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                action(alarmManager)
            }
        } else {
            action(alarmManager)
        }
    }

    private fun cancelAlarm(context: Context, action: String, id: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra("notification_id", id)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context, id.hashCode(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        alarmManager.cancel(pendingIntent)
    }

    fun cancelAllNotifications(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        val intent = Intent(context, NotificationActionReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        alarmManager.cancel(pendingIntent)
        NotificationManagerCompat.from(context).cancelAll()
    }
}