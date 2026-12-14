package com.example.timerapp.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "timers")
data class TimerEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String = "Timer",
    val totalDuration: Long = 0, // milliseconds
    val remainingDuration: Long = 0, // milliseconds
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val timerType: TimerType = TimerType.COUNTDOWN,
    val repeats: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastStartedAt: Long? = null,
    val completedAt: Long? = null,
    val notificationId: Int? = null
) {
    enum class TimerType(val value: String) {
        COUNTDOWN("Countdown"),
        COUNTUP("Count Up")
    }

    val formattedDuration: String
        get() = formatDuration(remainingDuration)

    val formattedTotalDuration: String
        get() = formatDuration(totalDuration)

    val progress: Float
        get() = if (totalDuration > 0) 1f - (remainingDuration.toFloat() / totalDuration) else 0f

    val isCompleted: Boolean
        get() = remainingDuration <= 0 && timerType == TimerType.COUNTDOWN

    val status: TimerStatus
        get() = when {
            isCompleted -> TimerStatus.COMPLETED
            isRunning -> TimerStatus.RUNNING
            isPaused -> TimerStatus.PAUSED
            else -> TimerStatus.IDLE
        }

    private fun formatDuration(millis: Long): String {
        val seconds = millis / 1000
        val days = seconds / 86400
        val hours = (seconds % 86400) / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60

        return buildString {
            if (days > 0) append("${days}d ")
            if (hours > 0 || days > 0) append("${hours}h ")
            if (minutes > 0 || hours > 0 || days > 0) append("${minutes}m ")
            append("${secs}s")
        }
    }
}

enum class TimerStatus {
    IDLE, RUNNING, PAUSED, COMPLETED
}