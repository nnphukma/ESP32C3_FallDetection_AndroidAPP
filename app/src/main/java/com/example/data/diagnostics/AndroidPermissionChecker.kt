package com.example.data.diagnostics

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.domain.model.AppPermissionType
import com.example.domain.model.PermissionStatusItem

/**
 * Inspects live Android OS permission states without triggering runtime permission prompts.
 */
class AndroidPermissionChecker(private val context: Context) {

    fun checkAllPermissions(): List<PermissionStatusItem> {
        return listOf(
            checkBluetoothPermission(),
            checkLocationPermission(),
            checkNotificationPermission(),
            checkSmsPermission()
        )
    }

    private fun checkBluetoothPermission(): PermissionStatusItem {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val scanGranted = isGranted(Manifest.permission.BLUETOOTH_SCAN)
            val connectGranted = isGranted(Manifest.permission.BLUETOOTH_CONNECT)
            PermissionStatusItem(
                type = AppPermissionType.BLUETOOTH,
                isGranted = scanGranted && connectGranted,
                detailText = "Nearby devices (BLE Scan & Connect)"
            )
        } else {
            val legacyGranted = isGranted(Manifest.permission.BLUETOOTH)
            PermissionStatusItem(
                type = AppPermissionType.BLUETOOTH,
                isGranted = legacyGranted,
                detailText = "Bluetooth access (Android 8–11)"
            )
        }
    }

    private fun checkLocationPermission(): PermissionStatusItem {
        val fineGranted = isGranted(Manifest.permission.ACCESS_FINE_LOCATION)
        val coarseGranted = isGranted(Manifest.permission.ACCESS_COARSE_LOCATION)
        val detail = when {
            fineGranted -> "Precise GPS location enabled"
            coarseGranted -> "Approximate location enabled"
            else -> "Required for GPS coordinates on alerts"
        }
        return PermissionStatusItem(
            type = AppPermissionType.LOCATION,
            isGranted = fineGranted || coarseGranted,
            detailText = detail
        )
    }

    private fun checkNotificationPermission(): PermissionStatusItem {
        val systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isGranted(Manifest.permission.POST_NOTIFICATIONS) && systemEnabled
        } else {
            systemEnabled
        }
        return PermissionStatusItem(
            type = AppPermissionType.NOTIFICATIONS,
            isGranted = granted,
            detailText = "Foreground monitoring & SOS alerts"
        )
    }

    private fun checkSmsPermission(): PermissionStatusItem {
        val smsGranted = isGranted(Manifest.permission.SEND_SMS)
        return PermissionStatusItem(
            type = AppPermissionType.SMS,
            isGranted = smsGranted,
            detailText = "Emergency SMS dispatch capability"
        )
    }

    private fun isGranted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) ==
            PackageManager.PERMISSION_GRANTED
    }
}
