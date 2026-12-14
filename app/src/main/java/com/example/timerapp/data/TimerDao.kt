package com.example.timerapp.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Delete

@Dao
interface TimerDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(timer: TimerEntity)

    @Update
    suspend fun update(timer: TimerEntity)

    @Delete
    suspend fun delete(timer: TimerEntity)

    @Query("DELETE FROM timers WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM timers WHERE id = :id")
    fun getTimerById(id: String): LiveData<TimerEntity?>

    @Query("SELECT * FROM timers WHERE id = :id")
    suspend fun getTimerByIdSync(id: String): TimerEntity?

    @Query("SELECT * FROM timers ORDER BY createdAt DESC")
    fun getAllTimers(): LiveData<List<TimerEntity>>

    @Query("SELECT * FROM timers WHERE isRunning = 1 OR isPaused = 1 ORDER BY createdAt DESC")
    fun getActiveTimers(): LiveData<List<TimerEntity>>

    @Query("SELECT * FROM timers WHERE isRunning = 1 OR isPaused = 1 ORDER BY createdAt DESC")
    suspend fun getActiveTimersSync(): List<TimerEntity>

    @Query("SELECT * FROM timers WHERE completedAt IS NOT NULL ORDER BY completedAt DESC")
    fun getCompletedTimers(): LiveData<List<TimerEntity>>

    @Query("DELETE FROM timers")
    suspend fun deleteAll()
}