// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.setup

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.reminders.ReminderSettings
import app.brixdorf.beenawhile.reminders.ReminderStyle
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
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
                    onSaveTimes = { _, _, _, _ -> },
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
}
