// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.Manifest.permission.READ_CONTACTS
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.data.contacts.AndroidContactsSourceTest.FakeContactsProvider
import app.brixdorf.beenawhile.data.contacts.AndroidContactsSourceTest.Number
import app.brixdorf.beenawhile.data.contacts.AndroidContactsSourceTest.Row
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** First-time setup in the whole app, with made-up contacts. */
@OptIn(ExperimentalTestApi::class)
@Config(qualifiers = "w411dp-h891dp")
@RunWith(AndroidJUnit4::class)
class AppSetupTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private val activity get() = composeTestRule.activity

    @Before
    fun madeUpContacts() {
        Robolectric.setupContentProvider(
            FakeContactsProvider::class.java,
            ContactsContract.AUTHORITY
        )
        FakeContactsProvider.contacts = listOf(Row(1, "k-zara", "Zara Quinn"))
        FakeContactsProvider.numbers =
            listOf(Number(1, "+44 7700 900111", "+447700900111", Phone.TYPE_MOBILE))
        FakeContactsProvider.index = null
        FakeContactsProvider.pickedRow = mapOf(
            Phone.LOOKUP_KEY to "k-yusuf",
            Phone.DISPLAY_NAME_PRIMARY to "Yusuf Okafor",
            Phone.NUMBER to "+44 7700 900222"
        )
    }

    private fun waitFor(text: String) =
        composeTestRule.waitUntilExactlyOneExists(hasText(text), APP_START_MILLIS)

    private fun tap(text: String) = composeTestRule.onNodeWithText(text).performClick()

    private fun setupDone() = runBlocking {
        (activity.application as BeenAWhileApplication).container.setupRepository.setupDone.first()
    }

    private fun answerContactsQuestion(allowed: Boolean) {
        composeTestRule.waitForIdle()
        val request = shadowOf(activity).lastRequestedPermission
        @Suppress("DEPRECATION")
        activity.onRequestPermissionsResult(
            request.requestCode,
            arrayOf(READ_CONTACTS),
            intArrayOf(
                if (allowed) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED
            )
        )
    }

    private fun goToContactsQuestion() {
        waitFor("Been a while?")
        tap("Next")
        waitFor("Show my contacts")
    }

    @Test
    fun firstLaunch_startsWithWelcome_withoutTheTabs() {
        waitFor("Been a while?")

        composeTestRule.onNodeWithText("Today").assertDoesNotExist()
        assertFalse(setupDone())
    }

    @Test
    fun contactsAllowed_pickPeople_thenYourPeopleShowsThem() {
        shadowOf(activity.application).grantPermissions(READ_CONTACTS)
        goToContactsQuestion()

        tap("Show my contacts")
        waitFor("Choose your people")
        waitFor("Zara Quinn")
        tap("Zara Quinn")
        tap("Continue")

        waitFor("Your people")
        waitFor("Zara Quinn")
        assertTrue(setupDone())
    }

    @Test
    fun contactsAsked_andAllowed_opensThePicker() {
        goToContactsQuestion()

        tap("Show my contacts")
        shadowOf(activity.application).grantPermissions(READ_CONTACTS)
        answerContactsQuestion(allowed = true)

        waitFor("Choose your people")
    }

    @Test
    fun contactsRefused_addOneByOne_withAndroidsChooser() {
        goToContactsQuestion()

        tap("Show my contacts")
        answerContactsQuestion(allowed = false)
        waitFor("That's okay")
        tap("Add a person")

        val chooser = shadowOf(activity).nextStartedActivityForResult
        assertEquals(Intent.ACTION_PICK, chooser.intent.action)
        assertEquals(Phone.CONTENT_URI, chooser.intent.data)
        shadowOf(activity).receiveResult(
            chooser.intent,
            Activity.RESULT_OK,
            Intent().setData(FakeContactsProvider.picked)
        )
        waitFor("Yusuf Okafor")
        tap("Continue")

        waitFor("Your people")
        waitFor("Yusuf Okafor")
        assertTrue(setupDone())
    }

    @Test
    fun oneByOneLink_skipsTheContactsQuestion() {
        goToContactsQuestion()

        tap("Add people one by one")

        waitFor("That's okay")
        assertTrue(shadowOf(activity).lastRequestedPermission == null)
    }

    @Test
    fun noChooserApp_saysSo() {
        shadowOf(activity.application).checkActivities(true)
        goToContactsQuestion()
        tap("Add people one by one")
        waitFor("That's okay")

        tap("Add a person")

        waitFor(
            "No app on your phone can pick a contact. You can allow contacts in Settings instead."
        )
    }

    @Test
    fun allowSettings_opensThisAppsSettings() {
        goToContactsQuestion()
        tap("Add people one by one")
        waitFor("That's okay")

        tap("Allow contacts in Settings")

        val settings = shadowOf(activity).nextStartedActivity
        assertEquals(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, settings.action)
        assertEquals("package:${activity.packageName}", settings.dataString)
    }

    // Back from Settings with contacts now allowed: the picker takes over, keeping who was added.
    @Test
    fun contactsAllowedInSettings_switchesToThePicker() {
        goToContactsQuestion()
        tap("Add people one by one")
        waitFor("That's okay")

        shadowOf(activity.application).grantPermissions(READ_CONTACTS)
        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        waitFor("Choose your people")
        assertFalse(setupDone())
    }

    @Test
    fun back_goesBackThroughSetup() {
        goToContactsQuestion()
        tap("Add people one by one")
        waitFor("That's okay")

        androidx.test.espresso.Espresso.pressBack()
        waitFor("Show my contacts")
        androidx.test.espresso.Espresso.pressBack()

        waitFor("Been a while?")
        composeTestRule.onNodeWithText("Been a while?").assertIsDisplayed()
    }

    // Material's shared axis: both steps slide 30dp to the left while the old one fades out
    // and the new one fades in. A fade-through would leave the old step in place.
    @Test
    fun setupSteps_slideToTheLeft() {
        waitFor("Been a while?")
        val next = composeTestRule.onNodeWithText("Next")
        val atRest = next.fetchSemanticsNode().boundsInRoot.left
        val clock = composeTestRule.mainClock
        clock.autoAdvance = false

        next.performClick()
        clock.advanceTimeBy(128)
        val leaving = next.fetchSemanticsNode().boundsInRoot.left
        clock.autoAdvance = true

        assertTrue("$leaving < $atRest", leaving < atRest)
        waitFor("Show my contacts")
    }

    // Setup screens sit on no Surface of their own, so text without a colour must still get
    // the theme's: light on dark.
    @Config(qualifiers = "+night")
    @Test
    fun darkMode_headingsAreLight() {
        waitFor("Been a while?")

        val result = mutableListOf<TextLayoutResult>()
        composeTestRule.onNodeWithText("Been a while?")
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(result) }

        val color = result.single().layoutInput.style.color
        assertTrue("$color is too dark for dark mode", color.luminance() > 0.5f)
    }
}
