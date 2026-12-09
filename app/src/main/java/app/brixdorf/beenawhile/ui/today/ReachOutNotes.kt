// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.today

import app.brixdorf.beenawhile.data.ReachOut
import java.time.DayOfWeek
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.random.Random

/** The kinds of note under "Reached out" (spec screen 26). Stored by name: never rename. */
enum class NoteKind { GAP, PERSON_COUNT, MONTH, PEOPLE, WEEK, THANKS }

/**
 * One note: its kind and its number ([of] only for [NoteKind.PEOPLE]). [NoteKind.THANKS] has
 * no number.
 */
data class Note(val kind: NoteKind, val number: Int = 0, val of: Int = 0)

/**
 * The notes whose rules [reachOut] passes, thanks aside. [reachOuts] is every reach-out, oldest
 * first; only those up to [reachOut] count. [onList] holds the ids of the people on the list
 * now. Days, weeks and months are the phone's, in [zone], weeks starting on [firstDayOfWeek].
 */
fun notesFor(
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

    // The gap before this one: at least 21 days, and at least twice their usual gap.
    val theirDays = upTo.filter { it.personId == reachOut.personId }.map { it.date() }
    val gaps = theirDays.zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b) }
    val gap = gaps.lastOrNull()
    val usual = gaps.dropLast(1).average()
    if (gap != null && gap >= 21 && (usual.isNaN() || gap >= 2 * usual)) {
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
fun chooseNote(notes: List<Note>, last: NoteKind?, random: Random): Note =
    notes.filter { it.kind != last }.randomOrNull(random) ?: Note(NoteKind.THANKS)
