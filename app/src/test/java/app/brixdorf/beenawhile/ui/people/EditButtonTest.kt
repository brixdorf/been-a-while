// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.people

import androidx.compose.material3.Surface
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Edit and Done, measured with real text widths (plain Robolectric measures both the same). */
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp")
@RunWith(AndroidJUnit4::class)
class EditButtonTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    /** The button, then the word inside it. */
    private fun bounds(word: String): Pair<Rect, Rect> = Pair(
        composeTestRule.onNodeWithText(word).fetchSemanticsNode().boundsInRoot,
        composeTestRule.onNodeWithText(word, useUnmergedTree = true).fetchSemanticsNode()
            .boundsInRoot
    )

    @Test
    fun editAndDone_eachFitTheirWord_andTheWordsRightEdgeStaysPut() {
        composeTestRule.setContent {
            BeenAWhileTheme {
                Surface {
                    PeopleScreen(
                        people = listOf(PersonRow(1, "Mom", "Mom", "M", 0, 12, TimeAgo.Days(2))),
                        onRemove = {},
                        onAdd = {}
                    )
                }
            }
        }

        val (editButton, editWord) = bounds("Edit")
        composeTestRule.onNodeWithText("Edit").performClick()
        val (doneButton, doneWord) = bounds("Done")

        with(composeTestRule.density) {
            val padding = 12.dp.toPx()
            // The words differ in width, so a button that fits its word changes width.
            assertEquals(editWord.width + 2 * padding, editButton.width, 1f)
            assertEquals(doneWord.width + 2 * padding, doneButton.width, 1f)
        }
        assertEquals(editWord.right, doneWord.right, 0.5f)
    }
}
