// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.reminders

import android.content.Context
import app.brixdorf.beenawhile.data.ReminderRepository
import app.brixdorf.beenawhile.data.SetupRepository
import app.brixdorf.beenawhile.data.SurprisePlan
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters.previousOrSame
import kotlin.random.Random
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Keeps one alarm set, for the next reminder. When it goes off, the reminder shows and the
 * next alarm is set.
 */
class ReminderScheduler(
    private val context: Context,
    private val repository: ReminderRepository,
    private val setupRepository: SetupRepository,
    private val clock: Clock,
    private val random: Random = Random.Default
) {
    // The alarm going off and the app starting can run at once; one at a time keeps a reminder
    // from showing twice.
    private val mutex = Mutex()
    private val alarm = AppAlarm(context, ReminderReceiver.ACTION_REMIND)

    /**
     * Brings reminders up to date. If the alarm set earlier is due or past (it went off, or the
     * phone was off), the latest reminder since shows, if that one was under two hours ago and
     * it isn't quiet hours. Then the alarm is set for the next reminder. Nothing before setup
     * is done.
     */
    suspend fun update() = mutex.withLock {
        val pending = repository.pending()
        if (!setupRepository.setupDone.first()) {
            if (pending != null) cancelAlarm()
            return@withLock
        }
        val settings = repository.settings.first()
        val now = ZonedDateTime.now(clock)
        if (pending != null && !pending.isAfter(now.toInstant())) {
            val latest = latestReminder(settings, now)?.takeIf { it.isAfter(pending) } ?: pending
            if (showMissedReminder(latest, now, settings.quietHours)) {
                Notifications.showReminder(context)
                repository.saveLastShown(now.toInstant())
            }
        }
        val next = when (settings.style) {
            ReminderStyle.CHOOSE -> listOfNotNull(
                nextChosenTime(settings.chosenTimes, now),
                nextInSlot(settings, now)
            ).minOrNull()

            ReminderStyle.SURPRISE -> nextSurprise(settings, now)
        }
        if (next == null) cancelAlarm() else setAlarm(next.toInstant())
    }

    /** For testing on a phone: a reminder 10 seconds from now, the usual way. */
    suspend fun remindSoon() = mutex.withLock {
        setAlarm(clock.instant().plusSeconds(10))
    }

    /** The last reminder at or before [now]; only I choose has any outside the plan. */
    private suspend fun latestReminder(settings: ReminderSettings, now: ZonedDateTime): Instant? {
        val planned = repository.plan()?.times
            ?.map { it.atZone(now.zone).toInstant() }
            ?.lastOrNull { !it.isAfter(now.toInstant()) }
        val chosen = latestChosenTime(settings.chosenTimes, now)?.toInstant()
            ?.takeIf { settings.style == ReminderStyle.CHOOSE }
        return listOfNotNull(planned, chosen).maxOrNull()
    }

    private suspend fun nextSurprise(
        settings: ReminderSettings,
        now: ZonedDateTime
    ): ZonedDateTime? {
        val lastShown = repository.lastShown()?.atZone(now.zone)?.toLocalDate()
        return nextPlanned(now) { planWeek(it, settings, random, lastShown) }
    }

    private suspend fun nextInSlot(settings: ReminderSettings, now: ZonedDateTime): ZonedDateTime? {
        if (settings.chosenTimes.none { it.slot != null }) return null
        val lastShown = repository.lastShown()?.atZone(now.zone)?.toLocalDateTime()
        return nextPlanned(now) { planSlots(it, settings, lastShown, random) }
    }

    /**
     * The next reminder at a random time, from this week's plan, made now if there is none (for
     * the rest of the week), or else from next week's, made when this week's are all past.
     * [planFrom] plans the rest of the week from a moment in it.
     */
    private suspend fun nextPlanned(
        now: ZonedDateTime,
        planFrom: (LocalDateTime) -> List<LocalDateTime>
    ): ZonedDateTime? {
        val thisWeek = now.toLocalDate().with(previousOrSame(DayOfWeek.MONDAY))
        var plan = repository.plan()?.takeIf { it.week >= thisWeek }
            ?: SurprisePlan(thisWeek, planFrom(now.toLocalDateTime())).also {
                repository.savePlan(it)
            }
        fun SurprisePlan.next() = times.map { it.atZone(now.zone) }.firstOrNull { it.isAfter(now) }
        plan.next()?.let { return it }
        if (plan.week > thisWeek) return null
        val nextWeek = thisWeek.plusWeeks(1)
        plan = SurprisePlan(nextWeek, planFrom(nextWeek.atStartOfDay()))
        repository.savePlan(plan)
        return plan.next()
    }

    private suspend fun setAlarm(at: Instant) {
        alarm.set(at)
        repository.savePending(at)
    }

    private suspend fun cancelAlarm() {
        alarm.cancel()
        repository.savePending(null)
    }
}
