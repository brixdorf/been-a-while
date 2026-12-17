// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.setup

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.reminders.ChosenTime
import app.brixdorf.beenawhile.reminders.ReminderSettings
import app.brixdorf.beenawhile.reminders.ReminderStyle
import app.brixdorf.beenawhile.reminders.TimeOfDay
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import java.time.DayOfWeek
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class RemindersScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private var saved: ChosenTime? = null

    @Before
    fun showIChoose() {
        composeTestRule.setContent {
            BeenAWhileTheme {
                RemindersScreen(
                    state = RemindersState(ReminderSettings(style = ReminderStyle.CHOOSE)),
                    exactAsk = false,
                    onBack = {},
                    onStyle = {},
                    onChangeTimesAWeek = {},
                    onToggle = {},
                    onSaveTime = { _, added -> saved = added },
                    onDelete = {},
                    onContinue = {},
                    onOpenExactSettings = {},
                    onSkipExact = {},
                    onCloseExact = {}
                )
            }
        }
    }

    // The clock's state is kept through a rotation, so it must be a kind Android can store.
    @Test
    fun theClock_opensFromAddATime() {
        composeTestRule.onNodeWithText("Add a time").performClick()

        composeTestRule.onNodeWithText("7:00 PM").performClick()

        composeTestRule.onNodeWithText("OK").assertExists()
    }

    @Test
    fun theClock_opensWhenEditingATime() {
        composeTestRule.onNode(hasContentDescription("Edit Tuesday", substring = true))
            .performClick()

        // The list's 7:30 PM, then the sheet's.
        composeTestRule.onAllNodesWithText("7:30 PM").onLast().performClick()

        composeTestRule.onNodeWithText("OK").assertExists()
    }

    @Test
    fun aSlot_isSaved_andPickingAnExactTimeAfterReplacesIt() {
        composeTestRule.onNodeWithText("Add a time").performClick()
        composeTestRule.onNodeWithContentDescription("Monday").performClick()
        composeTestRule.onNodeWithText("6 to 9:30 PM").assertIsNotSelected().performClick()
        composeTestRule.onNodeWithText("6 to 9:30 PM").assertIsSelected()
        composeTestRule.onNodeWithText("Add").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ChosenTime(setOf(DayOfWeek.MONDAY), TimeOfDay.EVENINGS), saved)

        composeTestRule.onNodeWithText("Add a time").performClick()
        composeTestRule.onNodeWithContentDescription("Monday").performClick()
        composeTestRule.onNodeWithText("8 to 11 AM").performClick()
        composeTestRule.onNodeWithText("7:00 PM").performClick()
        composeTestRule.onNodeWithText("OK").performClick()
        composeTestRule.onNodeWithText("Add").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ChosenTime(setOf(DayOfWeek.MONDAY), LocalTime.of(19, 0)), saved)
    }

    @Test
    fun editing_startsWithAllItsDays_andSavesOneReminderWithTheDaysTicked() {
        composeTestRule.onNodeWithContentDescription("Edit Tuesday and Thursday 7:30 PM")
            .performClick()
        composeTestRule.onNodeWithContentDescription("Tuesday").assertIsOn().performClick()
        composeTestRule.onNodeWithContentDescription("Thursday").assertIsOn()
        composeTestRule.onNodeWithContentDescription("Friday").assertIsOff().performClick()
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertEquals(
            ChosenTime(setOf(DayOfWeek.THURSDAY, DayOfWeek.FRIDAY), LocalTime.of(19, 30)),
            saved
        )
    }
}
