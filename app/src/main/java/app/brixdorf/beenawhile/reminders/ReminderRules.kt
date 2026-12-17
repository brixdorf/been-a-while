// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.reminders

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters.nextOrSame
import java.time.temporal.TemporalAdjusters.previousOrSame
import kotlin.random.Random

/**
 * Surprise me: the reminders for the week (Monday to Sunday) that [from] is in, on different
 * days, at random minutes inside the chosen times of day and outside quiet hours, all after
 * [from]. From a Monday's start that is the whole week, with as many as asked. Later in the
 * week only the days with time still left count, and the number shrinks with them (rounded
 * down, but at least one). The day a reminder last came, [lastShown], gets no second one.
 */
fun planWeek(
    from: LocalDateTime,
    settings: ReminderSettings,
    random: Random,
    lastShown: LocalDate? = null
): List<LocalDateTime> {
    val monday = from.toLocalDate().with(previousOrSame(DayOfWeek.MONDAY))
    val minutes = settings.timesOfDay
        .flatMap { it.minutes() }
        .filter { it !in settings.quietHours }
    val daysLeft = (0L..6L)
        .map { monday.plusDays(it) }
        .filter { it != lastShown }
        .associateWith { day -> minutes.map { day.atTime(it) }.filter { it > from } }
        .filterValues { it.isNotEmpty() }
    if (daysLeft.isEmpty()) return emptyList()
    val count = (settings.timesAWeek * daysLeft.size / 7).coerceIn(1, daysLeft.size)
    return daysLeft.keys.shuffled(random).take(count)
        .map { daysLeft.getValue(it).random(random) }
        .sorted()
}

/**
 * I choose: when this week's reminders in time slots come, for the week (Monday to Sunday) that
 * [from] is in: one for each day of each slot, at a random minute inside it, outside quiet hours and after
 * [from]. None for a slot whose reminder may have come already: one showed inside it, at
 * [lastShown].
 */
fun planSlots(
    from: LocalDateTime,
    settings: ReminderSettings,
    lastShown: LocalDateTime?,
    random: Random
): List<LocalDateTime> {
    val monday = from.toLocalDate().with(previousOrSame(DayOfWeek.MONDAY))
    return settings.chosenTimes
        .flatMap { chosen ->
            chosen.slot?.let { slot -> chosen.days.map { monday.with(nextOrSame(it)) to slot } }
                .orEmpty()
        }
        .distinct()
        .filterNot { (day, slot) ->
            lastShown != null && lastShown >= day.atTime(slot.start) &&
                lastShown < day.atTime(slot.end)
        }
        .mapNotNull { (day, slot) ->
            slot.minutes()
                .filter { it !in settings.quietHours }
                .map { day.atTime(it) }
                .filter { it > from }
                .randomOrNull(random)
        }
        .sorted()
}

/** Each day and time of the exact ones. */
private fun List<ChosenTime>.exact(): List<Pair<DayOfWeek, LocalTime>> =
    filter { it.slot == null }.flatMap { chosen -> chosen.days.map { it to chosen.time } }

/** I choose: the first exact time after [after], in its time zone; null with no such times. */
fun nextChosenTime(times: List<ChosenTime>, after: ZonedDateTime): ZonedDateTime? =
    times.exact().minOfOrNull { (weekday, time) ->
        val day = after.toLocalDate().with(nextOrSame(weekday))
        val at = day.atTime(time).atZone(after.zone)
        if (at.isAfter(after)) at else day.plusWeeks(1).atTime(time).atZone(after.zone)
    }

/** I choose: the last exact time at or before [atOrBefore], in its time zone. */
fun latestChosenTime(times: List<ChosenTime>, atOrBefore: ZonedDateTime): ZonedDateTime? =
    times.exact().maxOfOrNull { (weekday, time) ->
        val day = atOrBefore.toLocalDate().with(previousOrSame(weekday))
        val at = day.atTime(time).atZone(atOrBefore.zone)
        if (at.isAfter(atOrBefore)) day.minusWeeks(1).atTime(time).atZone(at.zone) else at
    }

private val MISSED_LIMIT = Duration.ofHours(2)

/**
 * Whether a reminder missed while the phone was off still shows, at [now]: only if the latest
 * one missed, [latestMissed], was under two hours ago, and not in quiet hours.
 */
fun showMissedReminder(latestMissed: Instant, now: ZonedDateTime, quiet: QuietHours): Boolean =
    Duration.between(latestMissed, now.toInstant()) < MISSED_LIMIT &&
        now.toLocalTime() !in quiet

/** What "Turn them on" does. */
enum class TurnOn { ASK, APP_SETTINGS, CHANNEL_SETTINGS }

fun turnOn(permission: Boolean, popUpCanShow: Boolean, appNotifications: Boolean): TurnOn = when {
    !permission && popUpCanShow -> TurnOn.ASK
    permission && appNotifications -> TurnOn.CHANNEL_SETTINGS
    else -> TurnOn.APP_SETTINGS
}

/**
 * Whether Android will still show its notifications pop-up: before the app ever asked, and
 * after one "Don't allow" (when Android says to explain why). After the second, it won't.
 */
fun popUpCanShow(asked: Boolean, rationale: Boolean): Boolean = !asked || rationale
