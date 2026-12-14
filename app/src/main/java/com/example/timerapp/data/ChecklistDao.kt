package com.example.timerapp.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Delete

@Dao
interface ChecklistDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ChecklistItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ChecklistItem>)

    @Update
    suspend fun update(item: ChecklistItem)

    @Delete
    suspend fun delete(item: ChecklistItem)

    @Query("DELETE FROM checklist_items WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM checklist_items WHERE isCompleted = 1")
    suspend fun deleteCompletedItems()

    @Query("SELECT * FROM checklist_items WHERE id = :id")
    fun getItemById(id: String): LiveData<ChecklistItem?>

    @Query("SELECT * FROM checklist_items WHERE id = :id")
    suspend fun getItemByIdSync(id: String): ChecklistItem?

    @Query("SELECT * FROM checklist_items ORDER BY `order` ASC")
    fun getAllItems(): LiveData<List<ChecklistItem>>

    @Query("SELECT * FROM checklist_items WHERE isCompleted = 0 ORDER BY `order` ASC")
    fun getPendingItems(): LiveData<List<ChecklistItem>>

    @Query("SELECT * FROM checklist_items WHERE isCompleted = 0 ORDER BY `order` ASC")
    suspend fun getPendingItemsSync(): List<ChecklistItem>

    @Query("SELECT * FROM checklist_items WHERE isCompleted = 1 ORDER BY completedAt DESC")
    fun getCompletedItems(): LiveData<List<ChecklistItem>>

    @Query("SELECT * FROM checklist_items WHERE dueDate IS NOT NULL AND isCompleted = 0 AND dueDate < :now ORDER BY dueDate ASC")
    fun getOverdueItems(now: Long): LiveData<List<ChecklistItem>>

    @Query("SELECT * FROM checklist_items WHERE dueDate IS NOT NULL AND isCompleted = 0 AND dueDate < :now ORDER BY dueDate ASC")
    suspend fun getOverdueItemsSync(now: Long): List<ChecklistItem>

    @Query("SELECT * FROM checklist_items WHERE dueDate IS NOT NULL AND isCompleted = 0 AND dueDate >= :now AND dueDate <= :soon ORDER BY dueDate ASC")
    fun getUpcomingItems(now: Long, soon: Long): LiveData<List<ChecklistItem>>

    @Query("SELECT * FROM checklist_items WHERE dueDate IS NOT NULL AND isCompleted = 0 AND dueDate >= :now AND dueDate <= :soon ORDER BY dueDate ASC")
    suspend fun getUpcomingItemsSync(now: Long, soon: Long): List<ChecklistItem>

    @Query("SELECT MAX(`order`) FROM checklist_items")
    suspend fun getMaxOrder(): Int?

    @Query("UPDATE checklist_items SET `order` = :newOrder WHERE id = :id")
    suspend fun updateOrder(id: String, newOrder: Int)

    @Query("DELETE FROM checklist_items")
    suspend fun deleteAll()
}