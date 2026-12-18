// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.data.PeopleRepository
import app.brixdorf.beenawhile.data.Person
import app.brixdorf.beenawhile.data.ReachOut
import app.brixdorf.beenawhile.data.ReachOutMethod
import app.brixdorf.beenawhile.data.SetupRepository
import app.brixdorf.beenawhile.data.UsualTime
import app.brixdorf.beenawhile.data.driftingDays
import app.brixdorf.beenawhile.data.everyDays
import app.brixdorf.beenawhile.data.firstReachOutsIn
import app.brixdorf.beenawhile.data.fullestDay
import app.brixdorf.beenawhile.data.isBestMonth
import app.brixdorf.beenawhile.data.longGaps
import app.brixdorf.beenawhile.data.longestGap
import app.brixdorf.beenawhile.data.monthCounts
import app.brixdorf.beenawhile.data.moreOften
import app.brixdorf.beenawhile.data.startDay
import app.brixdorf.beenawhile.data.upFrom
import app.brixdorf.beenawhile.data.usualTime
import app.brixdorf.beenawhile.ui.people.PersonRow
import app.brixdorf.beenawhile.ui.people.toRow
import java.text.Collator
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** What the Stats tab shows: day one (spec screen 40) until the first reach-out, then the tabs. */
sealed interface StatsState {
    data object DayOne : StatsState

    data class Ready(val month: MonthStats, val circle: CircleStats, val year: YearStats) :
        StatsState
}

/** One month's bar: [count] reach-outs in [month]. */
data class MonthBar(val month: YearMonth, val count: Int)

/** Getting back in touch: [people], after the longest gap first, and that gap in [days]. */
data class BackInTouch(val people: List<PersonRow>, val days: Int)

/** [person] got [count] reach-outs, up from [before] the month before. */
data class MoreOftenRow(val person: PersonRow, val count: Int, val before: Int)

/** A day to look back on, and who was reached. */
data class DayMemory(val day: LocalDate, val people: List<PersonRow>)

/**
 * Spec screen 37 for [month]. [upFrom] and [best] as their rules say; [bars], up to six months
 * ending with this one, none before the start. [previous] and [next]: the months ‹ and ›
 * go to, if any.
 * [backInTouch], [firsts] (reached for the first time) and [moreOften] name only people on the
 * list now; null or empty when their rules hide them.
 */
data class MonthStats(
    val month: YearMonth,
    val count: Int,
    val upFrom: Int?,
    val best: Boolean,
    val bars: List<MonthBar>,
    val usual: UsualTime?,
    val calls: Int,
    val whatsApp: Int,
    val previous: YearMonth?,
    val next: YearMonth?,
    val backInTouch: BackInTouch? = null,
    val firsts: List<PersonRow> = emptyList(),
    val moreOften: MoreOftenRow? = null
)

/** A person's bar on Your circle; [driftingDays] when they are drifting. */
data class CircleBar(val person: PersonRow, val count: Int, val driftingDays: Int?)

/** Spec screen 38: everyone on the list by name. */
data class CircleStats(val bars: List<CircleBar>, val longestGap: Int?) {
    val drifting: List<PersonRow> get() = bars.filter { it.driftingDays != null }.map { it.person }
}

/** A month on the Year tab; [faint] before the start and after this month. */
data class YearBar(val month: YearMonth, val count: Int, val faint: Boolean)

/**
 * Spec screen 39 for [year]. [startedIn] when the user started this year. [best]: this year's
 * best month, null in the first month. [reached] of the [onList] people were reached this year.
 * [backInTouchTimes] long gaps were closed this year, with [backInTouch], never just one.
 * [everyDays] and [fullestDay] as their rules say. Names are only of people on the list now.
 */
data class YearStats(
    val year: Int,
    val total: Int,
    val startedIn: YearMonth?,
    val bars: List<YearBar>,
    val best: MonthBar?,
    val reached: Int,
    val onList: Int,
    val backInTouchTimes: Int = 0,
    val backInTouch: List<PersonRow> = emptyList(),
    val everyDays: Int? = null,
    val fullestDay: DayMemory? = null
)

class StatsViewModel(
    repository: PeopleRepository,
    setupRepository: SetupRepository,
    private val clock: Clock
) : ViewModel() {
    /** The month This month shows; null for the current one. */
    private val shownMonth = MutableStateFlow<YearMonth?>(null)

    /** Null until everything has loaded. */
    val state: StateFlow<StatsState?> = combine(
        repository.observePeople(),
        repository.observeReachOuts(),
        setupRepository.startedAt,
        flow { emit(repository.firstAddedAt()) },
        shownMonth
    ) { people, reachOuts, startedAt, firstAddedAt, month ->
        val start = startDay(startedAt, firstAddedAt, reachOuts.firstOrNull()?.at, clock.zone)
        if (reachOuts.isEmpty() || start == null) {
            StatsState.DayOne
        } else {
            statsState(people, reachOuts, start, LocalDate.now(clock), clock.zone, month)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Shows [month] on This month. */
    fun showMonth(month: YearMonth) = shownMonth.update { month }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BeenAWhileApplication).container
                StatsViewModel(
                    container.peopleRepository,
                    container.setupRepository,
                    container.clock
                )
            }
        }
    }
}

/**
 * Everything the tabs show, counted from [reachOuts] (everyone's, oldest first) and [people]
 * (on the list now), for a user who started on [start]. [shownMonth] is This month's month,
 * null for the current one.
 */
fun statsState(
    people: List<Person>,
    reachOuts: List<ReachOut>,
    start: LocalDate,
    today: LocalDate,
    zone: ZoneId,
    shownMonth: YearMonth? = null
): StatsState.Ready {
    val rows = people.map { it.toRow(today, zone) }
    val counts = monthCounts(reachOuts, zone)
    val startMonth = YearMonth.from(start)
    val thisMonth = YearMonth.from(today)
    fun ReachOut.month() = YearMonth.from(at.atZone(zone))
    fun ReachOut.date(): LocalDate = at.atZone(zone).toLocalDate()

    // Removed people's names are gone, so stats that name someone leave them out.
    val rowOf = rows.associateBy { it.id }
    val toListed = reachOuts.filter { it.personId in rowOf }
    val longGaps = longGaps(toListed, zone)
    fun List<Long>.toRows() = distinct().map { rowOf.getValue(it) }

    // This month
    val month = (shownMonth ?: thisMonth).coerceIn(startMonth, thisMonth)
    val inMonth = reachOuts.filter { it.month() == month }
    val bars = (5 downTo 0).map { month.minusMonths(it.toLong()) }
        .filter { it >= startMonth }
        .map { MonthBar(it, counts[it] ?: 0) }
    val gapsInMonth = longGaps.filter { YearMonth.from(it.day) == month }
    val monthStats = MonthStats(
        month = month,
        count = inMonth.size,
        upFrom = upFrom(month, startMonth, counts),
        best = isBestMonth(month, startMonth, counts),
        bars = bars,
        usual = usualTime(reachOuts, zone),
        calls = inMonth.count { it.method == ReachOutMethod.CALL },
        whatsApp = inMonth.count { it.method == ReachOutMethod.WHATSAPP },
        previous = month.minusMonths(1).takeIf { it >= startMonth },
        next = month.plusMonths(1).takeIf { it <= thisMonth },
        backInTouch = gapsInMonth.firstOrNull()?.let { longest ->
            BackInTouch(gapsInMonth.map { it.personId }.toRows(), longest.days)
        },
        firsts = firstReachOutsIn(month, toListed, zone).toRows(),
        moreOften = moreOften(month, toListed, zone)?.let {
            MoreOftenRow(rowOf.getValue(it.personId), it.count, it.before)
        }
    )

    // Your circle
    val byPerson = reachOuts.groupBy { it.personId }
    val collator = Collator.getInstance()
    val circle = CircleStats(
        bars = people.zip(rows)
            .sortedWith(compareBy(collator) { (_, row) -> row.displayName })
            .map { (person, row) ->
                val theirs = byPerson[person.id].orEmpty()
                CircleBar(
                    person = row,
                    count = theirs.size,
                    driftingDays = driftingDays(
                        theirs.map { it.date() },
                        person.addedAt.atZone(zone).toLocalDate(),
                        today
                    )
                )
            },
        longestGap = longestGap(reachOuts, zone)
    )

    // Year
    val year = today.year
    val inYear = reachOuts.filter { it.date().year == year }
    val yearMonths = (1..12).map { YearMonth.of(year, it) }
    val reachedThisYear = inYear.map { it.personId }.toSet()
    // One time is no number to show; This month names that person.
    val gapsInYear = longGaps.filter { it.day.year == year }.takeIf { it.size > 1 }.orEmpty()
    val yearStats = YearStats(
        year = year,
        total = inYear.size,
        startedIn = startMonth.takeIf { it.year == year },
        bars = yearMonths.map {
            YearBar(it, counts[it] ?: 0, faint = it < startMonth || it > thisMonth)
        },
        best = yearMonths
            .filter { it >= startMonth && it <= thisMonth && (counts[it] ?: 0) > 0 }
            .maxWithOrNull(compareBy<YearMonth> { counts[it] ?: 0 }.thenBy { it })
            ?.takeIf { thisMonth > startMonth }
            ?.let { MonthBar(it, counts[it] ?: 0) },
        reached = people.count { it.id in reachedThisYear },
        onList = people.size,
        backInTouchTimes = gapsInYear.size,
        backInTouch = gapsInYear.map { it.personId }.toRows(),
        everyDays = everyDays(inYear.size, start, today),
        fullestDay = fullestDay(toListed.filter { it.date().year == year }, zone)
            ?.let { DayMemory(it.day, it.personIds.toRows()) }
    )
    return StatsState.Ready(monthStats, circle, yearStats)
}
