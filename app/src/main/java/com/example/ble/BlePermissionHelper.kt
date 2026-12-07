package com.example.ble

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Resolves and verifies runtime BLE permissions across Android 8.0+ (API 26+).
 *
 * - Android 12+ (API 31+): requests only BLUETOOTH_SCAN and BLUETOOTH_CONNECT
 *   (BLUETOOTH_SCAN declares `neverForLocation`, so Location is never requested).
 * - Android 8.0–11 (API 26–30): BLUETOOTH/BLUETOOTH_ADMIN are install-time, while
 *   OS BLE scanning requires runtime Location permission (FINE on API 29–30, COARSE/FINE on 26–28).
 */
object BlePermissionHelper {

    fun requiredRuntimePermissions(sdkInt: Int = Build.VERSION.SDK_INT): Array<String> {
        return if (sdkInt >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    fun hasBleScanPermissions(context: Context, sdkInt: Int = Build.VERSION.SDK_INT): Boolean {
        return if (sdkInt >= Build.VERSION_CODES.S) {
            isGranted(context, Manifest.permission.BLUETOOTH_SCAN)
        } else {
            val legacyBt = isGranted(context, Manifest.permission.BLUETOOTH) &&
                isGranted(context, Manifest.permission.BLUETOOTH_ADMIN)
            val locationGranted = if (sdkInt >= Build.VERSION_CODES.Q) {
                isGranted(context, Manifest.permission.ACCESS_FINE_LOCATION)
            } else {
                isGranted(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
                    isGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            legacyBt && locationGranted
        }
    }

    fun hasBleConnectPermissions(context: Context, sdkInt: Int = Build.VERSION.SDK_INT): Boolean {
        return if (sdkInt >= Build.VERSION_CODES.S) {
            isGranted(context, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            isGranted(context, Manifest.permission.BLUETOOTH)
        }
    }

    fun hasAllRequiredBlePermissions(context: Context, sdkInt: Int = Build.VERSION.SDK_INT): Boolean {
        return hasBleScanPermissions(context, sdkInt) && hasBleConnectPermissions(context, sdkInt)
    }

    private fun isGranted(context: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) ==
            PackageManager.PERMISSION_GRANTED
    }
}
