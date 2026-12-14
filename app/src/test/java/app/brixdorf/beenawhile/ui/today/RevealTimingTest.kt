// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.today

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.ui.people.PersonRow
import app.brixdorf.beenawhile.ui.people.TimeAgo
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** When the pen marks draw, read from the drawn screen. */
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp")
@RunWith(AndroidJUnit4::class)
class RevealTimingTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun row(id: Long, name: String) =
        PersonRow(id, name, name, name.take(1), (id % 4).toInt(), 1, TimeAgo.Days(4))

    private val people = listOf(row(1, "Mom"), row(2, "Priya Sharma"), row(3, "Arjun Kapoor"))

    private fun show(state: TodayState, picks: List<PersonRow>) {
        var current by mutableStateOf(state)
        composeTestRule.setContent {
            BeenAWhileTheme {
                TodayScreen(
                    state = current,
                    evening = false,
                    hasWhatsApp = false,
                    canCall = true,
                    onReveal = {
                        current = current.copy(
                            picked = picks[current.reveals],
                            reveals = current.reveals + 1
                        )
                    },
                    onCall = {},
                    onWhatsApp = {},
                    onAdd = {},
                    onSettings = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.autoAdvance = false
    }

    /** Milliseconds since the tap. */
    private var now = 0L

    private fun advanceTo(millis: Long) {
        composeTestRule.mainClock.advanceTimeBy(millis - now)
        composeTestRule.waitForIdle()
        now = millis
    }

    /** Pen blue, also while the name it circles is still fading in over the white card. */
    private fun PixelMap.isPen(x: Int, y: Int): Boolean {
        val c = this[x, y]
        return c.blue - c.red > 0.3f && c.blue - c.green > 0.2f
    }

    private fun PixelMap.penPixels(top: Int = 0, bottom: Int = height): Int =
        (top.coerceAtLeast(0) until bottom.coerceAtMost(height)).sumOf { y ->
            (0 until width).count { x -> isPen(x, y) }
        }

    /** Pen pixels below the top bar, whose app icon has a pen-blue clock. */
    private fun screenPen(): Int {
        val belowTopBar = with(composeTestRule.density) { 100.dp.roundToPx() }
        return composeTestRule.onRoot().captureToImage().toPixelMap().penPixels(top = belowTopBar)
    }

    /** Pen pixels in the rows of the name's whole area, the room for its circle included. */
    private fun namePen(name: String): Int {
        val node = composeTestRule.onNodeWithText(name).fetchSemanticsNode()
        val middle = node.boundsInRoot.center.y.roundToInt()
        val half = node.layoutInfo.height / 2
        return composeTestRule.onRoot().captureToImage().toPixelMap()
            .penPixels(middle - half, middle + half)
    }

    /**
     * Nothing in pen while it spins; the name's circle starts after 6.05 s, is still drawing at
     * 6.5 s and is done by 6.85 s: 700 ms of drawing that ends 6.8 s after the tap.
     */
    private fun assertPenCircleFinishesAtSixPointEightSeconds(name: String) {
        advanceTo(500)
        assertEquals("no pen marks while it spins", 0, screenPen())
        advanceTo(6_050)
        assertEquals("circle not started", 0, namePen(name))
        advanceTo(6_500)
        val drawing = namePen(name)
        advanceTo(6_850)
        val done = namePen(name)
        advanceTo(7_800)

        assertTrue("circle started", drawing > 0)
        assertTrue("still drawing at 6.5 s", drawing < done)
        assertEquals("done by 6.8 s", namePen(name), done)
    }

    @Test
    fun reveal_penCircleFinishesSixPointEightSecondsAfterTheTap() {
        show(TodayState(people, picked = null, reveals = 0), picks = listOf(people[1]))

        composeTestRule.onNodeWithText("Reveal").performClick()

        assertPenCircleFinishesAtSixPointEightSeconds("Priya Sharma")
    }

    @Test
    fun pickSomeoneElse_penCircleFinishesSixPointEightSecondsAfterTheTap() {
        show(
            TodayState(people, picked = people[1], reveals = 1),
            picks = listOf(people[1], people[0])
        )

        composeTestRule.onNodeWithText("Pick someone else?").performClick()

        assertPenCircleFinishesAtSixPointEightSeconds("Mom")
    }

    /** Dark pixels down the middle of the screen: the line, the dot and the picked face's letter. */
    private fun middleInk(): Int {
        val image = composeTestRule.onRoot().captureToImage().toPixelMap()
        val x = image.width / 2
        return (0 until image.height).count { y -> image[x, y].red < 0.25f }
    }

    /** The line to the "you" dot travels down over 1.5 s, from 3.1 s, rather than snapping out. */
    @Test
    fun lineToTheYouDot_travelsDownOverOneAndAHalfSeconds() {
        show(TodayState(people, picked = null, reveals = 0), picks = listOf(people[1]))
        composeTestRule.onNodeWithText("Reveal").performClick()

        advanceTo(3_050)
        val before = middleInk()
        advanceTo(3_450)
        val early = middleInk()
        advanceTo(3_950)
        val halfway = middleInk()
        advanceTo(4_550)
        val full = middleInk()

        assertTrue("started", early > before)
        assertTrue("still travelling at 3.45 s", early < halfway)
        assertTrue("still travelling at 3.95 s", halfway < full)
    }

    /** The middle column of the screen, top to bottom, as darkness 0 (white) to 1. */
    private fun middleColumn(): List<Float> {
        val image = composeTestRule.onRoot().captureToImage().toPixelMap()
        return (0 until image.height).map { y -> 1f - image[image.width / 2, y].red }
    }

    /**
     * When the result shows, the ring, the line and the dot fade out over the spec's 0.35 s
     * (ease): still well there 0.08 s in, before the result starts fading in at 0.15 s. A
     * quick spring would leave about a sixth by then.
     */
    @Test
    fun ringDotAndLine_fadeOutOverAThirdOfASecond() {
        show(TodayState(people, picked = null, reveals = 0), picks = listOf(people[1]))
        composeTestRule.onNodeWithText("Reveal").performClick()
        advanceTo(4_400)
        while (composeTestRule.onAllNodes(hasContentDescription("Picked Priya Sharma"))
                .fetchSemanticsNodes().isEmpty()
        ) {
            advanceTo(now + 16)
        }
        // The frame the result starts: nothing has faded yet. The line, the dot and the
        // picked face's letter are the dark pixels down the middle.
        val linked = middleColumn()
        val marks = linked.indices.filter { linked[it] > 0.75f }
        advanceTo(now + 80)
        val fading = middleColumn()
        val left = marks.sumOf { fading[it].toDouble() } / marks.sumOf { linked[it].toDouble() }

        assertTrue("still well there 0.08 s in, was $left", left > 0.45)
        assertTrue("fading, was $left", left < 0.95)
    }

    /** Drawn outside the name's own area, part of the circle showed late on the phone. */
    @Test
    fun penCircle_staysInsideTheNamesArea() {
        show(TodayState(people, picked = null, reveals = 0), picks = listOf(people[1]))
        composeTestRule.onNodeWithText("Reveal").performClick()
        advanceTo(7_800)

        // The name's whole area: its letters' node, grown to the full size with its room.
        val name = composeTestRule.onNodeWithText("Priya Sharma").fetchSemanticsNode()
        val middle = name.boundsInRoot.center.y.roundToInt()
        val half = name.layoutInfo.height / 2
        val image = composeTestRule.onRoot().captureToImage().toPixelMap()
        val inside = image.penPixels(middle - half, middle + half)
        val around = image.penPixels(middle - 2 * half, middle + 2 * half)

        assertTrue(inside > 0)
        assertEquals(around, inside)
    }
}
