package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Fall Detection System`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Fall Detection System", appName)
    }

    @Test
    fun `permission checker returns all four expected categories`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val app = context as FallDetectionApp
        val permissions = app.container.permissionChecker.checkAllPermissions()
        assertEquals(4, permissions.size)
        assertTrue(permissions.any { it.type == com.example.domain.model.AppPermissionType.BLUETOOTH })
        assertTrue(permissions.any { it.type == com.example.domain.model.AppPermissionType.LOCATION })
        assertTrue(permissions.any { it.type == com.example.domain.model.AppPermissionType.NOTIFICATIONS })
        assertTrue(permissions.any { it.type == com.example.domain.model.AppPermissionType.SMS })
    }
}
