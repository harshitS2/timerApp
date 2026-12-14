package com.example.timerapp.timer

import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.example.timerapp.R
import com.example.timerapp.data.AppDatabase
import com.example.timerapp.data.RepositoryProvider
import com.example.timerapp.data.TimerEntity
import com.example.timerapp.notification.NotificationManager
import com.example.timerapp.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TimerForegroundService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val job = Job()
    private val scope = CoroutineScope(Dispatchers.Main + job)
    private var notificationId = 1001
    private var database: AppDatabase? = null

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getDatabase(this)
        startForegroundService()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        handler.removeCallbacksAndMessages(null)
        updateTimers()
        return START_STICKY
    }

    override fun onDestroy() {
        job.cancel()
        handler.removeCallbacksAndMessages(null)
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundService() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, NotificationManager.CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle("Timers Running")
            .setContentText("Background timer service active")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(notificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(notificationId, notification)
        }
    }

    private fun updateTimers() {
        handler.postDelayed({
            if (!job.isCancelled) {
                scope.launch {
                    withContext(Dispatchers.IO) {
                        val repository = RepositoryProvider.getRepository(applicationContext as android.app.Application)
                        val activeTimers = repository.getActiveTimersList()
                        val now = System.currentTimeMillis()

                        activeTimers.forEach { timer ->
                            if (timer.isRunning && !timer.isPaused) {
                                val elapsed = maxOf(0L, now - (timer.lastStartedAt ?: now))
                                if (timer.timerType == TimerEntity.TimerType.COUNTUP) {
                                    val updatedTimer = timer.copy(
                                        remainingDuration = timer.remainingDuration + elapsed,
                                        lastStartedAt = now,
                                        updatedAt = now
                                    )
                                    repository.updateTimer(updatedTimer)
                                } else {
                                    val remaining = maxOf(0L, timer.remainingDuration - elapsed)

                                    if (remaining <= 0) {
                                        val completedTimer = timer.copy(
                                            remainingDuration = 0,
                                            isRunning = false,
                                            completedAt = now,
                                            updatedAt = now
                                        )
                                        repository.updateTimer(completedTimer)

                                        if (timer.repeats) {
                                            val repeatTimer = completedTimer.copy(
                                                remainingDuration = timer.totalDuration,
                                                completedAt = null,
                                                isRunning = true,
                                                lastStartedAt = now
                                            )
                                            repository.updateTimer(repeatTimer)
                                            NotificationManager.scheduleTimerCompletion(this@TimerForegroundService, repeatTimer)
                                        } else {
                                            NotificationManager.showTimerCompleteNotification(this@TimerForegroundService, completedTimer)
                                        }
                                    } else {
                                        val updatedTimer = timer.copy(
                                            remainingDuration = remaining,
                                            lastStartedAt = now,
                                            updatedAt = now
                                        )
                                        repository.updateTimer(updatedTimer)
                                    }
                                }
                            }
                        }
                    }
                }
                updateTimers()
            }
        }, 1000)
    }
}