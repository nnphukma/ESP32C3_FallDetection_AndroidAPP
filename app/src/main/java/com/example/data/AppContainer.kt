package com.example.data

import android.content.Context
import com.example.ble.BleWearableClient
import com.example.ble.UnimplementedBleWearableClient
import com.example.data.diagnostics.AndroidPermissionChecker
import com.example.data.repository.LocalEmergencyContactRepository
import com.example.data.repository.LocalLanguageRepository
import com.example.data.repository.RoomEventHistoryRepository
import com.example.domain.repository.EmergencyContactRepository
import com.example.domain.repository.EventHistoryRepository
import com.example.domain.repository.LanguageRepository
import com.example.emergency.EmergencyAlarmPlayer
import com.example.emergency.EmergencyWorkflowCoordinator
import com.example.emergency.StandardEmergencyWorkflowCoordinator
import com.example.emergency.UnimplementedEmergencyAlarmPlayer
import com.example.location.LocationProvider
import com.example.location.UnimplementedLocationProvider
import com.example.monitoring.LocalMonitoringController
import com.example.monitoring.MonitoringController
import com.example.sms.EmergencySmsSender
import com.example.sms.UnimplementedEmergencySmsSender
import com.example.storage.datastore.EmergencyContactDataStore
import com.example.storage.datastore.LanguagePreferenceDataStore
import com.example.storage.room.FallDetectionDatabase

/**
 * Simple manual dependency container keeping module wiring clean and testable.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    private val contactDataStore by lazy { EmergencyContactDataStore(appContext) }
    private val languageDataStore by lazy { LanguagePreferenceDataStore(appContext) }
    private val database by lazy { FallDetectionDatabase.getInstance(appContext) }

    val emergencyContactRepository: EmergencyContactRepository by lazy {
        LocalEmergencyContactRepository(contactDataStore)
    }

    val languageRepository: LanguageRepository by lazy {
        LocalLanguageRepository(languageDataStore)
    }

    val eventHistoryRepository: EventHistoryRepository by lazy {
        RoomEventHistoryRepository(database.emergencyEventDao())
    }

    val bleWearableClient: BleWearableClient by lazy {
        UnimplementedBleWearableClient()
    }

    val monitoringController: MonitoringController by lazy {
        LocalMonitoringController(bleWearableClient)
    }

    val locationProvider: LocationProvider by lazy {
        UnimplementedLocationProvider()
    }

    val emergencyAlarmPlayer: EmergencyAlarmPlayer by lazy {
        UnimplementedEmergencyAlarmPlayer()
    }

    val emergencySmsSender: EmergencySmsSender by lazy {
        UnimplementedEmergencySmsSender()
    }

    val emergencyWorkflowCoordinator: EmergencyWorkflowCoordinator by lazy {
        StandardEmergencyWorkflowCoordinator(
            alarmPlayer = emergencyAlarmPlayer,
            locationProvider = locationProvider,
            contactRepository = emergencyContactRepository,
            smsSender = emergencySmsSender,
            eventHistoryRepository = eventHistoryRepository
        )
    }

    val permissionChecker: AndroidPermissionChecker by lazy {
        AndroidPermissionChecker(appContext)
    }
}
