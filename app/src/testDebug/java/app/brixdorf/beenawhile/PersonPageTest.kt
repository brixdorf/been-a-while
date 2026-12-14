// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.Manifest.permission.READ_CONTACTS
import android.content.Intent
import android.content.pm.PackageManager
import android.telephony.TelephonyManager
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Someone's page in the whole app, with the debug build's sample people. */
@OptIn(ExperimentalTestApi::class)
@Config(qualifiers = "w411dp-h891dp")
@RunWith(AndroidJUnit4::class)
class PersonPageTest {
    @get:Rule(order = 0)
    val setupDone = SetupDoneRule()

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private val scenario get() = composeTestRule.activityRule.scenario

    private fun waitFor(text: String) =
        composeTestRule.waitUntilExactlyOneExists(hasText(text), APP_START_MILLIS)

    private fun tap(text: String) = composeTestRule.onNodeWithText(text).performClick()

    private fun openArjun() {
        waitFor("Reveal")
        tap("People")
        waitFor("Arjun Kapoor")
        tap("Arjun Kapoor")
        waitFor("4 times")
    }

    @Test
    fun call_opensTheDialer_andComingBackOffersUndo() {
        shadowOf(composeTestRule.activity.packageManager)
            .setSystemFeature(PackageManager.FEATURE_TELEPHONY_CALLING, true)
        shadowOf(composeTestRule.activity.getSystemService(TelephonyManager::class.java))
            .setSimState(0, TelephonyManager.SIM_STATE_READY)
        openArjun()

        tap("Call Arjun")
        waitFor("5 times")
        val opened = shadowOf(composeTestRule.activity).nextStartedActivity
        assertEquals(Intent.ACTION_DIAL, opened.action)
        assertEquals("+44 7700 900003", opened.data?.schemeSpecificPart)

        scenario.moveToState(Lifecycle.State.STARTED)
        scenario.moveToState(Lifecycle.State.RESUMED)
        waitFor("Counted as a reach-out")
        tap("Undo")
        waitFor("4 times")

        pressBack()
        waitFor("Your people")
    }

    @Test
    fun remove_asksFirst_thenGoesBackToTheList() {
        openArjun()
        tap("Edit")
        waitFor("Edit Arjun")
        tap("Remove from your people")
        waitFor("Remove Arjun?")
        tap("Keep")
        composeTestRule.waitUntilDoesNotExist(hasText("Remove Arjun?"))
        waitFor("4 times")

        tap("Edit")
        tap("Remove from your people")
        waitFor("Remove Arjun?")
        tap("Remove")

        waitFor("Your people")
        composeTestRule.onNodeWithText("Arjun Kapoor").assertDoesNotExist()
    }

    // The sample people aren't in Android's contacts.
    @Test
    fun aMissingContact_fadesCall_andRelinkOpensAndroidsChooser() {
        shadowOf(composeTestRule.activity.application).grantPermissions(READ_CONTACTS)
        openArjun()

        waitFor("Can't find this contact")
        composeTestRule.onNodeWithText("Call Arjun").assertIsNotEnabled()
        tap("Re-\u2060link")
        composeTestRule.waitForIdle()

        assertEquals(
            Intent.ACTION_PICK,
            shadowOf(composeTestRule.activity).nextStartedActivityForResult.intent.action
        )
    }
}
