package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivityLaunchTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `main activity launches and renders home screen with BLE controls without crashing`() {
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            runCatching {
                composeRule.onNodeWithTag("ble_connection_card").assertExists()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("ble_connection_card").assertIsDisplayed()
        composeRule.onNodeWithTag("ble_connect_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ble_disconnect_button").performScrollTo().assertIsDisplayed()
    }
}
