package com.example.ble

import java.util.UUID

/**
 * Exact BLE GATT and Protocol V2 constants matching the ESP32-C3 firmware
 * (`src/ble/ble_data_service.h` and `src/ble/ble_data_protocol.h`).
 */
object BleConstants {
    const val DEVICE_NAME: String = "FallDetector_ESP32C3"

    val SERVICE_UUID: UUID = UUID.fromString("7c4c1000-8a3f-4c7d-a1f5-9b7f0c000001")
    val DATA_CHARACTERISTIC_UUID: UUID = UUID.fromString("7c4c1001-8a3f-4c7d-a1f5-9b7f0c000001")
    val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    const val PROTOCOL_VERSION: Int = 2
    const val PAYLOAD_SIZE: Int = 67
    const val FRAME_MAGIC: Byte = 0xA5.toByte()
    const val FRAME_HEADER_SIZE: Int = 6

    const val PREFERRED_MTU: Int = 247
    const val DEFAULT_MTU: Int = 23

    const val SCAN_TIMEOUT_MS: Long = 12_000L
    const val MTU_REQUEST_TIMEOUT_MS: Long = 2_000L
    const val UI_THROTTLE_INTERVAL_MS: Long = 100L
}
