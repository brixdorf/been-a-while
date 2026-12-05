// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.people

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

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
