package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ble.BleWearableClient
import com.example.domain.model.BleConnectionState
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
    val monitoringState: MonitoringState = MonitoringState.Idle,
    val latestEvent: EmergencyEvent? = null,
    val emergencyContact: EmergencyContact? = null
)

class HomeViewModel(
    private val bleWearableClient: BleWearableClient,
    private val monitoringController: MonitoringController,
    eventHistoryRepository: EventHistoryRepository,
    emergencyContactRepository: EmergencyContactRepository
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        bleWearableClient.connectionState,
        monitoringController.monitoringState,
        eventHistoryRepository.observeLatestEvent(),
        emergencyContactRepository.observeContact()
    ) { bleState, monitoringState, latestEvent, contact ->
        HomeUiState(
            bleConnectionState = bleState,
            monitoringState = monitoringState,
            latestEvent = latestEvent,
            emergencyContact = contact
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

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
