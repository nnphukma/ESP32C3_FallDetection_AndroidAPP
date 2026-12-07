package com.example.ble.protocol

import com.example.ble.BleConstants
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BleProtocolV2DecoderTest {

    private val decoder = BleProtocolV2Decoder(clock = { 1_700_000_000_000L })

    @Test
    fun `crc16 ccitt matches standard test vector 123456789`() {
        val vector = "123456789".toByteArray(Charsets.US_ASCII)
        assertEquals(0x29B1, Crc16Ccitt.compute(vector))
    }

    @Test
    fun `valid payload passes crc validation and decodes all fields accurately`() {
        val payload = buildProtocolV2Payload(
            sequence = 0x8000_0042L,
            timestampMs = 123_456_789L,
            accelXRaw = 125,
            accelYRaw = -250,
            accelZRaw = 980,
            gyroXRaw = 15,
            gyroYRaw = -32,
            gyroZRaw = 450,
            accelX = 110,
            accelY = -240,
            accelZ = 995,
            gyroX = 12,
            gyroY = -30,
            gyroZ = 445,
            accelMagRaw = 1020,
            gyroMagRaw = 452,
            postureAngle = 1234,
            flags = 0b1010_0101,
            state = FallState.ALARM_COUNTDOWN.code,
            event = FallEventType.COUNTDOWN_STARTED.code,
            stateElapsedMs = 1_500L,
            postureElapsedMs = 800L,
            stillnessElapsedMs = 2_200L,
            countdownRemainingMs = 9_500L,
            droppedPackets = 7L,
            batteryVoltageMv = 3985,
            batteryPercent = 82
        )

        val result = decoder.decode(payload)
        assertTrue(result is BleProtocolV2Decoder.DecodeResult.Success)
        val telemetry = (result as BleProtocolV2Decoder.DecodeResult.Success).telemetry

        assertEquals(2, telemetry.protocolVersion)
        assertEquals(0x8000_0042L, telemetry.sequence)
        assertEquals(123_456_789L, telemetry.timestampMs)
        assertEquals(1_700_000_000_000L, telemetry.receivedAtEpochMillis)

        assertEquals(0.125f, telemetry.sensorData.accelXRawG, 1e-5f)
        assertEquals(-0.250f, telemetry.sensorData.accelYRawG, 1e-5f)
        assertEquals(0.980f, telemetry.sensorData.accelZRawG, 1e-5f)
        assertEquals(1.5f, telemetry.sensorData.gyroXRawDps, 1e-5f)
        assertEquals(-3.2f, telemetry.sensorData.gyroYRawDps, 1e-5f)
        assertEquals(45.0f, telemetry.sensorData.gyroZRawDps, 1e-5f)

        assertEquals(0.110f, telemetry.sensorData.accelXG, 1e-5f)
        assertEquals(-0.240f, telemetry.sensorData.accelYG, 1e-5f)
        assertEquals(0.995f, telemetry.sensorData.accelZG, 1e-5f)
        assertEquals(1.2f, telemetry.sensorData.gyroXDps, 1e-5f)
        assertEquals(-3.0f, telemetry.sensorData.gyroYDps, 1e-5f)
        assertEquals(44.5f, telemetry.sensorData.gyroZDps, 1e-5f)

        assertEquals(1.020f, telemetry.sensorData.accelMagnitudeRawG, 1e-5f)
        assertEquals(45.2f, telemetry.sensorData.gyroMagnitudeRawDps, 1e-5f)
        assertEquals(12.34f, telemetry.sensorData.postureAngleDeg, 1e-5f)

        assertEquals(FallState.ALARM_COUNTDOWN, telemetry.fallStatus.state)
        assertEquals(FallEventType.COUNTDOWN_STARTED, telemetry.fallStatus.event)
        assertEquals(1_500L, telemetry.fallStatus.stateElapsedMs)
        assertEquals(800L, telemetry.fallStatus.postureElapsedMs)
        assertEquals(2_200L, telemetry.fallStatus.stillnessElapsedMs)
        assertEquals(9_500L, telemetry.fallStatus.countdownRemainingMs)
        assertEquals(7L, telemetry.droppedPackets)

        assertEquals(3985, telemetry.batteryStatus.voltageMv)
        assertEquals(3.985f, telemetry.batteryStatus.voltageVolts, 1e-5f)
        assertEquals(82, telemetry.batteryStatus.percent)
    }

    @Test
    fun `modified payload fails crc validation`() {
        val payload = buildProtocolV2Payload(sequence = 10L)
        payload[12] = (payload[12].toInt() xor 0x01).toByte()

        val result = decoder.decode(payload)
        assertTrue(result is BleProtocolV2Decoder.DecodeResult.CrcMismatch)
    }

    @Test
    fun `decodes negative signed int16 sensor values accurately`() {
        val payload = buildProtocolV2Payload(
            accelXRaw = -1000,
            accelYRaw = -16384,
            accelZRaw = Short.MIN_VALUE,
            gyroXRaw = -1,
            gyroYRaw = -2505,
            gyroZRaw = Short.MIN_VALUE,
            accelX = -500,
            accelY = -1234,
            accelZ = -9999,
            gyroX = -100,
            gyroY = -1800,
            gyroZ = -32767,
            accelMagRaw = -100,
            gyroMagRaw = -50,
            postureAngle = -4525
        )

        val result = decoder.decode(payload) as BleProtocolV2Decoder.DecodeResult.Success
        val s = result.telemetry.sensorData

        assertEquals(-1.0f, s.accelXRawG, 1e-5f)
        assertEquals(-16.384f, s.accelYRawG, 1e-5f)
        assertEquals(-32.768f, s.accelZRawG, 1e-5f)
        assertEquals(-0.1f, s.gyroXRawDps, 1e-5f)
        assertEquals(-250.5f, s.gyroYRawDps, 1e-5f)
        assertEquals(-3276.8f, s.gyroZRawDps, 1e-5f)
        assertEquals(-0.500f, s.accelXG, 1e-5f)
        assertEquals(-1.234f, s.accelYG, 1e-5f)
        assertEquals(-9.999f, s.accelZG, 1e-5f)
        assertEquals(-10.0f, s.gyroXDps, 1e-5f)
        assertEquals(-180.0f, s.gyroYDps, 1e-5f)
        assertEquals(-3276.7f, s.gyroZDps, 1e-5f)
        assertEquals(-0.100f, s.accelMagnitudeRawG, 1e-5f)
        assertEquals(-5.0f, s.gyroMagnitudeRawDps, 1e-5f)
        assertEquals(-45.25f, s.postureAngleDeg, 1e-5f)
    }

    @Test
    fun `decodes each individual flag bit and all flags combined`() {
        for (bit in 0..7) {
            val payload = buildProtocolV2Payload(flags = 1 shl bit)
            val flags = (decoder.decode(payload) as BleProtocolV2Decoder.DecodeResult.Success)
                .telemetry.fallStatus.flags

            assertEquals(bit == 0, flags.postureValid)
            assertEquals(bit == 1, flags.freeFallCondition)
            assertEquals(bit == 2, flags.freeFallTrigger)
            assertEquals(bit == 3, flags.impactTrigger)
            assertEquals(bit == 4, flags.rotationTrigger)
            assertEquals(bit == 5, flags.postureCondition)
            assertEquals(bit == 6, flags.postureConfirmed)
            assertEquals(bit == 7, flags.stillnessCondition)
            assertEquals(1 shl bit, flags.rawByte)
        }

        val allOff = (decoder.decode(buildProtocolV2Payload(flags = 0x00))
            as BleProtocolV2Decoder.DecodeResult.Success).telemetry.fallStatus.flags
        assertFalse(allOff.postureValid)
        assertFalse(allOff.stillnessCondition)

        val allOn = (decoder.decode(buildProtocolV2Payload(flags = 0xFF))
            as BleProtocolV2Decoder.DecodeResult.Success).telemetry.fallStatus.flags
        assertTrue(allOn.postureValid && allOn.freeFallCondition && allOn.freeFallTrigger &&
            allOn.impactTrigger && allOn.rotationTrigger && allOn.postureCondition &&
            allOn.postureConfirmed && allOn.stillnessCondition)
    }

    @Test
    fun `decodes battery voltage as unsigned uint16 and percent as uint8`() {
        val highVoltagePayload = buildProtocolV2Payload(
            batteryVoltageMv = 42000, // > 32767 to verify unsigned uint16 decoding
            batteryPercent = 100
        )
        val highResult = (decoder.decode(highVoltagePayload)
            as BleProtocolV2Decoder.DecodeResult.Success).telemetry.batteryStatus
        assertEquals(42000, highResult.voltageMv)
        assertEquals(42.0f, highResult.voltageVolts, 1e-5f)
        assertEquals(100, highResult.percent)

        val emptyPayload = buildProtocolV2Payload(batteryVoltageMv = 3300, batteryPercent = 0)
        val emptyResult = (decoder.decode(emptyPayload)
            as BleProtocolV2Decoder.DecodeResult.Success).telemetry.batteryStatus
        assertEquals(3300, emptyResult.voltageMv)
        assertEquals(0, emptyResult.percent)
    }

    @Test
    fun `decodes all known fall states and fall event types`() {
        val expectedStates = listOf(
            0 to FallState.CALIBRATING,
            1 to FallState.NORMAL_MONITOR,
            2 to FallState.EVENT_CANDIDATE,
            3 to FallState.POSTURE_VERIFY,
            4 to FallState.INACTIVITY_VERIFY,
            5 to FallState.ALARM_COUNTDOWN,
            6 to FallState.FALL_CONFIRMED,
            7 to FallState.MANUAL_SOS
        )
        expectedStates.forEach { (code, expected) ->
            val payload = buildProtocolV2Payload(state = code)
            val status = (decoder.decode(payload) as BleProtocolV2Decoder.DecodeResult.Success)
                .telemetry.fallStatus
            assertEquals(expected, status.state)
            assertEquals(code, status.rawStateCode)
        }

        val expectedEvents = listOf(
            0 to FallEventType.NONE,
            1 to FallEventType.BASELINE_READY,
            2 to FallEventType.BTN_SOS_PRESSED,
            3 to FallEventType.BTN_CANCEL_PRESSED,
            4 to FallEventType.CANDIDATE_STARTED,
            5 to FallEventType.POSTURE_CONFIRMED,
            6 to FallEventType.COUNTDOWN_STARTED,
            7 to FallEventType.FALL_DETECTED,
            8 to FallEventType.MANUAL_SOS_TRIGGERED,
            9 to FallEventType.ALERT_CANCELLED,
            10 to FallEventType.CANDIDATE_REJECTED
        )
        expectedEvents.forEach { (code, expected) ->
            val payload = buildProtocolV2Payload(event = code)
            val status = (decoder.decode(payload) as BleProtocolV2Decoder.DecodeResult.Success)
                .telemetry.fallStatus
            assertEquals(expected, status.event)
            assertEquals(code, status.rawEventCode)
        }
    }

    @Test
    fun `safely handles unknown state and event values without crashing`() {
        val payload = buildProtocolV2Payload(state = 99, event = 250)
        val result = decoder.decode(payload)
        assertTrue(result is BleProtocolV2Decoder.DecodeResult.Success)

        val status = (result as BleProtocolV2Decoder.DecodeResult.Success).telemetry.fallStatus
        assertEquals(FallState.UNKNOWN, status.state)
        assertEquals(99, status.rawStateCode)
        assertEquals(FallEventType.UNKNOWN, status.event)
        assertEquals(250, status.rawEventCode)
    }

    @Test
    fun `rejects invalid payload lengths`() {
        listOf(0, 1, 66, 68, 128).forEach { length ->
            val result = decoder.decode(ByteArray(length))
            assertTrue(
                "Expected InvalidLength for size=$length",
                result is BleProtocolV2Decoder.DecodeResult.InvalidLength
            )
            assertEquals(length, (result as BleProtocolV2Decoder.DecodeResult.InvalidLength).actualLength)
        }
    }

    @Test
    fun `rejects unsupported protocol versions`() {
        listOf(0, 1, 3, 255).forEach { unsupportedVersion ->
            val payload = buildProtocolV2Payload(version = unsupportedVersion)
            val result = decoder.decode(payload)
            assertTrue(
                "Expected UnsupportedVersion for version=$unsupportedVersion",
                result is BleProtocolV2Decoder.DecodeResult.UnsupportedVersion
            )
            assertEquals(
                unsupportedVersion,
                (result as BleProtocolV2Decoder.DecodeResult.UnsupportedVersion).version
            )
        }
    }

    @Test
    fun `rejects invalid crc even when crc field is corrupted`() {
        val payload = buildProtocolV2Payload(sequence = 42L)
        payload[BleConstants.PAYLOAD_SIZE - 1] =
            (payload[BleConstants.PAYLOAD_SIZE - 1].toInt() xor 0xFF).toByte()

        val result = decoder.decode(payload)
        assertTrue(result is BleProtocolV2Decoder.DecodeResult.CrcMismatch)
    }

    companion object {
        fun buildProtocolV2Payload(
            version: Int = BleConstants.PROTOCOL_VERSION,
            sequence: Long = 1L,
            timestampMs: Long = 1000L,
            accelXRaw: Short = 0,
            accelYRaw: Short = 0,
            accelZRaw: Short = 1000,
            gyroXRaw: Short = 0,
            gyroYRaw: Short = 0,
            gyroZRaw: Short = 0,
            accelX: Short = 0,
            accelY: Short = 0,
            accelZ: Short = 1000,
            gyroX: Short = 0,
            gyroY: Short = 0,
            gyroZ: Short = 0,
            accelMagRaw: Short = 1000,
            gyroMagRaw: Short = 0,
            postureAngle: Short = 0,
            flags: Int = 0,
            state: Int = FallState.NORMAL_MONITOR.code,
            event: Int = FallEventType.NONE.code,
            stateElapsedMs: Long = 0L,
            postureElapsedMs: Long = 0L,
            stillnessElapsedMs: Long = 0L,
            countdownRemainingMs: Long = 0L,
            droppedPackets: Long = 0L,
            batteryVoltageMv: Int = 4000,
            batteryPercent: Int = 90
        ): ByteArray {
            val buffer = ByteBuffer.allocate(BleConstants.PAYLOAD_SIZE)
                .order(ByteOrder.LITTLE_ENDIAN)

            buffer.put(version.toByte())
            buffer.putInt(sequence.toInt())
            buffer.putInt(timestampMs.toInt())

            buffer.putShort(accelXRaw)
            buffer.putShort(accelYRaw)
            buffer.putShort(accelZRaw)
            buffer.putShort(gyroXRaw)
            buffer.putShort(gyroYRaw)
            buffer.putShort(gyroZRaw)

            buffer.putShort(accelX)
            buffer.putShort(accelY)
            buffer.putShort(accelZ)
            buffer.putShort(gyroX)
            buffer.putShort(gyroY)
            buffer.putShort(gyroZ)

            buffer.putShort(accelMagRaw)
            buffer.putShort(gyroMagRaw)
            buffer.putShort(postureAngle)

            buffer.put(flags.toByte())
            buffer.put(state.toByte())
            buffer.put(event.toByte())

            buffer.putInt(stateElapsedMs.toInt())
            buffer.putInt(postureElapsedMs.toInt())
            buffer.putInt(stillnessElapsedMs.toInt())
            buffer.putInt(countdownRemainingMs.toInt())
            buffer.putInt(droppedPackets.toInt())

            buffer.putShort(batteryVoltageMv.toShort())
            buffer.put(batteryPercent.toByte())

            val bytes = buffer.array()
            val crc = Crc16Ccitt.compute(bytes, offset = 0, length = BleConstants.PAYLOAD_SIZE - 2)
            bytes[BleConstants.PAYLOAD_SIZE - 2] = (crc and 0xFF).toByte()
            bytes[BleConstants.PAYLOAD_SIZE - 1] = ((crc ushr 8) and 0xFF).toByte()
            return bytes
        }
    }
}
