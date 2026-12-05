// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.setup

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.data.PickedContact
import app.brixdorf.beenawhile.ui.picker.NumberChoice
import app.brixdorf.beenawhile.ui.picker.PickerScreen
import app.brixdorf.beenawhile.ui.picker.contact
import app.brixdorf.beenawhile.ui.picker.pickerEntries
import app.brixdorf.beenawhile.ui.picker.pickerItems
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Spec screens 2, 3, 5, 7 and 8, to compare with the mockups. Images: app/src/test/screenshots. */
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// The test phone's size, drawn at twice the pixels so the images are sharp.
@Config(qualifiers = "w411dp-h891dp-xhdpi")
@RunWith(AndroidJUnit4::class)
class SetupScreenshotTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun capture(name: String, darkTheme: Boolean, content: @Composable () -> Unit) {
        composeTestRule.setContent {
            BeenAWhileTheme(darkTheme = darkTheme) { Surface { content() } }
        }
        composeTestRule.waitForIdle()
        captureScreenRoboImage("${name}_${if (darkTheme) "dark" else "light"}.png")
    }

    private fun welcome(dark: Boolean) = capture("setup_welcome", dark) {
        WelcomeScreen(onNext = {})
    }

    private fun contactsAsk(dark: Boolean) = capture("setup_contacts", dark) {
        ContactsAskScreen(onBack = {}, onShowContacts = {}, onOneByOne = {})
    }

    private fun oneByOne(dark: Boolean) = capture("setup_one_by_one", dark) {
        OneByOneScreen(
            added = listOf(
                PickedContact("1", "Mom", "+44 7700 900001"),
                PickedContact("2", "Priya Sharma", "+44 7700 900002")
            ),
            chooserMissing = false,
            onBack = {},
            onAdd = {},
            onRemove = {},
            onOpenSettings = {},
            onContinue = {}
        )
    }

    // The spec's screen 7 contacts, all made up.
    private val arjun = contact("Arjun Kapoor", "+91 98765 43210", "+91 80 4123 9876")
    private val contacts = listOf(
        contact("Aai", "+91 99000 00001"),
        contact("Anita Nair", "+91 99887 66554"),
        arjun,
        contact("Dad", "+91 99000 00002"),
        contact("Meera Khanna"),
        contact("Mom", "+44 7700 900001"),
        contact("Priya Sharma", "+44 7700 900002"),
        contact("Rohan Nair", "+91 90000 11111"),
        contact("Sara D'Souza", "+91 90000 22222")
    )
    private val picked = mapOf(
        "k-Aai" to "+91 99000 00001",
        "k-Mom" to "+44 7700 900001",
        "k-Priya Sharma" to "+44 7700 900002"
    )

    private fun picker(
        dark: Boolean,
        numberChoice: NumberChoice? = null,
        name: String = "setup_picker"
    ) = capture(name, dark) {
        PickerScreen(
            items = pickerItems(pickerEntries(contacts), ""),
            query = "",
            picked = picked,
            numberChoice = numberChoice,
            onBack = {},
            onQueryChange = {},
            onToggle = {},
            onChooseNumber = {},
            onDismissNumberChoice = {},
            onContinue = {}
        )
    }

    @Test
    fun welcome_light() = welcome(dark = false)

    @Test
    fun welcome_dark() = welcome(dark = true)

    @Test
    fun contactsAsk_light() = contactsAsk(dark = false)

    @Test
    fun contactsAsk_dark() = contactsAsk(dark = true)

    @Test
    fun oneByOne_light() = oneByOne(dark = false)

    @Test
    fun oneByOne_dark() = oneByOne(dark = true)

    @Test
    fun picker_light() = picker(dark = false)

    @Test
    fun picker_dark() = picker(dark = true)

    @Test
    fun numberSheet_light() =
        picker(dark = false, NumberChoice(arjun, "+91 98765 43210"), name = "setup_number")

    @Test
    fun numberSheet_dark() =
        picker(dark = true, NumberChoice(arjun, "+91 98765 43210"), name = "setup_number")
}
