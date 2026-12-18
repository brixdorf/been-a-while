// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.reminders

import android.content.Context
import app.brixdorf.beenawhile.data.NotificationRepository
import app.brixdorf.beenawhile.data.PeopleRepository
import app.brixdorf.beenawhile.data.ReminderRepository
import app.brixdorf.beenawhile.data.SetupRepository
import app.brixdorf.beenawhile.data.nudgeFor
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Every notification but the reach-out reminders: once a day it shows the weekly check-in on
 * Sundays, and otherwise a nudge or the share reminder when one is due, at most one of them.
 */
class DailyCheck(
    private val context: Context,
    private val repository: NotificationRepository,
    private val reminderRepository: ReminderRepository,
    private val peopleRepository: PeopleRepository,
    private val setupRepository: SetupRepository,
    private val shareAsk: ShareAsk,
    private val clock: Clock
) {
    private val mutex = Mutex()
    private val alarm = AppAlarm(context, ReminderReceiver.ACTION_DAILY_CHECK)

    /**
     * Runs the check if its alarm went off, or was missed under two hours ago, and sets the
     * next one. Nothing before setup is done. Run after the reminders' own update, so a
     * reminder that just showed counts for today.
     */
    suspend fun update() = mutex.withLock {
        val pending = repository.pending()
        if (!setupRepository.setupDone.first()) {
            if (pending != null) {
                alarm.cancel()
                repository.savePending(null)
            }
            return@withLock
        }
        val quiet = reminderRepository.settings.first().quietHours
        val now = ZonedDateTime.now(clock)
        // Saved first: if showing fails, it isn't tried again and again.
        val next = nextDailyCheck(now, quiet).toInstant()
        alarm.set(next)
        repository.savePending(next)
        if (pending != null && !pending.isAfter(now.toInstant())) {
            val latest = maxOf(pending, latestDailyCheck(now, quiet).toInstant())
            if (showMissedReminder(latest, now, quiet)) show(now.toLocalDate())
        }
    }

    private suspend fun show(today: LocalDate) {
        if (today.dayOfWeek == DayOfWeek.SUNDAY && on(NotificationKind.WEEKLY)) {
            Notifications.showWeekly(context)
            return
        }
        if (on(NotificationKind.NUDGES) && !isReminderDay(today)) {
            val told = repository.nudgesTold()
            val nudge = nudgeFor(
                peopleRepository.observePeople().first(),
                peopleRepository.observeReachOuts().first(),
                told,
                today,
                clock.zone
            )
            if (nudge != null) {
                Notifications.showNudge(context, nudge)
                repository.saveNudgesTold(told.plus(nudge, today))
                return
            }
        }
        if (on(NotificationKind.SHARE) && shareAsk.due()) {
            Notifications.showShare(context)
            shareAsk.asked()
        }
    }

    /** Whether a reach-out reminder showed [today], or will. */
    private suspend fun isReminderDay(today: LocalDate): Boolean = on(NotificationKind.REACH_OUT) &&
        listOfNotNull(reminderRepository.lastShown(), reminderRepository.pending())
            .any { it.atZone(clock.zone).toLocalDate() == today }

    private fun on(kind: NotificationKind) = Notifications.on(context, kind)
}

/**
 * The one moment each day for everything but reach-out reminders: Sundays at 10 AM, when the
 * weekly check-in comes, and 11 AM on other days. In quiet hours, it waits for their end.
 */
fun dailyCheck(day: LocalDate, quiet: QuietHours): LocalTime {
    val time = if (day.dayOfWeek == DayOfWeek.SUNDAY) LocalTime.of(10, 0) else LocalTime.of(11, 0)
    return if (time in quiet) quiet.end else time
}

/** The first daily check after [after]. */
fun nextDailyCheck(after: ZonedDateTime, quiet: QuietHours): ZonedDateTime =
    generateSequence(after.toLocalDate()) { it.plusDays(1) }
        .map { it.atTime(dailyCheck(it, quiet)).atZone(after.zone) }
        .first { it > after }

/** The last daily check at or before [at]. */
fun latestDailyCheck(at: ZonedDateTime, quiet: QuietHours): ZonedDateTime =
    generateSequence(at.toLocalDate()) { it.minusDays(1) }
        .map { it.atTime(dailyCheck(it, quiet)).atZone(at.zone) }
        .first { it <= at }
