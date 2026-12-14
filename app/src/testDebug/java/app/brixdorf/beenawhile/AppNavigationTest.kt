// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.Manifest.permission.READ_CONTACTS
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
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

    @Test
    fun launchScreen_showsTheName_thenTodayOpens_andItStaysAwayAfterRotating() {
        // Today's top has the name too, but not the tabs.
        composeTestRule.onNodeWithText("Been a While").assertExists()
        composeTestRule.onNodeWithText("Reveal").assertDoesNotExist()

        composeTestRule.waitUntilExactlyOneExists(hasText("Reveal"), APP_START_MILLIS)
        composeTestRule.activityRule.scenario.recreate()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.mainClock.advanceTimeBy(100)

        tab("Today").assertExists()
    }

    private fun tab(label: String) = composeTestRule.onNode(hasText(label) and isSelectable())

    /** Waits for Today, then opens Your people with the sample people. */
    private fun openPeople() {
        composeTestRule.waitUntilExactlyOneExists(hasText("Reveal"), APP_START_MILLIS)
        tab("People").performClick()
        composeTestRule.waitUntilExactlyOneExists(hasText("Mom"), APP_START_MILLIS)
    }

    /** Reveals someone and waits for the result; returns what screen readers hear. */
    private fun revealSomeone(): String {
        composeTestRule.waitUntilExactlyOneExists(hasText("Reveal"), APP_START_MILLIS)
        composeTestRule.onNodeWithText("Reveal").performClick()
        composeTestRule.waitUntilExactlyOneExists(
            hasContentDescription("Picked", substring = true),
            10_000
        )
        return composeTestRule.onNode(hasContentDescription("Picked", substring = true))
            .fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()
    }

    @Test
    fun appOpensOnToday() {
        composeTestRule.waitUntilExactlyOneExists(hasText("Reveal"), APP_START_MILLIS)

        tab("Today").assertIsSelected()
        tab("People").assertIsNotSelected()
        tab("Stats").assertIsNotSelected()
    }

    @Test
    fun picked_staysThroughTabSwitches() {
        val picked = revealSomeone()

        tab("People").performClick()
        composeTestRule.waitUntilExactlyOneExists(hasText("Your people"), APP_START_MILLIS)
        tab("Today").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNode(hasContentDescription(picked)).assertExists()
        composeTestRule.onNodeWithText("Reveal").assertDoesNotExist()
    }

    @Test
    fun picked_staysWhenThePhoneTurns() {
        val picked = revealSomeone()

        composeTestRule.activityRule.scenario.recreate()
        composeTestRule.waitUntilExactlyOneExists(hasContentDescription(picked), APP_START_MILLIS)

        composeTestRule.onNodeWithText("Reveal").assertDoesNotExist()
    }

    @Test
    fun tabs_switchScreens() {
        openPeople()
        composeTestRule.onNodeWithText("Your people").assertIsDisplayed()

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

    @Test
    fun plus_withContactsAllowed_opensThePicker_andBackReturns() {
        shadowOf(composeTestRule.activity.application).grantPermissions(READ_CONTACTS)
        openPeople()

        composeTestRule.onNodeWithContentDescription("Add people").performClick()
        composeTestRule.waitUntilExactlyOneExists(hasText("Choose your people"))
        // Only setup has steps.
        composeTestRule.onNodeWithText("Step 1 of 3").assertDoesNotExist()
        Espresso.pressBack()

        composeTestRule.waitUntilExactlyOneExists(hasText("Mom"), APP_START_MILLIS)
        composeTestRule.onNodeWithText("Choose your people").assertDoesNotExist()
    }

    @Test
    fun roomForMore_withoutContacts_opensOneByOne() {
        openPeople()

        composeTestRule.onNodeWithText("Room for more").performClick()

        composeTestRule.waitUntilExactlyOneExists(
            hasText("No worries if you don't want to share your contacts")
        )
        composeTestRule.onNodeWithText("Step 1 of 3").assertDoesNotExist()
    }

    @Test
    fun debugApp_longPressOnTheStatsTitle_opensTheMilestone() {
        composeTestRule.waitUntilExactlyOneExists(hasText("Reveal"), APP_START_MILLIS)
        tab("Stats").performClick()
        composeTestRule.waitUntilExactlyOneExists(hasText("This month"), APP_START_MILLIS)

        composeTestRule.onNode(isHeading()).performTouchInput { longClick() }

        composeTestRule.waitUntilExactlyOneExists(hasText("Keep going"), APP_START_MILLIS)
    }

    @Test
    fun debugApp_longPressBesideTheStatsTitle_opensTheMilestoneToo() {
        composeTestRule.waitUntilExactlyOneExists(hasText("Reveal"), APP_START_MILLIS)
        tab("Stats").performClick()
        composeTestRule.waitUntilExactlyOneExists(hasText("This month"), APP_START_MILLIS)
        val title = composeTestRule.onNode(isHeading()).fetchSemanticsNode().boundsInRoot

        // Past the end of the month's name, where the header row is empty.
        composeTestRule.onRoot().performTouchInput {
            longClick(Offset(title.right + 40.dp.toPx(), title.center.y))
        }

        composeTestRule.waitUntilExactlyOneExists(hasText("Keep going"), APP_START_MILLIS)
    }
}
