// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.Manifest.permission.POST_NOTIFICATIONS
import android.Manifest.permission.READ_CONTACTS
import android.app.Activity
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.data.contacts.AndroidContactsSourceTest.FakeContactsProvider
import app.brixdorf.beenawhile.data.contacts.AndroidContactsSourceTest.Number
import app.brixdorf.beenawhile.data.contacts.AndroidContactsSourceTest.Row
import app.brixdorf.beenawhile.reminders.ReminderStyle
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
import org.robolectric.shadows.ShadowAlarmManager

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

    /** Setup ends on Today: opens Your people. */
    private fun openPeopleTab() {
        waitFor("Today")
        composeTestRule.onNode(hasText("People") and isSelectable()).performClick()
        waitFor("Your people")
    }

    private fun savedNames() = runBlocking {
        (activity.application as BeenAWhileApplication).container.peopleRepository
            .observePeople().first().map { it.name }
    }

    private fun addYusufOneByOne() {
        tap("Add a person")
        val chooser = shadowOf(activity).nextStartedActivityForResult
        shadowOf(activity).receiveResult(
            chooser.intent,
            Activity.RESULT_OK,
            Intent().setData(FakeContactsProvider.picked)
        )
        waitFor("Yusuf Okafor")
    }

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

    /** Setup steps 2 and 3, with what they start with, and Not now. */
    private fun finishReminderSteps() {
        waitFor("When would you like a nudge?")
        composeTestRule.onNodeWithText("Step 2 of 3").assertExists()
        assertFalse(setupDone())
        tap("Continue")
        waitForStepThree()
        composeTestRule.onNodeWithText("Step 3 of 3").assertExists()
        tap("Not now")
        waitFor("Today")
        assertTrue(setupDone())
    }

    private fun waitForStepThree() = composeTestRule.waitUntilExactlyOneExists(
        hasText("nudge", substring = true) and hasText("now and then?", substring = true),
        APP_START_MILLIS
    )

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
        composeTestRule.onNodeWithText("Step 1 of 3").assertExists()
        waitFor("Zara Quinn")
        tap("Zara Quinn")
        tap("Continue")
        finishReminderSteps()

        openPeopleTab()
        waitFor("Zara Quinn")
        assertTrue(setupDone())
        assertEquals(
            listOf(
                AnalyticsEvent.AppStarted,
                AnalyticsEvent.SetupStarted,
                AnalyticsEvent.setupFinished(ReminderStyle.SURPRISE, notifications = false)
            ),
            (activity.application as TestApplication).analytics.events
        )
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
        waitFor("No worries if you don't want to share your contacts")
        composeTestRule.onNodeWithText("Continue").assertIsNotEnabled()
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
        finishReminderSteps()

        openPeopleTab()
        waitFor("Yusuf Okafor")
        assertTrue(setupDone())
    }

    @Test
    fun oneByOne_removingSomeone_takesThemOffAtOnce_andTheirRowGoes() {
        goToContactsQuestion()
        tap("Add people one by one")
        waitFor("No worries if you don't want to share your contacts")
        addYusufOneByOne()
        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.onNodeWithContentDescription("Remove Yusuf Okafor").performClick()
        composeTestRule.mainClock.advanceTimeByFrame()

        composeTestRule.onNodeWithText("0 added", substring = true).assertExists()
        composeTestRule.onNodeWithText("Continue").assertIsNotEnabled()
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitUntilDoesNotExist(hasText("Yusuf Okafor"))
    }

    @Test
    fun oneByOneLink_skipsTheContactsQuestion() {
        goToContactsQuestion()

        tap("Add people one by one")

        waitFor("No worries if you don't want to share your contacts")
        assertTrue(shadowOf(activity).lastRequestedPermission == null)
    }

    @Test
    fun noChooserApp_saysSo() {
        shadowOf(activity.application).checkActivities(true)
        goToContactsQuestion()
        tap("Add people one by one")
        waitFor("No worries if you don't want to share your contacts")

        tap("Add a person")

        waitFor(
            "No app on your phone can pick a contact. You can allow contacts in Settings instead."
        )
    }

    @Test
    fun allowSettings_opensThisAppsSettings() {
        goToContactsQuestion()
        tap("Add people one by one")
        waitFor("No worries if you don't want to share your contacts")

        tap("Allow contacts in Settings")

        val settings = shadowOf(activity).nextStartedActivity
        assertEquals(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, settings.action)
        assertEquals("package:${activity.packageName}", settings.dataString)
    }

    @Test
    fun oneByOne_back_savesNobody() {
        goToContactsQuestion()
        tap("Add people one by one")
        waitFor("No worries if you don't want to share your contacts")
        addYusufOneByOne()

        androidx.test.espresso.Espresso.pressBack()
        waitFor("Show my contacts")

        assertFalse("Yusuf Okafor" in savedNames())
    }

    // Back from Settings with contacts now allowed: the picker takes over with who was added
    // ticked, still unsaved.
    @Test
    fun contactsAllowedInSettings_switchesToThePicker_withWhoWasAddedTicked() {
        FakeContactsProvider.contacts += Row(2, "k-yusuf", "Yusuf Okafor")
        FakeContactsProvider.numbers +=
            Number(2, "+44 7700 900222", "+447700900222", Phone.TYPE_MOBILE)
        goToContactsQuestion()
        tap("Add people one by one")
        waitFor("No worries if you don't want to share your contacts")
        addYusufOneByOne()

        shadowOf(activity.application).grantPermissions(READ_CONTACTS)
        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        waitFor("Choose your people")
        waitFor("1 selected")
        assertFalse("Yusuf Okafor" in savedNames())
        assertFalse(setupDone())
    }

    @Test
    fun allowReminders_asksAndroid_thenSetupIsDone_andTheFirstReminderIsSet() {
        goToContactsQuestion()
        tap("Add people one by one")
        addYusufOneByOne()
        tap("Continue")
        waitFor("When would you like a nudge?")
        tap("Continue")
        waitForStepThree()

        tap("Allow reminders")
        // It first notes that it asked, on disk.
        composeTestRule.waitUntil(APP_START_MILLIS) {
            shadowOf(activity).lastRequestedPermission != null
        }
        val request = shadowOf(activity).lastRequestedPermission
        assertEquals(listOf(POST_NOTIFICATIONS), request.requestedPermissions.toList())
        shadowOf(activity.application).grantPermissions(POST_NOTIFICATIONS)
        @Suppress("DEPRECATION")
        activity.onRequestPermissionsResult(
            request.requestCode,
            arrayOf(POST_NOTIFICATIONS),
            intArrayOf(PackageManager.PERMISSION_GRANTED)
        )

        waitFor("Today")
        assertTrue(setupDone())
        composeTestRule.waitUntil(APP_START_MILLIS) {
            shadowOf(
                activity.getSystemService(AlarmManager::class.java)
            ).peekNextScheduledAlarm() !=
                null
        }
    }

    // Continue on the people step saves and moves on; coming back must not move on again.
    @Test
    fun backFromReminderStep_staysOnThePeopleStep_andContinueGoesOnAgain() {
        goToContactsQuestion()
        tap("Add people one by one")
        addYusufOneByOne()
        tap("Continue")
        waitFor("When would you like a nudge?")

        androidx.test.espresso.Espresso.pressBack()
        waitFor("No worries if you don't want to share your contacts")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("When would you like a nudge?").assertDoesNotExist()
        composeTestRule.onNodeWithText("Yusuf Okafor").assertIsDisplayed()

        tap("Continue")
        waitFor("When would you like a nudge?")
    }

    @Test
    fun iChoose_withoutExactAlarms_asksForThem_andOpensAndroidsPage() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        goToContactsQuestion()
        tap("Add people one by one")
        addYusufOneByOne()
        tap("Continue")
        waitFor("When would you like a nudge?")

        tap("I choose")
        tap("Continue")
        waitFor("Want reminders right on time?")
        tap("Open settings")

        composeTestRule.waitForIdle()
        val settings = shadowOf(activity).nextStartedActivityForResult.intent
        assertEquals(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, settings.action)
        assertEquals("package:${activity.packageName}", settings.dataString)
    }

    @Test
    fun surpriseMe_neverAsksForExactAlarms() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        goToContactsQuestion()
        tap("Add people one by one")
        addYusufOneByOne()
        tap("Continue")
        waitFor("When would you like a nudge?")

        tap("Continue")

        waitForStepThree()
        composeTestRule.onNodeWithText("Want reminders right on time?").assertDoesNotExist()
    }

    @Test
    fun back_goesBackThroughSetup() {
        goToContactsQuestion()
        tap("Add people one by one")
        waitFor("No worries if you don't want to share your contacts")

        androidx.test.espresso.Espresso.pressBack()
        waitFor("Show my contacts")
        androidx.test.espresso.Espresso.pressBack()

        waitFor("Been a while?")
        composeTestRule.onNodeWithText("Been a while?").assertIsDisplayed()
    }

    // Setup screens sit on no Surface of their own, so text without a colour must still get
    // the theme's: light on dark.
    @Config(qualifiers = "+night")
    @Test
    fun darkMode_headingsAreLight() {
        goToContactsQuestion()

        val result = mutableListOf<TextLayoutResult>()
        composeTestRule.onNodeWithText("First, find", substring = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(result) }

        val color = result.single().layoutInput.style.color
        assertTrue("$color is too dark for dark mode", color.luminance() > 0.5f)
    }
}
