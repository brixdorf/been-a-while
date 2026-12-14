// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.reminders

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.data.FakeNotificationRepository
import app.brixdorf.beenawhile.data.FakePeopleRepository
import app.brixdorf.beenawhile.data.FakeReminderRepository
import app.brixdorf.beenawhile.data.FakeSetupRepository
import app.brixdorf.beenawhile.data.Person
import app.brixdorf.beenawhile.data.ReachOut
import app.brixdorf.beenawhile.data.ReachOutMethod
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAlarmManager

/** Which notification the daily check shows, if any, and its alarm. */
@RunWith(AndroidJUnit4::class)
class DailyCheckTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val alarms = shadowOf(context.getSystemService(AlarmManager::class.java))
    private val shown = shadowOf(context.getSystemService(NotificationManager::class.java))
    private val zone = ZoneId.of("Asia/Kolkata")

    // A Monday.
    private val monday = LocalDate.of(2026, 12, 14)
    private var now = monday.atTime(9, 0).atZone(zone)
    private val clock = object : Clock() {
        override fun getZone(): ZoneId = this@DailyCheckTest.zone

        override fun withZone(zone: ZoneId): Clock = this

        override fun instant(): Instant = now.toInstant()
    }

    private val repository = FakeNotificationRepository()
    private val reminders = FakeReminderRepository()
    private val setup = FakeSetupRepository(done = true)
    private val people = FakePeopleRepository(
        listOf(Person(1, "Mom", "+44 7700 900001", "key-1", 0, null, instant(100)))
    )
    private val check = DailyCheck(
        context,
        repository,
        reminders,
        people,
        setup,
        ShareAsk(repository, setup, people, clock),
        clock
    )

    private fun instant(daysAgo: Long) = monday.minusDays(daysAgo).atStartOfDay(zone).toInstant()

    private fun update() = runBlocking { check.update() }

    /** The phone's clock reaches [at], having been on and set since before. */
    private fun run(at: ZonedDateTime) {
        now = at.minusHours(1)
        update()
        now = at
        update()
    }

    private fun texts() = shown.allNotifications
        .map { it.extras.getCharSequence(NotificationCompat.EXTRA_TEXT).toString() }

    private fun turnOff(kind: NotificationKind) = Notifications.turnOff(context, kind)

    private val weekly = "Sunday check-in: anyone to add to your people, or let go of?"
    private val gap = "It's been 4 weeks since you talked to Mom."
    private val share = "Know someone who'd like Been a While? Share it in a tap."

    @Before
    fun setUp() {
        shadowOf(context).grantPermissions(POST_NOTIFICATIONS)
        Notifications.createChannels(context, NotificationKind.entries)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        people.reachOuts.value = listOf(ReachOut(1, 1, instant(30), ReachOutMethod.CALL))
    }

    @Test
    fun beforeSetupIsDone_noAlarm() {
        setup.setupDone.value = false
        update()
        assertNull(alarms.peekNextScheduledAlarm())
    }

    @Test
    fun theAlarmIsSetForTheNextCheck() {
        update()
        assertEquals(
            monday.atTime(11, 0).atZone(zone).toInstant().toEpochMilli(),
            alarms.peekNextScheduledAlarm()!!.triggerAtTime
        )
    }

    @Test
    fun sunday_isTheWeeklyCheckIn_andNothingElse() {
        run(monday.minusDays(1).atTime(10, 0).atZone(zone))
        assertEquals(listOf(weekly), texts())
        assertNull(repository.told.last)
    }

    @Test
    fun sunday_withTheCheckInOff_canNudge() {
        turnOff(NotificationKind.WEEKLY)
        run(monday.minusDays(1).atTime(10, 0).atZone(zone))
        assertEquals(listOf(gap), texts())
    }

    @Test
    fun aNudge_comesBeforeTheShareReminder_onceAWeek() {
        run(monday.atTime(11, 0).atZone(zone))
        assertEquals(listOf(gap), texts())
        assertEquals(monday, repository.told.last)

        // The next day there's room for the other one.
        run(monday.plusDays(1).atTime(11, 0).atZone(zone))
        assertEquals(listOf(gap, share), texts().sorted())
        assertEquals(monday.plusDays(1), repository.shareAskedOn)
    }

    @Test
    fun noNudge_onAReminderDay_stillToComeOrShown() {
        repository.shareNever = true
        reminders.pending = monday.atTime(19, 0).atZone(zone).toInstant()
        run(monday.atTime(11, 0).atZone(zone))
        assertEquals(emptyList<String>(), texts())

        reminders.pending = monday.plusDays(3).atTime(19, 0).atZone(zone).toInstant()
        reminders.lastShown = monday.plusDays(1).atTime(9, 30).atZone(zone).toInstant()
        run(monday.plusDays(1).atTime(11, 0).atZone(zone))
        assertEquals(emptyList<String>(), texts())

        run(monday.plusDays(2).atTime(11, 0).atZone(zone))
        assertEquals(listOf(gap), texts())
    }

    @Test
    fun remindersTurnedOff_makeNoReminderDays() {
        turnOff(NotificationKind.REACH_OUT)
        reminders.pending = monday.atTime(19, 0).atZone(zone).toInstant()
        run(monday.atTime(11, 0).atZone(zone))
        assertEquals(listOf(gap), texts())
    }

    @Test
    fun aKindTurnedOff_isNotTold_soItIsntLost() {
        turnOff(NotificationKind.NUDGES)
        repository.shareNever = true
        run(monday.atTime(11, 0).atZone(zone))
        assertEquals(emptyList<String>(), texts())
        assertNull(repository.told.last)
    }

    @Test
    fun missedWhileOff_showsOnlyWithinTwoHours() {
        now = monday.atTime(9, 0).atZone(zone)
        update()
        now = monday.atTime(13, 0).atZone(zone)
        update()
        assertEquals(emptyList<String>(), texts())

        // Off from before Tuesday's to just after Wednesday's.
        now = monday.plusDays(2).atTime(12, 30).atZone(zone)
        update()
        assertEquals(listOf(gap), texts())
        update()
        assertEquals(1, texts().size)
    }
}
