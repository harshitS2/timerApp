package com.example.timerapp.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Delete

@Dao
interface StopwatchDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(stopwatch: StopwatchEntity)

    @Update
    suspend fun update(stopwatch: StopwatchEntity)

    @Delete
    suspend fun delete(stopwatch: StopwatchEntity)

    @Query("DELETE FROM stopwatches WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM stopwatches WHERE id = :id")
    fun getStopwatchById(id: String): LiveData<StopwatchEntity?>

    @Query("SELECT * FROM stopwatches WHERE id = :id")
    suspend fun getStopwatchByIdSync(id: String): StopwatchEntity?

    @Query("SELECT * FROM stopwatches ORDER BY createdAt DESC")
    fun getAllStopwatches(): LiveData<List<StopwatchEntity>>

    @Query("SELECT * FROM stopwatches WHERE isRunning = 1 ORDER BY createdAt DESC")
    fun getRunningStopwatches(): LiveData<List<StopwatchEntity>>

    @Query("SELECT * FROM stopwatches WHERE isRunning = 1 ORDER BY createdAt DESC")
    suspend fun getRunningStopwatchesSync(): List<StopwatchEntity>

    @Query("DELETE FROM stopwatches")
    suspend fun deleteAll()
}