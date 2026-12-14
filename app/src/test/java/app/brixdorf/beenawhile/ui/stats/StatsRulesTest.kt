// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.stats

import app.brixdorf.beenawhile.data.ReachOut
import app.brixdorf.beenawhile.data.ReachOutMethod
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsRulesTest {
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
