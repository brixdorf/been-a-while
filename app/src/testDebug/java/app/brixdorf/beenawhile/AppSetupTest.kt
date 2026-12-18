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
}
