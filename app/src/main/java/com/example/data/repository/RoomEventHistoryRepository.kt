package com.example.data.repository

import com.example.domain.model.EmergencyEvent
import com.example.domain.model.EmergencyEventType
import com.example.domain.model.GpsAvailabilityStatus
import com.example.domain.model.SmsDeliveryStatus
import com.example.domain.repository.EventHistoryRepository
import com.example.storage.room.EmergencyEventDao
import com.example.storage.room.EmergencyEventEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomEventHistoryRepository(
    private val dao: EmergencyEventDao
) : EventHistoryRepository {

    override fun observeEvents(): Flow<List<EmergencyEvent>> {
        return dao.observeAllEvents().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun observeLatestEvent(): Flow<EmergencyEvent?> {
        return dao.observeLatestEvent().map { it?.toDomain() }
    }

    override suspend fun recordEvent(event: EmergencyEvent) {
        dao.insertEvent(event.toEntity())
    }

    override suspend fun clearHistory() {
        dao.clearAll()
    }

    private fun EmergencyEventEntity.toDomain(): EmergencyEvent {
        return EmergencyEvent(
            id = id,
            eventType = runCatching { EmergencyEventType.valueOf(eventType) }
                .getOrDefault(EmergencyEventType.FALL_DETECTED),
            timestampEpochMillis = timestampEpochMillis,
            gpsAvailability = runCatching { GpsAvailabilityStatus.valueOf(gpsAvailability) }
                .getOrDefault(GpsAvailabilityStatus.UNAVAILABLE),
            latitude = latitude,
            longitude = longitude,
            smsDeliveryStatus = runCatching { SmsDeliveryStatus.valueOf(smsDeliveryStatus) }
                .getOrDefault(SmsDeliveryStatus.SKIPPED)
        )
    }

    private fun EmergencyEvent.toEntity(): EmergencyEventEntity {
        return EmergencyEventEntity(
            id = id,
            eventType = eventType.name,
            timestampEpochMillis = timestampEpochMillis,
            gpsAvailability = gpsAvailability.name,
            latitude = latitude,
            longitude = longitude,
            smsDeliveryStatus = smsDeliveryStatus.name
        )
    }
}
