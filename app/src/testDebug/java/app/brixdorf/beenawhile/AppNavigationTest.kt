// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The whole app as it starts, with the debug build's sample people. */
@OptIn(ExperimentalTestApi::class)
@Config(qualifiers = "w411dp-h891dp")
@RunWith(AndroidJUnit4::class)
class AppNavigationTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private fun tab(label: String) = composeTestRule.onNode(hasText(label) and isSelectable())

    @Test
    fun appOpensOnYourPeople_withTheSamplePeople() {
        composeTestRule.waitUntilExactlyOneExists(hasText("Mom"))

        composeTestRule.onNodeWithText("Your people").assertIsDisplayed()
        tab("People").assertIsSelected()
        tab("Today").assertIsNotSelected()
        tab("Stats").assertIsNotSelected()
    }

    @Test
    fun tabs_switchScreens() {
        composeTestRule.waitUntilExactlyOneExists(hasText("Mom"))

        tab("Today").performClick()
        composeTestRule.waitForIdle()
        tab("Today").assertIsSelected()
        composeTestRule.onNodeWithText("Your people").assertDoesNotExist()

        tab("Stats").performClick()
        composeTestRule.waitForIdle()
        tab("Stats").assertIsSelected()

        tab("People").performClick()
        composeTestRule.waitUntilExactlyOneExists(hasText("Mom"))
        composeTestRule.onNodeWithText("Your people").assertIsDisplayed()
    }
}
