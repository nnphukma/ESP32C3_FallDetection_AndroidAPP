package com.example.storage.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EmergencyEventDao {
    @Query("SELECT * FROM emergency_events ORDER BY timestampEpochMillis DESC")
    fun observeAllEvents(): Flow<List<EmergencyEventEntity>>

    @Query("SELECT * FROM emergency_events ORDER BY timestampEpochMillis DESC LIMIT 1")
    fun observeLatestEvent(): Flow<EmergencyEventEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(entity: EmergencyEventEntity): Long

    @Query("DELETE FROM emergency_events")
    suspend fun clearAll()
}
