package com.example.timerapp.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "checklist_items")
data class ChecklistItem(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val order: Int = 0,
    val category: String? = null,
    val priority: Priority = Priority.NORMAL,
    val dueDate: Long? = null,
    val reminderOffset: ReminderOffset = ReminderOffset.ONE_DAY,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
) {
    enum class Priority(val value: Int, val label: String, val color: Int) {
        LOW(0, "Low", 0xFF9E9E9E.toInt()),
        NORMAL(1, "Normal", 0xFF2196F3.toInt()),
        HIGH(2, "High", 0xFFFF9800.toInt()),
        URGENT(3, "Urgent", 0xFFF44336.toInt())
    }

    enum class ReminderOffset(val value: String, val label: String, val millis: Long) {
        NONE("None", "None", 0),
        FIFTEEN_MIN("15 Min Before", "15 min", 15 * 60 * 1000),
        THIRTY_MIN("30 Min Before", "30 min", 30 * 60 * 1000),
        ONE_HOUR("1 Hour Before", "1 hr", 60 * 60 * 1000),
        THREE_HOURS("3 Hours Before", "3 hr", 3 * 60 * 60 * 1000),
        SIX_HOURS("6 Hours Before", "6 hr", 6 * 60 * 60 * 1000),
        TWELVE_HOURS("12 Hours Before", "12 hr", 12 * 60 * 60 * 1000),
        ONE_DAY("1 Day Before", "1 day", 24 * 60 * 60 * 1000),
        TWO_DAYS("2 Days Before", "2 days", 2 * 24 * 60 * 60 * 1000),
        ONE_WEEK("1 Week Before", "1 week", 7 * 24 * 60 * 60 * 1000)
    }

    fun getTimeRemainingMillis(): Long? = dueDate?.let { it - System.currentTimeMillis() }

    fun isOverdue(): Boolean = dueDate != null && !isCompleted && System.currentTimeMillis() > dueDate

    fun getUrgencyLevel(): UrgencyLevel {
        if (isCompleted) return UrgencyLevel.NONE
        val remaining = getTimeRemainingMillis()
        if (remaining == null) return UrgencyLevel.NONE
        return when {
            remaining <= 0 -> UrgencyLevel.OVERDUE
            remaining <= 3_600_000 -> UrgencyLevel.CRITICAL
            remaining <= 86_400_000 -> UrgencyLevel.WARNING
            remaining <= 604_800_000 -> UrgencyLevel.SOON
            else -> UrgencyLevel.NONE
        }
    }

    fun getFormattedTimeRemaining(): String? = getTimeRemainingMillis()?.let { millis ->
        if (millis <= 0) return@let "Overdue"
        val seconds = millis / 1000
        val days = seconds / 86400
        val hours = (seconds % 86400) / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60
        buildString {
            if (days > 0) append("${days}d ")
            if (hours > 0) append("${hours}h ")
            if (minutes > 0) append("${minutes}m")
            if (days == 0L && hours == 0L && minutes == 0L) append("${secs}s")
        }.trim()
    }
}

enum class UrgencyLevel(val label: String, val color: Int) {
    NONE("", 0xFF9E9E9E.toInt()),
    SOON("Soon", 0xFF2196F3.toInt()),
    WARNING("1 Day Left", 0xFFFF9800.toInt()),
    CRITICAL("1 Hour Left!", 0xFFF44336.toInt()),
    OVERDUE("Overdue", 0xFFB71C1C.toInt())
}