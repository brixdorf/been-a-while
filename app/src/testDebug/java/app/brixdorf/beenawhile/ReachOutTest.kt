// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.content.Intent
import android.content.pm.PackageManager
import android.telephony.TelephonyManager
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Call on Today in the whole app, with the debug build's sample people. */
@OptIn(ExperimentalTestApi::class)
@Config(qualifiers = "w411dp-h891dp")
@RunWith(AndroidJUnit4::class)
class ReachOutTest {
    @get:Rule(order = 0)
    val setupDone = SetupDoneRule()

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private val scenario get() = composeTestRule.activityRule.scenario

    private fun reachOutCount() = runBlocking {
        composeTestRule.activity.application.let { it as BeenAWhileApplication }
            .container.peopleRepository.observeReachOuts().first().size
    }

    /** A phone that can call, then Today revealing someone. */
    private fun revealOnAPhone() {
        val activity = composeTestRule.activity
        shadowOf(activity.packageManager)
            .setSystemFeature(PackageManager.FEATURE_TELEPHONY_CALLING, true)
        shadowOf(activity.getSystemService(TelephonyManager::class.java))
            .setSimState(0, TelephonyManager.SIM_STATE_READY)
        // Today checks for calling when it first shows.
        scenario.recreate()
        composeTestRule.waitUntilExactlyOneExists(hasText("Reveal"), APP_START_MILLIS)
        composeTestRule.onNodeWithText("Reveal").performClick()
        composeTestRule.waitUntilExactlyOneExists(
            hasContentDescription("Picked", substring = true),
            10_000
        )
    }

    /** Leaves the app for the dialer, and comes back. */
    private fun comeBack() {
        scenario.moveToState(Lifecycle.State.STARTED)
        scenario.moveToState(Lifecycle.State.RESUMED)
    }

    @Test
    fun call_countsAReachOut_andOpensTheDialer() {
        revealOnAPhone()
        val before = reachOutCount()

        composeTestRule.onNodeWithText("Call").performClick()

        composeTestRule.waitUntilExactlyOneExists(hasText("Reached out"), APP_START_MILLIS)
        assertEquals(before + 1, reachOutCount())
        val opened = shadowOf(composeTestRule.activity).nextStartedActivity
        assertEquals(Intent.ACTION_DIAL, opened.action)
        assertEquals("tel", opened.data?.scheme)
    }

    @Test
    fun comingBack_offersUndo_whichTakesTheReachOutBack() {
        revealOnAPhone()
        val before = reachOutCount()
        composeTestRule.onNodeWithText("Call").performClick()
        composeTestRule.waitUntilExactlyOneExists(hasText("Reached out"), APP_START_MILLIS)
        composeTestRule.onNodeWithText("Counted as a reach-out").assertDoesNotExist()

        comeBack()
        composeTestRule.waitUntilExactlyOneExists(hasText("Counted as a reach-out"))
        composeTestRule.onNodeWithText("Undo").performClick()

        composeTestRule.waitUntilExactlyOneExists(hasText("Call"), APP_START_MILLIS)
        composeTestRule.onNodeWithText("Reached out").assertDoesNotExist()
        assertEquals(before, reachOutCount())
    }

    @Test
    fun undo_isOfferedOnlyOnTheFirstReturn() {
        revealOnAPhone()
        composeTestRule.onNodeWithText("Call").performClick()
        composeTestRule.waitUntilExactlyOneExists(hasText("Reached out"), APP_START_MILLIS)
        comeBack()
        composeTestRule.waitUntilExactlyOneExists(hasText("Counted as a reach-out"))

        // Material's short time is 4 s.
        composeTestRule.mainClock.advanceTimeBy(5_000)
        composeTestRule.waitUntilDoesNotExist(hasText("Counted as a reach-out"))
        comeBack()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Counted as a reach-out").assertDoesNotExist()
        composeTestRule.onNodeWithText("Reached out").assertExists()
    }
}
