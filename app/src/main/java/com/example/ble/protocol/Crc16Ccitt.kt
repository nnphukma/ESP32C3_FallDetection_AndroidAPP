package com.example.ble.protocol

/**
 * CRC16-CCITT (FALSE) implementation matching firmware `BleProtocol::crc16Ccitt`:
 * - Polynomial: 0x1021
 * - Initial value: 0xFFFF
 * - No input/output reflection, no final XOR
 * - Known check value for ASCII "123456789": 0x29B1
 */
object Crc16Ccitt {
    private const val INITIAL_VALUE = 0xFFFF
    private const val POLYNOMIAL = 0x1021

    fun compute(data: ByteArray, offset: Int = 0, length: Int = data.size - offset): Int {
        require(offset >= 0 && length >= 0 && offset + length <= data.size) {
            "Invalid range: offset=$offset, length=$length, size=${data.size}"
        }

        var crc = INITIAL_VALUE
        for (i in offset until offset + length) {
            crc = crc xor ((data[i].toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if ((crc and 0x8000) != 0) {
                    ((crc shl 1) xor POLYNOMIAL) and 0xFFFF
                } else {
                    (crc shl 1) and 0xFFFF
                }
            }
        }
        return crc and 0xFFFF
    }
}
