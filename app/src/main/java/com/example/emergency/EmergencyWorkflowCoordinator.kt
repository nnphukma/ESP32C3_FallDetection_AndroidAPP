package com.example.emergency

import com.example.domain.model.EmergencyEvent
import com.example.domain.model.EmergencyEventType
import com.example.domain.model.SmsDeliveryStatus
import com.example.domain.repository.EmergencyContactRepository
import com.example.domain.repository.EventHistoryRepository
import com.example.location.LocationProvider
import com.example.sms.EmergencySmsSender
import kotlinx.coroutines.flow.firstOrNull

/**
 * Orchestrates the end-to-end emergency response when the ESP32-C3 emits
 * FALL_DETECTED or MANUAL_SOS in future milestones.
 */
interface EmergencyWorkflowCoordinator {
    suspend fun handleEmergencyEvent(eventType: EmergencyEventType)
}

/**
 * Milestone 1 coordinator wiring dependencies without invoking real alarm audio,
 * GPS, or SMS sending. Intended for future BLE event integration.
 */
class StandardEmergencyWorkflowCoordinator(
    private val alarmPlayer: EmergencyAlarmPlayer,
    private val locationProvider: LocationProvider,
    private val contactRepository: EmergencyContactRepository,
    private val smsSender: EmergencySmsSender,
    private val eventHistoryRepository: EventHistoryRepository
) : EmergencyWorkflowCoordinator {

    override suspend fun handleEmergencyEvent(eventType: EmergencyEventType) {
        alarmPlayer.startAlarm()
        val location = locationProvider.getCurrentLocation()
        val contact = contactRepository.observeContact().firstOrNull()

        val smsStatus = if (contact == null) {
            SmsDeliveryStatus.NOT_CONFIGURED
        } else {
            smsSender.sendEmergencyAlert(
                contact = contact,
                eventType = eventType,
                location = location
            )
        }

        eventHistoryRepository.recordEvent(
            EmergencyEvent(
                eventType = eventType,
                timestampEpochMillis = System.currentTimeMillis(),
                gpsAvailability = location.availability,
                latitude = location.latitude,
                longitude = location.longitude,
                smsDeliveryStatus = smsStatus
            )
        )
    }
}
