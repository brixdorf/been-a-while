// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.today

import android.animation.ValueAnimator
import android.content.Context
import android.content.pm.PackageInfo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.data.Note
import app.brixdorf.beenawhile.data.NoteKind
import app.brixdorf.beenawhile.data.TimeAgo
import app.brixdorf.beenawhile.ui.people.PersonRow
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@Config(qualifiers = "w411dp-h891dp")
@RunWith(AndroidJUnit4::class)
class TodayScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    /** Android's animator duration scale; 0 is "Remove animations". The setter is hidden. */
    private fun setAnimationScale(scale: Float) {
        ValueAnimator::class.java.getMethod("setDurationScale", Float::class.javaPrimitiveType)
            .invoke(null, scale)
    }

    @After
    fun animationsBackOn() = setAnimationScale(1f)

    private fun row(id: Long, name: String, lastReachOut: TimeAgo? = null) = PersonRow(
        id = id,
        displayName = name,
        shortName = name.substringBefore(' '),
        initial = name.first().toString(),
        colorIndex = ((id - 1) % 4).toInt(),
        reachOutCount = if (lastReachOut == null) 0 else 1,
        lastReachOut = lastReachOut
    )

    private val mom = row(1, "Mom", TimeAgo.Days(2))
    private val priya = row(2, "Priya Sharma", TimeAgo.Days(23))
    private val arjun = row(3, "Arjun Kapoor")
    private val people = listOf(mom, priya, arjun)

    /** Shows Today; each reveal lands on the next of [picks]. Returns how many reveals ran. */
    private fun show(
        state: TodayState,
        picks: List<PersonRow> = emptyList(),
        evening: Boolean = false,
        hasWhatsApp: Boolean = true,
        canCall: Boolean = true,
        onCall: () -> Unit = {},
        onWhatsApp: () -> Unit = {},
        onAdd: () -> Unit = {}
    ) {
        var current by mutableStateOf(state)
        composeTestRule.setContent {
            BeenAWhileTheme {
                TodayScreen(
                    state = current,
                    evening = evening,
                    hasWhatsApp = hasWhatsApp,
                    canCall = canCall,
                    onReveal = {
                        current = current.copy(
                            picked = picks[current.reveals],
                            reveals = current.reveals + 1
                        )
                    },
                    onCall = onCall,
                    onWhatsApp = onWhatsApp,
                    onAdd = onAdd,
                    onSettings = {}
                )
            }
        }
    }

    private fun idle() = TodayState(people, picked = null, reveals = 0)

    private fun advance(millis: Long) {
        composeTestRule.mainClock.advanceTimeBy(millis)
        composeTestRule.waitForIdle()
    }

    private fun announced(text: String) = composeTestRule.onNode(hasContentDescription(text))

    private fun tap(text: String) = composeTestRule.onNodeWithText(text).performClick()

    @Test
    fun idle_asksTheQuestion_withReveal() {
        show(idle())

        composeTestRule.onNodeWithText("Who are you gonna call today?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Reveal").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pick someone else?").assertDoesNotExist()
        composeTestRule.onNodeWithText("Mom").assertDoesNotExist()
    }

    @Test
    fun fromFivePm_asksAboutTonight() {
        show(idle(), evening = true)

        composeTestRule.onNodeWithText("Who are you gonna call tonight?").assertIsDisplayed()
    }

    @Test
    fun reveal_spins_withTheButtonsFaded_thenShowsWhoWasPicked() {
        show(idle(), picks = listOf(priya))
        composeTestRule.mainClock.autoAdvance = false

        tap("Reveal")
        advance(500)
        announced("Picking someone").assertExists()
        composeTestRule.onNodeWithText("Pick someone else?").assertIsNotEnabled()
        // Hidden until it shows, so screen readers can't give it away.
        composeTestRule.onNodeWithText("Priya Sharma").assertDoesNotExist()
        composeTestRule.onNodeWithText("Who are you gonna call today?").assertDoesNotExist()

        advance(3_900)
        announced("Picking someone").assertExists()

        advance(400)
        announced("Picked Priya Sharma").assertExists()
        composeTestRule.onNodeWithText("Priya Sharma").assertIsDisplayed()
        composeTestRule.onNodeWithText("IT'S BEEN A WHILE SINCE YOU TALKED TO").assertIsDisplayed()
        composeTestRule.onNodeWithText("Last time you reached out: 23 days ago").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pick someone else?").assertIsEnabled()
    }

    @Test
    fun whoWasPicked_isAnnouncedPolitely() {
        show(TodayState(people, picked = priya, reveals = 1))

        val liveRegion = announced("Picked Priya Sharma").fetchSemanticsNode()
            .config[SemanticsProperties.LiveRegion]
        assertEquals(LiveRegionMode.Polite, liveRegion)
    }

    @Test
    fun pickSomeoneElse_playsTheSameSpin() {
        show(TodayState(people, picked = priya, reveals = 1), picks = listOf(priya, arjun))
        composeTestRule.mainClock.autoAdvance = false

        tap("Pick someone else?")
        advance(16)
        // The new person stays hidden from the first frame.
        composeTestRule.onNodeWithText("Arjun Kapoor").assertDoesNotExist()
        advance(4_384)
        announced("Picking someone").assertExists()
        composeTestRule.onNodeWithText("Pick someone else?").assertIsNotEnabled()

        advance(400)
        announced("Picked Arjun Kapoor").assertExists()
        composeTestRule.onNodeWithText("No reach-outs yet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pick someone else?").assertIsEnabled()
    }

    @Test
    fun someonePickedBeforeTheScreenShowed_showsAtOnce() {
        // As after a tab switch or rotating the phone.
        show(TodayState(people, picked = mom, reveals = 3))
        composeTestRule.mainClock.autoAdvance = false
        advance(16)

        announced("Picked Mom").assertExists()
        composeTestRule.onNodeWithText("Last time you reached out: 2 days ago").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pick someone else?").assertIsEnabled()
        composeTestRule.onNodeWithText("Reveal").assertDoesNotExist()
    }

    @Test
    fun onePerson_showsThemAtOnce_withoutPickSomeoneElse() {
        show(TodayState(listOf(mom), picked = mom, reveals = 0))
        composeTestRule.mainClock.autoAdvance = false
        advance(16)

        announced("Picked Mom").assertExists()
        composeTestRule.onNodeWithText("Call").assertIsDisplayed()
        composeTestRule.onNodeWithText("Reveal").assertDoesNotExist()
        composeTestRule.onNodeWithText("Pick someone else?").assertDoesNotExist()
    }

    @Test
    fun onePerson_asksToAddMore() {
        var added = 0
        show(TodayState(listOf(mom), picked = mom, reveals = 0), onAdd = { added++ })

        composeTestRule
            .onNodeWithText("You only have one person on your list. Want to add more?")
            .assertIsDisplayed()
        tap("Add people")

        assertEquals(1, added)
    }

    @Test
    fun manyPeople_noCardAskingToAddMore() {
        show(TodayState(people, picked = mom, reveals = 1))

        composeTestRule
            .onNodeWithText("You only have one person on your list. Want to add more?")
            .assertDoesNotExist()
    }

    @Test
    fun animationsOff_noSpin_theResultFadesIn() {
        setAnimationScale(0f)
        show(idle(), picks = listOf(priya))
        composeTestRule.mainClock.autoAdvance = false

        tap("Reveal")
        advance(100)
        announced("Picked Priya Sharma").assertExists()

        advance(300)
        composeTestRule.onNodeWithText("Priya Sharma").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pick someone else?").assertIsEnabled()
    }

    @Test
    fun whatsApp_showsOnlyWhenInstalled() {
        show(TodayState(people, picked = mom, reveals = 1), hasWhatsApp = false)

        composeTestRule.onNodeWithContentDescription("WhatsApp").assertDoesNotExist()
    }

    @Test
    fun whatsApp_showsWhenInstalled() {
        show(TodayState(people, picked = mom, reveals = 1), hasWhatsApp = true)

        composeTestRule.onNodeWithContentDescription("WhatsApp").assertIsDisplayed()
    }

    @Test
    fun hasWhatsApp_findsWhatsAppOrWhatsAppBusiness() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(context.hasWhatsApp())

        shadowOf(context.packageManager).installPackage(
            PackageInfo().apply { packageName = "com.whatsapp.w4b" }
        )

        assertTrue(context.hasWhatsApp())
    }

    @Test
    fun nobody_asksToAddPeople() {
        var added = 0
        show(TodayState(emptyList(), picked = null, reveals = 0), onAdd = { added++ })

        composeTestRule.onNodeWithText("Your circle is empty").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "Add a few people and the app will pick one."
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText("Reveal").assertDoesNotExist()
        tap("Add people")

        assertEquals(1, added)
    }

    @Test
    fun pickedPersonRemoved_goesBackToReveal() {
        var state by mutableStateOf(TodayState(people, picked = priya, reveals = 1))
        composeTestRule.setContent {
            BeenAWhileTheme {
                TodayScreen(state, false, true, true, {
                }, onCall = {}, onWhatsApp = {}, onAdd = {}, onSettings = {})
            }
        }

        state = TodayState(listOf(mom, arjun), picked = null, reveals = 1)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Reveal").assertIsDisplayed()
        composeTestRule.onNodeWithText("Priya Sharma").assertDoesNotExist()
    }

    @Test
    fun callAndWhatsApp_doNothingDuringTheSpin_thenWorkOnceTheResultShows() {
        var calls = 0
        var messages = 0
        show(idle(), picks = listOf(priya), onCall = { calls++ }, onWhatsApp = { messages++ })
        composeTestRule.mainClock.autoAdvance = false

        tap("Reveal")
        advance(500)
        composeTestRule.onNodeWithText("Call").assertIsNotEnabled().performClick()
        composeTestRule.onNodeWithContentDescription("WhatsApp").assertIsNotEnabled()
            .performClick()
        advance(4_300)
        assertEquals(0 to 0, calls to messages)

        tap("Call")
        composeTestRule.onNodeWithContentDescription("WhatsApp").performClick()
        assertEquals(1 to 1, calls to messages)
    }

    @Test
    fun call_whenThePhoneCantMakeCalls_isFadedNotHidden() {
        var calls = 0
        show(TodayState(people, picked = mom, reveals = 1), canCall = false, onCall = { calls++ })

        composeTestRule.onNodeWithText("Call").assertIsDisplayed().assertIsNotEnabled()
            .performClick()
        assertEquals(0, calls)
    }

    @Test
    fun reachedOut_showsWhoWithReachedOut_insteadOfTheButtons() {
        show(
            TodayState(
                people,
                picked = priya,
                reveals = 1,
                reachedOut = ReachedOut(priya, note = null, noteShown = true)
            )
        )

        composeTestRule.onNodeWithText("Priya Sharma").assertIsDisplayed()
        composeTestRule.onNodeWithText("Reached out").assertIsDisplayed()
        composeTestRule.onNodeWithText("Call").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("WhatsApp").assertDoesNotExist()
        composeTestRule.onNodeWithText("Pick someone else?").assertDoesNotExist()
    }

    @Test
    fun undo_bringsBackTheResult_withBothButtons() {
        var state by mutableStateOf(
            TodayState(
                people,
                picked = priya,
                reveals = 1,
                reachedOut = ReachedOut(priya, note = null, noteShown = true)
            )
        )
        composeTestRule.setContent {
            BeenAWhileTheme {
                TodayScreen(state, false, true, true, {
                }, onCall = {}, onWhatsApp = {}, onAdd = {}, onSettings = {})
            }
        }

        state = state.copy(reachedOut = null)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Reached out").assertDoesNotExist()
        announced("Picked Priya Sharma").assertExists()
        composeTestRule.onNodeWithText("Call").assertIsEnabled()
        composeTestRule.onNodeWithContentDescription("WhatsApp").assertIsEnabled()
        composeTestRule.onNodeWithText("Pick someone else?").assertIsEnabled()
    }

    private fun reachedOut(note: Note, noteShown: Boolean = true, person: PersonRow = priya) =
        TodayState(people, person, 1, reachedOut = ReachedOut(person, note, noteShown))

    private fun shows(vararg texts: String) = texts.forEach {
        composeTestRule.onNodeWithText(it).assertIsDisplayed()
    }

    @Test
    fun note_waitsUntilTheUserIsBack() {
        var state by mutableStateOf(reachedOut(Note(NoteKind.WEEK, 3), noteShown = false))
        composeTestRule.setContent {
            BeenAWhileTheme {
                TodayScreen(state, false, true, true, {
                }, onCall = {}, onWhatsApp = {}, onAdd = {}, onSettings = {})
            }
        }
        composeTestRule.onNodeWithText("Different people you've reached this week.")
            .assertDoesNotExist()

        state = reachedOut(Note(NoteKind.WEEK, 3))

        shows("3", "this week", "Different people you've reached this week.")
    }

    @Test
    fun gapNote_namesThemByFirstName() {
        show(reachedOut(Note(NoteKind.GAP, 41)))

        shows("41", "days", "First time you've talked to Priya in 41 days.")
    }

    @Test
    fun countNote_saysTheOrdinal() {
        show(reachedOut(Note(NoteKind.PERSON_COUNT, 25)))

        shows("25", "times", "That's your 25th time reaching out to Priya.")
    }

    @Test
    fun ordinals_areEnglishOnes() {
        assertEquals(
            listOf("1st", "2nd", "3rd", "5th", "11th", "21st", "50th", "100th", "102nd"),
            listOf(1, 2, 3, 5, 11, 21, 50, 100, 102).map(::ordinal)
        )
    }

    @Test
    fun monthNote() {
        show(reachedOut(Note(NoteKind.MONTH, 25)))

        shows("25", "this month", "That's more than all of last month.")
    }

    @Test
    fun peopleNote() {
        show(reachedOut(Note(NoteKind.PEOPLE, 7, 9)))

        shows("7", "of 9", "You've reached 7 of your 9 people this month.")
    }

    @Test
    fun thanksNote_hasNoNumber() {
        show(reachedOut(Note(NoteKind.THANKS)))

        shows(
            "Thanks for reaching out to them. It is things like these which make our life a " +
                "tad bit sweeter."
        )
        composeTestRule.onNodeWithText("0").assertDoesNotExist()
    }

    @Test
    fun aPersonWithNoName_isNamedByTheirNumber() {
        val noName = PersonRow(4, "+44 7700 900004", "+44 7700 900004", null, 3, 0, null)

        show(reachedOut(Note(NoteKind.GAP, 30), person = noName))

        shows("First time you've talked to +44 7700 900004 in 30 days.")
    }
}
