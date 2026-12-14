// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.stats

import app.brixdorf.beenawhile.data.ReachOut
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

// Everything here is a count from the reach-outs, in the phone's time zone.

/**
 * The day the user started: when setup ended ([savedAt]), or, for installs from before that
 * was saved, the earliest of the first person added and the first reach-out. Null before any.
 */
fun startDay(
    savedAt: Instant?,
    firstAddedAt: Instant?,
    firstReachOutAt: Instant?,
    zone: ZoneId
): LocalDate? = (savedAt ?: listOfNotNull(firstAddedAt, firstReachOutAt).minOrNull())
    ?.atZone(zone)?.toLocalDate()

/** How many reach-outs each month has; months without any are left out. */
fun monthCounts(reachOuts: List<ReachOut>, zone: ZoneId): Map<YearMonth, Int> =
    reachOuts.groupingBy { YearMonth.from(it.at.atZone(zone)) }.eachCount()

/**
 * Last month's count, only when [month] has more than it, last month had any, and it wasn't
 * before the user started; otherwise null, and no comparison shows.
 */
fun upFrom(month: YearMonth, start: YearMonth, counts: Map<YearMonth, Int>): Int? {
    if (month <= start) return null
    val last = counts[month.minusMonths(1)] ?: 0
    return last.takeIf { it > 0 && (counts[month] ?: 0) > it }
}

/**
 * Whether [month] beat every earlier month since the user started (the first month counts as
 * one of them). Never the first month itself.
 */
fun isBestMonth(month: YearMonth, start: YearMonth, counts: Map<YearMonth, Int>): Boolean {
    if (month <= start) return false
    val count = counts[month] ?: 0
    return generateSequence(start) { it.plusMonths(1) }
        .takeWhile { it < month }
        .all { (counts[it] ?: 0) < count }
}

enum class DayPart { MORNINGS, AFTERNOONS, EVENINGS }

/** "Usually on weekday evenings": weekdays or weekends, and the part of the day. */
data class UsualTime(val weekends: Boolean, val part: DayPart)

/** Reach-outs needed before "Usually on" shows. */
const val USUAL_TIME_FROM = 10

/**
 * The most common of weekdays and weekends, and of mornings (before 12 PM), afternoons (12 to
 * 5 PM) and evenings (from 5 PM); null with fewer than [USUAL_TIME_FROM] reach-outs. A tie goes
 * to weekdays, and to the later part of the day.
 */
fun usualTime(reachOuts: List<ReachOut>, zone: ZoneId): UsualTime? {
    if (reachOuts.size < USUAL_TIME_FROM) return null
    val times = reachOuts.map { it.at.atZone(zone) }
    val weekends = times.count {
        it.dayOfWeek == DayOfWeek.SATURDAY ||
            it.dayOfWeek == DayOfWeek.SUNDAY
    }
    val parts = times.groupingBy {
        when {
            it.hour < 12 -> DayPart.MORNINGS
            it.hour < 17 -> DayPart.AFTERNOONS
            else -> DayPart.EVENINGS
        }
    }.eachCount()
    val part = DayPart.entries.reversed().maxBy { parts[it] ?: 0 }
    return UsualTime(weekends = weekends > times.size - weekends, part = part)
}

/** Days since a reach-out before someone can be drifting. */
const val DRIFTING_FROM_DAYS = 21

/**
 * How many days since someone was last reached out to on [days] (their reach-out days, oldest
 * first), or since [addedOn] if never, when they are drifting: at least [DRIFTING_FROM_DAYS]
 * and at least twice their usual gap (the average gap between their reach-outs; with fewer
 * than two, the days alone count). Null when they aren't drifting.
 */
fun driftingDays(days: List<LocalDate>, addedOn: LocalDate, today: LocalDate): Int? {
    val since = ChronoUnit.DAYS.between(days.lastOrNull() ?: addedOn, today)
    val gaps = days.zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b) }
    val usual = gaps.average()
    val drifting = since >= DRIFTING_FROM_DAYS && (gaps.isEmpty() || since >= 2 * usual)
    return if (drifting) since.toInt() else null
}

/**
 * The longest gap, in days, between two reach-outs in a row to the same person, removed people
 * included; null until someone has two.
 */
fun longestGap(reachOuts: List<ReachOut>, zone: ZoneId): Int? = reachOuts
    .groupBy { it.personId }.values
    .flatMap { theirs ->
        theirs.map { it.at.atZone(zone).toLocalDate() }.sorted()
            .zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b).toInt() }
    }
    .maxOrNull()

/** Days without a reach-out before the next one counts as getting back in touch. */
const val LONG_GAP_DAYS = 21

/** A reach-out to [personId] on [day], [days] after the one before it. */
data class LongGap(val personId: Long, val day: LocalDate, val days: Int)

/**
 * Every reach-out that closed a long gap, the longest first: at least [LONG_GAP_DAYS], and at
 * least twice the person's usual gap until then (the average; with no earlier gap, the days
 * alone count), as for the note on Today.
 */
fun longGaps(reachOuts: List<ReachOut>, zone: ZoneId): List<LongGap> = reachOuts
    .groupBy { it.personId }
    .flatMap { (personId, theirs) ->
        val days = theirs.map { it.at.atZone(zone).toLocalDate() }.sorted()
        val gaps = days.zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b).toInt() }
        gaps.mapIndexedNotNull { i, gap ->
            val long = gap >= LONG_GAP_DAYS && (i == 0 || gap >= 2 * gaps.take(i).average())
            if (long) LongGap(personId, days[i + 1], gap) else null
        }
    }
    .sortedByDescending { it.days }

/** The people whose first reach-out ever was in [month], in the order they were reached. */
fun firstReachOutsIn(month: YearMonth, reachOuts: List<ReachOut>, zone: ZoneId): List<Long> =
    reachOuts.sortedBy { it.at }
        .distinctBy { it.personId }
        .filter { YearMonth.from(it.at.atZone(zone)) == month }
        .map { it.personId }

/** [count] reach-outs to [personId] in a month, up from [before] in the month before it. */
data class MoreOften(val personId: Long, val count: Int, val before: Int)

/** How many more reach-outs than the month before [moreOften] needs. */
const val MORE_OFTEN_BY = 2

/**
 * The person whose reach-outs rose the most in [month]: from at least one the month before, by
 * at least [MORE_OFTEN_BY]. Null when nobody's did; it never says when someone's fell. Of two
 * who rose the same, the one reached first.
 */
fun moreOften(month: YearMonth, reachOuts: List<ReachOut>, zone: ZoneId): MoreOften? = reachOuts
    .groupBy { it.personId }
    .map { (personId, theirs) ->
        val counts = monthCounts(theirs, zone)
        MoreOften(personId, counts[month] ?: 0, counts[month.minusMonths(1)] ?: 0)
    }
    .filter { it.before > 0 && it.count - it.before >= MORE_OFTEN_BY }
    .maxByOrNull { it.count - it.before }

/** Different people reached in one day before it is worth remembering. */
const val FULL_DAY_PEOPLE = 3

/** The people reached on [day], in the order they were. */
data class FullDay(val day: LocalDate, val personIds: List<Long>)

/**
 * The day with the most different people, the latest of equals; null when no day had at least
 * [FULL_DAY_PEOPLE].
 */
fun fullestDay(reachOuts: List<ReachOut>, zone: ZoneId): FullDay? = reachOuts
    .sortedBy { it.at }
    .groupBy { it.at.atZone(zone).toLocalDate() }
    .map { (day, theirs) -> FullDay(day, theirs.map { it.personId }.distinct()) }
    .filter { it.personIds.size >= FULL_DAY_PEOPLE }
    .maxWithOrNull(compareBy<FullDay> { it.personIds.size }.thenBy { it.day })

/** Reach-outs this year before "Every N days" shows. */
const val EVERY_DAYS_FROM = 5

/**
 * How many days there were for each of this year's [count] reach-outs, rounded: from 1 January,
 * or from [start] if that was this year, to [today], both included. Never below 1, which is
 * every day; null with fewer than [EVERY_DAYS_FROM] reach-outs.
 */
fun everyDays(count: Int, start: LocalDate, today: LocalDate): Int? {
    if (count < EVERY_DAYS_FROM) return null
    val from = maxOf(start, today.withDayOfYear(1))
    val days = ChronoUnit.DAYS.between(from, today) + 1
    return (days.toDouble() / count).roundToInt().coerceAtLeast(1)
}

/** Milestones are 10, 25, 50, 100, then every 50: the highest [count] has reached, or 0. */
fun latestMilestone(count: Int): Int =
    if (count >= 100) count - count % 50 else listOf(50, 25, 10).find { count >= it } ?: 0

/** The milestone that [count] reach-outs land on exactly. Null otherwise. */
fun milestoneAt(count: Int): Int? = count.takeIf { it > 0 && it == latestMilestone(it) }
