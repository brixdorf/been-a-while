// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.reminders

import java.time.DayOfWeek
import java.time.LocalTime

/** How reminders are timed: at random each week, or at times the user picked. */
enum class ReminderStyle { SURPRISE, CHOOSE }

/** A part of the day a reminder can come in at random: from [start], up to but not including [end]. */
enum class TimeOfDay(val start: LocalTime, val end: LocalTime) {
    MORNINGS(LocalTime.of(8, 0), LocalTime.of(11, 0)),
    AFTERNOON(LocalTime.of(12, 0), LocalTime.of(16, 0)),
    EVENINGS(LocalTime.of(18, 0), LocalTime.of(21, 30));

    fun minutes(): List<LocalTime> =
        generateSequence(start) { it.plusMinutes(1) }.takeWhile { it < end }.toList()
}

/** No reminder from [start] up to [end], over midnight when [end] comes first. */
data class QuietHours(
    val start: LocalTime = LocalTime.of(22, 0),
    val end: LocalTime = LocalTime.of(8, 0)
) {
    operator fun contains(time: LocalTime): Boolean = if (start <= end) {
        time >= start && time < end
    } else {
        time >= start || time < end
    }
}

/**
 * One "I choose" reminder: every week on each of [days] at [time], with the user's [note], if
 * any. With a [slot], it comes at a random time inside that instead, another on each day, and
 * [time] is the slot's start.
 */
data class ChosenTime(
    val days: Set<DayOfWeek>,
    val time: LocalTime,
    val note: String = "",
    val slot: TimeOfDay? = null
) {
    constructor(days: Set<DayOfWeek>, slot: TimeOfDay, note: String = "") :
        this(days, slot.start, note, slot)
}

/** In the order the week runs, Monday first, by each one's first day. */
val chosenTimeOrder = compareBy<ChosenTime>(
    { it.days.min() },
    { it.time },
    { it.slot },
    { it.days.sorted().joinToString("") { day -> "${day.value}" } },
    { it.note }
)

data class ReminderSettings(
    val style: ReminderStyle = ReminderStyle.SURPRISE,
    val timesAWeek: Int = 3,
    val timesOfDay: Set<TimeOfDay> = setOf(TimeOfDay.EVENINGS),
    val quietHours: QuietHours = QuietHours(),
    val chosenTimes: List<ChosenTime> = STARTING_TIMES
) {
    /** The [timesOfDay] that quiet hours leave at least a minute of. */
    fun withRoom(timesOfDay: Set<TimeOfDay> = this.timesOfDay): Set<TimeOfDay> =
        timesOfDay.filterTo(LinkedHashSet()) { it.minutes().any { time -> time !in quietHours } }

    /** Whether quiet hours cover all of [chosen], so it never shows. */
    fun isQuiet(chosen: ChosenTime): Boolean = if (chosen.slot ==
        null
    ) {
        chosen.time in quietHours
    } else {
        withRoom(setOf(chosen.slot)).isEmpty()
    }

    /**
     * I choose: how many reminders come in a week, one for each day of each time. Two at the
     * same time on the same day come as one, and those in quiet hours never come.
     */
    val chosenAWeek: Int
        get() = chosenTimes.filterNot(::isQuiet)
            .flatMap { chosen -> chosen.days.map { Triple(it, chosen.time, chosen.slot) } }
            .distinct().size

    /** Whether reminders come at exact times, which Android may need a switch for. */
    val needExactAlarms: Boolean
        get() = style == ReminderStyle.CHOOSE && chosenTimes.any { it.slot == null }

    /** With Surprise me, in times of day that have room outside quiet hours, if any do. */
    fun asSurprise(): ReminderSettings = copy(
        style = ReminderStyle.SURPRISE,
        timesOfDay = withRoom().ifEmpty { withRoom(TimeOfDay.entries.toSet()) }
            .ifEmpty { timesOfDay }
    )

    companion object {
        val TIMES_A_WEEK = 1..7

        /** What I choose starts with the first time. */
        val STARTING_TIMES = listOf(
            ChosenTime(setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY), LocalTime.of(19, 30)),
            ChosenTime(setOf(DayOfWeek.SATURDAY), LocalTime.of(11, 0)),
            ChosenTime(setOf(DayOfWeek.SUNDAY), LocalTime.of(18, 0))
        )
    }
}
