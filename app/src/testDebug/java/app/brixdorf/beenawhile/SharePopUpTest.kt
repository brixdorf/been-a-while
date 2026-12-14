// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.reminders.NotificationKind
import app.brixdorf.beenawhile.reminders.Notifications
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The share pop-up in the whole app. */
@OptIn(ExperimentalTestApi::class)
@Config(qualifiers = "w411dp-h891dp")
@RunWith(AndroidJUnit4::class)
class SharePopUpTest {
    @get:Rule(order = 0)
    val setupDone = SetupDoneRule(askToShare = true)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private val container
        get() = (composeTestRule.activity.application as BeenAWhileApplication).container

    private val title = hasText("Know someone who'd like this?")

    private fun waitForPopUp() = composeTestRule.waitUntilExactlyOneExists(title, APP_START_MILLIS)

    @Test
    fun remindMeLater_closesIt_andItStaysAway() {
        waitForPopUp()
        composeTestRule.onNodeWithText("Remind me later").performClick()
        composeTestRule.waitUntilDoesNotExist(title)

        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeTestRule.waitForIdle()

        composeTestRule.onNode(title).assertDoesNotExist()
        assertFalse(runBlocking { container.shareAsk.due() })
    }

    @Test
    fun neverAskAgain_turnsShareRemindersOffToo() {
        waitForPopUp()
        assertTrue(Notifications.channelOn(composeTestRule.activity, NotificationKind.SHARE))

        composeTestRule.onNodeWithText("Never ask again").performClick()

        composeTestRule.waitUntil(APP_START_MILLIS) {
            !Notifications.channelOn(composeTestRule.activity, NotificationKind.SHARE)
        }
        assertTrue(runBlocking { container.notificationRepository.shareNever() })
    }

    @Test
    fun shareNow_sendsTheGooglePlayLink() {
        waitForPopUp()

        composeTestRule.onNodeWithText("Share now").performClick()
        composeTestRule.waitForIdle()

        val chooser = shadowOf(composeTestRule.activity).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        val sent = chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals(
            "An app that reminds you to call the people you care about. " +
                "https://play.google.com/store/apps/details?id=app.brixdorf.beenawhile",
            sent.getStringExtra(Intent.EXTRA_TEXT)
        )
    }
}
