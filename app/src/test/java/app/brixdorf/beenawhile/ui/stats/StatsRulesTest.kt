// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.stats

import androidx.test.ext.junit.runners.AndroidJUnit4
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
import org.junit.runner.RunWith

// Robolectric, for android.icu's number words.
@RunWith(AndroidJUnit4::class)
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
    fun upFrom_countsAMonthWithoutReachOutsAsZero() {
        assertEquals(0, upFrom(august, june, mapOf(june to 4, august to 2)))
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

    // Not yet

    @Test
    fun notYet_showsInTheLast7DaysOfThisMonthOnly() {
        val november = YearMonth.of(2026, 11)

        assertFalse(showNotYet(november, LocalDate.of(2026, 11, 23)))
        assertTrue(showNotYet(november, LocalDate.of(2026, 11, 24)))
        assertTrue(showNotYet(november, LocalDate.of(2026, 11, 30)))
        // February 2027 has 28 days.
        assertTrue(showNotYet(YearMonth.of(2027, 2), LocalDate.of(2027, 2, 22)))
        assertFalse(showNotYet(YearMonth.of(2027, 2), LocalDate.of(2027, 2, 21)))
    }

    @Test
    fun notYet_neverShowsForAnEarlierMonth() {
        assertFalse(showNotYet(YearMonth.of(2026, 10), LocalDate.of(2026, 11, 30)))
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

    // Milestones

    @Test
    fun milestones_are10_25_50_100_thenEvery100() {
        val milestones = (1..1000).mapNotNull(::milestoneAt)

        assertEquals(
            listOf(10, 25, 50, 100, 200, 300, 400, 500, 600, 700, 800, 900, 1000),
            milestones
        )
    }

    @Test
    fun milestones_areSpelledInWords() {
        assertEquals("Ten", inWords(10))
        assertEquals("Twenty-five", inWords(25))
        assertEquals("Fifty", inWords(50))
        assertEquals("One hundred", inWords(100))
        assertEquals("One thousand two hundred", inWords(1200))
    }
}
