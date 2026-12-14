package com.example.timerapp

import com.example.timerapp.data.ChecklistItem
import com.example.timerapp.data.LapTime
import com.example.timerapp.data.StopwatchEntity
import com.example.timerapp.data.TimerEntity
import com.example.timerapp.data.TimerStatus
import com.example.timerapp.data.TypeConverters
import com.example.timerapp.data.UrgencyLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelUnitTest {
    @Test
    fun timerEntity_progressAndFormatting() {
        val timer = TimerEntity(
            name = "Focus",
            totalDuration = 3_665_000L, // 1h 1m 5s
            remainingDuration = 1_832_500L,
            isRunning = true
        )
        assertEquals("1h 1m 5s", timer.formattedTotalDuration)
        assertEquals(0.5f, timer.progress, 0.01f)
        assertEquals(TimerStatus.RUNNING, timer.status)
        assertFalse(timer.isCompleted)
    }

    @Test
    fun stopwatchEntity_formatting() {
        val sw = StopwatchEntity(elapsedTime = 125_430L)
        assertEquals("02:05.430", sw.formattedElapsedTime)
    }

    @Test
    fun checklistItem_urgencyLevels() {
        val now = System.currentTimeMillis()
        val critical = ChecklistItem(title = "Critical", dueDate = now + 1_800_000L)
        val warning = ChecklistItem(title = "Warning", dueDate = now + 43_200_000L)
        val soon = ChecklistItem(title = "Soon", dueDate = now + 259_200_000L)
        val overdue = ChecklistItem(title = "Overdue", dueDate = now - 60_000L)
        val completed = ChecklistItem(title = "Done", dueDate = now - 60_000L, isCompleted = true)

        assertEquals(UrgencyLevel.CRITICAL, critical.getUrgencyLevel())
        assertEquals(UrgencyLevel.WARNING, warning.getUrgencyLevel())
        assertEquals(UrgencyLevel.SOON, soon.getUrgencyLevel())
        assertEquals(UrgencyLevel.OVERDUE, overdue.getUrgencyLevel())
        assertTrue(overdue.isOverdue())
        assertFalse(completed.isOverdue())
        assertEquals(UrgencyLevel.NONE, completed.getUrgencyLevel())
    }

    @Test
    fun typeConverters_lapListRoundTrip() {
        val converters = TypeConverters()
        val laps = listOf(
            LapTime(lapNumber = 1, lapTime = 10_000L, totalTime = 10_000L, createdAt = 1_000L),
            LapTime(lapNumber = 2, lapTime = 12_500L, totalTime = 22_500L, createdAt = 2_000L)
        )
        val json = converters.fromLapList(laps)
        val decoded = converters.toLapList(json)
        assertEquals(laps, decoded)
    }
}
