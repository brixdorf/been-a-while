// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.picker

import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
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
        composeTestRule.setContent {
            BeenAWhileTheme {
                Surface {
                    PickerScreen(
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

    private fun text(value: String) = composeTestRule.onNodeWithText(value)

    @Test
    fun showsTheSpecsWords_headingsAndContacts() {
        show()

        text("Choose your people").assertIsDisplayed()
        text("Select as many people as you want, 7‑10 is a good starting point").assertIsDisplayed()
        text("Search contacts").assertIsDisplayed()
        composeTestRule.onNode(hasText("A") and isHeading()).assertIsDisplayed()
        text("Arjun Kapoor").assertIsDisplayed()
        text("2 numbers").assertIsDisplayed()
        text("Mom").assertIsDisplayed()
    }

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
    fun tappingAContact_togglesIt_andTicksShow() {
        show(picked = mapOf("k-Mom" to "+44 7700 900001"))

        composeTestRule.onNode(hasText("Mom") and hasText("1 selected").not()).assertIsOn()
        composeTestRule.onNode(hasText("Arjun Kapoor")).assertIsOff()
        text("Arjun Kapoor").performClick()

        assertEquals(listOf("toggle Arjun Kapoor"), calls)
    }

    @Test
    fun countAndContinue_followThePicks() {
        show(picked = mapOf("k-Mom" to "+44 7700 900001", "k-Arjun Kapoor" to "+91 98765 43210"))

        text("2 selected").assertIsDisplayed()
        text("Continue").assertIsEnabled().performClick()

        assertEquals(listOf("continue"), calls)
    }

    @Test
    fun withNothingPicked_continueIsOff() {
        show()

        text("0 selected").assertIsDisplayed()
        text("Continue").assertIsNotEnabled()
    }

    @Test
    fun typingInSearch_asksForMatches() {
        show()

        composeTestRule.onNode(hasSetTextAction()).performTextInput("jo")

        assertEquals(listOf("query jo"), calls)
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
    fun back_goesBack() {
        show()

        composeTestRule.onNodeWithContentDescription("Back").performClick()

        assertEquals(listOf("back"), calls)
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

    @Test
    fun manyContacts_scrollToTheEnd() {
        val many = manyContacts(2_000)
        show(items = pickerItems(pickerEntries(many), ""))

        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasText(many.last().name!!))

        text(many.last().name!!).assertIsDisplayed()
    }
}
