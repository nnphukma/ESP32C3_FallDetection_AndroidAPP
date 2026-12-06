package com.example.storage.room

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "emergency_events")
data class EmergencyEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val eventType: String,
    val timestampEpochMillis: Long,
    val gpsAvailability: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val smsDeliveryStatus: String
)
