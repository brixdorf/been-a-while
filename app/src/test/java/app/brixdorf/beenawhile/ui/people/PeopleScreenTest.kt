// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.people

import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.ui.components.AVATAR_ICON_TAG
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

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
            BeenAWhileTheme {
                PeopleScreen(people = list, onRemove = { removed += it }, onAdd = {})
            }
        }
    }

    private fun text(value: String, unmerged: Boolean = false) =
        composeTestRule.onNodeWithText(value, useUnmergedTree = unmerged)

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

    // Spec screen 30: the circle (22px, 28dp here) is drawn where avatars start in normal
    // rows, 18dp in from the card's edge, then the usual gap (12px, 16dp) before the avatar.
    // Its 48dp touch area reaches past the drawing on every side.
    @Test
    fun editMode_minusCircleIsDrawnWhereAvatarsStart_withA48dpTouchArea() {
        show()
        // The card starts where the title does.
        val cardLeft = text("Your people").fetchSemanticsNode().boundsInRoot.left
        val avatarCentre = text("M", unmerged = true).fetchSemanticsNode().boundsInRoot.center.x

        text("Edit").performClick()

        val circle = composeTestRule.onNodeWithContentDescription(
            "Remove Mom",
            useUnmergedTree = true
        )
            .fetchSemanticsNode().boundsInRoot
        val touchArea = composeTestRule.onNodeWithContentDescription("Remove Mom")
            .fetchSemanticsNode().touchBoundsInRoot
        val editAvatarCentre =
            text("M", unmerged = true).fetchSemanticsNode().boundsInRoot.center.x
        with(composeTestRule.density) {
            assertEquals(18.dp.toPx(), circle.left - cardLeft, 0.5f)
            assertEquals(28.dp.toPx(), circle.width, 0.5f)
            assertEquals(48.dp.toPx(), touchArea.width, 0.5f)
            assertEquals(48.dp.toPx(), touchArea.height, 0.5f)
            assertEquals(circle.center.x, touchArea.center.x, 0.5f)
            // The avatar's middle: half its 56dp width after the 16dp gap.
            assertEquals((16 + 28).dp.toPx(), editAvatarCentre - circle.right, 0.5f)
            assertEquals((18 + 28).dp.toPx(), avatarCentre - cardLeft, 0.5f)
        }
    }

    private fun avatarLeft(letter: String = "M") =
        text(letter, unmerged = true).fetchSemanticsNode().boundsInRoot.left

    @Test
    fun editMode_circlesSlideAndTheTimeFades_insteadOfJumping() {
        show()
        val clock = composeTestRule.mainClock
        val normalLeft = avatarLeft()

        clock.autoAdvance = false
        text("Edit").performClick()
        clock.advanceTimeBy(100)
        // Partway in: the circle is arriving, the time is still fading out.
        composeTestRule.onNodeWithContentDescription("Remove Mom").assertExists()
        text("2 days").assertExists()
        val partwayIn = avatarLeft()
        clock.autoAdvance = true
        composeTestRule.waitForIdle()
        val editLeft = avatarLeft()
        text("2 days").assertDoesNotExist()
        assertTrue("$normalLeft < $partwayIn < $editLeft", partwayIn in normalLeft..editLeft)
        assertTrue(partwayIn != normalLeft && partwayIn != editLeft)

        clock.autoAdvance = false
        text("Done").performClick()
        clock.advanceTimeBy(100)
        // Partway out: the circle is leaving, the time is fading back in.
        composeTestRule.onNodeWithContentDescription("Remove Mom").assertExists()
        text("2 days").assertExists()
        val partwayOut = avatarLeft()
        clock.autoAdvance = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Remove Mom").assertDoesNotExist()
        assertTrue(partwayOut > normalLeft && partwayOut < editLeft)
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
    fun confirmingRemove_startsRemovingWhileTheSheetSlidesAway_andTheRowFoldsUp() {
        // Like the database: removing someone takes them off the list.
        var list by mutableStateOf(people)
        composeTestRule.setContent {
            BeenAWhileTheme {
                PeopleScreen(
                    people = list,
                    onRemove = { id ->
                        removed += id
                        list = list.filterNot { it.id == id }
                    },
                    onAdd = {}
                )
            }
        }
        text("Edit").performClick()
        composeTestRule.onNodeWithContentDescription("Remove Arjun Kapoor").performClick()
        text("Remove Arjun?").assertIsDisplayed()
        fun top(name: String) = text(name).fetchSemanticsNode().boundsInRoot.top
        val arjunTop = top("Arjun Kapoor")
        val rohanTop = top("Rohan Nair")
        val clock = composeTestRule.mainClock

        clock.autoAdvance = false
        text("Remove").performClick()
        clock.advanceTimeBy(50)

        assertEquals(listOf(3L), removed)
        // Still sliding away, still about Arjun.
        text("Remove Arjun?").assertExists()
        // The row is folding up: the next one is on its way up, not there at once.
        // (A fading row is only drawn, so tests can't find it by its text.)
        val rohanPartway = top("Rohan Nair")
        assertTrue("$arjunTop < $rohanPartway < $rohanTop", rohanPartway in arjunTop..rohanTop)
        assertTrue(rohanPartway != arjunTop && rohanPartway != rohanTop)

        clock.autoAdvance = true
        composeTestRule.waitForIdle()
        text("Remove Arjun?").assertDoesNotExist()
        text("Arjun Kapoor").assertDoesNotExist()
        assertEquals(arjunTop, top("Rohan Nair"), 0.5f)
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
    fun ago_followsDaysWeeksAndMonths_butNotTodayOrYesterday() {
        show()

        // Three rows say "ago": 2 days, 5 weeks and 2 months.
        composeTestRule.onAllNodesWithText("ago").assertCountEquals(3)
    }

    @Test
    fun editMode_keepsTheReachOutCounts() {
        show()

        text("Edit").performClick()

        text("12 reach-outs").assertIsDisplayed()
        text("1 reach-out").assertIsDisplayed()
        text("No reach-outs yet").assertIsDisplayed()
    }

    @Test
    fun avatars_showTheFirstLetter_orTheIconWithoutOne() {
        show()

        listOf("M", "P", "A", "R", "S").forEach { text(it).assertIsDisplayed() }
        composeTestRule.onAllNodesWithTag(AVATAR_ICON_TAG).assertCountEquals(1)
    }

    @Test
    fun removeSheet_showsThePersonsAvatar() {
        show()
        text("Edit").performClick()

        composeTestRule.onNodeWithContentDescription("Remove Arjun Kapoor").performClick()

        // One in the list, one on the sheet.
        composeTestRule.onAllNodesWithText("A").assertCountEquals(2)
    }

    @Test
    fun removeSheet_forSomeoneWithoutALetter_showsTheIcon() {
        show()
        text("Edit").performClick()

        composeTestRule.onNodeWithContentDescription("Remove +44 7700 900006").performClick()

        composeTestRule.onAllNodesWithTag(AVATAR_ICON_TAG).assertCountEquals(2)
    }

    private fun openRemoveSheetForArjun() {
        show()
        text("Edit").performClick()
        composeTestRule.onNodeWithContentDescription("Remove Arjun Kapoor").performClick()
        text("Remove Arjun?").assertIsDisplayed()
    }

    private fun assertSheetClosedWithoutRemoving() {
        composeTestRule.waitForIdle()
        text("Remove Arjun?").assertDoesNotExist()
        assertEquals(emptyList<Long>(), removed)
    }

    @Test
    fun swipingTheSheetDown_removesNobody() {
        openRemoveSheetForArjun()

        text("Remove Arjun?").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 2000f)
        }

        assertSheetClosedWithoutRemoving()
    }

    @Test
    fun tappingAboveTheSheet_removesNobody() {
        openRemoveSheetForArjun()

        text("Remove Arjun?").performTouchInput { click(Offset(centerX, -400f)) }

        assertSheetClosedWithoutRemoving()
    }

    @Test
    fun back_closesTheSheet_andRemovesNobody() {
        openRemoveSheetForArjun()

        // The sheet is its own window, so the Back key goes to it.
        val sheetWindow = ShadowDialog.getLatestDialog()
        sheetWindow.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
        sheetWindow.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK))

        assertSheetClosedWithoutRemoving()
    }

    @Test
    fun removingTheLastPerson_showsTheEmptyCircle_andLeavesEditMode() {
        var list by mutableStateOf(listOf(row(1, "Mom", 12, TimeAgo.Days(2))))
        composeTestRule.setContent {
            BeenAWhileTheme {
                PeopleScreen(
                    people = list,
                    onRemove = { id -> list = list.filterNot { it.id == id } },
                    onAdd = {}
                )
            }
        }
        text("Edit").performClick()
        composeTestRule.onNodeWithContentDescription("Remove Mom").performClick()

        text("Remove").performClick()
        composeTestRule.waitForIdle()
        text("Your circle is empty").assertIsDisplayed()

        // Someone added later shows up as a normal row, not in edit mode.
        list = listOf(row(2, "Priya Sharma", 6, TimeAgo.Today))
        composeTestRule.waitForIdle()
        text("Edit").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Remove Priya Sharma").assertDoesNotExist()
    }

    @Test
    fun editModeAndTheRemoveSheet_comeBackAfterTheScreenIsRebuilt() {
        val restorationTester = StateRestorationTester(composeTestRule)
        restorationTester.setContent {
            BeenAWhileTheme {
                PeopleScreen(people = people, onRemove = { removed += it }, onAdd = {})
            }
        }
        text("Edit").performClick()
        composeTestRule.onNodeWithContentDescription("Remove Arjun Kapoor").performClick()

        restorationTester.emulateSavedInstanceStateRestore()

        text("Remove Arjun?").assertIsDisplayed()
        text("Done").assertExists()
        composeTestRule.onNodeWithContentDescription("Remove Mom").assertExists()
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

    private var addTaps = 0

    private fun showWithAdd(list: List<PersonRow>) {
        composeTestRule.setContent {
            BeenAWhileTheme { PeopleScreen(people = list, onRemove = {}, onAdd = { addTaps++ }) }
        }
    }

    @Test
    fun roomForMoreCard_andThePlus_bothOpenThePicker() {
        showWithAdd(people)

        text("Room for more").assertIsDisplayed()
        text("Anyone else on your mind?").assertIsDisplayed()
        text("Add").performClick()
        composeTestRule.onNodeWithContentDescription("Add people").performClick()

        assertEquals(2, addTaps)
    }

    @Test
    fun editMode_hidesTheCardAndThePlus() {
        showWithAdd(people)

        text("Edit").performClick()

        text("Room for more").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Add people").assertDoesNotExist()
    }

    @Test
    fun emptyList_stillShowsTheCard() {
        showWithAdd(emptyList())

        text("Room for more").assertIsDisplayed()
        text("Your circle is empty").assertIsDisplayed()
    }
}
