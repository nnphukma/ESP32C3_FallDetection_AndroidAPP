package com.example.ble.protocol

import com.example.ble.BleConstants

/**
 * Stateful, bounded-memory reassembler for fragmented ESP32-C3 BLE notification frames.
 *
 * Frame layout:
 * - Offset 0 (1B): Magic = 0xA5
 * - Offset 1 (1B): Protocol version = 2
 * - Offset 2..3 (2B): Frame ID (uint16, little-endian)
 * - Offset 4 (1B): Fragment index (0-based)
 * - Offset 5 (1B): Total fragment count (1..PAYLOAD_SIZE)
 * - Offset 6..N: Fragment payload bytes
 *
 * Supports:
 * - Single-fragment frames (large MTU such as 247)
 * - Multi-fragment frames (default MTU 23 or intermediate MTU)
 * - Out-of-order fragments within the same frame ID
 * - Isolation between concurrent/mixed frame IDs (never combines different frame IDs)
 * - Duplicate fragment detection
 * - Automatic eviction of stale/incomplete frames with bounded buffer capacity
 */
class BleFragmentReassembler(
    private val expectedPayloadSize: Int = BleConstants.PAYLOAD_SIZE,
    private val expectedProtocolVersion: Int = BleConstants.PROTOCOL_VERSION,
    private val frameTimeoutMs: Long = DEFAULT_FRAME_TIMEOUT_MS,
    private val maxInFlightFrames: Int = DEFAULT_MAX_IN_FLIGHT_FRAMES,
    private val clock: () -> Long = System::currentTimeMillis
) {

    enum class MalformedReason {
        FRAME_TOO_SHORT,
        INVALID_MAGIC,
        UNSUPPORTED_VERSION,
        INVALID_FRAGMENT_COUNT,
        INVALID_FRAGMENT_INDEX,
        CONFLICTING_FRAGMENT_COUNT,
        INVALID_PAYLOAD_LENGTH
    }

    sealed interface ReassemblyResult {
        val discardedStaleFrames: Int

        data class Complete(
            val frameId: Int,
            val payload: ByteArray,
            override val discardedStaleFrames: Int = 0
        ) : ReassemblyResult {
            override fun equals(other: Any?): Boolean {
                if (this === other) return true
                if (other !is Complete) return false
                return frameId == other.frameId &&
                    payload.contentEquals(other.payload) &&
                    discardedStaleFrames == other.discardedStaleFrames
            }

            override fun hashCode(): Int {
                var result = frameId
                result = 31 * result + payload.contentHashCode()
                result = 31 * result + discardedStaleFrames
                return result
            }
        }

        data class Incomplete(
            val frameId: Int,
            val receivedFragments: Int,
            val totalFragments: Int,
            override val discardedStaleFrames: Int = 0
        ) : ReassemblyResult

        data class DuplicateFragment(
            val frameId: Int,
            val fragmentIndex: Int,
            override val discardedStaleFrames: Int = 0
        ) : ReassemblyResult

        data class MalformedFrame(
            val reason: MalformedReason,
            override val discardedStaleFrames: Int = 0
        ) : ReassemblyResult
    }

    private class FrameBuffer(
        val totalFragments: Int,
        val createdAtMs: Long,
        var lastUpdatedAtMs: Long,
        val fragments: Array<ByteArray?> = arrayOfNulls(totalFragments),
        var receivedCount: Int = 0,
        var totalPayloadBytes: Int = 0
    )

    private val inFlightFrames = LinkedHashMap<Int, FrameBuffer>()

    val activeFrameCount: Int
        get() = inFlightFrames.size

    fun feed(frame: ByteArray): ReassemblyResult {
        val now = clock()
        var discarded = purgeStaleInternal(now)

        if (frame.size <= BleConstants.FRAME_HEADER_SIZE) {
            return ReassemblyResult.MalformedFrame(
                reason = MalformedReason.FRAME_TOO_SHORT,
                discardedStaleFrames = discarded
            )
        }

        if (frame[0] != BleConstants.FRAME_MAGIC) {
            return ReassemblyResult.MalformedFrame(
                reason = MalformedReason.INVALID_MAGIC,
                discardedStaleFrames = discarded
            )
        }

        val version = frame[1].toInt() and 0xFF
        if (version != expectedProtocolVersion) {
            return ReassemblyResult.MalformedFrame(
                reason = MalformedReason.UNSUPPORTED_VERSION,
                discardedStaleFrames = discarded
            )
        }

        val frameId = (frame[2].toInt() and 0xFF) or ((frame[3].toInt() and 0xFF) shl 8)
        val fragmentIndex = frame[4].toInt() and 0xFF
        val totalFragments = frame[5].toInt() and 0xFF

        if (totalFragments < 1 || totalFragments > expectedPayloadSize) {
            return ReassemblyResult.MalformedFrame(
                reason = MalformedReason.INVALID_FRAGMENT_COUNT,
                discardedStaleFrames = discarded
            )
        }

        if (fragmentIndex >= totalFragments) {
            return ReassemblyResult.MalformedFrame(
                reason = MalformedReason.INVALID_FRAGMENT_INDEX,
                discardedStaleFrames = discarded
            )
        }

        val fragmentLength = frame.size - BleConstants.FRAME_HEADER_SIZE
        if (fragmentLength <= 0 || fragmentLength > expectedPayloadSize) {
            return ReassemblyResult.MalformedFrame(
                reason = MalformedReason.INVALID_PAYLOAD_LENGTH,
                discardedStaleFrames = discarded
            )
        }

        val fragmentPayload = frame.copyOfRange(BleConstants.FRAME_HEADER_SIZE, frame.size)

        // Fast path for single-fragment frames (e.g. negotiated MTU >= 76)
        if (totalFragments == 1) {
            inFlightFrames.remove(frameId)
            return if (fragmentPayload.size == expectedPayloadSize) {
                ReassemblyResult.Complete(
                    frameId = frameId,
                    payload = fragmentPayload,
                    discardedStaleFrames = discarded
                )
            } else {
                ReassemblyResult.MalformedFrame(
                    reason = MalformedReason.INVALID_PAYLOAD_LENGTH,
                    discardedStaleFrames = discarded
                )
            }
        }

        var buffer = inFlightFrames[frameId]
        if (buffer != null && buffer.totalFragments != totalFragments) {
            inFlightFrames.remove(frameId)
            return ReassemblyResult.MalformedFrame(
                reason = MalformedReason.CONFLICTING_FRAGMENT_COUNT,
                discardedStaleFrames = discarded + 1
            )
        }

        if (buffer == null) {
            // Enforce strict upper bound on concurrent in-flight frames to avoid unbounded memory growth
            while (inFlightFrames.size >= maxInFlightFrames) {
                val oldestKey = inFlightFrames.keys.firstOrNull() ?: break
                inFlightFrames.remove(oldestKey)
                discarded++
            }
            buffer = FrameBuffer(
                totalFragments = totalFragments,
                createdAtMs = now,
                lastUpdatedAtMs = now
            )
            inFlightFrames[frameId] = buffer
        }

        if (buffer.fragments[fragmentIndex] != null) {
            return ReassemblyResult.DuplicateFragment(
                frameId = frameId,
                fragmentIndex = fragmentIndex,
                discardedStaleFrames = discarded
            )
        }

        if (buffer.totalPayloadBytes + fragmentPayload.size > expectedPayloadSize) {
            inFlightFrames.remove(frameId)
            return ReassemblyResult.MalformedFrame(
                reason = MalformedReason.INVALID_PAYLOAD_LENGTH,
                discardedStaleFrames = discarded + 1
            )
        }

        buffer.fragments[fragmentIndex] = fragmentPayload
        buffer.receivedCount++
        buffer.totalPayloadBytes += fragmentPayload.size
        buffer.lastUpdatedAtMs = now

        if (buffer.receivedCount < buffer.totalFragments) {
            return ReassemblyResult.Incomplete(
                frameId = frameId,
                receivedFragments = buffer.receivedCount,
                totalFragments = buffer.totalFragments,
                discardedStaleFrames = discarded
            )
        }

        inFlightFrames.remove(frameId)
        if (buffer.totalPayloadBytes != expectedPayloadSize) {
            return ReassemblyResult.MalformedFrame(
                reason = MalformedReason.INVALID_PAYLOAD_LENGTH,
                discardedStaleFrames = discarded
            )
        }

        val assembled = ByteArray(expectedPayloadSize)
        var cursor = 0
        for (index in 0 until buffer.totalFragments) {
            val part = buffer.fragments[index]
                ?: return ReassemblyResult.MalformedFrame(
                    reason = MalformedReason.INVALID_PAYLOAD_LENGTH,
                    discardedStaleFrames = discarded
                )
            part.copyInto(assembled, destinationOffset = cursor)
            cursor += part.size
        }

        return ReassemblyResult.Complete(
            frameId = frameId,
            payload = assembled,
            discardedStaleFrames = discarded
        )
    }

    /**
     * Purges any incomplete frames whose age exceeds [frameTimeoutMs] and returns how many were discarded.
     */
    fun purgeStaleFrames(): Int = purgeStaleInternal(clock())

    fun reset() {
        inFlightFrames.clear()
    }

    private fun purgeStaleInternal(nowMs: Long): Int {
        var discarded = 0
        val iterator = inFlightFrames.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (nowMs - entry.value.lastUpdatedAtMs > frameTimeoutMs) {
                iterator.remove()
                discarded++
            }
        }
        return discarded
    }

    companion object {
        const val DEFAULT_FRAME_TIMEOUT_MS: Long = 500L
        const val DEFAULT_MAX_IN_FLIGHT_FRAMES: Int = 4
    }
}
