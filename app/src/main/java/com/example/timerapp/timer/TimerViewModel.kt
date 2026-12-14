package com.example.timerapp.timer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.map
import com.example.timerapp.data.RepositoryProvider
import com.example.timerapp.data.TimerEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.UUID

class TimerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = RepositoryProvider.getRepository(application)
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val updateJob = Job()
    private val updateScope = CoroutineScope(Dispatchers.Main + updateJob)

    val allTimers: LiveData<List<TimerEntity>> = repository.allTimers
    val activeTimers: LiveData<List<TimerEntity>> = repository.activeTimers
    val completedTimers: LiveData<List<TimerEntity>> = repository.completedTimers

    private val _uiState = MutableLiveData<TimerUiState>()
    val uiState: LiveData<TimerUiState> = _uiState

    data class TimerUiState(
        val isLoading: Boolean = false,
        val error: String? = null,
        val successMessage: String? = null
    )

    init {
        startTimerUpdates()
    }

    fun createTimer(name: String, durationMillis: Long, type: TimerEntity.TimerType, repeats: Boolean) {
        _uiState.value = _uiState.value?.copy(isLoading = true)
        scope.launch {
            try {
                val timer = TimerEntity(
                    name = name,
                    totalDuration = durationMillis,
                    remainingDuration = durationMillis,
                    timerType = type,
                    repeats = repeats
                )
                repository.insertTimer(timer)
                _uiState.postValue(_uiState.value?.copy(isLoading = false, successMessage = "Timer created"))
            } catch (e: Exception) {
                _uiState.postValue(_uiState.value?.copy(isLoading = false, error = e.message))
            }
        }
    }

    fun updateTimer(timer: TimerEntity) {
        scope.launch {
            try {
                repository.updateTimer(timer)
            } catch (e: Exception) {
                _uiState.postValue(_uiState.value?.copy(error = e.message))
            }
        }
    }

    fun startTimer(timer: TimerEntity) {
        val now = System.currentTimeMillis()
        val updated = timer.copy(
            isRunning = true,
            isPaused = false,
            lastStartedAt = now,
            updatedAt = now
        )
        scope.launch {
            repository.updateTimer(updated)
        }
        com.example.timerapp.notification.NotificationManager.scheduleTimerCompletion(getApplication(), updated)
        com.example.timerapp.notification.NotificationManager.scheduleTimerWarning(getApplication(), updated, 3_600_000) // 1 hour
        com.example.timerapp.notification.NotificationManager.scheduleTimerWarning(getApplication(), updated, 300_000) // 5 min
    }

    fun pauseTimer(timer: TimerEntity) {
        val now = System.currentTimeMillis()
        val elapsed = if (timer.isRunning && timer.lastStartedAt != null) maxOf(0L, now - timer.lastStartedAt) else 0L
        val updatedRemaining = if (timer.timerType == TimerEntity.TimerType.COUNTUP) {
            timer.remainingDuration + elapsed
        } else {
            maxOf(0L, timer.remainingDuration - elapsed)
        }
        val updated = timer.copy(
            remainingDuration = updatedRemaining,
            isRunning = false,
            isPaused = true,
            lastStartedAt = null,
            updatedAt = now
        )
        scope.launch {
            repository.updateTimer(updated)
        }
        com.example.timerapp.notification.NotificationManager.cancelTimerNotifications(getApplication(), timer.id)
    }

    fun stopTimer(timer: TimerEntity) {
        val now = System.currentTimeMillis()
        val updated = timer.copy(
            isRunning = false,
            isPaused = false,
            remainingDuration = timer.totalDuration,
            lastStartedAt = null,
            updatedAt = now,
            completedAt = null
        )
        scope.launch {
            repository.updateTimer(updated)
        }
        com.example.timerapp.notification.NotificationManager.cancelTimerNotifications(getApplication(), timer.id)
    }

    fun resetTimer(timer: TimerEntity) {
        stopTimer(timer)
    }

    fun deleteTimer(timer: TimerEntity) {
        scope.launch {
            try {
                com.example.timerapp.notification.NotificationManager.cancelTimerNotifications(getApplication(), timer.id)
                repository.deleteTimer(timer)
                _uiState.postValue(_uiState.value?.copy(successMessage = "Timer deleted"))
            } catch (e: Exception) {
                _uiState.postValue(_uiState.value?.copy(error = e.message))
            }
        }
    }

    private fun startTimerUpdates() {
        updateScope.launch {
            while (!updateJob.isCancelled) {
                kotlinx.coroutines.delay(1000)
                // Active timers are updated by TimerForegroundService
                // This just ensures UI refreshes
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        scope.cancel()
        updateJob.cancel()
    }
}