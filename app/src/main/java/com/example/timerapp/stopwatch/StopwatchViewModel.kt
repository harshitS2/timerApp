package com.example.timerapp.stopwatch

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.timerapp.data.RepositoryProvider
import com.example.timerapp.data.StopwatchEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class StopwatchViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = RepositoryProvider.getRepository(application)
    private val scope = CoroutineScope(Dispatchers.IO + Job())

    val allStopwatches: LiveData<List<StopwatchEntity>> = repository.allStopwatches
    val runningStopwatches: LiveData<List<StopwatchEntity>> = repository.runningStopwatches

    private val _uiState = MutableLiveData<StopwatchUiState>()
    val uiState: LiveData<StopwatchUiState> = _uiState

    data class StopwatchUiState(
        val isLoading: Boolean = false,
        val error: String? = null,
        val successMessage: String? = null
    )

    fun createStopwatch(name: String) {
        _uiState.value = _uiState.value?.copy(isLoading = true)
        scope.launch {
            try {
                val stopwatch = StopwatchEntity(name = name)
                repository.insertStopwatch(stopwatch)
                _uiState.postValue(_uiState.value?.copy(isLoading = false, successMessage = "Stopwatch created"))
            } catch (e: Exception) {
                _uiState.postValue(_uiState.value?.copy(isLoading = false, error = e.message))
            }
        }
    }

    fun updateStopwatch(stopwatch: StopwatchEntity) {
        scope.launch {
            try {
                repository.updateStopwatch(stopwatch)
            } catch (e: Exception) {
                _uiState.postValue(_uiState.value?.copy(error = e.message))
            }
        }
    }

    fun startStopwatch(stopwatch: StopwatchEntity) {
        val now = System.currentTimeMillis()
        val updated = stopwatch.copy(
            isRunning = true,
            lastStartedAt = now,
            updatedAt = now
        )
        scope.launch {
            repository.updateStopwatch(updated)
        }
    }

    fun pauseStopwatch(stopwatch: StopwatchEntity) {
        val now = System.currentTimeMillis()
        val elapsed = maxOf(0L, now - (stopwatch.lastStartedAt ?: now))
        val updated = stopwatch.copy(
            isRunning = false,
            elapsedTime = stopwatch.elapsedTime + elapsed,
            lastStartedAt = null,
            updatedAt = now
        )
        scope.launch {
            repository.updateStopwatch(updated)
        }
    }

    fun stopStopwatch(stopwatch: StopwatchEntity) {
        val now = System.currentTimeMillis()
        val elapsed = if (stopwatch.isRunning) maxOf(0L, now - (stopwatch.lastStartedAt ?: now)) else 0L
        val updated = stopwatch.copy(
            isRunning = false,
            elapsedTime = stopwatch.elapsedTime + elapsed,
            lastStartedAt = null,
            updatedAt = now
        )
        scope.launch {
            repository.updateStopwatch(updated)
        }
    }

    fun resetStopwatch(stopwatch: StopwatchEntity) {
        val updated = stopwatch.copy(
            isRunning = false,
            elapsedTime = 0,
            lastStartedAt = null,
            updatedAt = System.currentTimeMillis(),
            laps = emptyList()
        )
        scope.launch {
            repository.updateStopwatch(updated)
        }
    }

    fun lapStopwatch(stopwatch: StopwatchEntity) {
        val now = System.currentTimeMillis()
        val elapsed = maxOf(0L, now - (stopwatch.lastStartedAt ?: now))
        val currentElapsed = stopwatch.elapsedTime + elapsed

        val lapNumber = stopwatch.laps.size + 1
        val lastTotalTime = stopwatch.laps.lastOrNull()?.totalTime ?: 0L
        val lapTime = maxOf(0L, currentElapsed - lastTotalTime)

        val newLap = com.example.timerapp.data.LapTime(
            lapNumber = lapNumber,
            lapTime = lapTime,
            totalTime = currentElapsed
        )

        val updated = stopwatch.copy(
            elapsedTime = currentElapsed,
            laps = stopwatch.laps + newLap,
            lastStartedAt = now,
            updatedAt = now
        )
        scope.launch {
            repository.updateStopwatch(updated)
        }
    }

    fun deleteStopwatch(stopwatch: StopwatchEntity) {
        scope.launch {
            try {
                repository.deleteStopwatch(stopwatch)
                _uiState.postValue(_uiState.value?.copy(successMessage = "Stopwatch deleted"))
            } catch (e: Exception) {
                _uiState.postValue(_uiState.value?.copy(error = e.message))
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        scope.cancel()
    }
}