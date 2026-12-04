// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.people

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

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

    private fun show(list: List<PersonRow>? = people) {
        composeTestRule.setContent {
            BeenAWhileTheme { PeopleScreen(people = list, onRemove = { removed += it }) }
        }
    }

    private fun text(value: String) = composeTestRule.onNodeWithText(value)

    @Test
    fun list_showsEachPersonWithReachOutsAndHowLongAgo() {
        show()

        text("Your people").assertIsDisplayed()
        text("Mom").assertIsDisplayed()
        text("12 reach-outs").assertIsDisplayed()
        text("2 days").assertIsDisplayed()
        text("Today").assertIsDisplayed()
        text("Yesterday").assertIsDisplayed()
        text("1 reach-out").assertIsDisplayed()
        text("5 weeks").assertIsDisplayed()
        text("2 months").assertIsDisplayed()
        text("+44 7700 900006").assertIsDisplayed()
        text("No reach-outs yet").assertIsDisplayed()
    }

    @Test
    fun edit_showsRemoveButtons_andDoneHidesThem() {
        show()

        text("Edit").performClick()
        composeTestRule.onNodeWithContentDescription("Remove Mom").assertIsDisplayed()
        text("2 days").assertDoesNotExist()

        text("Done").performClick()
        composeTestRule.onNodeWithContentDescription("Remove Mom").assertDoesNotExist()
        text("Edit").assertIsDisplayed()
    }

    @Test
    fun steadyTextButton_keepsItsSizeAndRightEdge_whenTheLabelChanges() {
        var label by mutableIntStateOf(0)
        composeTestRule.setContent {
            BeenAWhileTheme {
                Row(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.weight(1f))
                    SteadyTextButton(
                        labels = listOf(
                            "Edit",
                            "Done for now"
                        ),
                        shown = label,
                        onClick = {
                        }
                    )
                }
            }
        }
        // The button node, then the visible word inside it.
        fun bounds(text: String) = Pair(
            composeTestRule.onNodeWithText(text).getUnclippedBoundsInRoot(),
            composeTestRule.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()
        )

        val (shortButton, shortWord) = bounds("Edit")
        label = 1
        val (longButton, longWord) = bounds("Done for now")

        assertEquals(shortButton, longButton)
        assertEquals(shortWord.right, longWord.right)
        // Only the shown label is read out.
        composeTestRule.onNodeWithText("Edit").assertDoesNotExist()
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
    fun removeSheet_withOneReachOut_usesSingular() {
        show()
        text("Edit").performClick()

        composeTestRule.onNodeWithContentDescription("Remove Rohan Nair").performClick()

        text(
            "Their reach-out stays in your stats. You can add them back any time."
        ).assertIsDisplayed()
    }

    @Test
    fun removeSheet_withoutReachOuts_onlySaysTheyCanComeBack() {
        show()
        text("Edit").performClick()

        composeTestRule.onNodeWithContentDescription("Remove +44 7700 900006").performClick()

        text("Remove +44 7700 900006?").assertIsDisplayed()
        text("You can add them back any time.").assertIsDisplayed()
    }

    @Test
    fun emptyList_saysTheCircleIsEmpty_withoutEdit() {
        show(emptyList())

        text("Your circle is empty").assertIsDisplayed()
        text("Add a few people and we'll pick one.").assertIsDisplayed()
        text("Edit").assertDoesNotExist()
    }

    @Test
    fun whileLoading_showsOnlyTheTitle() {
        show(null)

        text("Your people").assertIsDisplayed()
        text("Your circle is empty").assertDoesNotExist()
        text("Edit").assertDoesNotExist()
    }
}
