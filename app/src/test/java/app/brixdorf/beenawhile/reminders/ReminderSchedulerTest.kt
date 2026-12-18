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
import app.brixdorf.beenawhile.data.ReminderRepository
import app.brixdorf.beenawhile.data.SetupRepository
import app.brixdorf.beenawhile.data.now
import java.time.Clock
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAlarmManager

/** The alarm and the notification, with Android's own stood in for by Robolectric. */
@RunWith(AndroidJUnit4::class)
class ReminderSchedulerTest {
    private class TestClock(var now: ZonedDateTime) : Clock() {
        override fun getZone(): ZoneId = now.zone

        override fun withZone(zone: ZoneId): Clock = TestClock(now.withZoneSameInstant(zone))

        override fun instant(): Instant = now.toInstant()
    }

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val alarms = shadowOf(context.getSystemService(AlarmManager::class.java))
    private val notifications = shadowOf(context.getSystemService(NotificationManager::class.java))
    private val london = ZoneId.of("Europe/London")

    // Thursday 10 December 2026.
    private val thursday = LocalDate.of(2026, 12, 10)
    private val clock = TestClock(thursday.atTime(10, 0).atZone(london))
    private val settings = MemorySettings()
    private val repository = ReminderRepository(settings)
    private val setup =
        SetupRepository(settings).also { runBlocking { it.markSetupDone(clock.instant()) } }
    private val scheduler = ReminderScheduler(context, repository, setup, clock, Random(3))

    private val dinner = ChosenTime(setOf(THURSDAY), LocalTime.of(20, 0), "After dinner")

    @Before
    fun allowNotifications() {
        shadowOf(context).grantPermissions(POST_NOTIFICATIONS)
        Notifications.createChannels(context, NotificationKind.entries)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    private fun chooseTimes(vararg times: ChosenTime) {
        runBlocking {
            repository.save(
                ReminderSettings(style = ReminderStyle.CHOOSE, chosenTimes = times.toList())
            )
        }
    }

    private fun update() = runBlocking { scheduler.update() }

    private val alarm get() = alarms.peekNextScheduledAlarm()

    private fun alarmAt() = Instant.ofEpochMilli(alarm!!.triggerAtTime).atZone(clock.now.zone)

    private fun shown() = notifications.allNotifications

    /** The phone's clock reaches the alarm, and it goes off. */
    private fun goOff() {
        clock.now = alarmAt()
        update()
    }

    @Test
    fun beforeSetupIsDone_noAlarm() {
        val notSetUp = SetupRepository(MemorySettings())

        runBlocking { ReminderScheduler(context, repository, notSetUp, clock).update() }

        assertNull(alarm)
    }

    @Test
    fun iChoose_alarmIsSetExactly_forTheNextTime_whenAndroidAllows() {
        chooseTimes(dinner)

        update()

        assertEquals(thursday.atTime(20, 0).atZone(london), alarmAt())
        assertEquals(ShadowAlarmManager.WINDOW_EXACT, alarm!!.windowLengthMs)
        assertTrue(alarm!!.isAllowWhileIdle)
    }

    @Test
    fun oneReminderOnSeveralDays_comesOnEach_andOnceWhenTwoOverlap() {
        chooseTimes(dinner.copy(days = setOf(THURSDAY, TUESDAY)), dinner)
        update()

        val days = (1..3).map { alarmAt().toLocalDate().also { goOff() } }

        assertEquals(listOf(0L, 5L, 7L).map { thursday.plusDays(it) }, days)
    }

    @Test
    fun withoutExactAlarms_itComesWithinTenMinutes() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        chooseTimes(dinner)

        update()

        assertEquals(thursday.atTime(20, 0).atZone(london), alarmAt())
        assertEquals(10 * 60 * 1000L, alarm!!.windowLengthMs)
    }

    @Test
    fun whenTheAlarmGoesOff_theReminderShows_withoutItsNote_andTheNextIsSet() {
        chooseTimes(dinner)
        update()
        assertEquals(0, shown().size)

        goOff()

        assertEquals(clock.instant(), runBlocking { repository.lastShown() })
        val reminder = shown().single()
        // Android shows the app's name already, so the reminder has no title of its own.
        assertNull(reminder.extras.getCharSequence(NotificationCompat.EXTRA_TITLE))
        assertEquals(0xFF2B5BD7.toInt(), reminder.color)
        assertEquals(
            "Someone's waiting to hear from you. Tap to see who.",
            reminder.extras.getString(NotificationCompat.EXTRA_TEXT)
        )
        // Notes stay in the app: every reminder reads the same.
        assertNull(reminder.extras.getCharSequence(NotificationCompat.EXTRA_SUB_TEXT))
        assertEquals(thursday.plusWeeks(1).atTime(20, 0).atZone(london), alarmAt())
    }

    @Test
    fun theAppStartingAgain_doesntShowItTwice() {
        chooseTimes(dinner)
        update()
        goOff()

        update()

        assertEquals(1, shown().size)
    }

    @Test
    fun missedWhileOff_underTwoHoursAgo_showsOnce() {
        chooseTimes(dinner)
        update()

        clock.now = thursday.atTime(21, 30).atZone(london)
        update()

        assertEquals(1, shown().size)
    }

    @Test
    fun missedWhileOff_twoHoursAgoOrMore_isSkipped() {
        chooseTimes(ChosenTime(setOf(THURSDAY), LocalTime.of(18, 0)))
        update()

        clock.now = thursday.atTime(20, 0).atZone(london)
        update()

        assertEquals(0, shown().size)
        assertEquals(thursday.plusWeeks(1).atTime(18, 0).atZone(london), alarmAt())
    }

    @Test
    fun missedWhileOff_inQuietHours_isSkipped() {
        chooseTimes(dinner)
        update()

        clock.now = thursday.atTime(22, 5).atZone(london)
        update()

        assertEquals(0, shown().size)
    }

    @Test
    fun missedSeveral_onlyTheLatestCounts() {
        // Off from Tuesday afternoon to Thursday 9 PM: Tuesday's is long gone, Thursday's isn't.
        chooseTimes(
            ChosenTime(setOf(TUESDAY), LocalTime.of(19, 30)),
            ChosenTime(setOf(THURSDAY), LocalTime.of(20, 0))
        )
        clock.now = thursday.minusDays(2).atTime(15, 0).atZone(london)
        update()

        clock.now = thursday.atTime(21, 0).atZone(london)
        update()

        assertEquals(1, shown().size)
    }

    @Test
    fun aTimeZoneChange_keepsTheClockTime() {
        chooseTimes(ChosenTime(setOf(TUESDAY), LocalTime.of(19, 30)))
        val kolkata = ZoneId.of("Asia/Kolkata")
        clock.now = thursday.plusDays(5).atTime(12, 0).atZone(kolkata)
        update()
        assertEquals(thursday.plusDays(5).atTime(19, 30).atZone(kolkata), alarmAt())

        val newYork = ZoneId.of("America/New_York")
        clock.now = clock.now.withZoneSameInstant(newYork)
        update()

        assertEquals(thursday.plusDays(5).atTime(19, 30).atZone(newYork), alarmAt())
        assertEquals(0, shown().size)
    }

    @Test
    fun aSlot_keepsItsTime_comesOnceAWeek_besideExactTimes() {
        chooseTimes(dinner, ChosenTime(setOf(THURSDAY), TimeOfDay.AFTERNOON))
        fun assertInAfternoon(day: LocalDate) {
            assertTrue(alarmAt().toLocalDateTime() >= day.atTime(12, 0))
            assertTrue(alarmAt().toLocalDateTime() < day.atTime(16, 0))
        }

        update()
        val first = alarmAt()
        assertInAfternoon(thursday)
        // The app starting again doesn't move it.
        update()
        assertEquals(first, alarmAt())

        goOff()
        assertEquals(1, shown().size)
        assertEquals(thursday.atTime(20, 0).atZone(london), alarmAt())
        goOff()
        assertInAfternoon(thursday.plusWeeks(1))
    }

    @Test
    fun aSlot_afterItCame_doesntComeAgainWhenSettingsAreSaved() {
        chooseTimes(ChosenTime(setOf(THURSDAY), TimeOfDay.AFTERNOON))
        update()
        goOff()

        runBlocking { repository.save(repository.settings.now().copy(timesAWeek = 4)) }
        update()

        assertEquals(thursday.plusWeeks(1), alarmAt().toLocalDate())
    }

    @Test
    fun aSlotMissedWhileOff_showsWhenUnderTwoHoursAgo() {
        chooseTimes(ChosenTime(setOf(THURSDAY), TimeOfDay.AFTERNOON))
        update()

        clock.now = alarmAt().plusMinutes(90)
        update()

        assertEquals(1, shown().size)
    }

    @Test
    fun surpriseMe_setUpOnThursday_remindsOnTheDaysLeft_thenPlansNextWeek() {
        runBlocking { repository.save(ReminderSettings(timesAWeek = 7)) }

        update()
        val days = (1..4).map {
            alarmAt().toLocalDate().also { goOff() }
        }

        assertEquals((0L..3L).map { thursday.plusDays(it) }, days)
        assertEquals(1, shown().size)
        val nextMonday = thursday.plusDays(4)
        val plan = runBlocking { repository.plan() }
        assertEquals(nextMonday, plan!!.week)
        assertEquals(7, plan!!.times.size)
        assertEquals(nextMonday, alarmAt().toLocalDate())
    }

    @Test
    fun surpriseMe_changedAfterTodaysReminderCame_leavesTodayOut() {
        val mornings = ReminderSettings(timesAWeek = 7, timesOfDay = setOf(TimeOfDay.MORNINGS))
        runBlocking { repository.save(mornings) }
        update()
        goOff()
        assertEquals(thursday, clock.now.toLocalDate())

        // This evening still has time, but today's reminder has come.
        runBlocking { repository.save(mornings.copy(timesOfDay = setOf(TimeOfDay.EVENINGS))) }
        update()

        assertEquals(thursday.plusDays(1), alarmAt().toLocalDate())
    }

    @Test
    fun remindSoon_setsTheAlarmTenSecondsAway_andItShowsTheUsualWay() {
        chooseTimes(dinner)
        update()

        runBlocking { scheduler.remindSoon() }
        assertEquals(clock.now.plusSeconds(10), alarmAt())
        goOff()

        assertEquals(1, shown().size)
        assertEquals(thursday.atTime(20, 0).atZone(london), alarmAt())
    }
}
