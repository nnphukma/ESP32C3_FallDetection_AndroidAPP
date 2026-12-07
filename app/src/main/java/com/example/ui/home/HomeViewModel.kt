package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ble.BleWearableClient
import com.example.ble.protocol.BlePacketStats
import com.example.ble.protocol.BleTelemetry
import com.example.domain.model.BleConnectionState
import com.example.domain.model.BleDiscoveredDevice
import com.example.domain.model.BleScanState
import com.example.domain.model.EmergencyContact
import com.example.domain.model.EmergencyEvent
import com.example.domain.model.MonitoringState
import com.example.domain.repository.EmergencyContactRepository
import com.example.domain.repository.EventHistoryRepository
import com.example.monitoring.MonitoringController
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val bleConnectionState: BleConnectionState = BleConnectionState.Disconnected,
    val bleScanState: BleScanState = BleScanState.Idle,
    val discoveredDevice: BleDiscoveredDevice? = null,
    val latestTelemetry: BleTelemetry? = null,
    val packetStats: BlePacketStats = BlePacketStats(),
    val monitoringState: MonitoringState = MonitoringState.Idle,
    val latestEvent: EmergencyEvent? = null,
    val emergencyContact: EmergencyContact? = null
)

private data class BleUiSnapshot(
    val connectionState: BleConnectionState,
    val scanState: BleScanState,
    val discoveredDevice: BleDiscoveredDevice?,
    val latestTelemetry: BleTelemetry?,
    val packetStats: BlePacketStats
)

class HomeViewModel(
    private val bleWearableClient: BleWearableClient,
    private val monitoringController: MonitoringController,
    eventHistoryRepository: EventHistoryRepository,
    emergencyContactRepository: EmergencyContactRepository
) : ViewModel() {

    private val bleSnapshotFlow = combine(
        bleWearableClient.connectionState,
        bleWearableClient.scanState,
        bleWearableClient.discoveredDevice,
        bleWearableClient.latestTelemetry,
        bleWearableClient.packetStats
    ) { connectionState, scanState, discoveredDevice, latestTelemetry, packetStats ->
        BleUiSnapshot(
            connectionState = connectionState,
            scanState = scanState,
            discoveredDevice = discoveredDevice,
            latestTelemetry = latestTelemetry,
            packetStats = packetStats
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        bleSnapshotFlow,
        monitoringController.monitoringState,
        eventHistoryRepository.observeLatestEvent(),
        emergencyContactRepository.observeContact()
    ) { bleSnapshot, monitoringState, latestEvent, contact ->
        HomeUiState(
            bleConnectionState = bleSnapshot.connectionState,
            bleScanState = bleSnapshot.scanState,
            discoveredDevice = bleSnapshot.discoveredDevice,
            latestTelemetry = bleSnapshot.latestTelemetry,
            packetStats = bleSnapshot.packetStats,
            monitoringState = monitoringState,
            latestEvent = latestEvent,
            emergencyContact = contact
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun connectBle() {
        viewModelScope.launch {
            bleWearableClient.connect()
        }
    }

    fun disconnectBle() {
        viewModelScope.launch {
            bleWearableClient.disconnect()
        }
    }

    fun startMonitoring() {
        viewModelScope.launch {
            monitoringController.startMonitoring()
        }
    }

    fun stopMonitoring() {
        viewModelScope.launch {
            monitoringController.stopMonitoring()
        }
    }

    class Factory(
        private val bleWearableClient: BleWearableClient,
        private val monitoringController: MonitoringController,
        private val eventHistoryRepository: EventHistoryRepository,
        private val emergencyContactRepository: EmergencyContactRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(
                bleWearableClient = bleWearableClient,
                monitoringController = monitoringController,
                eventHistoryRepository = eventHistoryRepository,
                emergencyContactRepository = emergencyContactRepository
            ) as T
        }
    }
}
