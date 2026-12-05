// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.people

import android.icu.text.BreakIterator
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The list at Android's largest font size (2.0), with real text measuring. */
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp", fontScale = 2.0f)
@RunWith(AndroidJUnit4::class)
class PeopleScreenLargeTextTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val longName = PersonRow(
        1,
        "Venkataraghavan Subramanian Iyer",
        "Venkataraghavan",
        "V",
        0,
        128,
        TimeAgo.Months(11)
    )
    private val oneLongWord = PersonRow(
        2,
        "Wolfeschlegelsteinhausenbergerdorff",
        "Wolfeschlegelsteinhausenbergerdorff",
        "W",
        1,
        3,
        TimeAgo.Days(4)
    )
    private val shortName = PersonRow(3, "Mom", "Mom", "M", 2, 12, TimeAgo.Days(2))
    private val hyphenatedName =
        PersonRow(4, "Mary-Jane Fernandes", "Mary-Jane", "M", 3, 12, TimeAgo.Days(2))

    private fun show(list: List<PersonRow>) {
        composeTestRule.setContent {
            BeenAWhileTheme { Surface { PeopleScreen(people = list, onRemove = {}, onAdd = {}) } }
        }
    }

    private fun text(value: String) = composeTestRule.onNodeWithText(value)

    /** What a line of the list shows for [fullText], with how Android laid it out. */
    private fun shown(fullText: String): Pair<String, TextLayoutResult> {
        val node = composeTestRule
            .onNode(hasContentDescription(fullText) or hasText(fullText))
            .fetchSemanticsNode()
        val shown = node.config[SemanticsProperties.Text].joinToString("") { it.text }
        val layouts = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action!!(layouts)
        return shown to layouts.single()
    }

    private fun assertWrappedOnlyWhereAndroidAllows(fullText: String) {
        val (shown, layout) = shown(fullText)
        val lines = shown.lines()
        // At most two lines, and Android added no line breaks of its own.
        assertTrue("'$shown' has more than 2 lines", lines.size <= 2)
        assertEquals("'$shown' was wrapped again", lines.size, layout.lineCount)
        // Every line fits its space. (Not didOverflowWidth: for text that doesn't wrap, it
        // compares with the whole space, so it says "too wide" even when the text fits.)
        val space = layout.layoutInput.constraints.maxWidth
        val widest = (0 until layout.lineCount).maxOf { layout.getLineRight(it) }
        assertTrue("'$shown' is $widest px wide in $space px", widest <= space)
        // Each line ends where Android's line-break rules allow a new line, and a cut with
        // "…" at the very end never splits a letter.
        val lineBreaks = BreakIterator.getLineInstance().apply { setText(fullText) }
        val letters = BreakIterator.getCharacterInstance().apply { setText(fullText) }
        var start = 0
        lines.forEachIndexed { index, line ->
            val kept = line.removeSuffix("…")
            assertTrue("'$shown' doesn't match '$fullText'", fullText.startsWith(kept, start))
            val end = start + kept.length
            val nextStart = end + fullText.drop(end).takeWhile { it == ' ' }.length
            when {
                end == fullText.length -> Unit

                index == lines.lastIndex && line.endsWith("…") ->
                    assertTrue("'$shown' splits a letter", letters.isBoundary(end))

                else -> assertTrue(
                    "'$shown' starts a line where Android wouldn't",
                    lineBreaks.isBoundary(nextStart)
                )
            }
            start = nextStart
        }
    }

    @Test
    fun longName_andItsCount_wrapBetweenWords() {
        show(listOf(longName))

        assertWrappedOnlyWhereAndroidAllows("Venkataraghavan Subramanian Iyer")
        assertWrappedOnlyWhereAndroidAllows("128 reach-outs")
    }

    @Test
    fun wordTooLongForTheLine_endsWithEllipsis() {
        show(listOf(oneLongWord))

        val (shown, _) = shown("Wolfeschlegelsteinhausenbergerdorff")
        assertTrue("'$shown' should end with …", shown.endsWith("…"))
        assertWrappedOnlyWhereAndroidAllows("Wolfeschlegelsteinhausenbergerdorff")
    }

    @Test
    fun timeMovesBelow_onOneLine_whenItDoesNotFitBesideTheName() {
        show(listOf(longName))

        text("11 months ago").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("ago").assertCountEquals(0)
        val name = composeTestRule.onNode(
            hasContentDescription(longName.displayName) or hasText(longName.displayName)
        ).getUnclippedBoundsInRoot()
        val count = text("128 reach-outs").getUnclippedBoundsInRoot()
        val time = text("11 months ago").getUnclippedBoundsInRoot()
        assertTrue("time should be under the count", time.top >= count.bottom)
        assertTrue("count should be under the name", count.top >= name.bottom)
    }

    @Test
    fun timeStaysBeside_whenItFits() {
        show(listOf(shortName))

        val name = text("Mom").getUnclippedBoundsInRoot()
        val time = text("2 days").getUnclippedBoundsInRoot()
        text("ago").assertIsDisplayed()
        assertTrue("time should be right of the name", time.left >= name.right)
    }

    // On the phone, Android's rules gave "12 reach-" and "outs" here.
    @Test
    fun hyphenatedNameAndCount_neverBreakAtTheHyphen() {
        show(listOf(hyphenatedName))

        for (fullText in listOf("Mary-Jane Fernandes", "12 reach-outs")) {
            val (shown, _) = shown(fullText)
            assertTrue("'$shown' breaks at a hyphen", shown.lines().none { it.endsWith("-") })
            assertWrappedOnlyWhereAndroidAllows(fullText)
        }
    }

    @Test
    fun editMode_longNameStillWrapsBetweenWords() {
        show(listOf(longName))

        text("Edit").performClick()
        composeTestRule.waitForIdle()

        assertWrappedOnlyWhereAndroidAllows("Venkataraghavan Subramanian Iyer")
        assertWrappedOnlyWhereAndroidAllows("128 reach-outs")
    }
}
