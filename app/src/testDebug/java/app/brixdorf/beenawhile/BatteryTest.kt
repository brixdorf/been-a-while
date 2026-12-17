// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.ActivityManager
import android.app.Application
import android.content.Intent
import android.os.PowerManager
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Today's battery banner and the battery help, on a phone that isn't one of Google's. */
@OptIn(ExperimentalTestApi::class)
@Config(qualifiers = "w411dp-h891dp")
@RunWith(AndroidJUnit4::class)
class BatteryTest {
    private val composeTestRule = createAndroidComposeRule<MainActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<Application>()

    private val notificationsAllowed = object : ExternalResource() {
        override fun before() = shadowOf(app).grantPermissions(POST_NOTIFICATIONS)
    }

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(notificationsAllowed)
        .around(SetupDoneRule())
        .around(composeTestRule)

    private val banner = hasText("Reminders may not show up")
    private val allSet = "All set. Your phone won't stop this app to save battery."

    private fun waitFor(text: String) =
        composeTestRule.waitUntilExactlyOneExists(hasText(text), APP_START_MILLIS)

    /** As Android does it: the background permission, then the allowlist and its broadcast. */
    private fun batteryUse(unrestricted: Boolean, restricted: Boolean = false) {
        shadowOf(app.getSystemService(ActivityManager::class.java))
            .setBackgroundRestricted(restricted)
        shadowOf(app.getSystemService(PowerManager::class.java))
            .setIgnoringBatteryOptimizations(app.packageName, unrestricted)
        app.sendBroadcast(Intent("android.os.action.POWER_SAVE_WHITELIST_CHANGED"))
        composeTestRule.waitForIdle()
    }

    @Test
    fun banner_opensTheHelp_whichFollowsThePhonesSetting() {
        composeTestRule.waitUntilExactlyOneExists(banner, APP_START_MILLIS)
        composeTestRule.onNode(banner).performClick()
        waitFor("Come back here")

        batteryUse(unrestricted = true)
        waitFor(allSet)
        composeTestRule.onNodeWithText("Come back here").assertDoesNotExist()
        composeTestRule.onNodeWithText("Open battery settings").assertExists()

        // Both at once isn't what Android calls unrestricted.
        batteryUse(unrestricted = true, restricted = true)
        waitFor("Come back here")

        batteryUse(unrestricted = true)
        waitFor(allSet)
        pressBack()
        waitFor("Reveal")
        composeTestRule.onNode(banner).assertDoesNotExist()
    }

    @Test
    fun banner_closedOnce_staysAway() {
        composeTestRule.waitUntilExactlyOneExists(banner, APP_START_MILLIS)

        composeTestRule.onNodeWithContentDescription("Hide").performClick()
        composeTestRule.waitUntilDoesNotExist(banner, APP_START_MILLIS)
        composeTestRule.activityRule.scenario.recreate()

        waitFor("Reveal")
        composeTestRule.waitForIdle()
        composeTestRule.onNode(banner).assertDoesNotExist()
    }
}
