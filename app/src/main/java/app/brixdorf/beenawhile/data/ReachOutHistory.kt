// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt
import kotlin.random.Random

// What the reach-outs say: the notes on Today, the nudges, and every count on Stats. Days,
// weeks and months are the phone's, in its time zone.

// Long gaps and time ago

/** Days without a reach-out before a gap can be long. */
private const val LONG_GAP_DAYS = 21

/**
 * Whether a gap of [days] is long: at least [LONG_GAP_DAYS], and at least twice the usual gap,
 * the average of the [earlier] gaps (with none, the days alone count).
 */
private fun isLongGap(days: Long, earlier: List<Long>): Boolean =
    days >= LONG_GAP_DAYS && (earlier.isEmpty() || days >= 2 * earlier.average())

/** The days between each reach-out day in [days] and the next. */
private fun gapsBetween(days: List<LocalDate>): List<Long> =
    days.zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b) }

/**
 * How many days since someone was last reached out to on [days] (their reach-out days, oldest
 * first), or since [addedOn] if never, when they are drifting: that open gap is long. Null when
 * they aren't drifting.
 */
fun driftingDays(days: List<LocalDate>, addedOn: LocalDate, today: LocalDate): Int? {
    val since = ChronoUnit.DAYS.between(days.lastOrNull() ?: addedOn, today)
    return if (isLongGap(since, gapsBetween(days))) since.toInt() else null
}

/**
 * The longest gap, in days, between two reach-outs in a row to the same person, removed people
 * included; null until someone has two.
 */
fun longestGap(reachOuts: List<ReachOut>, zone: ZoneId): Int? = reachOuts
    .groupBy { it.personId }.values
    .flatMap { theirs -> gapsBetween(theirs.map { it.at.atZone(zone).toLocalDate() }.sorted()) }
    .maxOrNull()?.toInt()

/** A reach-out to [personId] on [day], [days] after the one before it. */
data class LongGap(val personId: Long, val day: LocalDate, val days: Int)

/** Every reach-out that closed a long gap, the longest first, as for the note on Today. */
fun longGaps(reachOuts: List<ReachOut>, zone: ZoneId): List<LongGap> = reachOuts
    .groupBy { it.personId }
    .flatMap { (personId, theirs) ->
        val days = theirs.map { it.at.atZone(zone).toLocalDate() }.sorted()
        val gaps = gapsBetween(days)
        gaps.mapIndexedNotNull { i, gap ->
            if (isLongGap(gap, gaps.take(i))) LongGap(personId, days[i + 1], gap.toInt()) else null
        }
    }
    .sortedByDescending { it.days }

/** How long ago something happened, as the people list shows it. */
sealed interface TimeAgo {
    data object Today : TimeAgo

    data object Yesterday : TimeAgo

    data class Days(val count: Int) : TimeAgo

    data class Weeks(val count: Int) : TimeAgo

    data class Months(val count: Int) : TimeAgo
}

/** Days under 30, then whole weeks up to 8, then months of 30 days. Counts calendar days. */
fun timeAgo(then: LocalDate, today: LocalDate): TimeAgo {
    val days = ChronoUnit.DAYS.between(then, today).toInt()
    return when {
        days <= 0 -> TimeAgo.Today
        days == 1 -> TimeAgo.Yesterday
        days < 30 -> TimeAgo.Days(days)
        days < 63 -> TimeAgo.Weeks(days / 7)
        else -> TimeAgo.Months(days / 30)
    }
}

/**
 * How a nudge says a gap: in weeks, then from 9 weeks on in months. Unlike the people list, it
 * never counts in days, as a nudge's gap is at least 3 weeks.
 */
sealed interface GapShown {
    data class Weeks(val count: Int) : GapShown

    data class Months(val count: Int) : GapShown
}

fun gapShown(days: Int): GapShown =
    if (days < 63) GapShown.Weeks(days / 7) else GapShown.Months(days / 30)

// Counts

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
private const val USUAL_TIME_FROM = 10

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

/** The people whose first reach-out ever was in [month], in the order they were reached. */
fun firstReachOutsIn(month: YearMonth, reachOuts: List<ReachOut>, zone: ZoneId): List<Long> =
    reachOuts.sortedBy { it.at }
        .distinctBy { it.personId }
        .filter { YearMonth.from(it.at.atZone(zone)) == month }
        .map { it.personId }

/** [count] reach-outs to [personId] in a month, up from [before] in the month before it. */
data class MoreOften(val personId: Long, val count: Int, val before: Int)

/** How many more reach-outs than the month before [moreOften] needs. */
private const val MORE_OFTEN_BY = 2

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
private const val FULL_DAY_PEOPLE = 3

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
private const val EVERY_DAYS_FROM = 5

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

// Notes on Today

/** The kinds of note under "Reached out" (spec screen 26). Stored by name: never rename. */
enum class NoteKind { GAP, PERSON_COUNT, MONTH, PEOPLE, WEEK, THANKS }

/**
 * One note: its kind and its number ([of] only for [NoteKind.PEOPLE]). [NoteKind.THANKS] has
 * no number.
 */
data class Note(val kind: NoteKind, val number: Int = 0, val of: Int = 0)

/**
 * The note for [reachOut]: one whose rule it passes, at random, never of the last kind shown
 * (kept by [notes]), and the same one again for the same reach-out. [reachOuts] is every
 * reach-out, oldest first; [onList] holds the ids of the people on the list now. Weeks start on
 * [firstDayOfWeek].
 */
suspend fun noteFor(
    reachOut: ReachOut,
    reachOuts: List<ReachOut>,
    onList: Set<Long>,
    zone: ZoneId,
    firstDayOfWeek: DayOfWeek,
    notes: NoteRepository,
    random: Random
): Note {
    val passed = notesFor(reachOut, reachOuts, onList, zone, firstDayOfWeek)
    val kind = notes.kindFor(reachOut.id) { last ->
        chooseNote(passed, last?.let(NoteKind::valueOf), random).kind.name
    }
    // A note kept from earlier today whose rule no longer passes, as after someone was
    // removed, becomes the thanks note.
    return passed.find { it.kind.name == kind } ?: Note(NoteKind.THANKS)
}

/** The notes whose rules [reachOut] passes, thanks aside; only reach-outs up to it count. */
internal fun notesFor(
    reachOut: ReachOut,
    reachOuts: List<ReachOut>,
    onList: Set<Long>,
    zone: ZoneId,
    firstDayOfWeek: DayOfWeek
): List<Note> {
    val upTo = reachOuts.subList(0, reachOuts.indexOf(reachOut) + 1)
    fun ReachOut.date() = at.atZone(zone).toLocalDate()
    val day = reachOut.date()
    val month = YearMonth.from(day)
    val notes = mutableListOf<Note>()

    // The gap before this one was long.
    val theirDays = upTo.filter { it.personId == reachOut.personId }.map { it.date() }
    val gaps = gapsBetween(theirDays)
    val gap = gaps.lastOrNull()
    if (gap != null && isLongGap(gap, gaps.dropLast(1))) {
        notes += Note(NoteKind.GAP, gap.toInt())
    }

    // The 5th, 10th, 25th, 50th, 100th and every 50th after.
    val times = theirDays.size
    if (times in setOf(5, 10, 25) || (times >= 50 && times % 50 == 0)) {
        notes += Note(NoteKind.PERSON_COUNT, times)
    }

    // This month just passed all of last month, which had at least 5.
    val thisMonth = upTo.count { YearMonth.from(it.date()) == month }
    val lastMonth = upTo.count { YearMonth.from(it.date()) == month.minusMonths(1) }
    if (lastMonth >= 5 && thisMonth == lastMonth + 1) {
        notes += Note(NoteKind.MONTH, thisMonth)
    }

    // At least 2 of the people on the list reached this month.
    val reachedThisMonth = upTo
        .filter { YearMonth.from(it.date()) == month && it.personId in onList }
        .distinctBy { it.personId }.size
    if (reachedThisMonth >= 2) notes += Note(NoteKind.PEOPLE, reachedThisMonth, onList.size)

    // At least 3 different people this week.
    val weekStart = day.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
    val reachedThisWeek = upTo.filter { it.date() >= weekStart }.distinctBy { it.personId }.size
    if (reachedThisWeek >= 3) notes += Note(NoteKind.WEEK, reachedThisWeek)

    return notes
}

/**
 * One of [notes] at random, never of the [last] kind shown; the thanks note when none is left.
 * The thanks note can follow itself, as there is nothing else to show.
 */
internal fun chooseNote(notes: List<Note>, last: NoteKind?, random: Random): Note =
    notes.filter { it.kind != last }.randomOrNull(random) ?: Note(NoteKind.THANKS)

// Nudges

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

/**
 * The nudge to show [today], null with nothing to say or less than a week since the last one.
 * A milestone reached this week comes first, then the month, then whoever has been drifting
 * the longest, each person once in 30 days. [reachOuts]: all of them, oldest first.
 */
fun nudgeFor(
    people: List<Person>,
    reachOuts: List<ReachOut>,
    told: NudgesTold,
    today: LocalDate,
    zone: ZoneId
): Nudge? {
    if (told.last != null && told.last.plusDays(DAYS_BETWEEN_NUDGES) > today) return null

    val milestone = latestMilestone(reachOuts.size)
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
        Nudge.Gap(person.id, shortName(person.name, person.phoneNumber), since)
    }.maxByOrNull { it.days }
}
