// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.Intent
import android.os.Looper
import android.provider.Settings
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.brixdorf.beenawhile.data.Appearance
import app.brixdorf.beenawhile.reminders.NotificationKind
import app.brixdorf.beenawhile.reminders.Notifications
import app.brixdorf.beenawhile.reminders.Opens
import app.brixdorf.beenawhile.reminders.QuietHours
import app.brixdorf.beenawhile.reminders.ReminderSettings
import app.brixdorf.beenawhile.reminders.ReminderStyle
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

/** Settings in the whole app, opened from Today. */
@OptIn(ExperimentalTestApi::class)
@Config(qualifiers = "w411dp-h891dp")
@RunWith(AndroidJUnit4::class)
class SettingsTest {
    @get:Rule(order = 0)
    val setupDone = SetupDoneRule()

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private val container
        get() = (composeTestRule.activity.application as BeenAWhileApplication).container

    private fun waitFor(text: String) =
        composeTestRule.waitUntilExactlyOneExists(hasText(text), APP_START_MILLIS)

    private fun tap(text: String) = composeTestRule.onNodeWithText(text).performClick()

    private fun saved() = runBlocking { container.reminderRepository.settings.first() }

    // Keeps the main thread going while it waits: the app may be saving from there as it starts,
    // and each save waits for the one before it.
    private fun save(settings: ReminderSettings) {
        val repository = container.reminderRepository
        val saving = container.appScope.launch { repository.save(settings) }
        composeTestRule.waitUntil(APP_START_MILLIS) {
            shadowOf(Looper.getMainLooper()).idle()
            saving.isCompleted
        }
        assertEquals(settings, saved())
    }

    private fun openSettings() {
        waitFor("Reveal")
        composeTestRule.onNodeWithContentDescription("Settings").performClick()
        waitFor("Style")
    }

    @Test
    fun style_toIChoose_andBack_keepsTheTimes() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        openSettings()
        tap("Style")
        tap("I choose")
        tap("Done")
        waitFor("You start with 3 times, like before. Change any of them.")
        // Nothing changes until Save.
        pressBack()
        waitFor("How often")
        assertEquals(ReminderStyle.SURPRISE, saved().style)

        tap("Style")
        tap("I choose")
        tap("Done")
        waitFor("Your times")
        tap("Save")
        waitFor("Reminders now come at your times")
        waitFor("Times")
        composeTestRule.onNodeWithText("Times of day").assertDoesNotExist()
        val times = saved().chosenTimes
        assertEquals(3, times.size)

        tap("Style")
        tap("Surprise me")
        tap("Done")
        waitFor("Reminders will be a surprise again")
        waitFor("Times of day")
        assertEquals(times, saved().chosenTimes)
    }

    @Test
    fun howOften_savesOnDone() {
        openSettings()
        tap("How often")
        composeTestRule.onNodeWithContentDescription("More").performClick()
        tap("Done")

        waitFor("4 a week")
        assertEquals(4, saved().timesAWeek)
    }

    @Test
    fun timesOfDay_fullyInQuietHours_cantBeChosen() {
        // Quiet until noon: no mornings.
        save(ReminderSettings(quietHours = QuietHours(LocalTime.of(22, 0), LocalTime.NOON)))
        openSettings()
        tap("Times of day")
        tap("Mornings")
        composeTestRule.onNodeWithText("Done").assertIsEnabled()

        // The row behind the sheet says Evenings too.
        composeTestRule.onNode(hasText("Evenings") and isSelectable())
            .performClick()

        composeTestRule.onNodeWithText("Done").assertIsNotEnabled()
        composeTestRule.onNodeWithText("That leaves no time for reminders.").assertExists()
    }

    @Test
    fun appearance_isSaved_andStaysAfterTheScreenIsMadeAgain() {
        openSettings()
        composeTestRule.onNodeWithText("Appearance").performScrollTo().performClick()
        tap("Dark")
        composeTestRule.waitUntil(APP_START_MILLIS) {
            runBlocking { container.appearanceRepository.appearance.first() } == Appearance.DARK
        }

        composeTestRule.activityRule.scenario.recreate()

        waitFor("Dark")
    }

    @Test
    fun aNotificationSwitch_followsAndroidsChannel_bothWays() {
        shadowOf(composeTestRule.activity.application).grantPermissions(POST_NOTIFICATIONS)
        openSettings()
        val activity = composeTestRule.activity
        val row = composeTestRule.onNodeWithText("Weekly check-in").performScrollTo()
        row.assertIsOn()

        row.performClick()
        composeTestRule.waitForIdle()
        row.assertIsOff()
        assertFalse(Notifications.channelOn(activity, NotificationKind.WEEKLY))

        // Only the user can turn a channel on again, on Android's page for it.
        row.performClick()
        composeTestRule.waitUntil(APP_START_MILLIS) {
            shadowOf(activity).peekNextStartedActivity() != null
        }
        val page = shadowOf(activity).nextStartedActivity
        assertEquals(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS, page.action)
        assertEquals("weekly_check_in", page.getStringExtra(Settings.EXTRA_CHANNEL_ID))
        row.assertIsOff()
    }

    @Test
    fun tappingTheWeeklyCheckIn_opensPeople_overSettings() {
        openSettings()

        composeTestRule.runOnUiThread {
            val activity = composeTestRule.activity
            InstrumentationRegistry.getInstrumentation().callActivityOnNewIntent(
                activity,
                Intent(activity, MainActivity::class.java)
                    .putExtra(MainActivity.EXTRA_OPENS, Opens.PEOPLE.name)
            )
        }

        waitFor("Your people")
    }

    @Test
    fun feedbackThatCantBeSent_isKept() {
        openSettings()
        composeTestRule.onNodeWithText("Send feedback").performScrollTo().performClick()
        waitFor("The app and Android version are sent with it.")
        composeTestRule.onNodeWithText("Send").assertIsNotEnabled()
        val message = composeTestRule.onNodeWithContentDescription("What's on your mind?")
        message.performTextInput("a".repeat(2_001))
        composeTestRule.onNodeWithText("2,000 of 2,000").assertExists()
        composeTestRule.onNodeWithText("Send").performScrollTo().performClick()
        // There is no address to send to yet.
        waitFor("It couldn't be sent. Your text is still here, so you can try again later.")
        message.assert(hasText("a".repeat(2_000)))
    }

    @Test
    fun aboutOpensALicence() {
        openSettings()
        composeTestRule.onNodeWithText("About and licences").performScrollTo().performClick()
        waitFor("Tabler Icons")
        composeTestRule.onNodeWithText("Tabler Icons").performScrollTo().performClick()
        waitFor("by Paweł Kuna")
        pressBack()
        waitFor("Source code")
    }
}
