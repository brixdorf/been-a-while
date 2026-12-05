// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.setup

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.data.PickedContact
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@Config(qualifiers = "w411dp-h891dp")
@RunWith(AndroidJUnit4::class)
class SetupScreensTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show(content: @Composable () -> Unit) {
        composeTestRule.setContent { BeenAWhileTheme { Surface { content() } } }
    }

    private fun text(value: String) = composeTestRule.onNodeWithText(value)

    @Test
    fun welcome_showsTheSpecsWords_andNextGoesOn() {
        show { WelcomeScreen(onNext = { calls += "next" }) }

        text("Been a while?").assertIsDisplayed()
        text(
            "The people who care about you are one call away. This app helps you actually make that call."
        ).assertIsDisplayed()
        text("Next").performClick()

        assertEquals(listOf("next"), calls)
    }

    @Test
    fun contactsAsk_offersContactsOrOneByOne_andBack() {
        show {
            ContactsAskScreen(
                onBack = { calls += "back" },
                onShowContacts = { calls += "contacts" },
                onOneByOne = { calls += "one by one" }
            )
        }

        // A no-break space keeps the circled words on one line.
        text("First, find your\u00A0people").assertIsDisplayed()
        text(
            "We'll show your contacts so you can pick who to stay close to. They never leave your phone."
        ).assertIsDisplayed()
        text("Show my contacts").performClick()
        text("Add people one by one").performClick()
        composeTestRule.onNodeWithContentDescription("Back").performClick()

        assertEquals(listOf("contacts", "one by one", "back"), calls)
    }

    private val mom = PickedContact("k-mom", "Mom", "+44 7700 900001")
    private val priya = PickedContact("k-priya", "Priya Sharma", "+44 7700 900002")

    private fun showOneByOne(added: List<PickedContact>, chooserMissing: Boolean = false) = show {
        OneByOneScreen(
            added = added,
            chooserMissing = chooserMissing,
            onBack = { calls += "back" },
            onAdd = { calls += "add" },
            onRemove = { calls += "remove $it" },
            onOpenSettings = { calls += "settings" },
            onContinue = { calls += "continue" }
        )
    }

    @Test
    fun oneByOne_listsWhoWasAdded_withACount() {
        showOneByOne(listOf(mom, priya))

        text("That's okay").assertIsDisplayed()
        text(
            "Add people one at a time instead. Android only shares the person you pick."
        ).assertIsDisplayed()
        text("Mom").assertIsDisplayed()
        text("Priya Sharma").assertIsDisplayed()
        text("2 added").assertIsDisplayed()
        text("Continue").assertIsEnabled()
    }

    @Test
    fun oneByOne_buttonsDoTheirThing() {
        showOneByOne(listOf(mom))

        text("Add a person").performClick()
        composeTestRule.onNodeWithContentDescription("Remove Mom").performClick()
        text("Allow contacts in Settings").performClick()
        text("Continue").performClick()
        composeTestRule.onNodeWithContentDescription("Back").performClick()

        assertEquals(listOf("add", "remove k-mom", "settings", "continue", "back"), calls)
    }

    @Test
    fun oneByOne_withNobodyYet_cannotContinue() {
        showOneByOne(emptyList())

        text("0 added").assertIsDisplayed()
        text("Continue").assertIsNotEnabled()
    }

    @Test
    fun oneByOne_withoutAChooserApp_saysSo() {
        showOneByOne(emptyList(), chooserMissing = true)

        text(
            "No app on your phone can pick a contact. You can allow contacts in Settings instead."
        ).assertIsDisplayed()
    }

    @Test
    fun oneByOne_personWithoutAName_showsTheirNumber() {
        showOneByOne(listOf(PickedContact("k-x", null, "+44 7700 900009")))

        text("+44 7700 900009").assertIsDisplayed()
    }
}
