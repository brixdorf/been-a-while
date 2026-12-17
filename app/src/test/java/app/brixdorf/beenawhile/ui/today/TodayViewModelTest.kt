// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.today

import app.brixdorf.beenawhile.AnalyticsEvent
import app.brixdorf.beenawhile.FakeAnalytics
import app.brixdorf.beenawhile.MainDispatcherRule
import app.brixdorf.beenawhile.data.FakeMilestoneRepository
import app.brixdorf.beenawhile.data.FakeNoteRepository
import app.brixdorf.beenawhile.data.FakePeopleRepository
import app.brixdorf.beenawhile.data.Person
import app.brixdorf.beenawhile.data.ReachOut
import app.brixdorf.beenawhile.data.ReachOutMethod
import app.brixdorf.beenawhile.ui.people.TimeAgo
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    // 9 Dec 2026, 10:00 in India.
    private val now = Instant.parse("2026-12-09T04:30:00Z")
    private val zone = ZoneId.of("Asia/Kolkata")
    private val clock = Clock.fixed(now, zone)

    /** Always draws [ticket], so the weighted pick is known. */
    private class FixedRandom(private val ticket: Int) : Random() {
        override fun nextBits(bitCount: Int) = error("not used")

        override fun nextInt(until: Int) = ticket
    }

    private fun daysAgo(days: Long) = now.minusSeconds(days * 86_400)

    private fun person(id: Long, name: String, addedDaysAgo: Long, reachedDaysAgo: Long? = null) =
        Person(
            id = id,
            name = name,
            phoneNumber = "+44 7700 90000$id",
            lookupKey = "key-$id",
            reachOutCount = if (reachedDaysAgo == null) 0 else 1,
            lastReachOutAt = reachedDaysAgo?.let(::daysAgo),
            addedAt = daysAgo(addedDaysAgo)
        )

    private val mom = person(1, "Mom", addedDaysAgo = 90, reachedDaysAgo = 0)
    private val priya = person(2, "Priya Sharma", addedDaysAgo = 30)

    /** A clock whose time tests can move. */
    private class MovableClock(var now: Instant, private val zone: ZoneId) : Clock() {
        override fun instant() = now

        override fun getZone() = zone

        override fun withZone(zone: ZoneId) = MovableClock(now, zone)
    }

    private fun runWithViewModel(
        vararg people: Person,
        random: Random = Random(1),
        clock: Clock = this.clock,
        repository: FakePeopleRepository = FakePeopleRepository(people.toList()),
        notes: FakeNoteRepository = FakeNoteRepository(),
        milestones: FakeMilestoneRepository = FakeMilestoneRepository(),
        analytics: FakeAnalytics = FakeAnalytics(),
        block: suspend (TodayViewModel, FakePeopleRepository) -> Unit
    ) = runTest {
        val viewModel = TodayViewModel(repository, notes, milestones, clock, random, analytics)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect {}
        }
        block(viewModel, repository)
    }

    @Test
    fun beforeAnyReveal_nobodyIsPicked() = runWithViewModel(mom, priya) { viewModel, _ ->
        val state = viewModel.state.value!!

        assertEquals(listOf("Mom", "Priya Sharma"), state.people.map { it.displayName })
        assertNull(state.picked)
        assertEquals(0, state.reveals)
    }

    @Test
    fun onePerson_isPickedWithoutAReveal() = runWithViewModel(priya) { viewModel, _ ->
        val state = viewModel.state.value!!

        assertEquals("Priya Sharma", state.picked?.displayName)
        assertEquals(0, state.reveals)
    }

    @Test
    fun nobody_hasNobodyPicked() = runWithViewModel { viewModel, _ ->
        assertEquals(TodayState(emptyList(), picked = null, reveals = 0), viewModel.state.value)
    }

    @Test
    fun reveal_weighsByDaysSinceTheLastReachOut_orSinceAdded() {
        // Mom was reached today: weight 1, ticket 0. Priya was added 30 days ago and never
        // reached: weight 31, tickets 1 to 31.
        runWithViewModel(mom, priya, random = FixedRandom(0)) { viewModel, _ ->
            viewModel.reveal()
            assertEquals("Mom", viewModel.state.value?.picked?.displayName)
        }
        runWithViewModel(mom, priya, random = FixedRandom(1)) { viewModel, _ ->
            viewModel.reveal()
            assertEquals("Priya Sharma", viewModel.state.value?.picked?.displayName)
        }
        runWithViewModel(mom, priya, random = FixedRandom(31)) { viewModel, _ ->
            viewModel.reveal()
            assertEquals("Priya Sharma", viewModel.state.value?.picked?.displayName)
        }
    }

    @Test
    fun reveal_showsHowLongAgoTheLastReachOutWas() {
        val arjun = person(3, "Arjun Kapoor", addedDaysAgo = 90, reachedDaysAgo = 23)
        runWithViewModel(arjun, priya, random = FixedRandom(0)) { viewModel, _ ->
            viewModel.reveal()

            assertEquals(TimeAgo.Days(23), viewModel.state.value?.picked?.lastReachOut)
        }
    }

    @Test
    fun pickAgain_alwaysPicksSomeoneElse_andCountsEachReveal() =
        runWithViewModel(mom, priya) { viewModel, _ ->
            viewModel.reveal()
            repeat(5) {
                val before = viewModel.state.value!!.picked

                viewModel.reveal()

                assertNotEquals(before, viewModel.state.value!!.picked)
            }
            assertEquals(6, viewModel.state.value!!.reveals)
        }

    @Test
    fun pickedPersonRemoved_goesBackToTheStart() =
        runWithViewModel(mom, priya, person(3, "Arjun Kapoor", 10)) { viewModel, repository ->
            viewModel.reveal()
            val picked = viewModel.state.value!!.picked!!

            repository.remove(picked.id)

            assertNull(viewModel.state.value!!.picked)
            assertEquals(2, viewModel.state.value!!.people.size)
        }

    @Test
    fun beforeTheReveal_whoWillBePickedIsChosenAlready_andTheRevealLandsOnThem() =
        runWithViewModel(mom, priya, person(3, "Arjun Kapoor", 10)) { viewModel, _ ->
            val next = viewModel.state.value!!.next
            assertNotNull(next)
            assertNull(viewModel.state.value!!.picked)

            viewModel.reveal()

            assertEquals(next, viewModel.state.value!!.picked)
        }

    @Test
    fun whoWillBePicked_staysTheSame_whileTodayWaits() =
        runWithViewModel(mom, priya, person(3, "Arjun Kapoor", 10)) { viewModel, repository ->
            val next = viewModel.state.value!!.next!!

            repository.remove(listOf(1L, 2L, 3L).first { it != next.id })

            assertEquals(next, viewModel.state.value!!.next)
        }

    @Test
    fun whoWillBePickedRemoved_someoneElseIsChosen() =
        runWithViewModel(mom, priya, person(3, "Arjun Kapoor", 10)) { viewModel, repository ->
            val next = viewModel.state.value!!.next!!

            repository.remove(next.id)

            val again = viewModel.state.value!!.next
            assertNotNull(again)
            assertNotEquals(next.id, again!!.id)
        }

    @Test
    fun question_asksAboutTonightFromFivePm() {
        val evening = Clock.fixed(Instant.parse("2026-12-09T11:30:00Z"), zone)
        runWithViewModel(mom, clock = evening) { viewModel, _ ->
            assertTrue(viewModel.isEvening())
        }
        runWithViewModel(mom) { viewModel, _ -> assertFalse(viewModel.isEvening()) }
    }

    @Test
    fun reachOut_savesOneForWhoIsShowing_thenOpensTheOtherAppWithTheirNumber() =
        runWithViewModel(mom, priya, random = FixedRandom(1)) { viewModel, repository ->
            viewModel.reveal()
            val opened = mutableListOf<String>()

            viewModel.reachOut(ReachOutMethod.WHATSAPP) {
                opened += it
                true
            }

            assertEquals(listOf("+44 7700 900002"), opened)
            assertEquals(
                listOf(ReachOut(1, 2, repository.now, ReachOutMethod.WHATSAPP)),
                repository.reachOuts.value
            )
        }

    @Test
    fun whatsApp_usesItsOwnNumber_andCallTheOther() {
        val twoNumbers = priya.copy(whatsAppNumber = "+44 7700 900123")
        runWithViewModel(twoNumbers) { viewModel, _ ->
            val opened = mutableListOf<String>()

            ReachOutMethod.entries.forEach { method ->
                viewModel.reachOut(method) { opened.add(it) }
                viewModel.onResume()
            }

            assertEquals(listOf("+44 7700 900002", "+44 7700 900123"), opened)
        }
    }

    @Test
    fun reachOut_whenTheOtherAppCantOpen_isNotKept() =
        runWithViewModel(mom, priya) { viewModel, repository ->
            viewModel.reveal()

            viewModel.reachOut(ReachOutMethod.CALL) { false }

            assertEquals(emptyList<ReachOut>(), repository.reachOuts.value)
        }

    @Test
    fun reachOut_withNobodyShowing_savesNothing() =
        runWithViewModel(mom, priya) { viewModel, repository ->
            var opened = false

            viewModel.reachOut(ReachOutMethod.CALL) {
                opened = true
                true
            }

            assertFalse(opened)
            assertEquals(emptyList<ReachOut>(), repository.reachOuts.value)
        }

    @Test
    fun reachOut_showsReachedOut() = runWithViewModel(mom, priya, random = FixedRandom(1)) {
            viewModel,
            _
        ->
        viewModel.reveal()

        viewModel.reachOut(ReachOutMethod.CALL) { true }

        assertEquals("Priya Sharma", viewModel.state.value!!.reachedOut?.person?.displayName)
    }

    @Test
    fun reachedOut_showsForTheRestOfTheDay_alsoAfterTheAppRestarts() {
        val repository = FakePeopleRepository(listOf(mom, priya))
        // 23:59 the same day in India.
        val lateTonight = Clock.fixed(Instant.parse("2026-12-09T18:29:00Z"), zone)
        runWithViewModel(repository = repository, random = FixedRandom(1)) { viewModel, _ ->
            viewModel.reveal()
            viewModel.reachOut(ReachOutMethod.CALL) { true }
        }

        runWithViewModel(repository = repository, clock = lateTonight) { viewModel, _ ->
            assertEquals("Priya Sharma", viewModel.state.value!!.reachedOut?.person?.displayName)
        }
    }

    @Test
    fun reachedOutYesterday_todayAsksTheQuestionAgain() {
        val repository = FakePeopleRepository(listOf(mom, priya))
        // 23:59 the day before, in India.
        repository.now = Instant.parse("2026-12-08T18:29:00Z")
        runWithViewModel(repository = repository, random = FixedRandom(1)) { viewModel, _ ->
            viewModel.reveal()
            viewModel.reachOut(ReachOutMethod.CALL) { true }
        }

        runWithViewModel(repository = repository) { viewModel, _ ->
            assertNull(viewModel.state.value!!.reachedOut)
            assertNull(viewModel.state.value!!.picked)
        }
    }

    @Test
    fun appLeftOpenOvernight_nextMorningAsksTheQuestionAgain() {
        val clock = MovableClock(now, zone)
        runWithViewModel(mom, priya, clock = clock) { viewModel, _ ->
            viewModel.reveal()
            viewModel.reachOut(ReachOutMethod.CALL) { true }
            viewModel.onResume()

            clock.now = now.plusSeconds(86_400)
            viewModel.onResume()

            assertNull(viewModel.state.value!!.reachedOut)
            assertNull(viewModel.state.value!!.picked)
            assertEquals(TimeAgo.Yesterday, viewModel.state.value!!.people[0].lastReachOut)
        }
    }

    @Test
    fun reachedOutPersonRemoved_todayGoesBackToTheStart() =
        runWithViewModel(mom, priya, random = FixedRandom(1)) { viewModel, repository ->
            viewModel.reveal()
            viewModel.reachOut(ReachOutMethod.CALL) { true }

            repository.remove(2)

            assertNull(viewModel.state.value!!.reachedOut)
        }

    @Test
    fun reachOut_onlyOnce_untilTheUserComesBack() =
        runWithViewModel(mom, priya) { viewModel, repository ->
            viewModel.reveal()

            viewModel.reachOut(ReachOutMethod.CALL) { true }
            viewModel.reachOut(ReachOutMethod.WHATSAPP) { true }

            assertEquals(1, repository.reachOuts.value.size)
        }

    @Test
    fun comingBack_offersUndo_onlyThatOnce() = runWithViewModel(mom, priya) { viewModel, _ ->
        viewModel.reveal()
        viewModel.reachOut(ReachOutMethod.CALL) { true }
        assertNull(viewModel.undo.value)

        viewModel.onResume()
        assertEquals(1L, viewModel.undo.value)

        viewModel.closeUndo(undo = false)
        viewModel.onResume()
        assertNull(viewModel.undo.value)
    }

    @Test
    fun undo_deletesTheReachOut_andBringsBackWhoWasPicked() =
        runWithViewModel(mom, priya, random = FixedRandom(1)) { viewModel, repository ->
            viewModel.reveal()
            viewModel.reachOut(ReachOutMethod.CALL) { true }
            viewModel.onResume()

            viewModel.closeUndo(undo = true)

            assertEquals(emptyList<ReachOut>(), repository.reachOuts.value)
            assertNull(viewModel.undo.value)
            assertNull(viewModel.state.value!!.reachedOut)
            assertEquals("Priya Sharma", viewModel.state.value!!.picked?.displayName)
        }

    @Test
    fun undo_whenTheOtherAppCouldntOpen_isNotOffered() =
        runWithViewModel(mom, priya) { viewModel, _ ->
            viewModel.reveal()
            viewModel.reachOut(ReachOutMethod.CALL) { false }

            viewModel.onResume()

            assertNull(viewModel.undo.value)
            assertNull(viewModel.state.value!!.reachedOut)
        }

    @Test
    fun note_isHiddenUntilTheUserComesBack() = runWithViewModel(mom, priya) { viewModel, _ ->
        viewModel.reveal()
        viewModel.reachOut(ReachOutMethod.CALL) { true }
        assertFalse(viewModel.state.value!!.reachedOut!!.noteShown)

        viewModel.onResume()

        assertTrue(viewModel.state.value!!.reachedOut!!.noteShown)
    }

    @Test
    fun firstReachOutEver_getsTheThanksNote() = runWithViewModel(mom, priya) { viewModel, _ ->
        viewModel.reveal()
        viewModel.reachOut(ReachOutMethod.CALL) { true }

        assertEquals(Note(NoteKind.THANKS), viewModel.state.value!!.reachedOut!!.note)
    }

    /** Mom (1) and Arjun (3) were reached this week; Priya (2) is reached now. */
    private fun busyWeek() = FakePeopleRepository(
        listOf(mom, priya, person(3, "Arjun Kapoor", addedDaysAgo = 90))
    ).apply {
        reachOuts.value = listOf(
            ReachOut(1, 1, daysAgo(1), ReachOutMethod.CALL),
            ReachOut(2, 3, daysAgo(1), ReachOutMethod.CALL)
        )
    }

    @Test
    fun note_isNeverTheSameKindAsTheLastShown() = repeat(20) { seed ->
        // Both "3 this week" and "3 of 3" fit; the last note shown was a week one.
        val notes = FakeNoteRepository(reachOutId = 2, kind = "WEEK")
        runWithViewModel(
            repository = busyWeek(),
            notes = notes,
            random = Random(seed),
            clock = Clock.fixed(Instant.parse("2026-12-10T04:30:00Z"), zone)
        ) { viewModel, repository ->
            repository.now = Instant.parse("2026-12-10T04:30:00Z")
            while (viewModel.state.value!!.picked?.id != 2L) viewModel.reveal()
            viewModel.reachOut(ReachOutMethod.CALL) { true }

            assertEquals(Note(NoteKind.PEOPLE, 3, 3), viewModel.state.value!!.reachedOut!!.note)
            assertEquals("PEOPLE", notes.kind)
        }
    }

    @Test
    fun note_staysTheSame_afterTheAppRestarts() {
        val repository = busyWeek()
        val notes = FakeNoteRepository()
        val thursday = Clock.fixed(Instant.parse("2026-12-10T04:30:00Z"), zone)
        repository.now = Instant.parse("2026-12-10T04:30:00Z")
        var first: Note? = null
        runWithViewModel(repository = repository, notes = notes, clock = thursday) { viewModel, _ ->
            while (viewModel.state.value!!.picked?.id != 2L) viewModel.reveal()
            viewModel.reachOut(ReachOutMethod.CALL) { true }
            first = viewModel.state.value!!.reachedOut!!.note
        }

        repeat(10) { seed ->
            runWithViewModel(
                repository = repository,
                notes = notes,
                clock = thursday,
                random = Random(seed)
            ) { viewModel, _ ->
                assertEquals(first, viewModel.state.value!!.reachedOut!!.note)
            }
        }
    }

    /** [count] earlier reach-outs to Mom, before today. */
    private fun reachedBefore(count: Int) = FakePeopleRepository(listOf(mom, priya)).apply {
        reachOuts.value = (1..count).map {
            ReachOut(it.toLong(), 1, daysAgo(2), ReachOutMethod.CALL)
        }
    }

    @Test
    fun theTapReachingAMilestone_showsItOnComingBack_inPlaceOfTheNote_thenUndo() {
        val milestones = FakeMilestoneRepository()
        runWithViewModel(repository = reachedBefore(49), milestones = milestones) { viewModel, _ ->
            viewModel.reveal()
            viewModel.reachOut(ReachOutMethod.CALL) { true }
            assertNull(viewModel.milestone.value)

            viewModel.onResume()

            assertEquals(50, viewModel.milestone.value)
            assertEquals(50, milestones.shown)
            assertFalse(viewModel.state.value!!.reachedOut!!.noteShown)
            assertNull(viewModel.undo.value)

            viewModel.closeMilestone()

            assertNull(viewModel.milestone.value)
            assertEquals(50L, viewModel.undo.value)
            assertFalse(viewModel.state.value!!.reachedOut!!.noteShown)
            assertFalse(viewModel.mayAskToShare())
        }
    }

    @Test
    fun aTapNotReachingAMilestone_showsNone() =
        runWithViewModel(repository = reachedBefore(50)) { viewModel, _ ->
            viewModel.reveal()
            viewModel.reachOut(ReachOutMethod.CALL) { true }
            viewModel.onResume()

            assertNull(viewModel.milestone.value)
            assertEquals(51L, viewModel.undo.value)
            assertTrue(viewModel.mayAskToShare())
        }

    @Test
    fun undoingAMilestone_neitherShowsItAgainNorTakesItBack() {
        val milestones = FakeMilestoneRepository()
        runWithViewModel(repository = reachedBefore(9), milestones = milestones) { viewModel, _ ->
            viewModel.reveal()
            viewModel.reachOut(ReachOutMethod.CALL) { true }
            viewModel.onResume()
            viewModel.closeMilestone()
            viewModel.closeUndo(undo = true)
            assertEquals(10, milestones.shown)

            viewModel.reveal()
            viewModel.reachOut(ReachOutMethod.CALL) { true }
            viewModel.onResume()

            assertNull(viewModel.milestone.value)
            assertEquals(10, milestones.shown)
        }
    }

    @Test
    fun aMilestone_isCountedFromEveryReachOut_removedPeoplesIncluded() {
        // 24 reach-outs to someone since removed, then one to Mom: the 25th.
        val repository = FakePeopleRepository(listOf(mom, priya)).apply {
            reachOuts.value =
                (1..24).map { ReachOut(it.toLong(), 9, daysAgo(3), ReachOutMethod.CALL) }
        }
        runWithViewModel(repository = repository) { viewModel, _ ->
            viewModel.reveal()
            viewModel.reachOut(ReachOutMethod.CALL) { true }
            viewModel.onResume()

            assertEquals(25, viewModel.milestone.value)
        }
    }

    @Test
    fun analytics_countsRevealsReachOutsMilestonesAndUndo() {
        val analytics = FakeAnalytics()
        runWithViewModel(repository = reachedBefore(9), analytics = analytics) { viewModel, _ ->
            viewModel.reveal()
            viewModel.reveal()
            // WhatsApp couldn't open: nothing to count.
            viewModel.reachOut(ReachOutMethod.WHATSAPP) { false }
            viewModel.reachOut(ReachOutMethod.CALL) { true }
            viewModel.onResume()
            viewModel.closeMilestone()
            viewModel.closeUndo(undo = true)
        }

        assertEquals(
            listOf(
                AnalyticsEvent.Revealed,
                AnalyticsEvent.PickedSomeoneElse,
                AnalyticsEvent.reachedOut(ReachOutMethod.CALL),
                AnalyticsEvent.milestoneReached(10),
                AnalyticsEvent.ReachOutUndone
            ),
            analytics.events
        )
    }
}
