// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.reminders

import java.time.DayOfWeek
import java.time.LocalTime

/** How reminders are timed: at random each week, or at times the user picked. */
enum class ReminderStyle { SURPRISE, CHOOSE }

/** The parts of the day Surprise me picks from: from [start], up to but not including [end]. */
enum class TimeOfDay(val start: LocalTime, val end: LocalTime) {
    MORNINGS(LocalTime.of(8, 0), LocalTime.of(11, 0)),
    AFTERNOON(LocalTime.of(12, 0), LocalTime.of(16, 0)),
    EVENINGS(LocalTime.of(18, 0), LocalTime.of(21, 30))
}

/** No Surprise me reminder from [start] up to [end], over midnight when [end] comes first. */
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

/** One "I choose" reminder: every week on [day] at [time], with the user's [note], if any. */
data class ChosenTime(val day: DayOfWeek, val time: LocalTime, val note: String = "")

/** In the order the week runs, Monday first. */
val chosenTimeOrder = compareBy<ChosenTime>({ it.day }, { it.time }, { it.note })

data class ReminderSettings(
    val style: ReminderStyle = ReminderStyle.SURPRISE,
    val timesAWeek: Int = 3,
    val timesOfDay: Set<TimeOfDay> = setOf(TimeOfDay.EVENINGS),
    val quietHours: QuietHours = QuietHours(),
    val chosenTimes: List<ChosenTime> = listOf(
        ChosenTime(DayOfWeek.TUESDAY, LocalTime.of(19, 30)),
        ChosenTime(DayOfWeek.THURSDAY, LocalTime.of(20, 0)),
        ChosenTime(DayOfWeek.SUNDAY, LocalTime.of(11, 0))
    )
) {
    companion object {
        val TIMES_A_WEEK = 1..7
    }
}
