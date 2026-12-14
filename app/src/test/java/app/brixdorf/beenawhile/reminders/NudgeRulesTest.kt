// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.reminders

import app.brixdorf.beenawhile.data.Person
import app.brixdorf.beenawhile.data.ReachOut
import app.brixdorf.beenawhile.data.ReachOutMethod
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NudgeRulesTest {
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
    fun milestones_are10_25_50_100_thenEvery50() {
        val reached = (0..260).map(::nudgeMilestone).distinct()

        assertEquals(listOf(0, 10, 25, 50, 100, 150, 200, 250), reached)
        assertEquals(0, nudgeMilestone(9))
        assertEquals(100, nudgeMilestone(149))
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

    @Test
    fun share_neverInTheFirstWeek_thenEvery30Days() {
        assertFalse(shareDue(null, null, today))
        assertFalse(shareDue(today.minusDays(6), null, today))
        assertTrue(shareDue(today.minusDays(7), null, today))
        assertFalse(shareDue(today.minusDays(90), today.minusDays(29), today))
        assertTrue(shareDue(today.minusDays(90), today.minusDays(30), today))
    }

    @Test
    fun dailyCheck_isAt11_orAt10OnSundays_orWhenQuietHoursEnd() {
        val night = QuietHours()
        assertEquals(LocalTime.of(11, 0), dailyCheck(today, night))
        assertEquals(LocalTime.of(10, 0), dailyCheck(today.minusDays(1), night))
        val late = QuietHours(LocalTime.of(23, 0), LocalTime.of(10, 30))
        assertEquals(LocalTime.of(11, 0), dailyCheck(today, late))
        assertEquals(LocalTime.of(10, 30), dailyCheck(today.minusDays(1), late))
        // Quiet nearly all day: the one hour left.
        val most = QuietHours(LocalTime.of(10, 0), LocalTime.of(9, 0))
        assertEquals(LocalTime.of(9, 0), dailyCheck(today, most))
    }

    @Test
    fun nextAndLatestDailyCheck_areEitherSideOfNow() {
        val quiet = QuietHours()
        val at11 = today.atTime(11, 0).atZone(zone)
        assertEquals(today.plusDays(1).atTime(11, 0).atZone(zone), nextDailyCheck(at11, quiet))
        assertEquals(at11, latestDailyCheck(at11, quiet))
        val before = at11.minusMinutes(1)
        assertEquals(at11, nextDailyCheck(before, quiet))
        assertEquals(today.minusDays(1).atTime(10, 0).atZone(zone), latestDailyCheck(before, quiet))
    }
}
