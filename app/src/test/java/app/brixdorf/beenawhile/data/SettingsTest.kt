// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import app.brixdorf.beenawhile.reminders.ChosenTime
import app.brixdorf.beenawhile.reminders.NudgesTold
import app.brixdorf.beenawhile.reminders.QuietHours
import app.brixdorf.beenawhile.reminders.ReminderSettings
import app.brixdorf.beenawhile.reminders.ReminderStyle
import app.brixdorf.beenawhile.reminders.TimeOfDay
import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Every setting is still there after the app starts again. */
class SettingsTest {
    @get:Rule
    val folder = TemporaryFolder()

    /** A store on the same file each time, as the app would have after starting again. */
    private fun <R, T> withStore(make: (DataStore<Preferences>) -> R, block: suspend (R) -> T): T {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val dataStore = PreferenceDataStoreFactory.create(scope = scope) {
            File(folder.root, "settings.preferences_pb")
        }
        return try {
            runBlocking { block(make(dataStore)) }
        } finally {
            scope.cancel()
        }
    }

    private fun <T> withSetup(block: suspend (SetupRepository) -> T) =
        withStore(::SetupRepository, block)

    private fun <T> withNote(block: suspend (NoteRepository) -> T) =
        withStore(::NoteRepository, block)

    private fun <T> withMilestone(block: suspend (MilestoneRepository) -> T) =
        withStore(::MilestoneRepository, block)

    private fun <T> withNotification(block: suspend (NotificationRepository) -> T) =
        withStore(::NotificationRepository, block)

    private fun <T> withReminder(block: suspend (ReminderRepository) -> T) =
        withStore(::ReminderRepository, block)

    private val setupEnd = Instant.parse("2026-06-14T13:00:00Z")

    @Test
    fun setup_isNotDoneAtFirst() {
        assertEquals(false, withSetup { it.setupDone.first() })
    }

    @Test
    fun setupDone_isRemembered_afterTheAppStartsAgain() {
        withSetup { it.markSetupDone(setupEnd) }

        assertEquals(true, withSetup { it.setupDone.first() })
    }

    @Test
    fun theStart_isWhenSetupEnded_afterTheAppStartsAgain() {
        withSetup { it.markSetupDone(setupEnd) }

        assertEquals(setupEnd, withSetup { it.startedAt.first() })
    }

    @Test
    fun theStart_isNotSaved_forInstallsFromBeforeIt() {
        assertEquals(null, withSetup { it.startedAt.first() })
    }

    @Test
    fun aSavedStart_staysWhenSetupEnds() {
        val sampleStart = Instant.parse("2026-04-01T00:00:00Z")

        withSetup {
            it.markStarted(sampleStart)
            it.markSetupDone(setupEnd)
            it.markStarted(setupEnd)
        }

        assertEquals(sampleStart, withSetup { it.startedAt.first() })
    }

    @Test
    fun aNewReachOut_choosesGivenTheLastKind() {
        val lastKinds = mutableListOf<String?>()

        withNote { notes ->
            assertEquals(
                "WEEK",
                notes.kindFor(1) {
                    lastKinds += it
                    "WEEK"
                }
            )
            assertEquals(
                "GAP",
                notes.kindFor(2) {
                    lastKinds += it
                    "GAP"
                }
            )
        }

        assertEquals(listOf(null, "WEEK"), lastKinds)
    }

    @Test
    fun theSameReachOut_keepsItsKind_afterTheAppStartsAgain() {
        withNote { it.kindFor(1) { "WEEK" } }

        val kind = withNote { it.kindFor(1) { error("chosen already") } }

        assertEquals("WEEK", kind)
    }

    @Test
    fun noMilestone_isShownAtFirst() {
        assertEquals(0, withMilestone { it.lastShown() })
        assertEquals(null, withMilestone { it.shownFor.first() })
    }

    @Test
    fun theLastMilestoneShown_isRemembered_afterTheAppStartsAgain() {
        withMilestone { it.markShown(50, reachOutId = 7) }

        assertEquals(50, withMilestone { it.lastShown() })
        assertEquals(7L, withMilestone { it.shownFor.first() })
    }

    @Test
    fun nothingSaved_nothingTold() {
        assertEquals(NudgesTold(), withNotification { it.nudgesTold() })
        assertNull(withNotification { it.pending() })
        assertNull(withNotification { it.shareAskedOn() })
        assertEquals(false, withNotification { it.shareNever() })
    }

    @Test
    fun everything_isRemembered_afterTheAppStartsAgain() {
        val day = LocalDate.of(2026, 12, 14)
        val told = NudgesTold(day, 50, YearMonth.of(2026, 12), mapOf(3L to day, 12L to day))
        val pending = Instant.parse("2026-12-15T05:30:00Z")
        withNotification {
            it.saveNudgesTold(told)
            it.savePending(pending)
            it.saveShareAskedOn(day)
            it.saveShareNever(true)
        }

        assertEquals(told, withNotification { it.nudgesTold() })
        assertEquals(pending, withNotification { it.pending() })
        assertEquals(day, withNotification { it.shareAskedOn() })
        assertTrue(withNotification { it.shareNever() })
    }

    @Test
    fun nothingSaved_givesTheDefaults() {
        assertEquals(ReminderSettings(), withReminder { it.settings.first() })
    }

    @Test
    fun settings_areRemembered_afterTheAppStartsAgain() {
        val settings = ReminderSettings(
            style = ReminderStyle.CHOOSE,
            timesAWeek = 5,
            timesOfDay = setOf(TimeOfDay.MORNINGS, TimeOfDay.AFTERNOON),
            quietHours = QuietHours(LocalTime.of(21, 15), LocalTime.of(6, 45)),
            chosenTimes = listOf(
                ChosenTime(setOf(DayOfWeek.MONDAY), LocalTime.of(7, 5), "Before work | early"),
                ChosenTime(setOf(DayOfWeek.MONDAY), LocalTime.of(18, 0)),
                ChosenTime(DayOfWeek.entries.toSet(), TimeOfDay.EVENINGS, "After dinner"),
                ChosenTime(setOf(DayOfWeek.MONDAY), LocalTime.of(21, 0)),
                ChosenTime(
                    setOf(DayOfWeek.SATURDAY, DayOfWeek.TUESDAY),
                    LocalTime.of(10, 30),
                    "Café, ☕"
                )
            )
        )

        withReminder { it.save(settings) }

        assertEquals(settings, withReminder { it.settings.first() })
    }

    @Test
    fun timesChosen_staysTrueOnceIChooseWasUsed() {
        withReminder { it.save(ReminderSettings()) }
        assertEquals(false, withReminder { it.timesChosen.first() })

        withReminder { it.save(ReminderSettings(style = ReminderStyle.CHOOSE)) }
        withReminder { it.save(ReminderSettings()) }

        assertEquals(true, withReminder { it.timesChosen.first() })
    }

    @Test
    fun newSettings_dropTheSurprisePlan_butKeepTheAlarm() {
        val plan =
            SurprisePlan(LocalDate.of(2026, 12, 7), listOf(LocalDateTime.of(2026, 12, 9, 19, 5)))
        val alarm = Instant.parse("2026-12-09T13:35:00Z")
        withReminder {
            it.savePlan(plan)
            it.savePending(alarm)
        }
        assertEquals(plan, withReminder { it.plan() })

        withReminder { it.save(ReminderSettings(timesAWeek = 4)) }

        assertNull(withReminder { it.plan() })
        assertEquals(alarm, withReminder { it.pending() })
    }

    @Test
    fun eachBannerStaysHidden_onItsOwn() {
        withReminder { it.hideBatteryBanner() }

        assertEquals(true, withReminder { it.batteryBannerHidden.first() })
        assertEquals(false, withReminder { it.bannerHidden.first() })
    }

    @Test
    fun theBannerStaysHidden_andTheAskIsRemembered() {
        assertEquals(false, withReminder { it.bannerHidden.first() })
        assertEquals(false, withReminder { it.notificationsAsked.first() })

        withReminder {
            it.hideBanner()
            it.markNotificationsAsked()
        }

        assertEquals(true, withReminder { it.bannerHidden.first() })
        assertEquals(true, withReminder { it.notificationsAsked.first() })
    }
}
