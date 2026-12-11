// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.stats

import android.icu.text.MessageFormat
import app.brixdorf.beenawhile.data.ReachOut
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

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
 * Last month's count, only when [month] has more than it, and last month wasn't before the
 * user started; otherwise null, and no comparison shows.
 */
fun upFrom(month: YearMonth, start: YearMonth, counts: Map<YearMonth, Int>): Int? {
    if (month <= start) return null
    val last = counts[month.minusMonths(1)] ?: 0
    return last.takeIf { (counts[month] ?: 0) > it }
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

/** "Not yet" shows only for this month, in its last 7 days. */
fun showNotYet(month: YearMonth, today: LocalDate): Boolean =
    month == YearMonth.from(today) && today.dayOfMonth > today.lengthOfMonth() - 7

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

/** The milestone [count] reach-outs reach: 10, 25, 50, 100, then every 100. Null otherwise. */
fun milestoneAt(count: Int): Int? =
    count.takeIf { it in setOf(10, 25, 50) || (it >= 100 && it % 100 == 0) }

/**
 * [number] in words with a capital, such as "Twenty-five" or "One hundred", in English like
 * the app's text.
 */
fun inWords(number: Int): String =
    MessageFormat("{0,spellout}", Locale.ENGLISH).format(arrayOf(number))
        .replaceFirstChar { it.titlecase(Locale.ENGLISH) }
