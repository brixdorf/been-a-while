// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.content.Intent
import android.os.Looper
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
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

    private fun waitFor(text: String) =
        composeTestRule.waitUntilExactlyOneExists(hasText(text), APP_START_MILLIS)

    private fun tap(text: String) = composeTestRule.onNodeWithText(text).performClick()

    private fun tab(label: String) = composeTestRule.onNode(hasText(label) and isSelectable())

    private fun leaveAndComeBack() {
        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
    }

    /** Long enough for the Undo offer to close, and the pop-up to show if it's going to. */
    private fun assertNoPopUp() {
        composeTestRule.mainClock.advanceTimeBy(6_000)
        composeTestRule.waitForIdle()
        shadowOf(Looper.getMainLooper()).idle()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(title).assertDoesNotExist()
    }

    private fun revealSomeone() {
        waitFor("Reveal")
        tap("Reveal")
        composeTestRule.waitUntilExactlyOneExists(
            hasContentDescription("Picked", substring = true),
            10_000
        )
    }

    /** Calls someone from Today, and comes back from the dialer to the Undo offer. */
    private fun callAndComeBack() {
        revealSomeone()
        tap("Call")
        waitFor("Reached out")
        assertEquals(
            Intent.ACTION_DIAL,
            shadowOf(composeTestRule.activity).nextStartedActivity.action
        )
        leaveAndComeBack()
        waitFor("Counted as a reach-out")
        composeTestRule.onNode(title).assertDoesNotExist()
    }

    private fun waitForPopUp() {
        callAndComeBack()
        composeTestRule.waitUntilExactlyOneExists(title, 10_000)
    }

    @Test
    fun openingTheApp_changingScreens_orComingBack_neverShowsIt() {
        waitFor("Reveal")
        assertNoPopUp()

        tap("People")
        waitFor("Your people")
        tab("Today").performClick()
        waitFor("Reveal")
        assertNoPopUp()

        leaveAndComeBack()
        assertNoPopUp()
        // Though it was due all along.
        assertTrue(runBlocking { container.shareAsk.due() })
    }

    @Test
    fun undoingTheReachOut_doesNotShowIt() {
        callAndComeBack()

        tap("Undo")

        assertNoPopUp()
    }

    @Test
    fun onAnotherTabByThen_doesNotShowIt() {
        callAndComeBack()

        tap("People")
        waitFor("Your people")
        assertNoPopUp()

        tab("Today").performClick()
        assertNoPopUp()
    }

    @Test
    fun leavingAgainBeforeUndoCloses_doesNotShowItOnTheNextReturn() {
        callAndComeBack()

        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        assertNoPopUp()
        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        assertNoPopUp()
    }

    @Test
    fun aCallFromSomeonesPage_showsItToo() {
        waitFor("Reveal")
        tap("People")
        waitFor("Arjun Kapoor")
        tap("Arjun Kapoor")
        waitFor("4 times")
        tap("Call Arjun")
        waitFor("5 times")

        leaveAndComeBack()

        composeTestRule.waitUntilExactlyOneExists(title, 10_000)
    }

    @Test
    fun remindMeLater_closesIt_andItStaysAway() {
        waitForPopUp()
        composeTestRule.onNodeWithText("Remind me later").performClick()
        composeTestRule.waitUntilDoesNotExist(title)

        leaveAndComeBack()

        assertNoPopUp()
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
            "I've been using Been a While to stay in touch with the people I care about. " +
                "You might like it too: " +
                "https://play.google.com/store/apps/details?id=app.brixdorf.beenawhile",
            sent.getStringExtra(Intent.EXTRA_TEXT)
        )
    }
}
