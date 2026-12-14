package com.example.timerapp.checklist

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.map
import com.example.timerapp.data.ChecklistItem
import com.example.timerapp.data.RepositoryProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class ChecklistViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = RepositoryProvider.getRepository(application)
    private val scope = CoroutineScope(Dispatchers.IO + Job())

    val allItems: LiveData<List<ChecklistItem>> = repository.allItems
    val pendingItems: LiveData<List<ChecklistItem>> = repository.pendingItems
    val completedItems: LiveData<List<ChecklistItem>> = repository.completedItems

    private val _overdueItems = MutableLiveData<List<ChecklistItem>>()
    val overdueItems: LiveData<List<ChecklistItem>> = _overdueItems

    private val _upcomingItems = MutableLiveData<List<ChecklistItem>>()
    val upcomingItems: LiveData<List<ChecklistItem>> = _upcomingItems

    private val _uiState = MutableLiveData<ChecklistUiState>()
    val uiState: LiveData<ChecklistUiState> = _uiState

    data class ChecklistUiState(
        val isLoading: Boolean = false,
        val error: String? = null,
        val successMessage: String? = null,
        val filter: ChecklistFilter = ChecklistFilter.ALL
    )

    enum class ChecklistFilter {
        ALL, PENDING, COMPLETED, OVERDUE, UPCOMING
    }

    init {
        loadSpecialLists()
    }

    private fun loadSpecialLists() {
        scope.launch {
            _overdueItems.postValue(repository.getOverdueItemsSync())
            _upcomingItems.postValue(repository.getUpcomingItemsSync())
        }
    }

    fun createItem(
        title: String,
        notes: String = "",
        dueDate: Long? = null,
        reminderOffset: ChecklistItem.ReminderOffset = ChecklistItem.ReminderOffset.ONE_DAY,
        priority: ChecklistItem.Priority = ChecklistItem.Priority.NORMAL,
        category: String? = null
    ) {
        _uiState.value = _uiState.value?.copy(isLoading = true)
        scope.launch {
            try {
                val maxOrder = repository.getMaxOrder()
                val item = ChecklistItem(
                    title = title,
                    notes = notes,
                    dueDate = dueDate,
                    reminderOffset = reminderOffset,
                    priority = priority,
                    category = category,
                    order = maxOrder + 1
                )
                repository.insertChecklistItem(item)
                com.example.timerapp.notification.NotificationManager.scheduleChecklistReminders(getApplication(), item)
                _uiState.postValue(_uiState.value?.copy(isLoading = false, successMessage = "Item added"))
            } catch (e: Exception) {
                _uiState.postValue(_uiState.value?.copy(isLoading = false, error = e.message))
            }
        }
    }

    fun updateItem(item: ChecklistItem) {
        scope.launch {
            try {
                val updated = item.copy(updatedAt = System.currentTimeMillis())
                repository.updateChecklistItem(updated)
                com.example.timerapp.notification.NotificationManager.cancelChecklistNotifications(getApplication(), item.id)
                val shouldSchedule = (!updated.isCompleted && updated.dueDate != null && updated.dueDate > System.currentTimeMillis())
                if (shouldSchedule) {
                    com.example.timerapp.notification.NotificationManager.scheduleChecklistReminders(getApplication(), updated)
                }
            } catch (e: Exception) {
                _uiState.postValue(_uiState.value?.copy(error = e.message))
            }
        }
    }

    fun toggleItem(item: ChecklistItem) {
        val now = System.currentTimeMillis()
        val updated = item.copy(
            isCompleted = !item.isCompleted,
            completedAt = if (!item.isCompleted) now else null,
            updatedAt = now
        )
        scope.launch {
            try {
                repository.updateChecklistItem(updated)
                if (updated.isCompleted) {
                    com.example.timerapp.notification.NotificationManager.cancelChecklistNotifications(getApplication(), item.id)
                } else {
                    val shouldSchedule = (updated.dueDate != null && updated.dueDate > System.currentTimeMillis())
                    if (shouldSchedule) {
                        com.example.timerapp.notification.NotificationManager.scheduleChecklistReminders(getApplication(), updated)
                    }
                }
            } catch (e: Exception) {
                _uiState.postValue(_uiState.value?.copy(error = e.message))
            }
        }
    }

    fun deleteItem(item: ChecklistItem) {
        scope.launch {
            try {
                com.example.timerapp.notification.NotificationManager.cancelChecklistNotifications(getApplication(), item.id)
                repository.deleteChecklistItem(item)
                _uiState.postValue(_uiState.value?.copy(successMessage = "Item deleted"))
            } catch (e: Exception) {
                _uiState.postValue(_uiState.value?.copy(error = e.message))
            }
        }
    }

    fun reorderItems(fromIndex: Int, toIndex: Int, items: List<ChecklistItem>) {
        val reordered = items.toMutableList()
        val item = reordered.removeAt(fromIndex)
        reordered.add(toIndex, item)
        reordered.forEachIndexed { index, it ->
            if (it.order != index) {
                scope.launch {
                    repository.updateChecklistOrder(it.id, index)
                }
            }
        }
    }

    fun setFilter(filter: ChecklistFilter) {
        _uiState.value = _uiState.value?.copy(filter = filter)
    }

    fun getFilteredItems(filter: ChecklistFilter, allItems: List<ChecklistItem>): List<ChecklistItem> {
        return when (filter) {
            ChecklistFilter.ALL -> allItems
            ChecklistFilter.PENDING -> allItems.filter { !it.isCompleted }
            ChecklistFilter.COMPLETED -> allItems.filter { it.isCompleted }
            ChecklistFilter.OVERDUE -> allItems.filter { it.isOverdue() }
            ChecklistFilter.UPCOMING -> {
                val now = System.currentTimeMillis()
                val week = now + 7 * 24 * 60 * 60 * 1000
                allItems.filter { item ->
                    (!item.isCompleted && item.dueDate != null && item.dueDate >= now && item.dueDate <= week)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        scope.cancel()
    }
}