package com.example.ble

import com.example.ble.protocol.BlePacketStats
import com.example.ble.protocol.BleTelemetry
import com.example.domain.model.BleConnectionState
import com.example.domain.model.BleDiscoveredDevice
import com.example.domain.model.BleScanState
import com.example.domain.model.EmergencyEventType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Contract for BLE communication with the ESP32-C3 wearable fall detection device.
 */
interface BleWearableClient {
    val connectionState: StateFlow<BleConnectionState>
    val scanState: StateFlow<BleScanState>
    val discoveredDevice: StateFlow<BleDiscoveredDevice?>
    val latestTelemetry: StateFlow<BleTelemetry?>
    val packetStats: StateFlow<BlePacketStats>
    val incomingEvents: Flow<EmergencyEventType>

    suspend fun startScan()
    suspend fun stopScan()
    suspend fun connect()
    suspend fun disconnect()
}
