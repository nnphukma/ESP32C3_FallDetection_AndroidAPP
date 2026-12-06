package com.example.sms

import com.example.domain.model.EmergencyContact
import com.example.domain.model.EmergencyEventType
import com.example.domain.model.SmsDeliveryStatus
import com.example.location.LocationSnapshot

/**
 * Contract for dispatching emergency SMS messages to the configured emergency contact.
 */
interface EmergencySmsSender {
    suspend fun sendEmergencyAlert(
        contact: EmergencyContact,
        eventType: EmergencyEventType,
        location: LocationSnapshot
    ): SmsDeliveryStatus
}

/**
 * Milestone 1 placeholder that never sends SMS or simulates SMS delivery.
 */
class UnimplementedEmergencySmsSender : EmergencySmsSender {
    override suspend fun sendEmergencyAlert(
        contact: EmergencyContact,
        eventType: EmergencyEventType,
        location: LocationSnapshot
    ): SmsDeliveryStatus {
        return SmsDeliveryStatus.SKIPPED
    }
}
