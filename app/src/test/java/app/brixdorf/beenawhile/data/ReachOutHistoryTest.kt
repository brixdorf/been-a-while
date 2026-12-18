// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotesTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val everyone = setOf(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 9L)
    private var nextId = 1L

    /** A reach-out to [person] on [date] (as "2026-12-09") at [time] in India. */
    private fun on(date: String, person: Long = 1, time: String = "10:00") = ReachOut(
        nextId++,
        person,
        LocalDate.parse(date).atTime(LocalTime.parse(time)).atZone(zone).toInstant(),
        ReachOutMethod.CALL
    )

    /** The notes for the last of [reachOuts]. */
    private fun notes(
        vararg reachOuts: ReachOut,
        onList: Set<Long> = everyone,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY
    ) = notesFor(reachOuts.last(), reachOuts.toList(), onList, zone, firstDayOfWeek)

    private fun List<Note>.of(kind: NoteKind) = singleOrNull { it.kind == kind }

    /** [count] reach-outs to [person], a day apart, ending on 9 Dec. */
    private fun times(count: Int, person: Long = 1) = (count - 1 downTo 0).map {
        on(LocalDate.parse("2026-12-09").minusDays(it.toLong()).toString(), person)
    }.toTypedArray()

    @Test
    fun theFirstReachOutEver_passesNoRule() {
        assertEquals(emptyList<Note>(), notes(on("2026-12-09")))
    }

    @Test
    fun gap_ofAtLeast21Days_afterOneEarlierReachOut() {
        assertEquals(
            Note(NoteKind.GAP, 41),
            notes(on("2026-10-29"), on("2026-12-09")).of(NoteKind.GAP)
        )
        assertEquals(
            Note(NoteKind.GAP, 21),
            notes(on("2026-11-18"), on("2026-12-09")).of(NoteKind.GAP)
        )
        assertNull(notes(on("2026-11-19"), on("2026-12-09")).of(NoteKind.GAP))
    }

    @Test
    fun gap_isInCalendarDays_inThePhonesTimeZone() {
        // Less than 21 times 24 hours, but 21 days on the calendar.
        val gap = notes(on("2026-11-18", time = "23:30"), on("2026-12-09", time = "00:30"))

        assertEquals(Note(NoteKind.GAP, 21), gap.of(NoteKind.GAP))
    }

    @Test
    fun gap_mustBeAtLeastTwiceTheirUsualGap() {
        // Usual gap 10 days: 21 is enough.
        assertEquals(
            Note(NoteKind.GAP, 21),
            notes(on("2026-11-08"), on("2026-11-18"), on("2026-12-09")).of(NoteKind.GAP)
        )
        // Usual gap 11 days: 21 is not.
        assertNull(notes(on("2026-11-07"), on("2026-11-18"), on("2026-12-09")).of(NoteKind.GAP))
        // Usual gap (5 + 25) / 2 = 15 days: 30 is.
        assertEquals(
            Note(NoteKind.GAP, 30),
            notes(on("2026-10-05"), on("2026-10-10"), on("2026-11-04"), on("2026-12-04"))
                .of(NoteKind.GAP)
        )
    }

    @Test
    fun gap_onlyCountsThisPersonsReachOuts() {
        assertNull(notes(on("2026-10-29", person = 2), on("2026-12-09")).of(NoteKind.GAP))
    }

    @Test
    fun personCount_on5_10_25_50_100_andEvery50After() {
        listOf(5, 10, 25, 50, 100, 150, 200).forEach {
            assertEquals(
                Note(NoteKind.PERSON_COUNT, it),
                notes(*times(it)).of(NoteKind.PERSON_COUNT)
            )
        }
        listOf(1, 4, 6, 24, 49, 75, 101, 125).forEach {
            assertNull("$it", notes(*times(it)).of(NoteKind.PERSON_COUNT))
        }
    }

    @Test
    fun personCount_onlyCountsThisPerson() {
        val others = times(4, person = 2)

        assertNull(notes(*others, on("2026-12-09")).of(NoteKind.PERSON_COUNT))
    }

    @Test
    fun month_whenThisMonthJustPassedLastMonth_ofAtLeast5() {
        val november = Array(5) { on("2026-11-0${it + 1}", person = it + 1L) }
        val december = Array(5) { on("2026-12-0${it + 1}", person = it + 1L) }

        assertEquals(
            Note(NoteKind.MONTH, 6),
            notes(*november, *december, on("2026-12-09")).of(NoteKind.MONTH)
        )
        // Equal is not more.
        assertNull(notes(*november, *december).of(NoteKind.MONTH))
        // Already passed with the one before.
        assertNull(
            notes(*november, *december, on("2026-12-08"), on("2026-12-09")).of(NoteKind.MONTH)
        )
    }

    @Test
    fun month_needsAtLeast5LastMonth() {
        val november = Array(4) { on("2026-11-0${it + 1}") }

        assertNull(notes(*november, *Array(5) { on("2026-12-0${it + 1}") }).of(NoteKind.MONTH))
    }

    @Test
    fun month_startsAtMidnightInThePhonesTimeZone() {
        val november = Array(5) { on("2026-11-0${it + 1}") }
        // 1 Dec 00:10 in India is still 30 Nov in UTC.
        val december = Array(5) { on("2026-12-01", time = "00:1$it") }

        assertEquals(
            Note(NoteKind.MONTH, 6),
            notes(*november, *december, on("2026-12-09")).of(NoteKind.MONTH)
        )
    }

    @Test
    fun people_whenAtLeast2OnTheListWereReachedThisMonth() {
        val people = notes(on("2026-12-01", person = 2), on("2026-12-09"), on("2026-12-09"))

        assertEquals(Note(NoteKind.PEOPLE, 2, 9), people.of(NoteKind.PEOPLE))
    }

    @Test
    fun people_doesntCountLastMonth_orPeopleRemoved() {
        assertNull(notes(on("2026-11-30", person = 2), on("2026-12-01")).of(NoteKind.PEOPLE))
        assertNull(
            notes(on("2026-12-01", person = 2), on("2026-12-09"), onList = setOf(1L, 3L))
                .of(NoteKind.PEOPLE)
        )
    }

    @Test
    fun week_whenAtLeast3DifferentPeopleWereReachedThisWeek() {
        // 7 Dec 2026 is a Monday.
        val week = notes(
            on("2026-12-07", person = 2),
            on("2026-12-08", person = 3),
            on("2026-12-08", person = 3),
            on("2026-12-09")
        )
        assertEquals(Note(NoteKind.WEEK, 3), week.of(NoteKind.WEEK))

        assertNull(notes(on("2026-12-08", person = 2), on("2026-12-09")).of(NoteKind.WEEK))
    }

    @Test
    fun week_startsOnThePhonesFirstDayOfTheWeek() {
        // Sunday 6 Dec: last week when weeks start on Monday, this week when they start on Sunday.
        val reachOuts = arrayOf(
            on("2026-12-06", person = 2),
            on("2026-12-08", person = 3),
            on("2026-12-09")
        )

        assertNull(notes(*reachOuts, firstDayOfWeek = DayOfWeek.MONDAY).of(NoteKind.WEEK))
        assertEquals(
            Note(NoteKind.WEEK, 3),
            notes(*reachOuts, firstDayOfWeek = DayOfWeek.SUNDAY).of(NoteKind.WEEK)
        )
    }

    @Test
    fun onlyReachOutsUpToThisOne_count() {
        val first = on("2026-10-29")
        val later = arrayOf(on("2026-12-09", person = 2), on("2026-12-09", person = 3))

        val notes = notesFor(first, listOf(first, *later), everyone, zone, DayOfWeek.MONDAY)

        assertEquals(emptyList<Note>(), notes)
    }

    private val gap = Note(NoteKind.GAP, 41)
    private val week = Note(NoteKind.WEEK, 3)
    private val people = Note(NoteKind.PEOPLE, 7, 9)

    @Test
    fun choose_neverPicksTheLastKindShown() {
        repeat(200) { seed ->
            val note = chooseNote(listOf(gap, week, people), NoteKind.WEEK, Random(seed))
            assertNotEquals(NoteKind.WEEK, note.kind)
        }
    }

    @Test
    fun choose_picksEachOtherKindSometimes() {
        val picked = (0 until 200).map { chooseNote(listOf(gap, week, people), null, Random(it)) }

        assertEquals(setOf(gap, week, people), picked.toSet())
    }

    @Test
    fun choose_whenOnlyTheLastKindPasses_thanks() {
        assertEquals(Note(NoteKind.THANKS), chooseNote(listOf(week), NoteKind.WEEK, Random(1)))
    }

    @Test
    fun choose_whenNothingPasses_thanks_evenAfterThanks() {
        assertEquals(Note(NoteKind.THANKS), chooseNote(emptyList(), NoteKind.THANKS, Random(1)))
    }
}

class CountsTest {
    private val zone = ZoneId.of("Asia/Kolkata")

    private fun at(text: String): Instant = LocalDateTime.parse(text).atZone(zone).toInstant()

    private var nextId = 1L

    private fun reachOut(personId: Long, time: String) =
        ReachOut(nextId++, personId, at(time), ReachOutMethod.CALL)

    private val june = YearMonth.of(2026, 6)
    private val july = YearMonth.of(2026, 7)
    private val august = YearMonth.of(2026, 8)

    // The start

    @Test
    fun theStart_isWhenSetupEnded_inThePhonesTimeZone() {
        // 11 PM on 14 June in India is still 14 June there, though 15 June has begun in Tonga.
        val setupEnd = at("2026-06-14T23:00")

        assertEquals(
            LocalDate.of(2026, 6, 14),
            startDay(setupEnd, at("2026-06-13T10:00"), at("2026-06-01T10:00"), zone)
        )
    }

    @Test
    fun withoutASavedStart_itIsTheEarliestOfTheFirstPersonAndTheFirstReachOut() {
        assertEquals(
            LocalDate.of(2026, 6, 2),
            startDay(null, at("2026-06-03T10:00"), at("2026-06-02T09:00"), zone)
        )
        assertEquals(
            LocalDate.of(2026, 6, 3),
            startDay(null, at("2026-06-03T10:00"), null, zone)
        )
        assertNull(startDay(null, null, null, zone))
    }

    // This month's comparison

    @Test
    fun upFrom_showsOnlyWhenThisMonthIsHigher() {
        val counts = mapOf(june to 9, july to 12, august to 12)

        assertEquals(9, upFrom(july, june, counts))
        assertNull(upFrom(august, june, counts))
        assertNull(upFrom(august, june, counts + (august to 3)))
    }

    @Test
    fun upFrom_hidesWhenLastMonthHadNoReachOuts() {
        assertNull(upFrom(august, june, mapOf(june to 4, august to 2)))
    }

    @Test
    fun upFrom_neverComparesWithAMonthBeforeTheStart() {
        assertNull(upFrom(june, june, mapOf(june to 5)))
    }

    // Best month

    @Test
    fun theBestMonth_beatsEveryEarlierMonth_theFirstIncluded() {
        val counts = mapOf(june to 9, july to 12, august to 11)

        assertTrue(isBestMonth(july, june, counts))
        assertFalse(isBestMonth(august, june, counts))
        assertTrue(isBestMonth(august, june, counts + (august to 13)))
    }

    @Test
    fun aTie_isNotTheBestMonth() {
        assertFalse(isBestMonth(july, june, mapOf(june to 9, july to 9)))
    }

    @Test
    fun theFirstMonth_isNeverTheBest() {
        assertFalse(isBestMonth(june, june, mapOf(june to 30)))
    }

    @Test
    fun theSecondMonth_isTheBest_onlyWhenItBeatsTheFirst() {
        assertFalse(isBestMonth(july, june, mapOf(june to 3)))
        assertTrue(isBestMonth(july, june, mapOf(june to 3, july to 4)))
    }

    // Usually on

    /** [count] reach-outs at [time] on days from [firstDay]. */
    private fun many(count: Int, firstDay: String, time: String) = (0 until count).map {
        reachOut(1, "${LocalDate.parse(firstDay).plusDays(it * 7L)}T$time")
    }

    @Test
    fun usualTime_hidesUntil10ReachOuts() {
        // 2 Dec 2026 is a Wednesday.
        assertNull(usualTime(many(9, "2026-12-02", "19:00"), zone))
        assertEquals(
            UsualTime(weekends = false, DayPart.EVENINGS),
            usualTime(many(10, "2026-12-02", "19:00"), zone)
        )
    }

    @Test
    fun usualTime_picksTheMostCommonPartOfTheWeekAndOfTheDay() {
        // 5 Dec 2026 is a Saturday, 6 Dec a Sunday.
        val reachOuts = many(4, "2026-12-05", "09:30") + many(3, "2026-12-06", "11:59") +
            many(3, "2026-12-02", "20:00")

        assertEquals(UsualTime(weekends = true, DayPart.MORNINGS), usualTime(reachOuts, zone))
    }

    @Test
    fun usualTime_partsOfTheDayBeginAt12And5() {
        val afternoon = many(10, "2026-12-02", "12:00")
        val stillAfternoon = many(10, "2026-12-02", "16:59")
        val evening = many(10, "2026-12-02", "17:00")

        assertEquals(DayPart.AFTERNOONS, usualTime(afternoon, zone)?.part)
        assertEquals(DayPart.AFTERNOONS, usualTime(stillAfternoon, zone)?.part)
        assertEquals(DayPart.EVENINGS, usualTime(evening, zone)?.part)
    }

    @Test
    fun usualTime_usesThePhonesTimeZone() {
        // 20:00 UTC is 1:30 AM the next day in India: a Thursday morning, not a Wednesday evening.
        val reachOuts = (0 until 10).map {
            ReachOut(it.toLong(), 1, Instant.parse("2026-12-02T20:00:00Z"), ReachOutMethod.CALL)
        }

        assertEquals(UsualTime(weekends = false, DayPart.MORNINGS), usualTime(reachOuts, zone))
    }

    @Test
    fun usualTime_tiesGoToWeekdaysAndTheLaterPart() {
        val reachOuts = many(5, "2026-12-05", "09:00") + many(5, "2026-12-02", "20:00")

        assertEquals(UsualTime(weekends = false, DayPart.EVENINGS), usualTime(reachOuts, zone))
    }

    // Drifting

    private val today = LocalDate.of(2026, 12, 11)

    private fun daysAgo(vararg days: Long) = days.map { today.minusDays(it) }

    @Test
    fun drifting_needsAtLeast21Days() {
        assertNull(driftingDays(daysAgo(80, 60, 40, 20), today.minusDays(100), today))
        assertEquals(21, driftingDays(daysAgo(30, 28, 21), today.minusDays(100), today))
    }

    @Test
    fun drifting_needsTwiceTheUsualGap() {
        // Usually every 20 days; 35 days is less than twice that.
        assertNull(driftingDays(daysAgo(95, 75, 55, 35), today.minusDays(100), today))
        assertEquals(40, driftingDays(daysAgo(100, 80, 60, 40), today.minusDays(100), today))
    }

    @Test
    fun withOneReachOut_the21DaysAloneCount() {
        assertEquals(35, driftingDays(daysAgo(35), today.minusDays(100), today))
        assertNull(driftingDays(daysAgo(20), today.minusDays(100), today))
    }

    @Test
    fun neverReachedOut_countsFromWhenTheyWereAdded() {
        assertNull(driftingDays(emptyList(), today.minusDays(20), today))
        assertEquals(41, driftingDays(emptyList(), today.minusDays(41), today))
    }

    // Longest gap

    @Test
    fun theLongestGap_isBetweenTwoReachOutsInARowToTheSamePerson() {
        val reachOuts = listOf(
            reachOut(1, "2026-08-01T10:00"),
            reachOut(2, "2026-08-02T10:00"),
            reachOut(1, "2026-10-01T10:00"),
            reachOut(1, "2026-10-05T10:00"),
            reachOut(2, "2026-09-15T10:00")
        )

        // Mom's 1 Aug to 1 Oct; Priya's 2 Aug to 15 Sep is 44; Mom's 1 Aug to 5 Oct skips one.
        assertEquals(61, longestGap(reachOuts, zone))
    }

    @Test
    fun theLongestGap_hidesUntilSomeoneHasTwo() {
        assertNull(
            longestGap(
                listOf(reachOut(1, "2026-08-01T10:00"), reachOut(2, "2026-09-01T10:00")),
                zone
            )
        )
    }

    // Back in touch

    private fun reachOuts(personId: Long, vararg days: String) =
        days.map { reachOut(personId, "${it}T10:00") }

    @Test
    fun aLongGap_isAtLeast21Days() {
        assertEquals(
            listOf(LongGap(1, LocalDate.of(2026, 6, 22), 21)),
            longGaps(reachOuts(1, "2026-06-01", "2026-06-22"), zone)
        )
        assertTrue(longGaps(reachOuts(1, "2026-06-01", "2026-06-21"), zone).isEmpty())
    }

    @Test
    fun aLongGap_isAtLeastTwiceTheirUsualGap() {
        // Every 25 days is how often they talk; 49 days is less than twice that, 50 isn't.
        val usual = arrayOf("2026-01-01", "2026-01-26", "2026-02-20")

        assertEquals(
            listOf(25),
            longGaps(reachOuts(1, *usual, "2026-04-10"), zone).map { it.days }
        )
        assertEquals(
            listOf(50, 25),
            longGaps(reachOuts(1, *usual, "2026-04-11"), zone).map { it.days }
        )
    }

    @Test
    fun longGaps_areEachPersonsOwn_theLongestFirst() {
        val reachOuts = reachOuts(1, "2026-06-01", "2026-07-01") +
            reachOuts(2, "2026-06-10", "2026-08-10") + reachOuts(3, "2026-08-11")

        assertEquals(
            listOf(
                LongGap(2, LocalDate.of(2026, 8, 10), 61),
                LongGap(1, LocalDate.of(2026, 7, 1), 30)
            ),
            longGaps(reachOuts, zone)
        )
    }

    // First reach-outs

    @Test
    fun firstReachOuts_countOnlyInTheMonthOfSomeonesFirst_inOrder() {
        val reachOuts = reachOuts(1, "2026-06-30", "2026-07-01") +
            reachOuts(3, "2026-07-20", "2026-08-01") + reachOuts(2, "2026-07-04", "2026-07-05")

        assertEquals(listOf(1L), firstReachOutsIn(june, reachOuts, zone))
        assertEquals(listOf(2L, 3L), firstReachOutsIn(july, reachOuts, zone))
        assertTrue(firstReachOutsIn(august, reachOuts, zone).isEmpty())
    }

    // More often

    @Test
    fun moreOften_needsAtLeast2MoreThanTheMonthBefore() {
        val one = reachOuts(1, "2026-06-05", "2026-07-01", "2026-07-02")

        assertNull(moreOften(july, one, zone))
        assertEquals(
            MoreOften(1, count = 3, before = 1),
            moreOften(july, one + reachOuts(1, "2026-07-03"), zone)
        )
    }

    @Test
    fun moreOften_hidesWithoutAReachOutTheMonthBefore_andWhenItFell() {
        val july4 = reachOuts(1, "2026-07-01", "2026-07-02", "2026-07-03", "2026-07-04")

        assertNull(moreOften(july, july4, zone))
        assertNull(moreOften(august, july4 + reachOuts(1, "2026-08-01"), zone))
    }

    @Test
    fun moreOften_isWhoRoseTheMost_notWhoHasTheMost() {
        val mom = reachOuts(1, "2026-06-01", "2026-06-02", "2026-06-03", "2026-06-04") +
            reachOuts(1, "2026-07-01", "2026-07-02", "2026-07-03", "2026-07-04", "2026-07-05") +
            reachOuts(1, "2026-07-06")
        val sara = reachOuts(2, "2026-06-01", "2026-07-01", "2026-07-02", "2026-07-03") +
            reachOuts(2, "2026-07-04")

        assertEquals(MoreOften(2, count = 4, before = 1), moreOften(july, mom + sara, zone))
    }

    // The fullest day

    @Test
    fun theFullestDay_needs3DifferentPeople() {
        val two = reachOuts(1, "2026-06-05", "2026-06-05") + reachOuts(2, "2026-06-05")

        assertNull(fullestDay(two, zone))
        assertEquals(
            FullDay(LocalDate.of(2026, 6, 5), listOf(1, 2, 3)),
            fullestDay(two + reachOuts(3, "2026-06-05"), zone)
        )
    }

    @Test
    fun theFullestDay_isTheOneWithTheMostPeople_thenTheLatest() {
        fun day(day: String, people: LongRange) = people.flatMap { reachOuts(it, day) }
        val july5 = LocalDate.of(2026, 7, 5)

        assertEquals(
            july5,
            fullestDay(day("2026-07-05", 1L..4L) + day("2026-08-05", 1L..3L), zone)?.day
        )
        assertEquals(
            july5,
            fullestDay(day("2026-06-05", 1L..3L) + day("2026-07-05", 1L..3L), zone)?.day
        )
    }

    // Every N days

    private val longAgo = LocalDate.of(2025, 3, 1)

    @Test
    fun everyDays_hidesUntil5ReachOuts() {
        assertNull(everyDays(4, longAgo, today))
        // 11 Dec is day 345 of 2026.
        assertEquals(69, everyDays(5, longAgo, today))
    }

    @Test
    fun everyDays_countsFromTheStart_whenThatWasThisYear() {
        // 2 to 11 December is 10 days, the first and last included.
        assertEquals(2, everyDays(5, LocalDate.of(2026, 12, 2), today))
        assertEquals(69, everyDays(5, LocalDate.of(2026, 1, 1), today))
    }

    @Test
    fun everyDays_countsFrom1January_whenTheStartWasEarlier() {
        assertEquals(2, everyDays(5, longAgo, LocalDate.of(2026, 1, 10)))
    }

    @Test
    fun everyDays_isRounded() {
        val tenDays = LocalDate.of(2026, 12, 2)

        // 10 days over 7 is 1.43, over 6 is 1.67.
        assertEquals(1, everyDays(7, tenDays, today))
        assertEquals(2, everyDays(6, tenDays, today))
        // 345 days over 138 is exactly 2.5.
        assertEquals(3, everyDays(138, longAgo, today))
    }

    @Test
    fun everyDays_isNeverBelow1() {
        assertEquals(1, everyDays(30, LocalDate.of(2026, 12, 2), today))
        assertEquals(1, everyDays(5, today, today))
    }

    // Milestones

    @Test
    fun milestones_are10_25_50_100_thenEvery50() {
        val milestones = listOf(10, 25, 50, 100, 150, 200, 250, 300)

        assertEquals(milestones, (0..300).mapNotNull(::milestoneAt))
        assertEquals(listOf(0) + milestones, (0..300).map(::latestMilestone).distinct())
        assertEquals(0, latestMilestone(9))
        assertEquals(100, latestMilestone(149))
    }
}

class NudgesTest {
    private val zone = ZoneId.of("Asia/Kolkata")

    // A Monday.
    private val today = LocalDate.of(2026, 12, 14)

    private fun person(id: Long, name: String?) = Person(
        id,
        name,
        "+44 7700 90000$id",
        "key-$id",
        0,
        null,
        LocalDate.of(2026, 1, 1).atStartOfDay(zone).toInstant()
    )

    private val mom = person(1, "Mom")
    private val priya = person(2, "Priya Sharma")

    /** One reach-out to [personId] on each of [days], counted back from today. */
    private fun to(personId: Long, vararg days: Long) = days.map { personId to it }

    private fun nudge(
        reachOuts: List<Pair<Long, Long>>,
        told: NudgesTold = NudgesTold(),
        people: List<Person> = listOf(mom, priya),
        today: LocalDate = this.today
    ) = nudgeFor(
        people,
        reachOuts.sortedByDescending { it.second }.mapIndexed { index, (personId, daysAgo) ->
            val at = this.today.minusDays(daysAgo).atTime(12, 0).atZone(zone).toInstant()
            ReachOut(index + 1L, personId, at, ReachOutMethod.CALL)
        },
        told,
        today,
        zone
    )

    @Test
    fun gap_needsTwentyOneDays_andTwiceTheUsualGap() {
        assertNull(nudge(to(1, 20)))
        assertEquals(Nudge.Gap(1, "Mom", 21), nudge(to(1, 21)))
        // Usually every 12 days: 23 isn't twice that, 24 is.
        assertNull(nudge(to(1, 23, 35, 47)))
        assertEquals(Nudge.Gap(1, "Mom", 24), nudge(to(1, 24, 36, 48)))
    }

    @Test
    fun gap_isForTheLongest_byFirstName_orNumber() {
        assertEquals(Nudge.Gap(2, "Priya", 60), nudge(to(1, 30) + to(2, 60)))
        assertEquals(
            Nudge.Gap(3, "+44 7700 900003", 30),
            nudge(to(3, 30), people = listOf(person(3, null)))
        )
        // Spaces before a name are trimmed, and a blank name counts as none, as on the list.
        assertEquals(
            Nudge.Gap(4, "Asha", 30),
            nudge(to(4, 30), people = listOf(person(4, "  Asha Rao")))
        )
        assertEquals(
            Nudge.Gap(5, "+44 7700 900005", 30),
            nudge(to(5, 30), people = listOf(person(5, " ")))
        )
    }

    @Test
    fun gap_neverForSomeoneNeverReachedOutTo_orRemoved() {
        assertNull(nudge(emptyList()))
        assertNull(nudge(to(1, 40), people = listOf(priya)))
    }

    @Test
    fun gap_isToldOnceAMonthForEachPerson() {
        val told = NudgesTold(last = today.minusDays(20), gaps = mapOf(2L to today.minusDays(20)))

        assertEquals(Nudge.Gap(1, "Mom", 30), nudge(to(1, 30) + to(2, 60), told))
        assertNull(nudge(to(2, 60), told))
        assertEquals(
            Nudge.Gap(2, "Priya", 70),
            nudge(to(2, 60), told, today = today.plusDays(10))
        )
    }

    @Test
    fun atMostOneAWeek() {
        assertNull(nudge(to(1, 30), NudgesTold(last = today.minusDays(6))))
        assertEquals(Nudge.Gap(1, "Mom", 30), nudge(to(1, 30), NudgesTold(today.minusDays(7))))
    }

    @Test
    fun month_whenItPassesLastMonth_onceAMonth() {
        // November 2, December 2, then 3.
        val even = to(1, 20, 25, 1, 2)
        assertNull(nudge(even))
        assertEquals(Nudge.Month(3), nudge(even + to(2, 3)))
        assertNull(nudge(even + to(2, 3), NudgesTold(month = YearMonth.of(2026, 12))))
        // Nothing to pass.
        assertNull(nudge(to(1, 1, 2)))
    }

    @Test
    fun milestone_comesFirst_once_andOnlyWhileNew() {
        // The tenth was 6 days ago.
        val ten = List(9) { 1L to 40L + it } + to(2, 6)
        assertEquals(Nudge.Milestone(10), nudge(ten))
        assertFalse(nudge(ten, NudgesTold(milestone = 10)) is Nudge.Milestone)
        assertFalse(nudge(List(9) { 1L to 40L + it } + to(2, 7)) is Nudge.Milestone)
    }

    @Test
    fun told_remembersEachKind() {
        val told = NudgesTold()
            .plus(Nudge.Milestone(10), today)
            .plus(Nudge.Month(3), today)
            .plus(Nudge.Gap(1, "Mom", 21), today)

        assertEquals(NudgesTold(today, 10, YearMonth.of(2026, 12), mapOf(1L to today)), told)
    }

    @Test
    fun gaps_areSaidInWeeks_thenMonths() {
        assertEquals(GapShown.Weeks(3), gapShown(21))
        assertEquals(GapShown.Weeks(8), gapShown(62))
        assertEquals(GapShown.Months(2), gapShown(63))
    }
}

class TimeAgoTest {
    private val today = LocalDate.of(2026, 12, 5)

    private fun daysBack(days: Long) = timeAgo(today.minusDays(days), today)

    @Test
    fun sameDay_isToday() = assertEquals(TimeAgo.Today, daysBack(0))

    @Test
    fun aDayInTheFuture_isToday() = assertEquals(TimeAgo.Today, daysBack(-1))

    @Test
    fun oneDay_isYesterday() = assertEquals(TimeAgo.Yesterday, daysBack(1))

    @Test
    fun twoToTwentyNineDays_countInDays() {
        assertEquals(TimeAgo.Days(2), daysBack(2))
        assertEquals(TimeAgo.Days(17), daysBack(17))
        assertEquals(TimeAgo.Days(29), daysBack(29))
    }

    @Test
    fun thirtyDaysToNineWeeks_countInWholeWeeks() {
        assertEquals(TimeAgo.Weeks(4), daysBack(30))
        assertEquals(TimeAgo.Weeks(5), daysBack(35))
        assertEquals(TimeAgo.Weeks(8), daysBack(62))
    }

    @Test
    fun nineWeeksAndMore_countInMonthsOfThirtyDays() {
        assertEquals(TimeAgo.Months(2), daysBack(63))
        assertEquals(TimeAgo.Months(2), daysBack(89))
        assertEquals(TimeAgo.Months(3), daysBack(90))
        assertEquals(TimeAgo.Months(14), daysBack(425))
    }

    @Test
    fun countsCalendarDays_acrossAYearEnd() {
        assertEquals(TimeAgo.Days(5), timeAgo(LocalDate.of(2026, 12, 29), LocalDate.of(2027, 1, 3)))
    }
}
