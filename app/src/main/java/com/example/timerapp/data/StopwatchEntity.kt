package com.example.timerapp.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "stopwatches")
data class StopwatchEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String = "Stopwatch",
    val elapsedTime: Long = 0, // milliseconds
    val isRunning: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastStartedAt: Long? = null,
    val laps: List<LapTime> = emptyList()
) {
    val formattedElapsedTime: String
        get() = formatDuration(elapsedTime)

    private fun formatDuration(millis: Long): String {
        val totalMillis = millis
        val hours = totalMillis / 3_600_000
        val minutes = (totalMillis % 3_600_000) / 60_000
        val seconds = (totalMillis % 60_000) / 1000
        val millisRem = totalMillis % 1000

        return if (hours > 0) {
            String.format("%d:%02d:%02d.%03d", hours, minutes, seconds, millisRem)
        } else {
            String.format("%02d:%02d.%03d", minutes, seconds, millisRem)
        }
    }
}

data class LapTime(
    val lapNumber: Int,
    val lapTime: Long, // milliseconds
    val totalTime: Long, // milliseconds
    val createdAt: Long = System.currentTimeMillis()
) {
    val formattedLapTime: String
        get() = formatDuration(lapTime)

    val formattedTotalTime: String
        get() = formatDuration(totalTime)

    private fun formatDuration(millis: Long): String {
        val minutes = millis / 60_000
        val seconds = (millis % 60_000) / 1000
        val millisRem = millis % 1000
        return String.format("%02d:%02d.%03d", minutes, seconds, millisRem)
    }
}