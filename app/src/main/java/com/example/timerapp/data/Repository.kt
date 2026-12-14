package com.example.timerapp.data

import android.app.Application
import androidx.lifecycle.LiveData
import androidx.lifecycle.map
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class Repository(private val db: AppDatabase) {
    val timerDao = db.timerDao()
    val stopwatchDao = db.stopwatchDao()
    val checklistDao = db.checklistDao()

    // Timers
    val allTimers: LiveData<List<TimerEntity>> = timerDao.getAllTimers()
    val activeTimers: LiveData<List<TimerEntity>> = timerDao.getActiveTimers()
    val completedTimers: LiveData<List<TimerEntity>> = timerDao.getCompletedTimers()

    // Stopwatches
    val allStopwatches: LiveData<List<StopwatchEntity>> = stopwatchDao.getAllStopwatches()
    val runningStopwatches: LiveData<List<StopwatchEntity>> = stopwatchDao.getRunningStopwatches()

    // Checklist
    val allItems: LiveData<List<ChecklistItem>> = checklistDao.getAllItems()
    val pendingItems: LiveData<List<ChecklistItem>> = checklistDao.getPendingItems()
    val completedItems: LiveData<List<ChecklistItem>> = checklistDao.getCompletedItems()

    suspend fun getOverdueItems(): LiveData<List<ChecklistItem>> {
        val now = System.currentTimeMillis()
        return checklistDao.getOverdueItems(now)
    }

    suspend fun getUpcomingItems(): LiveData<List<ChecklistItem>> {
        val now = System.currentTimeMillis()
        val soon = now + 7L * 24 * 60 * 60 * 1000 // 1 week
        return checklistDao.getUpcomingItems(now, soon)
    }

    suspend fun getOverdueItemsSync(): List<ChecklistItem> {
        return checklistDao.getOverdueItemsSync(System.currentTimeMillis())
    }

    suspend fun getUpcomingItemsSync(): List<ChecklistItem> {
        val now = System.currentTimeMillis()
        val soon = now + 7L * 24 * 60 * 60 * 1000
        return checklistDao.getUpcomingItemsSync(now, soon)
    }

    // Timer operations
    suspend fun insertTimer(timer: TimerEntity) = timerDao.insert(timer)
    suspend fun updateTimer(timer: TimerEntity) = timerDao.update(timer)
    suspend fun deleteTimer(timer: TimerEntity) = timerDao.delete(timer)
    suspend fun deleteTimerById(id: String) = timerDao.deleteById(id)
    suspend fun getTimerById(id: String): TimerEntity? = timerDao.getTimerByIdSync(id)
    suspend fun getActiveTimersList(): List<TimerEntity> = timerDao.getActiveTimersSync()

    // Stopwatch operations
    suspend fun insertStopwatch(stopwatch: StopwatchEntity) = stopwatchDao.insert(stopwatch)
    suspend fun updateStopwatch(stopwatch: StopwatchEntity) = stopwatchDao.update(stopwatch)
    suspend fun deleteStopwatch(stopwatch: StopwatchEntity) = stopwatchDao.delete(stopwatch)
    suspend fun deleteStopwatchById(id: String) = stopwatchDao.deleteById(id)
    suspend fun getStopwatchById(id: String): StopwatchEntity? = stopwatchDao.getStopwatchByIdSync(id)
    suspend fun getRunningStopwatchesList(): List<StopwatchEntity> = stopwatchDao.getRunningStopwatchesSync()

    // Checklist operations
    suspend fun insertChecklistItem(item: ChecklistItem) = checklistDao.insert(item)
    suspend fun updateChecklistItem(item: ChecklistItem) = checklistDao.update(item)
    suspend fun deleteChecklistItem(item: ChecklistItem) = checklistDao.delete(item)
    suspend fun deleteChecklistItemById(id: String) = checklistDao.deleteById(id)
    suspend fun getChecklistItemById(id: String): ChecklistItem? = checklistDao.getItemByIdSync(id)
    suspend fun getPendingItemsList(): List<ChecklistItem> = checklistDao.getPendingItemsSync()
    suspend fun updateChecklistOrder(id: String, newOrder: Int) = checklistDao.updateOrder(id, newOrder)
    suspend fun getMaxOrder(): Int = checklistDao.getMaxOrder() ?: -1

    suspend fun clearAllData() {
        timerDao.deleteAll()
        stopwatchDao.deleteAll()
        checklistDao.deleteAll()
    }
}

class RepositoryProvider {
    companion object {
        @Volatile private var INSTANCE: Repository? = null

        fun getRepository(application: Application): Repository {
            return INSTANCE ?: synchronized(this) {
                val instance = Repository(AppDatabase.getDatabase(application))
                INSTANCE = instance
                instance
            }
        }
    }
}