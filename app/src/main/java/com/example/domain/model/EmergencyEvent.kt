package com.example.domain.model

/**
 * Emergency events emitted by the ESP32-C3 wearable fall detection system.
 */
enum class EmergencyEventType {
    FALL_DETECTED,
    MANUAL_SOS
}

/**
 * Outcome of querying device GPS coordinates when an emergency event occurs.
 */
enum class GpsAvailabilityStatus {
    AVAILABLE,
    UNAVAILABLE,
    NOT_REQUESTED,
    PERMISSION_MISSING
}

/**
 * Outcome of dispatching an emergency SMS alert to the configured emergency contact.
 */
enum class SmsDeliveryStatus {
    SENT,
    FAILED,
    NOT_CONFIGURED,
    PENDING,
    SKIPPED
}

/**
 * Domain record representing an emergency alert logged locally on the device.
 */
data class EmergencyEvent(
    val id: Long = 0L,
    val eventType: EmergencyEventType,
    val timestampEpochMillis: Long,
    val gpsAvailability: GpsAvailabilityStatus,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val smsDeliveryStatus: SmsDeliveryStatus
)
