package com.example.ble.protocol

import com.example.ble.BleConstants

/**
 * Pure Kotlin decoder for the 67-byte ESP32-C3 BLE Protocol V2 payload.
 *
 * Byte layout (little-endian):
 * - [0]      version (uint8)
 * - [1..4]   sequence (uint32)
 * - [5..8]   timestamp_ms (uint32)
 * - [9..14]  accelX/Y/Z_raw_g (3 x int16 / 1000)
 * - [15..20] gyroX/Y/Z_raw_dps (3 x int16 / 10)
 * - [21..26] accelX/Y/Z_g (3 x int16 / 1000)
 * - [27..32] gyroX/Y/Z_dps (3 x int16 / 10)
 * - [33..34] accelMagnitude_raw_g (int16 / 1000)
 * - [35..36] gyroMagnitude_raw_dps (int16 / 10)
 * - [37..38] postureAngle_deg (int16 / 100)
 * - [39]     flags (uint8 bit field)
 * - [40]     state (uint8)
 * - [41]     event (uint8)
 * - [42..45] stateElapsed_ms (uint32)
 * - [46..49] postureElapsed_ms (uint32)
 * - [50..53] stillnessElapsed_ms (uint32)
 * - [54..57] countdownRemaining_ms (uint32)
 * - [58..61] droppedPackets (uint32)
 * - [62..63] batteryVoltageMv (uint16)
 * - [64]     batteryPercent (uint8)
 * - [65..66] CRC16-CCITT (uint16, little-endian)
 */
class BleProtocolV2Decoder(
    private val clock: () -> Long = System::currentTimeMillis
) {

    sealed interface DecodeResult {
        data class Success(val telemetry: BleTelemetry) : DecodeResult
        data class InvalidLength(
            val actualLength: Int,
            val expectedLength: Int = BleConstants.PAYLOAD_SIZE
        ) : DecodeResult
        data class UnsupportedVersion(val version: Int) : DecodeResult
        data class CrcMismatch(val expectedCrc: Int, val computedCrc: Int) : DecodeResult
    }

    fun decode(payload: ByteArray): DecodeResult {
        if (payload.size != BleConstants.PAYLOAD_SIZE) {
            return DecodeResult.InvalidLength(actualLength = payload.size)
        }

        val version = readUInt8(payload, 0)
        if (version != BleConstants.PROTOCOL_VERSION) {
            return DecodeResult.UnsupportedVersion(version = version)
        }

        val crcOffset = BleConstants.PAYLOAD_SIZE - 2
        val expectedCrc = readUInt16Le(payload, crcOffset)
        val computedCrc = Crc16Ccitt.compute(payload, offset = 0, length = crcOffset)
        if (expectedCrc != computedCrc) {
            return DecodeResult.CrcMismatch(
                expectedCrc = expectedCrc,
                computedCrc = computedCrc
            )
        }

        var offset = 1
        val sequence = readUInt32Le(payload, offset); offset += 4
        val timestampMs = readUInt32Le(payload, offset); offset += 4

        val accelXRawG = readInt16Le(payload, offset) / 1000f; offset += 2
        val accelYRawG = readInt16Le(payload, offset) / 1000f; offset += 2
        val accelZRawG = readInt16Le(payload, offset) / 1000f; offset += 2
        val gyroXRawDps = readInt16Le(payload, offset) / 10f; offset += 2
        val gyroYRawDps = readInt16Le(payload, offset) / 10f; offset += 2
        val gyroZRawDps = readInt16Le(payload, offset) / 10f; offset += 2

        val accelXG = readInt16Le(payload, offset) / 1000f; offset += 2
        val accelYG = readInt16Le(payload, offset) / 1000f; offset += 2
        val accelZG = readInt16Le(payload, offset) / 1000f; offset += 2
        val gyroXDps = readInt16Le(payload, offset) / 10f; offset += 2
        val gyroYDps = readInt16Le(payload, offset) / 10f; offset += 2
        val gyroZDps = readInt16Le(payload, offset) / 10f; offset += 2

        val accelMagnitudeRawG = readInt16Le(payload, offset) / 1000f; offset += 2
        val gyroMagnitudeRawDps = readInt16Le(payload, offset) / 10f; offset += 2
        val postureAngleDeg = readInt16Le(payload, offset) / 100f; offset += 2

        val flagsByte = readUInt8(payload, offset); offset += 1
        val rawState = readUInt8(payload, offset); offset += 1
        val rawEvent = readUInt8(payload, offset); offset += 1

        val stateElapsedMs = readUInt32Le(payload, offset); offset += 4
        val postureElapsedMs = readUInt32Le(payload, offset); offset += 4
        val stillnessElapsedMs = readUInt32Le(payload, offset); offset += 4
        val countdownRemainingMs = readUInt32Le(payload, offset); offset += 4
        val droppedPackets = readUInt32Le(payload, offset); offset += 4

        val batteryVoltageMv = readUInt16Le(payload, offset); offset += 2
        val batteryPercent = readUInt8(payload, offset)

        val telemetry = BleTelemetry(
            protocolVersion = version,
            sequence = sequence,
            timestampMs = timestampMs,
            sensorData = BleSensorData(
                accelXRawG = accelXRawG,
                accelYRawG = accelYRawG,
                accelZRawG = accelZRawG,
                gyroXRawDps = gyroXRawDps,
                gyroYRawDps = gyroYRawDps,
                gyroZRawDps = gyroZRawDps,
                accelXG = accelXG,
                accelYG = accelYG,
                accelZG = accelZG,
                gyroXDps = gyroXDps,
                gyroYDps = gyroYDps,
                gyroZDps = gyroZDps,
                accelMagnitudeRawG = accelMagnitudeRawG,
                gyroMagnitudeRawDps = gyroMagnitudeRawDps,
                postureAngleDeg = postureAngleDeg
            ),
            fallStatus = BleFallStatus(
                state = FallState.fromCode(rawState),
                rawStateCode = rawState,
                event = FallEventType.fromCode(rawEvent),
                rawEventCode = rawEvent,
                flags = BleTelemetryFlags.fromByte(flagsByte),
                stateElapsedMs = stateElapsedMs,
                postureElapsedMs = postureElapsedMs,
                stillnessElapsedMs = stillnessElapsedMs,
                countdownRemainingMs = countdownRemainingMs
            ),
            droppedPackets = droppedPackets,
            batteryStatus = BleBatteryStatus(
                voltageMv = batteryVoltageMv,
                percent = batteryPercent
            ),
            receivedAtEpochMillis = clock()
        )

        return DecodeResult.Success(telemetry)
    }

    private fun readUInt8(data: ByteArray, offset: Int): Int =
        data[offset].toInt() and 0xFF

    private fun readInt16Le(data: ByteArray, offset: Int): Int {
        val low = data[offset].toInt() and 0xFF
        val high = data[offset + 1].toInt() and 0xFF
        return ((high shl 8) or low).toShort().toInt()
    }

    private fun readUInt16Le(data: ByteArray, offset: Int): Int {
        val low = data[offset].toInt() and 0xFF
        val high = data[offset + 1].toInt() and 0xFF
        return (high shl 8) or low
    }

    private fun readUInt32Le(data: ByteArray, offset: Int): Long {
        val b0 = data[offset].toLong() and 0xFFL
        val b1 = data[offset + 1].toLong() and 0xFFL
        val b2 = data[offset + 2].toLong() and 0xFFL
        val b3 = data[offset + 3].toLong() and 0xFFL
        return b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
    }
}
