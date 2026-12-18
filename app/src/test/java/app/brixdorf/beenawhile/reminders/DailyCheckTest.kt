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
import app.brixdorf.beenawhile.data.MemorySettings
import app.brixdorf.beenawhile.data.NotificationRepository
import app.brixdorf.beenawhile.data.Person
import app.brixdorf.beenawhile.data.ReachOut
import app.brixdorf.beenawhile.data.ReachOutMethod
import app.brixdorf.beenawhile.data.ReminderRepository
import app.brixdorf.beenawhile.data.SetupRepository
import app.brixdorf.beenawhile.data.setReachOuts
import app.brixdorf.beenawhile.data.testPeople
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    private val settings = MemorySettings()
    private val repository = NotificationRepository(settings)
    private val reminders = ReminderRepository(settings)
    private val setup = SetupRepository(settings).also {
        runBlocking { it.markSetupDone(instant(100)) }
    }
    private val people = testPeople(
        listOf(Person(1, "Mom", "+44 7700 900001", "key-1", 0, null, instant(100)))
    )
    private fun dailyCheck(setup: SetupRepository) = DailyCheck(
        context,
        repository,
        reminders,
        people,
        setup,
        ShareAsk(repository, setup, people, clock),
        clock
    )

    private val check = dailyCheck(setup)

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
        people.setReachOuts(listOf(ReachOut(1, 1, instant(30), ReachOutMethod.CALL)))
    }

    @Test
    fun beforeSetupIsDone_noAlarm() {
        runBlocking { dailyCheck(SetupRepository(MemorySettings())).update() }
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
        assertNull(runBlocking { repository.nudgesTold() }.last)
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
        assertEquals(monday, runBlocking { repository.nudgesTold() }.last)

        // The next day there's room for the other one.
        run(monday.plusDays(1).atTime(11, 0).atZone(zone))
        assertEquals(listOf(gap, share), texts().sorted())
        assertEquals(monday.plusDays(1), runBlocking { repository.shareAskedOn() })
    }

    @Test
    fun noNudge_onAReminderDay_stillToComeOrShown() {
        runBlocking { repository.saveShareNever(true) }
        runBlocking { reminders.savePending(monday.atTime(19, 0).atZone(zone).toInstant()) }
        run(monday.atTime(11, 0).atZone(zone))
        assertEquals(emptyList<String>(), texts())

        runBlocking {
            reminders.savePending(monday.plusDays(3).atTime(19, 0).atZone(zone).toInstant())
        }
        runBlocking {
            reminders.saveLastShown(monday.plusDays(1).atTime(9, 30).atZone(zone).toInstant())
        }
        run(monday.plusDays(1).atTime(11, 0).atZone(zone))
        assertEquals(emptyList<String>(), texts())

        run(monday.plusDays(2).atTime(11, 0).atZone(zone))
        assertEquals(listOf(gap), texts())
    }

    @Test
    fun remindersTurnedOff_makeNoReminderDays() {
        turnOff(NotificationKind.REACH_OUT)
        runBlocking { reminders.savePending(monday.atTime(19, 0).atZone(zone).toInstant()) }
        run(monday.atTime(11, 0).atZone(zone))
        assertEquals(listOf(gap), texts())
    }

    @Test
    fun aKindTurnedOff_isNotTold_soItIsntLost() {
        turnOff(NotificationKind.NUDGES)
        runBlocking { repository.saveShareNever(true) }
        run(monday.atTime(11, 0).atZone(zone))
        assertEquals(emptyList<String>(), texts())
        assertNull(runBlocking { repository.nudgesTold() }.last)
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

class DailyCheckTimesTest {
    private val zone = ZoneId.of("Asia/Kolkata")

    // A Monday.
    private val today = LocalDate.of(2026, 12, 14)

    @Test
    fun share_neverInTheFirstWeek_thenEvery30Days() {
        assertFalse(shareDue(null, null, today))
        assertFalse(shareDue(today.minusDays(6), null, today))
        assertTrue(shareDue(today.minusDays(7), null, today))
        assertFalse(shareDue(today.minusDays(90), today.minusDays(29), today))
        assertTrue(shareDue(today.minusDays(90), today.minusDays(30), today))
    }

    @Test
    fun dailyCheck_isAt11_orAt10OnSundays_orWhenQuietHoursEnd() {
        val night = QuietHours()
        assertEquals(LocalTime.of(11, 0), dailyCheck(today, night))
        assertEquals(LocalTime.of(10, 0), dailyCheck(today.minusDays(1), night))
        val late = QuietHours(LocalTime.of(23, 0), LocalTime.of(10, 30))
        assertEquals(LocalTime.of(11, 0), dailyCheck(today, late))
        assertEquals(LocalTime.of(10, 30), dailyCheck(today.minusDays(1), late))
        // Quiet nearly all day: the one hour left.
        val most = QuietHours(LocalTime.of(10, 0), LocalTime.of(9, 0))
        assertEquals(LocalTime.of(9, 0), dailyCheck(today, most))
    }

    @Test
    fun nextAndLatestDailyCheck_areEitherSideOfNow() {
        val quiet = QuietHours()
        val at11 = today.atTime(11, 0).atZone(zone)
        assertEquals(today.plusDays(1).atTime(11, 0).atZone(zone), nextDailyCheck(at11, quiet))
        assertEquals(at11, latestDailyCheck(at11, quiet))
        val before = at11.minusMinutes(1)
        assertEquals(at11, nextDailyCheck(before, quiet))
        assertEquals(today.minusDays(1).atTime(10, 0).atZone(zone), latestDailyCheck(before, quiet))
    }
}
