// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.people

import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.data.TimeAgo
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

// The test phone's screen size, so the whole sample list fits.
@Config(qualifiers = "w411dp-h891dp")
@RunWith(AndroidJUnit4::class)
class PeopleScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun row(
        id: Long,
        name: String,
        reachOutCount: Int = 0,
        lastReachOut: TimeAgo? = null,
        initial: String? = name.first().toString()
    ) = PersonRow(
        id = id,
        displayName = name,
        // Like the ViewModel: a number stays whole.
        shortName = if (initial == null) name else name.substringBefore(' '),
        initial = initial,
        // Like the ViewModel: the first person (id 1) gets sky.
        colorIndex = ((id - 1) % 4).toInt(),
        reachOutCount = reachOutCount,
        lastReachOut = lastReachOut
    )

    private val people = listOf(
        row(1, "Mom", 12, TimeAgo.Days(2)),
        row(2, "Priya Sharma", 6, TimeAgo.Today),
        row(3, "Arjun Kapoor", 4, TimeAgo.Yesterday),
        row(4, "Rohan Nair", 1, TimeAgo.Weeks(5)),
        row(5, "Sara D'Souza", 3, TimeAgo.Months(2)),
        row(6, "+44 7700 900006", initial = null)
    )

    private val removed = mutableListOf<Long>()
    private val opened = mutableListOf<Long>()

    private fun show(list: List<PersonRow>? = people) {
        composeTestRule.setContent {
            BeenAWhileTheme {
                PeopleScreen(
                    people = list,
                    onRemove = { removed += it },
                    onAdd = {},
                    onOpen = { opened += it }
                )
            }
        }
    }

    private fun text(value: String) = composeTestRule.onNodeWithText(value)

    @Test
    fun tappingSomeone_opensTheirPage_butNotInEditMode() {
        show()
        text("Arjun Kapoor").performClick()
        assertEquals(listOf(3L), opened)

        text("Edit").performClick()
        text("Arjun Kapoor").performClick()
        assertEquals(listOf(3L), opened)
    }

    @Test
    fun edit_showsRemoveButtons_hidingTimesAndAdding_andDoneEndsIt() {
        show()

        text("Edit").performClick()
        composeTestRule.onNodeWithContentDescription("Remove Mom").assertIsDisplayed()
        text("2 days").assertDoesNotExist()
        text("Room for more").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Add people").assertDoesNotExist()

        text("Done").performClick()
        composeTestRule.onNodeWithContentDescription("Remove Mom").assertDoesNotExist()
        text("Edit").assertIsDisplayed()
    }

    @Test
    fun removeButton_asksFirst_andKeepChangesNothing() {
        show()
        text("Edit").performClick()

        composeTestRule.onNodeWithContentDescription("Remove Arjun Kapoor").performClick()
        text("Remove Arjun?").assertIsDisplayed()
        text(
            "Their 4 reach-outs stay in your stats. You can add them back any time."
        ).assertIsDisplayed()

        text("Keep").performClick()
        composeTestRule.waitForIdle()
        text("Remove Arjun?").assertDoesNotExist()
        assertEquals(emptyList<Long>(), removed)
    }

    @Test
    fun confirmingRemove_removesThatPerson() {
        show()
        text("Edit").performClick()
        composeTestRule.onNodeWithContentDescription("Remove Arjun Kapoor").performClick()

        text("Remove").performClick()
        composeTestRule.waitForIdle()

        assertEquals(listOf(3L), removed)
        text("Remove Arjun?").assertDoesNotExist()
    }

    @Test
    fun removeSheet_withOneOrNoReachOuts_saysSo() {
        show()
        text("Edit").performClick()

        composeTestRule.onNodeWithContentDescription("Remove Rohan Nair").performClick()
        text(
            "Their reach-out stays in your stats. You can add them back any time."
        ).assertIsDisplayed()
        text("Keep").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("Remove +44 7700 900006").performClick()
        text("Remove +44 7700 900006?").assertIsDisplayed()
        text("You can add them back any time.").assertIsDisplayed()
    }

    @Test
    fun ago_followsDaysWeeksAndMonths_butNotTodayOrYesterday() {
        show()

        // Three rows say "ago": 2 days, 5 weeks and 2 months.
        composeTestRule.onAllNodesWithText("ago").assertCountEquals(3)
    }

    @Test
    fun back_closesTheSheet_andRemovesNobody() {
        show()
        text("Edit").performClick()
        composeTestRule.onNodeWithContentDescription("Remove Arjun Kapoor").performClick()
        text("Remove Arjun?").assertIsDisplayed()

        // The sheet is its own window, so the Back key goes to it.
        val sheetWindow = ShadowDialog.getLatestDialog()
        sheetWindow.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
        sheetWindow.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK))

        composeTestRule.waitForIdle()
        text("Remove Arjun?").assertDoesNotExist()
        assertEquals(emptyList<Long>(), removed)
    }

    @Test
    fun removingTheLastPerson_showsTheEmptyCircle_andLeavesEditMode() {
        var list by mutableStateOf(listOf(row(1, "Mom", 12, TimeAgo.Days(2))))
        composeTestRule.setContent {
            BeenAWhileTheme {
                PeopleScreen(
                    people = list,
                    onRemove = { id -> list = list.filterNot { it.id == id } },
                    onAdd = {},
                    onOpen = {}
                )
            }
        }
        text("Edit").performClick()
        composeTestRule.onNodeWithContentDescription("Remove Mom").performClick()

        text("Remove").performClick()
        composeTestRule.waitForIdle()
        text("Your circle is empty").assertIsDisplayed()

        // Someone added later shows up as a normal row, not in edit mode.
        list = listOf(row(2, "Priya Sharma", 6, TimeAgo.Today))
        composeTestRule.waitForIdle()
        text("Edit").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Remove Priya Sharma").assertDoesNotExist()
    }

    @Test
    fun editModeAndTheRemoveSheet_comeBackAfterTheScreenIsRebuilt() {
        val restorationTester = StateRestorationTester(composeTestRule)
        restorationTester.setContent {
            BeenAWhileTheme {
                PeopleScreen(people = people, onRemove = { removed += it }, onAdd = {}, onOpen = {})
            }
        }
        text("Edit").performClick()
        composeTestRule.onNodeWithContentDescription("Remove Arjun Kapoor").performClick()

        restorationTester.emulateSavedInstanceStateRestore()

        text("Remove Arjun?").assertIsDisplayed()
        text("Done").assertExists()
        composeTestRule.onNodeWithContentDescription("Remove Mom").assertExists()
    }

    @Test
    fun emptyList_saysTheCircleIsEmpty_withOneAddButton() {
        var addTaps = 0
        composeTestRule.setContent {
            BeenAWhileTheme {
                PeopleScreen(people = emptyList(), onRemove = {
                }, onAdd = { addTaps++ }, onOpen = {})
            }
        }

        text("Your circle is empty").assertIsDisplayed()
        text("Add a few people and the app will pick one.").assertIsDisplayed()
        text("Edit").assertDoesNotExist()
        text("Room for more").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Add people").assertDoesNotExist()

        text("Add people").performClick()
        assertEquals(1, addTaps)
    }

    @Test
    fun whileLoading_showsOnlyTheTitle() {
        show(null)

        text("Your people").assertIsDisplayed()
        text("Your circle is empty").assertDoesNotExist()
        text("Edit").assertDoesNotExist()
    }

    @Test
    fun roomForMoreCard_andThePlus_bothOpenThePicker() {
        var addTaps = 0
        composeTestRule.setContent {
            BeenAWhileTheme {
                PeopleScreen(people = people, onRemove = {}, onAdd = { addTaps++ }, onOpen = {})
            }
        }

        text("Add").performClick()
        composeTestRule.onNodeWithContentDescription("Add people").performClick()

        assertEquals(2, addTaps)
    }
}
