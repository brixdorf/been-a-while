// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThemeSampleTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun themeSample_showsGreetingTilesAndPenNote() {
        composeTestRule.setContent { BeenAWhileTheme { ThemeSample() } }

        composeTestRule.onNodeWithText("Hello Android!").assertIsDisplayed()
        listOf("Sky", "Mint", "Butter", "Peach", "a pen note").forEach {
            composeTestRule.onNodeWithText(it).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun primaryButton_opensTimePicker() {
        composeTestRule.setContent { BeenAWhileTheme { ThemeSample() } }

        composeTestRule.onNodeWithText("Show time picker").performScrollTo().performClick()

        composeTestRule.onNodeWithText("OK").assertIsDisplayed()
    }
}
