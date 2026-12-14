// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.reminders

import app.brixdorf.beenawhile.data.Person
import app.brixdorf.beenawhile.data.ReachOut
import app.brixdorf.beenawhile.ui.stats.driftingDays
import app.brixdorf.beenawhile.ui.stats.monthCounts
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime

/** One "Nudges and stats" notification (spec screen 62). */
sealed interface Nudge {
    /** [days] since the last reach-out to [name], a first name or a number. */
    data class Gap(val personId: Long, val name: String, val days: Int) : Nudge

    /** This month's [count] passed last month's. */
    data class Month(val count: Int) : Nudge

    /** [count] reach-outs since the user started. */
    data class Milestone(val count: Int) : Nudge
}

/** What nudges already said: the [last] one's day, and for each kind what it was about. */
data class NudgesTold(
    val last: LocalDate? = null,
    val milestone: Int = 0,
    val month: YearMonth? = null,
    /** Each person's id, with the day their gap was last told. */
    val gaps: Map<Long, LocalDate> = emptyMap()
) {
    fun plus(nudge: Nudge, today: LocalDate): NudgesTold = when (nudge) {
        is Nudge.Gap -> copy(last = today, gaps = gaps + (nudge.personId to today))
        is Nudge.Month -> copy(last = today, month = YearMonth.from(today))
        is Nudge.Milestone -> copy(last = today, milestone = nudge.count)
    }
}

private const val DAYS_BETWEEN_NUDGES = 7L
private const val DAYS_BETWEEN_GAPS = 30L

/** A milestone older than this isn't news. */
private const val MILESTONE_DAYS = 7L

/** 10, 25, 50, 100, then every 50: the highest that [count] has reached, 0 before any. */
fun nudgeMilestone(count: Int): Int =
    if (count >= 100) count - count % 50 else listOf(50, 25, 10).find { count >= it } ?: 0

/**
 * The nudge to show [today], null with nothing to say or less than a week since the last one.
 * A milestone reached this week comes first, then the month, then whoever it has been the
 * longest for: at least 21 days and twice their usual gap, each person once in 30 days.
 * [reachOuts]: all of them, oldest first.
 */
fun nudgeFor(
    people: List<Person>,
    reachOuts: List<ReachOut>,
    told: NudgesTold,
    today: LocalDate,
    zone: ZoneId
): Nudge? {
    if (told.last != null && told.last.plusDays(DAYS_BETWEEN_NUDGES) > today) return null

    val milestone = nudgeMilestone(reachOuts.size)
    if (milestone > told.milestone) {
        val reached = reachOuts[milestone - 1].at.atZone(zone).toLocalDate()
        if (reached.plusDays(MILESTONE_DAYS) > today) return Nudge.Milestone(milestone)
    }

    val month = YearMonth.from(today)
    val counts = monthCounts(reachOuts, zone)
    val count = counts[month] ?: 0
    val before = counts[month.minusMonths(1)] ?: 0
    if (month != told.month && before in 1..<count) return Nudge.Month(count)

    val days = reachOuts.groupBy({ it.personId }, { it.at.atZone(zone).toLocalDate() })
    return people.mapNotNull { person ->
        val theirs = days[person.id] ?: return@mapNotNull null
        val since = driftingDays(theirs, theirs.first(), today) ?: return@mapNotNull null
        val lastTold = told.gaps[person.id]
        if (lastTold != null && lastTold.plusDays(DAYS_BETWEEN_GAPS) > today) {
            return@mapNotNull null
        }
        Nudge.Gap(person.id, person.name?.substringBefore(' ') ?: person.phoneNumber, since)
    }.maxByOrNull { it.days }
}

/** How a gap is said: in weeks, then from 9 weeks on in months, as on the people list. */
sealed interface GapShown {
    data class Weeks(val count: Int) : GapShown

    data class Months(val count: Int) : GapShown
}

fun gapShown(days: Int): GapShown =
    if (days < 63) GapShown.Weeks(days / 7) else GapShown.Months(days / 30)

/** Never in the first week, and at most once every 30 days. */
fun shareDue(started: LocalDate?, askedOn: LocalDate?, today: LocalDate): Boolean =
    started != null &&
        started.plusDays(7) <= today &&
        (askedOn == null || askedOn.plusDays(30) <= today)

/**
 * The one moment each day for everything but reach-out reminders: Sundays at 10 AM, when the
 * weekly check-in comes, and 11 AM on other days. In quiet hours, it waits for their end.
 */
fun dailyCheck(day: LocalDate, quiet: QuietHours): LocalTime {
    val time = if (day.dayOfWeek == DayOfWeek.SUNDAY) LocalTime.of(10, 0) else LocalTime.of(11, 0)
    return if (time in quiet) quiet.end else time
}

/** The first daily check after [after]. */
fun nextDailyCheck(after: ZonedDateTime, quiet: QuietHours): ZonedDateTime =
    generateSequence(after.toLocalDate()) { it.plusDays(1) }
        .map { it.atTime(dailyCheck(it, quiet)).atZone(after.zone) }
        .first { it > after }

/** The last daily check at or before [at]. */
fun latestDailyCheck(at: ZonedDateTime, quiet: QuietHours): ZonedDateTime =
    generateSequence(at.toLocalDate()) { it.minusDays(1) }
        .map { it.atTime(dailyCheck(it, quiet)).atZone(at.zone) }
        .first { it <= at }
