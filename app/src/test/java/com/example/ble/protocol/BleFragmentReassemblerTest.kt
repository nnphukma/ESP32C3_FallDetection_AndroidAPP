package com.example.ble.protocol

import com.example.ble.BleConstants
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BleFragmentReassemblerTest {

    @Test
    fun `reassembles one-fragment frame for large MTU`() {
        val reassembler = BleFragmentReassembler()
        val payload = BleProtocolV2DecoderTest.buildProtocolV2Payload(sequence = 101L)
        val frame = buildFrame(
            frameId = 7,
            fragmentIndex = 0,
            totalFragments = 1,
            chunk = payload
        )

        val result = reassembler.feed(frame)
        assertTrue(result is BleFragmentReassembler.ReassemblyResult.Complete)
        val complete = result as BleFragmentReassembler.ReassemblyResult.Complete
        assertEquals(7, complete.frameId)
        assertArrayEquals(payload, complete.payload)
        assertEquals(0, reassembler.activeFrameCount)
    }

    @Test
    fun `reassembles five-fragment frame matching default MTU 23`() {
        val reassembler = BleFragmentReassembler()
        val payload = BleProtocolV2DecoderTest.buildProtocolV2Payload(
            sequence = 555L,
            state = FallState.FALL_CONFIRMED.code,
            event = FallEventType.FALL_DETECTED.code,
            batteryVoltageMv = 3810,
            batteryPercent = 64
        )
        val fragments = fragmentPayload(payload, frameId = 1024, maxChunkSize = 14)
        assertEquals(5, fragments.size)

        for (i in 0 until 4) {
            val res = reassembler.feed(fragments[i])
            assertTrue(res is BleFragmentReassembler.ReassemblyResult.Incomplete)
            val inc = res as BleFragmentReassembler.ReassemblyResult.Incomplete
            assertEquals(i + 1, inc.receivedFragments)
            assertEquals(5, inc.totalFragments)
        }

        val finalResult = reassembler.feed(fragments[4])
        assertTrue(finalResult is BleFragmentReassembler.ReassemblyResult.Complete)
        val assembled = (finalResult as BleFragmentReassembler.ReassemblyResult.Complete).payload
        assertArrayEquals(payload, assembled)

        // End-to-end check with Protocol V2 decoder
        val decoded = BleProtocolV2Decoder().decode(assembled)
        assertTrue(decoded is BleProtocolV2Decoder.DecodeResult.Success)
        val telemetry = (decoded as BleProtocolV2Decoder.DecodeResult.Success).telemetry
        assertEquals(555L, telemetry.sequence)
        assertEquals(FallState.FALL_CONFIRMED, telemetry.fallStatus.state)
        assertEquals(FallEventType.FALL_DETECTED, telemetry.fallStatus.event)
        assertEquals(3810, telemetry.batteryStatus.voltageMv)
        assertEquals(64, telemetry.batteryStatus.percent)
    }

    @Test
    fun `reassembles out-of-order fragments accurately`() {
        val reassembler = BleFragmentReassembler()
        val payload = BleProtocolV2DecoderTest.buildProtocolV2Payload(sequence = 88L)
        val fragments = fragmentPayload(payload, frameId = 12, maxChunkSize = 14)

        val order = listOf(2, 0, 4, 1, 3)
        for (step in 0 until 4) {
            val res = reassembler.feed(fragments[order[step]])
            assertTrue(res is BleFragmentReassembler.ReassemblyResult.Incomplete)
        }

        val complete = reassembler.feed(fragments[order[4]])
        assertTrue(complete is BleFragmentReassembler.ReassemblyResult.Complete)
        assertArrayEquals(payload, (complete as BleFragmentReassembler.ReassemblyResult.Complete).payload)
    }

    @Test
    fun `detects duplicate fragment without corrupting reassembly`() {
        val reassembler = BleFragmentReassembler()
        val payload = BleProtocolV2DecoderTest.buildProtocolV2Payload(sequence = 20L)
        val fragments = fragmentPayload(payload, frameId = 5, maxChunkSize = 14)

        assertTrue(reassembler.feed(fragments[0]) is BleFragmentReassembler.ReassemblyResult.Incomplete)
        assertTrue(reassembler.feed(fragments[1]) is BleFragmentReassembler.ReassemblyResult.Incomplete)

        val duplicate = reassembler.feed(fragments[1])
        assertTrue(duplicate is BleFragmentReassembler.ReassemblyResult.DuplicateFragment)
        assertEquals(1, (duplicate as BleFragmentReassembler.ReassemblyResult.DuplicateFragment).fragmentIndex)

        assertTrue(reassembler.feed(fragments[2]) is BleFragmentReassembler.ReassemblyResult.Incomplete)
        assertTrue(reassembler.feed(fragments[3]) is BleFragmentReassembler.ReassemblyResult.Incomplete)

        val complete = reassembler.feed(fragments[4])
        assertTrue(complete is BleFragmentReassembler.ReassemblyResult.Complete)
        assertArrayEquals(payload, (complete as BleFragmentReassembler.ReassemblyResult.Complete).payload)
    }

    @Test
    fun `missing fragment never emits complete payload`() {
        val reassembler = BleFragmentReassembler()
        val payload = BleProtocolV2DecoderTest.buildProtocolV2Payload(sequence = 30L)
        val fragments = fragmentPayload(payload, frameId = 9, maxChunkSize = 14)

        listOf(0, 1, 2, 4).forEach { idx ->
            val res = reassembler.feed(fragments[idx])
            assertTrue(res is BleFragmentReassembler.ReassemblyResult.Incomplete)
        }
        assertEquals(1, reassembler.activeFrameCount)
    }

    @Test
    fun `rejects invalid frame magic`() {
        val reassembler = BleFragmentReassembler()
        val payload = BleProtocolV2DecoderTest.buildProtocolV2Payload(sequence = 1L)
        val badMagicFrame = buildFrame(
            magic = 0x5A.toByte(),
            frameId = 1,
            fragmentIndex = 0,
            totalFragments = 1,
            chunk = payload
        )

        val result = reassembler.feed(badMagicFrame)
        assertTrue(result is BleFragmentReassembler.ReassemblyResult.MalformedFrame)
        assertEquals(
            BleFragmentReassembler.MalformedReason.INVALID_MAGIC,
            (result as BleFragmentReassembler.ReassemblyResult.MalformedFrame).reason
        )
    }

    @Test
    fun `rejects invalid fragment index and invalid total fragment count`() {
        val reassembler = BleFragmentReassembler()
        val chunk = ByteArray(14) { 1 }

        val indexEqualTotal = buildFrame(frameId = 1, fragmentIndex = 5, totalFragments = 5, chunk = chunk)
        val res1 = reassembler.feed(indexEqualTotal)
        assertEquals(
            BleFragmentReassembler.MalformedReason.INVALID_FRAGMENT_INDEX,
            (res1 as BleFragmentReassembler.ReassemblyResult.MalformedFrame).reason
        )

        val indexAboveTotal = buildFrame(frameId = 1, fragmentIndex = 9, totalFragments = 5, chunk = chunk)
        val res2 = reassembler.feed(indexAboveTotal)
        assertEquals(
            BleFragmentReassembler.MalformedReason.INVALID_FRAGMENT_INDEX,
            (res2 as BleFragmentReassembler.ReassemblyResult.MalformedFrame).reason
        )

        val zeroTotal = buildFrame(frameId = 1, fragmentIndex = 0, totalFragments = 0, chunk = chunk)
        val res3 = reassembler.feed(zeroTotal)
        assertEquals(
            BleFragmentReassembler.MalformedReason.INVALID_FRAGMENT_COUNT,
            (res3 as BleFragmentReassembler.ReassemblyResult.MalformedFrame).reason
        )
    }

    @Test
    fun `mixed frame IDs never combine fragments across different frames`() {
        val reassembler = BleFragmentReassembler()
        val payloadA = BleProtocolV2DecoderTest.buildProtocolV2Payload(sequence = 100L)
        val payloadB = BleProtocolV2DecoderTest.buildProtocolV2Payload(sequence = 200L)

        val fragsA = fragmentPayload(payloadA, frameId = 10, maxChunkSize = 24) // 3 fragments
        val fragsB = fragmentPayload(payloadB, frameId = 11, maxChunkSize = 24) // 3 fragments

        // Interleave A and B
        assertTrue(reassembler.feed(fragsA[0]) is BleFragmentReassembler.ReassemblyResult.Incomplete)
        assertTrue(reassembler.feed(fragsB[0]) is BleFragmentReassembler.ReassemblyResult.Incomplete)
        assertTrue(reassembler.feed(fragsA[1]) is BleFragmentReassembler.ReassemblyResult.Incomplete)
        assertTrue(reassembler.feed(fragsB[1]) is BleFragmentReassembler.ReassemblyResult.Incomplete)

        val completeA = reassembler.feed(fragsA[2])
        assertTrue(completeA is BleFragmentReassembler.ReassemblyResult.Complete)
        assertEquals(10, (completeA as BleFragmentReassembler.ReassemblyResult.Complete).frameId)
        assertArrayEquals(payloadA, completeA.payload)

        val completeB = reassembler.feed(fragsB[2])
        assertTrue(completeB is BleFragmentReassembler.ReassemblyResult.Complete)
        assertEquals(11, (completeB as BleFragmentReassembler.ReassemblyResult.Complete).frameId)
        assertArrayEquals(payloadB, completeB.payload)
        assertEquals(0, reassembler.activeFrameCount)
    }

    @Test
    fun `cleans up stale incomplete frames and enforces bounded memory`() {
        var currentTimeMs = 1_000L
        val reassembler = BleFragmentReassembler(
            frameTimeoutMs = 500L,
            maxInFlightFrames = 2,
            clock = { currentTimeMs }
        )

        val payload1 = BleProtocolV2DecoderTest.buildProtocolV2Payload(sequence = 1L)
        val payload2 = BleProtocolV2DecoderTest.buildProtocolV2Payload(sequence = 2L)
        val payload3 = BleProtocolV2DecoderTest.buildProtocolV2Payload(sequence = 3L)

        // Start 2 incomplete frames -> hits maxInFlightFrames
        reassembler.feed(fragmentPayload(payload1, frameId = 1, maxChunkSize = 14)[0])
        reassembler.feed(fragmentPayload(payload2, frameId = 2, maxChunkSize = 14)[0])
        assertEquals(2, reassembler.activeFrameCount)

        // Starting a 3rd frame evicts oldest frame to keep memory bounded
        val evictedResult = reassembler.feed(fragmentPayload(payload3, frameId = 3, maxChunkSize = 14)[0])
        assertEquals(2, reassembler.activeFrameCount)
        assertEquals(1, evictedResult.discardedStaleFrames)

        // Advance time beyond frameTimeoutMs -> all remaining incomplete frames are purged
        currentTimeMs += 600L
        val purged = reassembler.purgeStaleFrames()
        assertEquals(2, purged)
        assertEquals(0, reassembler.activeFrameCount)
    }

    private fun fragmentPayload(
        payload: ByteArray,
        frameId: Int,
        maxChunkSize: Int
    ): List<ByteArray> {
        val total = (payload.size + maxChunkSize - 1) / maxChunkSize
        return (0 until total).map { index ->
            val start = index * maxChunkSize
            val end = minOf(start + maxChunkSize, payload.size)
            buildFrame(
                frameId = frameId,
                fragmentIndex = index,
                totalFragments = total,
                chunk = payload.copyOfRange(start, end)
            )
        }
    }

    private fun buildFrame(
        magic: Byte = BleConstants.FRAME_MAGIC,
        version: Int = BleConstants.PROTOCOL_VERSION,
        frameId: Int,
        fragmentIndex: Int,
        totalFragments: Int,
        chunk: ByteArray
    ): ByteArray {
        val frame = ByteArray(BleConstants.FRAME_HEADER_SIZE + chunk.size)
        frame[0] = magic
        frame[1] = version.toByte()
        frame[2] = (frameId and 0xFF).toByte()
        frame[3] = ((frameId ushr 8) and 0xFF).toByte()
        frame[4] = fragmentIndex.toByte()
        frame[5] = totalFragments.toByte()
        chunk.copyInto(frame, destinationOffset = BleConstants.FRAME_HEADER_SIZE)
        return frame
    }
}
