package com.example

import com.example.ble.UnimplementedBleWearableClient
import com.example.domain.model.BleConnectionState
import com.example.domain.model.MonitoringState
import com.example.domain.validation.EmergencyContactValidator
import com.example.monitoring.LocalMonitoringController
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmergencyContactValidatorTest {

    @Test
    fun `valid name and international phone pass validation`() {
        val result = EmergencyContactValidator.validate("  Jane Doe ", " +1 (555) 123-4567 ")
        assertTrue(result.isValid)
        assertEquals("Jane Doe", result.normalizedName)
        assertEquals("+15551234567", result.normalizedPhone)
    }

    @Test
    fun `empty name and short phone fail validation`() {
        val result = EmergencyContactValidator.validate("   ", "123")
        assertFalse(result.isValid)
        assertEquals(EmergencyContactValidator.NameError.EMPTY, result.nameError)
        assertEquals(EmergencyContactValidator.PhoneError.INVALID_FORMAT, result.phoneError)
    }

    @Test
    fun `monitoring controller toggles state without inventing BLE connection`() = runTest {
        val bleClient = UnimplementedBleWearableClient()
        val controller = LocalMonitoringController(bleClient)

        assertTrue(controller.monitoringState.value is MonitoringState.Idle)
        assertEquals(BleConnectionState.Disconnected, bleClient.connectionState.value)

        controller.startMonitoring()
        assertTrue(controller.monitoringState.value is MonitoringState.Active)
        assertEquals(BleConnectionState.Disconnected, bleClient.connectionState.value)

        controller.stopMonitoring()
        assertTrue(controller.monitoringState.value is MonitoringState.Idle)
    }
}
