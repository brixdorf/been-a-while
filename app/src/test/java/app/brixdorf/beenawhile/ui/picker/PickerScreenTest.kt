// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.picker

import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.data.contacts.Contact
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@Config(qualifiers = "w411dp-h891dp")
@RunWith(AndroidJUnit4::class)
class PickerScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val arjun = contact("Arjun Kapoor", "+91 98765 43210", "+91 80 4123 9876")
    private val meera = contact("Meera Khanna")
    private val mom = contact("Mom", "+44 7700 900001")
    private val items = pickerItems(pickerEntries(listOf(arjun, meera, mom)), "")

    private val calls = mutableListOf<String>()

    private fun show(
        items: List<PickerItem>? = this.items,
        query: String = "",
        picked: Map<String, String> = emptyMap(),
        numberChoice: NumberChoice? = null
    ) {
        val haptics = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                ticks += hapticFeedbackType
            }
        }
        composeTestRule.setContent {
            BeenAWhileTheme {
                CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                    Surface {
                        PickerScreen(
                            inSetup = true,
                            items = items,
                            query = query,
                            picked = picked,
                            numberChoice = numberChoice,
                            onBack = { calls += "back" },
                            onQueryChange = { calls += "query $it" },
                            onToggle = { c: Contact -> calls += "toggle ${c.name}" },
                            onChooseNumber = { calls += "number $it" },
                            onDismissNumberChoice = { calls += "dismiss" },
                            onContinue = { calls += "continue" }
                        )
                    }
                }
            }
        }
    }

    private fun text(value: String) = composeTestRule.onNodeWithText(value)

    @Test
    fun contactWithoutANumber_isGreyedOut_andCannotBeTicked() {
        show()

        text("No number").assertIsDisplayed()
        composeTestRule.onNode(
            hasText("Meera Khanna") and hasText("No number"),
            useUnmergedTree = false
        )
            .assertIsNotEnabled()
    }

    @Test
    fun withNothingPicked_continueIsOff() {
        show()

        text("0 selected").assertIsDisplayed()
        text("Continue").assertIsNotEnabled()
    }

    @Test
    fun countAndContinue_followThePicks() {
        show(picked = mapOf("k-Mom" to "+44 7700 900001", "k-Arjun Kapoor" to "+91 98765 43210"))

        text("2 selected").assertIsDisplayed()
        text("Continue").assertIsEnabled().performClick()

        assertEquals(listOf("continue"), calls)
    }

    @Test
    fun noContactsOnThePhone_saysSo() {
        show(items = emptyList())

        text("No contacts on this phone yet. Add some in your Contacts app, then come back.")
            .assertIsDisplayed()
    }

    @Test
    fun searchWithoutMatches_saysSo() {
        show(items = emptyList(), query = "zz")

        text("No contacts match").assertIsDisplayed()
    }

    @Test
    fun numberQuestion_showsEachNumberWithItsType_andUsesTheOneChosen() {
        show(numberChoice = NumberChoice(arjun, "+91 98765 43210"))

        text("Which number for Arjun?").assertIsDisplayed()
        text("Used for calls and WhatsApp. You can change it later.").assertIsDisplayed()
        composeTestRule.onNode(hasText("+91 98765 43210") and hasText("Mobile")).assertIsSelected()
        composeTestRule.onNode(
            hasText("+91 80 4123 9876") and hasText("Work")
        ).assertIsNotSelected()

        text("+91 80 4123 9876").performClick()
        text("Use this number").performClick()

        assertEquals(listOf("number +91 80 4123 9876"), calls)
    }

    private val ticks = mutableListOf<HapticFeedbackType>()

    /** 40 contacts: ten each under A, B, M and Z. */
    private fun showMany() {
        val many = "ABMZ".flatMap { letter -> List(10) { contact("$letter${it + 1}", "+$it") } }
        show(items = pickerItems(pickerEntries(many), ""))
    }

    private val rail get() = composeTestRule.onNodeWithTag("letter rail")
    private val bubble get() = composeTestRule.onNodeWithTag("letter bubble")

    /** The middle of [letter] on the rail of A to Z and #. */
    private fun TouchInjectionScope.at(letter: Char): Offset {
        val index = if (letter == '#') 26 else letter - 'A'
        return Offset(centerX, (index + 0.5f) * height / 27)
    }

    @Test
    fun draggingAlongTheRail_jumps_ticks_andSkipsLettersWithNobody() {
        showMany()
        text("A1").assertIsDisplayed()
        bubble.assertDoesNotExist()

        rail.performTouchInput { down(at('B')) }
        text("B1").assertIsDisplayed()
        text("A10").assertIsNotDisplayed()
        bubble.assertTextEquals("B")
        assertEquals(1, ticks.size)

        // Nobody under C: still on B.
        rail.performTouchInput { moveTo(at('C')) }
        bubble.assertTextEquals("B")
        assertEquals(1, ticks.size)

        rail.performTouchInput {
            moveTo(at('M'))
            moveBy(Offset(0f, 1f))
        }
        text("M1").assertIsDisplayed()
        bubble.assertTextEquals("M")
        assertEquals(List(2) { HapticFeedbackType.SegmentFrequentTick }, ticks)

        // Past the rail's end, where # has nobody either.
        rail.performTouchInput {
            moveTo(at('Z'))
            moveTo(Offset(centerX, height + 200f))
        }
        text("Z1").assertIsDisplayed()
        bubble.assertTextEquals("Z")

        rail.performTouchInput { up() }
        bubble.assertDoesNotExist()
    }

    @Test
    fun tappingALetter_jumpsToIt_andTappingOneWithNobodyDoesNothing() {
        showMany()

        rail.performTouchInput { click(at('Q')) }
        text("A1").assertIsDisplayed()
        assertEquals(0, ticks.size)

        rail.performTouchInput { click(at('M')) }
        text("M1").assertIsDisplayed()
        assertEquals(1, ticks.size)
    }

    @Test
    fun headingStaysAtTheTop_whileItsContactsScroll() {
        showMany()

        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToIndex(6)

        text("A1").assertIsNotDisplayed()
        composeTestRule.onNode(hasText("A") and isHeading()).assertIsDisplayed()
    }

    @Test
    fun rail_hidesWhileSearching() {
        show(
            items = pickerItems(
                pickerEntries(
                    List(40) {
                        contact("Bob $it", "+$it")
                    }
                ),
                "bob"
            ),
            "bob"
        )
        rail.assertDoesNotExist()
    }

    @Test
    fun rail_hidesWithFewContacts() {
        show()
        rail.assertDoesNotExist()
    }
}
