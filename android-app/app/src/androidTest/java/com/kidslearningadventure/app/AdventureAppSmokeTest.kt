package com.kidslearningadventure.app

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AdventureAppSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appManifestRequestsZeroNetworkOrSensitivePermissions() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val packageInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS,
        )
        val requested = packageInfo.requestedPermissions?.toSet().orEmpty()

        assertFalse("Offline app must not request INTERNET", Manifest.permission.INTERNET in requested)
        assertFalse(
            "Offline app must not request ACCESS_NETWORK_STATE",
            Manifest.permission.ACCESS_NETWORK_STATE in requested,
        )
        assertFalse("App must not request CAMERA", Manifest.permission.CAMERA in requested)
        assertFalse("App must not request RECORD_AUDIO", Manifest.permission.RECORD_AUDIO in requested)
        assertFalse(
            "App must not request ACCESS_FINE_LOCATION",
            Manifest.permission.ACCESS_FINE_LOCATION in requested,
        )
    }

    @Test
    fun appLaunchesFromSplashToHomeScreenWithCoreButtonsVisible() {
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Start Adventure").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("KiddoQuest").assertIsDisplayed()
        composeRule.onNodeWithText("Start Adventure").assertIsDisplayed()
        composeRule.onNodeWithText("Continue Adventure").assertIsDisplayed()
        composeRule.onNodeWithText("Level Map").assertIsDisplayed()
    }
}
