package com.example.domain.repository

import com.example.domain.model.EmergencyEvent
import kotlinx.coroutines.flow.Flow

interface EventHistoryRepository {
    fun observeEvents(): Flow<List<EmergencyEvent>>
    fun observeLatestEvent(): Flow<EmergencyEvent?>
    suspend fun recordEvent(event: EmergencyEvent)
    suspend fun clearHistory()
}
