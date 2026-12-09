// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.today

import app.brixdorf.beenawhile.data.ReachOut
import app.brixdorf.beenawhile.data.ReachOutMethod
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReachOutNotesTest {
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
