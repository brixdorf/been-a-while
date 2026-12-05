// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.people

import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Screens 29 to 31, to compare with the spec's mockups. Images: app/src/test/screenshots. */
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// The test phone's size, drawn at twice the pixels so the images are sharp.
@Config(qualifiers = "w411dp-h891dp-xhdpi")
@RunWith(AndroidJUnit4::class)
class PeopleScreenScreenshotTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    // The spec's list, plus someone saved without a name.
    private val people = listOf(
        PersonRow(1, "Mom", "Mom", "M", 0, 12, TimeAgo.Days(2)),
        PersonRow(2, "Priya Sharma", "Priya", "P", 1, 6, TimeAgo.Today),
        PersonRow(3, "Arjun Kapoor", "Arjun", "A", 2, 4, TimeAgo.Days(9)),
        PersonRow(4, "Rohan Nair", "Rohan", "R", 3, 2, TimeAgo.Weeks(5)),
        PersonRow(5, "Sara D'Souza", "Sara", "S", 0, 3, TimeAgo.Days(17)),
        PersonRow(6, "+44 7700 900006", "+44 7700 900006", null, 1, 0, null)
    )

    private fun show(darkTheme: Boolean, list: List<PersonRow> = people) {
        composeTestRule.setContent {
            BeenAWhileTheme(darkTheme = darkTheme) {
                Surface { PeopleScreen(people = list, onRemove = {}, onAdd = {}) }
            }
        }
    }

    private fun openEditMode() {
        composeTestRule.onNodeWithText("Edit").performClick()
        composeTestRule.waitForIdle()
    }

    private fun openRemoveSheet() {
        openEditMode()
        composeTestRule.onNodeWithContentDescription("Remove Arjun Kapoor").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun list_light() {
        show(darkTheme = false)
        captureScreenRoboImage("people_list_light.png")
    }

    @Test
    fun list_dark() {
        show(darkTheme = true)
        captureScreenRoboImage("people_list_dark.png")
    }

    @Test
    fun editMode_light() {
        show(darkTheme = false)
        openEditMode()
        captureScreenRoboImage("people_edit_light.png")
    }

    @Test
    fun editMode_dark() {
        show(darkTheme = true)
        openEditMode()
        captureScreenRoboImage("people_edit_dark.png")
    }

    @Test
    fun removeSheet_light() {
        show(darkTheme = false)
        openRemoveSheet()
        captureScreenRoboImage("people_remove_sheet_light.png")
    }

    @Test
    fun removeSheet_dark() {
        show(darkTheme = true)
        openRemoveSheet()
        captureScreenRoboImage("people_remove_sheet_dark.png")
    }

    // A long name, a word too long for any line, and a short name.
    private val longNames = listOf(
        PersonRow(
            1,
            "Venkataraghavan Subramanian Iyer",
            "Venkataraghavan",
            "V",
            0,
            128,
            TimeAgo.Months(11)
        ),
        PersonRow(
            2,
            "Wolfeschlegelsteinhausenbergerdorff",
            "Wolfeschlegelsteinhausenbergerdorff",
            "W",
            1,
            3,
            TimeAgo.Days(4)
        ),
        people[2]
    )

    // 2.0 is the largest font size Android offers (Android 14 and newer).
    @Config(qualifiers = "w411dp-h891dp-xhdpi", fontScale = 2.0f)
    @Test
    fun longNames_largestFont() {
        show(darkTheme = false, list = longNames)
        captureScreenRoboImage("people_long_name_largest_font.png")
    }

    @Config(qualifiers = "w411dp-h891dp-xhdpi", fontScale = 2.0f)
    @Test
    fun longNames_largestFont_editMode() {
        show(darkTheme = false, list = longNames)
        openEditMode()
        captureScreenRoboImage("people_long_name_largest_font_edit.png")
    }
}
