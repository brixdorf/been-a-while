// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.stats

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.MainDispatcherRule
import app.brixdorf.beenawhile.data.MemorySettings
import app.brixdorf.beenawhile.data.PeopleRepository
import app.brixdorf.beenawhile.data.Person
import app.brixdorf.beenawhile.data.ReachOut
import app.brixdorf.beenawhile.data.ReachOutMethod
import app.brixdorf.beenawhile.data.SetupRepository
import app.brixdorf.beenawhile.data.setReachOuts
import app.brixdorf.beenawhile.data.testPeople
import app.brixdorf.beenawhile.ui.people.PersonRow
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class StatsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val zone = ZoneId.of("Asia/Kolkata")

    // Thursday 26 Nov 2026.
    private val today = LocalDate.of(2026, 11, 26)

    private fun at(text: String): Instant = LocalDateTime.parse(text).atZone(zone).toInstant()

    private fun person(id: Long, name: String, added: String = "2026-06-10T10:00") =
        Person(id, name, "+44 7700 90000$id", "key-$id", 0, null, at(added))

    private val mom = person(1, "Mom")
    private val rohan = person(2, "Rohan Nair")
    private val arjun = person(3, "Arjun Kapoor")

    private var nextId = 1L

    private fun reachOut(
        personId: Long,
        time: String,
        method: ReachOutMethod = ReachOutMethod.CALL
    ) = ReachOut(nextId++, personId, at(time), method)

    private val start = LocalDate.of(2026, 6, 10)

    private fun state(
        people: List<Person>,
        reachOuts: List<ReachOut>,
        month: YearMonth? = null,
        start: LocalDate = this.start
    ) = statsState(people, reachOuts, start, today, zone, month)

    @Test
    fun thisMonth_countsItsReachOuts_andHow() {
        val reachOuts = listOf(
            reachOut(1, "2026-10-03T19:00"),
            reachOut(1, "2026-11-02T19:00"),
            reachOut(3, "2026-11-05T19:00", ReachOutMethod.WHATSAPP),
            // Someone since removed still counts.
            reachOut(9, "2026-11-06T19:00")
        )

        val month = state(listOf(mom, rohan, arjun), reachOuts).month

        assertEquals(YearMonth.of(2026, 11), month.month)
        assertEquals(3, month.count)
        assertEquals(1, month.upFrom)
        assertEquals(2, month.calls)
        assertEquals(1, month.whatsApp)
    }

    @Test
    fun theMonthBars_goBackSixMonths_butNeverBeforeTheStart() {
        val reachOuts = listOf(reachOut(1, "2026-07-03T19:00"))

        val august = state(listOf(mom), reachOuts, YearMonth.of(2026, 8)).month
        val november = state(listOf(mom), reachOuts).month

        assertEquals(listOf(6, 7, 8), august.bars.map { it.month.monthValue })
        assertEquals(listOf(6, 7, 8, 9, 10, 11), november.bars.map { it.month.monthValue })
        assertEquals(listOf(0, 1, 0, 0, 0, 0), november.bars.map { it.count })
    }

    @Test
    fun theMonthSwitch_goesBackToTheStartMonth_andForwardToThisOne() {
        val reachOuts = listOf(reachOut(1, "2026-07-03T19:00"))

        val november = state(listOf(mom), reachOuts).month
        val june = state(listOf(mom), reachOuts, YearMonth.of(2026, 6)).month

        assertEquals(YearMonth.of(2026, 10), november.previous)
        assertNull(november.next)
        assertNull(june.previous)
        assertEquals(YearMonth.of(2026, 7), june.next)
    }

    @Test
    fun yourCircle_isSortedByName_withWhoIsDrifting() {
        val reachOuts = listOf(
            reachOut(1, "2026-11-20T10:00"),
            reachOut(1, "2026-11-24T10:00"),
            reachOut(2, "2026-10-01T10:00"),
            reachOut(3, "2026-11-25T10:00")
        )

        val circle = state(listOf(mom, rohan, arjun), reachOuts).circle

        assertEquals(
            listOf("Arjun Kapoor", "Mom", "Rohan Nair"),
            circle.bars.map {
                it.person.displayName
            }
        )
        assertEquals(listOf(1, 2, 1), circle.bars.map { it.count })
        assertEquals(listOf(null, null, 56), circle.bars.map { it.driftingDays })
        assertEquals(listOf("Rohan Nair"), circle.drifting.map { it.displayName })
        assertEquals(4, circle.longestGap)
    }

    @Test
    fun theYear_isFaintBeforeTheStartAndAfterThisMonth() {
        val reachOuts = listOf(
            reachOut(1, "2026-06-12T10:00"),
            reachOut(1, "2026-09-12T10:00"),
            reachOut(1, "2026-09-13T10:00")
        )

        val year = state(listOf(mom, rohan), reachOuts).year

        assertEquals(2026, year.year)
        assertEquals(3, year.total)
        assertEquals(YearMonth.of(2026, 6), year.startedIn)
        assertEquals(
            listOf(true, true, true, true, true, false, false, false, false, false, false, true),
            year.bars.map { it.faint }
        )
        assertEquals(MonthBar(YearMonth.of(2026, 9), 2), year.best)
        assertEquals(1, year.reached)
        assertEquals(2, year.onList)
    }

    @Test
    fun theYear_countsOnlyThisYear_andNamesNoStartMonthFromAnEarlierYear() {
        val reachOuts = listOf(reachOut(1, "2025-12-12T10:00"), reachOut(1, "2026-02-12T10:00"))

        val year = state(listOf(mom), reachOuts, start = LocalDate.of(2025, 12, 1)).year

        assertEquals(1, year.total)
        assertNull(year.startedIn)
        assertTrue(year.bars.take(11).none { it.faint })
    }

    @Test
    fun theYearsBestMonth_hidesInTheFirstMonth() {
        val reachOuts = listOf(reachOut(1, "2026-11-12T10:00"))

        val year = state(listOf(mom), reachOuts, start = LocalDate.of(2026, 11, 1)).year

        assertNull(year.best)
    }

    private fun List<PersonRow>.names() = map { it.shortName }

    // Mom after 61 days, Rohan after 30, and someone since removed (9) after 80.
    private val longGaps = listOf(
        reachOut(9, "2026-08-20T10:00"),
        reachOut(1, "2026-09-10T10:00"),
        reachOut(2, "2026-10-10T10:00"),
        reachOut(9, "2026-11-08T10:00"),
        reachOut(2, "2026-11-09T10:00"),
        reachOut(1, "2026-11-10T10:00")
    )

    @Test
    fun backInTouch_namesPeopleOnTheList_afterTheLongestGapFirst() {
        val ready = state(listOf(mom, rohan, arjun), longGaps)

        assertEquals(listOf("Mom", "Rohan"), ready.month.backInTouch?.people?.names())
        assertEquals(61, ready.month.backInTouch?.days)
        assertEquals(2, ready.year.backInTouchTimes)
        assertEquals(listOf("Mom", "Rohan"), ready.year.backInTouch.names())
    }

    @Test
    fun backInTouch_hidesWithoutALongGap_andOnYearWithJustOne() {
        val october = state(listOf(mom, rohan), longGaps, YearMonth.of(2026, 10))
        val onlyMom = state(listOf(mom), longGaps)

        assertNull(october.month.backInTouch)
        assertEquals(listOf("Mom"), onlyMom.month.backInTouch?.people?.names())
        assertEquals(0, onlyMom.year.backInTouchTimes)
        assertTrue(onlyMom.year.backInTouch.isEmpty())
    }

    @Test
    fun firstReachOuts_andMoreOften_nameOnlyPeopleOnTheList() {
        val reachOuts = listOf(
            reachOut(9, "2026-10-01T10:00"),
            reachOut(1, "2026-10-02T10:00"),
            reachOut(7, "2026-11-01T10:00"),
            reachOut(3, "2026-11-02T10:00"),
            reachOut(1, "2026-11-03T10:00"),
            reachOut(1, "2026-11-04T10:00"),
            reachOut(1, "2026-11-05T10:00")
        ) + (6..9).map { reachOut(9, "2026-11-0${it}T10:00") }

        val month = state(listOf(mom, rohan, arjun), reachOuts).month

        assertEquals(listOf("Arjun"), month.firsts.names())
        assertEquals("Mom", month.moreOften?.person?.shortName)
        assertEquals(3, month.moreOften?.count)
        assertEquals(1, month.moreOften?.before)
    }

    @Test
    fun everyDays_countsAllOfThisYearsReachOuts_removedPeoplesToo() {
        val lastYear = (1..9).map { reachOut(1, "2025-12-0${it}T10:00") }
        val thisYear = (1..4).map { reachOut(1, "2026-11-0${it}T10:00") }
        val start = LocalDate.of(2025, 12, 1)

        assertNull(state(listOf(mom), lastYear + thisYear, start = start).year.everyDays)
        // 26 Nov is day 330 of 2026.
        assertEquals(
            66,
            state(
                listOf(mom),
                lastYear + thisYear + reachOut(9, "2026-11-05T10:00"),
                start = start
            ).year.everyDays
        )
    }

    @Test
    fun theFullestDay_isThisYearsOnly() {
        val reachOuts = (1L..3L).map { reachOut(it, "2025-12-12T10:00") } +
            reachOut(2, "2026-01-02T10:00")

        val year = state(
            listOf(mom, rohan, arjun),
            reachOuts,
            start = LocalDate.of(2025, 12, 1)
        ).year

        assertNull(year.fullestDay)
    }

    @Test
    fun theFullestDay_countsOnlyPeopleOnTheList() {
        val reachOuts = listOf(1L, 3L, 9L).map { reachOut(it, "2026-11-12T10:00") }

        assertNull(state(listOf(mom, rohan, arjun), reachOuts).year.fullestDay)
        assertEquals(
            listOf("Mom", "Arjun", "Rohan"),
            state(listOf(mom, rohan, arjun), reachOuts + reachOut(2, "2026-11-12T12:00"))
                .year.fullestDay?.people?.names()
        )
    }

    // The view model

    private fun runWithViewModel(
        repository: PeopleRepository,
        startedAt: Instant?,
        block: suspend (StatsViewModel) -> Unit
    ) = runTest {
        val setup = SetupRepository(MemorySettings())
        startedAt?.let { setup.markStarted(it) }
        val clock = Clock.fixed(at("2026-11-26T10:00"), zone)
        val viewModel = StatsViewModel(repository, setup, clock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect {}
        }
        block(viewModel)
    }

    @Test
    fun dayOne_showsUntilTheFirstReachOut() {
        val repository = testPeople(listOf(mom))
        runWithViewModel(repository, at("2026-11-20T10:00")) {
            assertEquals(StatsState.DayOne, it.state.value)

            repository.addReachOut(1, ReachOutMethod.CALL)

            assertTrue(it.state.value is StatsState.Ready)
        }
    }

    @Test
    fun withoutASavedStart_theFirstPersonAddedIsTheStart() {
        val repository = testPeople(listOf(person(1, "Mom", added = "2026-08-04T10:00"))).apply {
            setReachOuts(listOf(reachOut(1, "2026-09-01T10:00")))
        }
        runWithViewModel(repository, startedAt = null) {
            val ready = it.state.value as StatsState.Ready
            assertEquals(YearMonth.of(2026, 8), ready.year.startedIn)
        }
    }

    @Test
    fun showMonth_switchesThisMonth() {
        val repository = testPeople(listOf(mom)).apply {
            setReachOuts(listOf(reachOut(1, "2026-09-01T10:00")))
        }
        runWithViewModel(repository, at("2026-06-10T10:00")) {
            it.showMonth(YearMonth.of(2026, 9))

            val ready = it.state.value as StatsState.Ready
            assertEquals(1, ready.month.count)
            assertEquals(YearMonth.of(2026, 9), ready.month.month)
        }
    }
}
