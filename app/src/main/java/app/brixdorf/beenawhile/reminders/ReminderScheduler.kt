// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.brixdorf.beenawhile.data.ReminderRepository
import app.brixdorf.beenawhile.data.SetupRepository
import app.brixdorf.beenawhile.data.SurprisePlan
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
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
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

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
                ReminderNotifications.show(context, noteAt(settings, latest, now))
            }
        }
        val next = when (settings.style) {
            ReminderStyle.CHOOSE -> nextChosenTime(settings.chosenTimes, now)
            ReminderStyle.SURPRISE -> nextSurprise(settings, now)
        }
        if (next == null) cancelAlarm() else setAlarm(next.toInstant())
    }

    /** For testing on a phone: a reminder 10 seconds from now, the usual way. */
    suspend fun remindSoon() = mutex.withLock {
        setAlarm(clock.instant().plusSeconds(10))
    }

    private suspend fun latestReminder(settings: ReminderSettings, now: ZonedDateTime): Instant? =
        when (settings.style) {
            ReminderStyle.CHOOSE -> latestChosenTime(settings.chosenTimes, now)?.toInstant()

            ReminderStyle.SURPRISE -> repository.plan()?.times
                ?.map { it.atZone(now.zone).toInstant() }
                ?.lastOrNull { !it.isAfter(now.toInstant()) }
        }

    /** The note of the I choose time at [at], if any. */
    private fun noteAt(settings: ReminderSettings, at: Instant, now: ZonedDateTime): String? {
        if (settings.style != ReminderStyle.CHOOSE) return null
        val local = at.atZone(now.zone)
        return settings.chosenTimes.firstOrNull {
            it.day == local.dayOfWeek && it.time == local.toLocalTime() && it.note.isNotBlank()
        }?.note
    }

    /**
     * The next Surprise me reminder, from this week's plan, made now if there is none (for the
     * rest of the week), or else from next week's, made when this week's are all past.
     */
    private suspend fun nextSurprise(
        settings: ReminderSettings,
        now: ZonedDateTime
    ): ZonedDateTime? {
        val thisWeek = now.toLocalDate().with(previousOrSame(DayOfWeek.MONDAY))
        var plan = repository.plan()?.takeIf { it.week >= thisWeek }
            ?: SurprisePlan(thisWeek, planWeek(now.toLocalDateTime(), settings, random))
                .also { repository.savePlan(it) }
        fun SurprisePlan.next() = times.map { it.atZone(now.zone) }.firstOrNull { it.isAfter(now) }
        plan.next()?.let { return it }
        if (plan.week > thisWeek) return null
        val nextWeek = thisWeek.plusWeeks(1)
        plan = SurprisePlan(nextWeek, planWeek(nextWeek.atStartOfDay(), settings, random))
        repository.savePlan(plan)
        return plan.next()
    }

    /** Exactly on time when Android allows it, otherwise within 10 minutes. */
    private suspend fun setAlarm(at: Instant) {
        val millis = at.toEpochMilli()
        if (alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, alarmIntent())
        } else {
            alarmManager.setWindow(AlarmManager.RTC_WAKEUP, millis, WINDOW_MILLIS, alarmIntent())
        }
        repository.savePending(at)
    }

    private suspend fun cancelAlarm() {
        alarmManager.cancel(alarmIntent())
        repository.savePending(null)
    }

    private fun alarmIntent() = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_REMIND),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private companion object {
        const val WINDOW_MILLIS = 10 * 60 * 1000L
    }
}
