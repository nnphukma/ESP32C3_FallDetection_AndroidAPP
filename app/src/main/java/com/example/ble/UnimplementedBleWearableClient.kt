package com.example.ble

import com.example.domain.model.BleConnectionState
import com.example.domain.model.EmergencyEventType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow

/**
 * Milestone 1 placeholder implementation of [BleWearableClient].
 * Intentionally performs no BLE scanning, does not define UUIDs or packet formats,
 * and never emits simulated emergency events.
 */
class UnimplementedBleWearableClient : BleWearableClient {

    private val _connectionState = MutableStateFlow<BleConnectionState>(BleConnectionState.Disconnected)
    override val connectionState: StateFlow<BleConnectionState> = _connectionState.asStateFlow()

    override val incomingEvents: Flow<EmergencyEventType> = emptyFlow()

    override suspend fun connect() {
        _connectionState.value = BleConnectionState.Disconnected
    }

    override suspend fun disconnect() {
        _connectionState.value = BleConnectionState.Disconnected
    }
}
