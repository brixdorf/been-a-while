// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.stats

import androidx.compose.material3.Surface
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.data.Person
import app.brixdorf.beenawhile.data.ReachOut
import app.brixdorf.beenawhile.data.ReachOutMethod
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Real text sizes, so the header's height is as on a phone.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp")
@RunWith(AndroidJUnit4::class)
class StatsScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val today = LocalDate.of(2026, 11, 26)

    private fun person(id: Long, name: String) = Person(
        id,
        name,
        "+44 7700 90000$id",
        "key-$id",
        0,
        null,
        Instant.parse("2026-06-10T10:00:00Z")
    )

    private fun reachOut(id: Long, personId: Long, day: String) =
        ReachOut(id, personId, Instant.parse("${day}T10:00:00Z"), ReachOutMethod.CALL)

    private fun show(people: List<Person>, reachOuts: List<ReachOut>) {
        val state = statsState(people, reachOuts, LocalDate.of(2026, 6, 10), today, ZoneOffset.UTC)
        composeTestRule.setContent {
            BeenAWhileTheme { Surface { StatsScreen(state, onShowMonth = {}) } }
        }
    }

    private fun tab(label: String) = composeTestRule.onNode(hasText(label) and isSelectable())

    @Test
    fun theTabSwitch_staysPut_onEveryTab() {
        show(
            listOf(person(1, "Mom"), person(2, "Priya")),
            listOf(reachOut(1, 1, "2026-10-02"), reachOut(2, 1, "2026-11-02"))
        )
        fun top() = tab("Year").getBoundsInRoot().top

        val onThisMonth = top()
        tab("Your circle").performClick()
        composeTestRule.waitForIdle()
        val onYourCircle = top()
        tab("Year").performClick()
        composeTestRule.waitForIdle()

        assertEquals(onThisMonth, onYourCircle)
        assertEquals(onThisMonth, top())
    }

    @Test
    fun longLists_nameThreeAndCountTheRest() {
        val people = listOf("Mom", "Priya", "Arjun", "Sara", "Dev", "Tara")
            .mapIndexed { i, name -> person(i + 1L, name) }
        show(people, people.map { reachOut(it.id, it.id, "2026-11-02") })

        composeTestRule.onNodeWithText("first reach-outs, to Mom, Priya, Arjun and 3 others")
            .assertExists()
    }

    private fun showYear(reachOuts: Int) {
        show(
            listOf(person(1, "Mom")),
            (1L..reachOuts).map { reachOut(it, 1, "2026-11-02") }
        )
        tab("Year").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun everyDays_showsTheNumber() {
        // 10 June to 26 November is 170 days.
        showYear(reachOuts = 5)

        composeTestRule.onNodeWithText("Every 34 days").assertExists()
    }

    // Arabic as in Egypt has its own digits.
    @Config(qualifiers = "ar-rEG")
    @Test
    fun everyDays_worksWithOtherDigits() {
        showYear(reachOuts = 5)

        composeTestRule.onNodeWithText("Every ٣٤ days").assertExists()
    }

    @Test
    fun everyDays_saysEveryDay_for1() {
        showYear(reachOuts = 170)

        composeTestRule.onNodeWithText("Every day").assertExists()
    }

    @Test
    fun everyDays_hidesWithFewerThan5() {
        showYear(reachOuts = 4)

        composeTestRule.onNodeWithText("Every", substring = true).assertDoesNotExist()
    }

    @Test
    fun drifting_saysWhoInAWhile() {
        show(
            listOf(person(1, "Mom"), person(2, "Neha"), person(3, "Rohan")),
            listOf(reachOut(1, 1, "2026-11-25"))
        )
        tab("Your circle").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText(
            "You haven't talked with Neha and Rohan in a while. You may want to make a call."
        ).assertExists()
    }
}
