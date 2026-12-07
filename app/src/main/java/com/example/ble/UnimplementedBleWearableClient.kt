package com.example.ble

import com.example.ble.protocol.BlePacketStats
import com.example.ble.protocol.BleTelemetry
import com.example.domain.model.BleConnectionState
import com.example.domain.model.BleDiscoveredDevice
import com.example.domain.model.BleScanState
import com.example.domain.model.EmergencyEventType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow

/**
 * No-op placeholder implementation of [BleWearableClient], retained for isolated unit tests
 * that verify monitoring controller transitions without hardware BLE dependencies.
 */
class UnimplementedBleWearableClient : BleWearableClient {

    private val _connectionState = MutableStateFlow<BleConnectionState>(BleConnectionState.Disconnected)
    override val connectionState: StateFlow<BleConnectionState> = _connectionState.asStateFlow()

    private val _scanState = MutableStateFlow<BleScanState>(BleScanState.Idle)
    override val scanState: StateFlow<BleScanState> = _scanState.asStateFlow()

    private val _discoveredDevice = MutableStateFlow<BleDiscoveredDevice?>(null)
    override val discoveredDevice: StateFlow<BleDiscoveredDevice?> = _discoveredDevice.asStateFlow()

    private val _latestTelemetry = MutableStateFlow<BleTelemetry?>(null)
    override val latestTelemetry: StateFlow<BleTelemetry?> = _latestTelemetry.asStateFlow()

    private val _packetStats = MutableStateFlow(BlePacketStats())
    override val packetStats: StateFlow<BlePacketStats> = _packetStats.asStateFlow()

    override val incomingEvents: Flow<EmergencyEventType> = emptyFlow()

    override suspend fun startScan() {
        _scanState.value = BleScanState.Idle
    }

    override suspend fun stopScan() {
        _scanState.value = BleScanState.Idle
    }

    override suspend fun connect() {
        _connectionState.value = BleConnectionState.Disconnected
    }

    override suspend fun disconnect() {
        _connectionState.value = BleConnectionState.Disconnected
        _scanState.value = BleScanState.Idle
    }
}
