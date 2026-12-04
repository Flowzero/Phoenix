package com.example.scratched

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Launches the actual Activity, including navigation, ViewModel and repositories.
 * Use a disposable fresh installation. Tests never clear user data or grant permissions.
 */
@RunWith(AndroidJUnit4::class)
class Lab1OnboardingSystemTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun requireFreshOnboarding() {
        assumeFalse("Requires unfinished onboarding",
            context.getSharedPreferences("scratch_onboarding", Context.MODE_PRIVATE)
                .getBoolean("onboarding_complete", false))
    }

    private fun waitForText(text: String) {
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test fun welcomeNavigatesToAbout() {
        requireFreshOnboarding()
        ActivityScenario.launch(MainActivity::class.java).use {
            waitForText("Get started")
            compose.onNodeWithText("Get started").performClick()
            waitForText("A little about the app")
            compose.onNodeWithText("A little about the app").assertIsDisplayed()
        }
    }

    // LAB1-S02: onboarding should be completed before main chat navigation is exposed.
    @Test fun historyNavigationIsHiddenDuringWelcome() {
        requireFreshOnboarding()
        ActivityScenario.launch(MainActivity::class.java).use {
            waitForText("Welcome!")
            compose.onNodeWithText("Welcome!").assertIsDisplayed()
            compose.onNodeWithText("Переписки").assertDoesNotExist()
        }
    }

    // LAB1-S03: an unsupported device needs an actionable explanation, not a blank screen.
    @Test fun unsupportedBleDeviceShowsExplanation() {
        requireFreshOnboarding()
        assumeFalse("Requires an Android device without the BLE feature",
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE))
        ActivityScenario.launch(MainActivity::class.java).use {
            waitForText("Get started")
            compose.onNodeWithText("Get started").performClick()
            waitForText("Continue")
            compose.onNodeWithText("Continue").performClick()
            waitForText("Bluetooth is not supported on this device")
            compose.onNodeWithText("Bluetooth is not supported on this device").assertIsDisplayed()
        }
    }
}
