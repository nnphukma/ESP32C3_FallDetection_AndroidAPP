package com.example.monitoring

import com.example.ble.BleWearableClient
import com.example.domain.model.MonitoringState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Milestone 1 local monitoring state controller.
 * Manages UI monitoring state transitions without starting a background BLE service yet.
 */
class LocalMonitoringController(
    private val bleWearableClient: BleWearableClient
) : MonitoringController {

    private val _monitoringState = MutableStateFlow<MonitoringState>(MonitoringState.Idle)
    override val monitoringState: StateFlow<MonitoringState> = _monitoringState.asStateFlow()

    override suspend fun startMonitoring() {
        bleWearableClient.connect()
        _monitoringState.value = MonitoringState.Active(
            startedAtEpochMillis = System.currentTimeMillis()
        )
    }

    override suspend fun stopMonitoring() {
        bleWearableClient.disconnect()
        _monitoringState.value = MonitoringState.Idle
    }
}
