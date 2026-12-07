package com.example.ble

import android.Manifest
import android.os.Build
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlePermissionHelperTest {

    @Test
    fun `android 12 and newer requests only BLUETOOTH_SCAN and BLUETOOTH_CONNECT without Location`() {
        val perms = BlePermissionHelper.requiredRuntimePermissions(sdkInt = Build.VERSION_CODES.S)
        assertEquals(2, perms.size)
        assertTrue(perms.contains(Manifest.permission.BLUETOOTH_SCAN))
        assertTrue(perms.contains(Manifest.permission.BLUETOOTH_CONNECT))
        assertFalse(perms.contains(Manifest.permission.ACCESS_FINE_LOCATION))
        assertFalse(perms.contains(Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    @Test
    fun `android 8 to 11 requests legacy Location permission required for BLE scanning`() {
        val permsApi26 = BlePermissionHelper.requiredRuntimePermissions(sdkInt = Build.VERSION_CODES.O)
        val permsApi30 = BlePermissionHelper.requiredRuntimePermissions(sdkInt = Build.VERSION_CODES.R)
        assertEquals(listOf(Manifest.permission.ACCESS_FINE_LOCATION), permsApi26.toList())
        assertEquals(listOf(Manifest.permission.ACCESS_FINE_LOCATION), permsApi30.toList())
    }
}
