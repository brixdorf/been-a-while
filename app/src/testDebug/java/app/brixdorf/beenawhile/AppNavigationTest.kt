// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.Manifest.permission.READ_CONTACTS
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The whole app as it starts after setup, with the debug build's sample people. */
@OptIn(ExperimentalTestApi::class)
@Config(qualifiers = "w411dp-h891dp")
@RunWith(AndroidJUnit4::class)
class AppNavigationTest {
    @get:Rule(order = 0)
    val setupDone = SetupDoneRule()

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private fun tab(label: String) = composeTestRule.onNode(hasText(label) and isSelectable())

    @Test
    fun appOpensOnYourPeople_withTheSamplePeople() {
        composeTestRule.waitUntilExactlyOneExists(hasText("Mom"), APP_START_MILLIS)

        composeTestRule.onNodeWithText("Your people").assertIsDisplayed()
        tab("People").assertIsSelected()
        tab("Today").assertIsNotSelected()
        tab("Stats").assertIsNotSelected()
    }

    @Test
    fun tabs_switchScreens() {
        composeTestRule.waitUntilExactlyOneExists(hasText("Mom"), APP_START_MILLIS)

        tab("Today").performClick()
        composeTestRule.waitForIdle()
        tab("Today").assertIsSelected()
        composeTestRule.onNodeWithText("Your people").assertDoesNotExist()

        tab("Stats").performClick()
        composeTestRule.waitForIdle()
        tab("Stats").assertIsSelected()

        tab("People").performClick()
        composeTestRule.waitUntilExactlyOneExists(hasText("Mom"), APP_START_MILLIS)
        composeTestRule.onNodeWithText("Your people").assertIsDisplayed()
    }

    // Material's fade-through: the old screen fades out quickly (90 ms), then the new one
    // fades in and grows from 92% (210 ms). Navigation 3's own fade takes 700 ms.
    @Test
    fun tabs_fadeThrough() {
        composeTestRule.waitUntilExactlyOneExists(hasText("Mom"), APP_START_MILLIS)
        val title = composeTestRule.onNodeWithText("Your people")
        val fullHeight = title.fetchSemanticsNode().boundsInRoot.height
        val clock = composeTestRule.mainClock

        clock.autoAdvance = false
        tab("Today").performClick()
        clock.advanceTimeBy(60)
        title.assertExists()
        clock.advanceTimeBy(340)
        title.assertDoesNotExist()

        tab("People").performClick()
        clock.advanceTimeBy(150)
        val growingHeight = title.fetchSemanticsNode().boundsInRoot.height
        assertTrue("$growingHeight < $fullHeight", growingHeight < fullHeight)
        clock.autoAdvance = true
        composeTestRule.waitForIdle()
        assertTrue(title.fetchSemanticsNode().boundsInRoot.height == fullHeight)
    }

    @Test
    fun plus_withContactsAllowed_opensThePicker_andBackReturns() {
        shadowOf(composeTestRule.activity.application).grantPermissions(READ_CONTACTS)
        composeTestRule.waitUntilExactlyOneExists(hasText("Mom"), APP_START_MILLIS)

        composeTestRule.onNodeWithContentDescription("Add people").performClick()
        composeTestRule.waitUntilExactlyOneExists(hasText("Choose your people"))
        Espresso.pressBack()

        composeTestRule.waitUntilExactlyOneExists(hasText("Mom"), APP_START_MILLIS)
        composeTestRule.onNodeWithText("Choose your people").assertDoesNotExist()
    }

    @Test
    fun roomForMore_withoutContacts_opensOneByOne() {
        composeTestRule.waitUntilExactlyOneExists(hasText("Mom"), APP_START_MILLIS)

        composeTestRule.onNodeWithText("Room for more").performClick()

        composeTestRule.waitUntilExactlyOneExists(hasText("That's okay"))
    }
}
