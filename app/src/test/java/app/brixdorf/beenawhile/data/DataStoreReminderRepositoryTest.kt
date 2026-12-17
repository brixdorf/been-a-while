// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import app.brixdorf.beenawhile.reminders.ChosenTime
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreReminderRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file get() = File(folder.root, "settings.preferences_pb")

    /** A repository on [file], as the app would have after starting again. */
    private fun <T> withRepository(block: suspend (ReminderRepository) -> T): T {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val dataStore = PreferenceDataStoreFactory.create(scope = scope) { file }
        return try {
            runBlocking { block(DataStoreReminderRepository(dataStore)) }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun nothingSaved_givesTheDefaults() {
        assertEquals(ReminderSettings(), withRepository { it.settings.first() })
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

        withRepository { it.save(settings) }

        assertEquals(settings, withRepository { it.settings.first() })
    }

    @Test
    fun timesChosen_staysTrueOnceIChooseWasUsed() {
        withRepository { it.save(ReminderSettings()) }
        assertEquals(false, withRepository { it.timesChosen.first() })

        withRepository { it.save(ReminderSettings(style = ReminderStyle.CHOOSE)) }
        withRepository { it.save(ReminderSettings()) }

        assertEquals(true, withRepository { it.timesChosen.first() })
    }

    @Test
    fun newSettings_dropTheSurprisePlan_butKeepTheAlarm() {
        val plan =
            SurprisePlan(LocalDate.of(2026, 12, 7), listOf(LocalDateTime.of(2026, 12, 9, 19, 5)))
        val alarm = Instant.parse("2026-12-09T13:35:00Z")
        withRepository {
            it.savePlan(plan)
            it.savePending(alarm)
        }
        assertEquals(plan, withRepository { it.plan() })

        withRepository { it.save(ReminderSettings(timesAWeek = 4)) }

        assertNull(withRepository { it.plan() })
        assertEquals(alarm, withRepository { it.pending() })
    }

    @Test
    fun eachBannerStaysHidden_onItsOwn() {
        withRepository { it.hideBatteryBanner() }

        assertEquals(true, withRepository { it.batteryBannerHidden.first() })
        assertEquals(false, withRepository { it.bannerHidden.first() })
    }

    @Test
    fun theBannerStaysHidden_andTheAskIsRemembered() {
        assertEquals(false, withRepository { it.bannerHidden.first() })
        assertEquals(false, withRepository { it.notificationsAsked.first() })

        withRepository {
            it.hideBanner()
            it.markNotificationsAsked()
        }

        assertEquals(true, withRepository { it.bannerHidden.first() })
        assertEquals(true, withRepository { it.notificationsAsked.first() })
    }
}
