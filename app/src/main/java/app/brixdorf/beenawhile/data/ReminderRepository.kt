// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import app.brixdorf.beenawhile.reminders.ChosenTime
import app.brixdorf.beenawhile.reminders.QuietHours
import app.brixdorf.beenawhile.reminders.ReminderSettings
import app.brixdorf.beenawhile.reminders.ReminderStyle
import app.brixdorf.beenawhile.reminders.TimeOfDay
import app.brixdorf.beenawhile.reminders.chosenTimeOrder
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * One week of reminders at random times, for Surprise me or for I choose's time slots: the
 * [week]'s Monday, and the [times], in order.
 */
data class SurprisePlan(val week: LocalDate, val times: List<LocalDateTime>)

/**
 * The reminder settings, and what the scheduler keeps between runs. Dates and times are kept
 * as local ones, so 7:30 PM stays 7:30 PM wherever the phone is.
 */
interface ReminderRepository {
    val settings: Flow<ReminderSettings>

    /** Saves [settings]; a plan made with the old ones is dropped. */
    suspend fun save(settings: ReminderSettings)

    /** True once reminders came at the user's own times, which are kept from then on. */
    val timesChosen: Flow<Boolean>

    /** True once the reminders-off banner's X was tapped. */
    val bannerHidden: Flow<Boolean>

    suspend fun hideBanner()

    /** True once the battery banner's X was tapped. */
    val batteryBannerHidden: Flow<Boolean>

    suspend fun hideBatteryBanner()

    /** True once the app has asked Android for the notification permission. */
    val notificationsAsked: Flow<Boolean>

    suspend fun markNotificationsAsked()

    suspend fun plan(): SurprisePlan?

    suspend fun savePlan(plan: SurprisePlan)

    /** When the alarm that is set goes off, or null with none set. */
    suspend fun pending(): Instant?

    suspend fun savePending(at: Instant?)

    /** When a reminder last showed, or null before any. */
    suspend fun lastShown(): Instant?

    suspend fun saveLastShown(at: Instant)
}

class DataStoreReminderRepository(private val dataStore: DataStore<Preferences>) :
    ReminderRepository {
    private val styleKey = stringPreferencesKey("reminder_style")
    private val timesAWeekKey = intPreferencesKey("reminder_times_a_week")
    private val timesOfDayKey = stringSetPreferencesKey("reminder_times_of_day")

    // Each "MONDAY,FRIDAY|19:30|note", or "MONDAY,FRIDAY|EVENINGS|note" for a time slot; the
    // note may hold anything, so it comes last.
    private val chosenTimesKey = stringSetPreferencesKey("reminder_chosen_times")
    private val timesChosenKey = booleanPreferencesKey("reminder_times_chosen")
    private val quietStartKey = stringPreferencesKey("quiet_start")
    private val quietEndKey = stringPreferencesKey("quiet_end")
    private val planWeekKey = stringPreferencesKey("surprise_plan_week")
    private val planTimesKey = stringSetPreferencesKey("surprise_plan_times")
    private val pendingKey = longPreferencesKey("reminder_pending")
    private val lastShownKey = longPreferencesKey("reminder_last_shown")
    private val bannerHiddenKey = booleanPreferencesKey("reminders_banner_hidden")
    private val batteryBannerHiddenKey = booleanPreferencesKey("battery_banner_hidden")
    private val askedKey = booleanPreferencesKey("notifications_asked")

    override val settings: Flow<ReminderSettings> = dataStore.data.map { saved ->
        val defaults = ReminderSettings()
        ReminderSettings(
            style = saved[styleKey]?.let(ReminderStyle::valueOf) ?: defaults.style,
            timesAWeek = saved[timesAWeekKey] ?: defaults.timesAWeek,
            timesOfDay = saved[timesOfDayKey]?.mapTo(HashSet(), TimeOfDay::valueOf)
                ?: defaults.timesOfDay,
            quietHours = QuietHours(
                saved[quietStartKey]?.let(LocalTime::parse) ?: defaults.quietHours.start,
                saved[quietEndKey]?.let(LocalTime::parse) ?: defaults.quietHours.end
            ),
            chosenTimes = saved[chosenTimesKey]
                ?.map { line ->
                    val (dayNames, time, note) = line.split('|', limit = 3)
                    val days = dayNames.split(',').mapTo(LinkedHashSet(), DayOfWeek::valueOf)
                    val slot = TimeOfDay.entries.find { it.name == time }
                    if (slot != null) {
                        ChosenTime(days, slot, note)
                    } else {
                        ChosenTime(days, LocalTime.parse(time), note)
                    }
                }
                ?.sortedWith(chosenTimeOrder)
                ?: defaults.chosenTimes
        )
    }

    override suspend fun save(settings: ReminderSettings) {
        dataStore.edit { saved ->
            val choose = ReminderStyle.CHOOSE
            // Also when leaving I choose, for installs from before this was saved.
            if (settings.style == choose || saved[styleKey] == choose.name) {
                saved[timesChosenKey] = true
            }
            saved[styleKey] = settings.style.name
            saved[quietStartKey] = settings.quietHours.start.toString()
            saved[quietEndKey] = settings.quietHours.end.toString()
            saved[timesAWeekKey] = settings.timesAWeek
            saved[timesOfDayKey] = settings.timesOfDay.mapTo(HashSet()) { it.name }
            saved[chosenTimesKey] =
                settings.chosenTimes.mapTo(HashSet()) {
                    "${it.days.sorted().joinToString(",")}|${it.slot ?: it.time}|${it.note}"
                }
            saved.remove(planWeekKey)
            saved.remove(planTimesKey)
        }
    }

    override val timesChosen: Flow<Boolean> = dataStore.data.map { it[timesChosenKey] == true }

    override val bannerHidden: Flow<Boolean> = dataStore.data.map { it[bannerHiddenKey] == true }

    override suspend fun hideBanner() {
        dataStore.edit { it[bannerHiddenKey] = true }
    }

    override val batteryBannerHidden: Flow<Boolean> =
        dataStore.data.map { it[batteryBannerHiddenKey] == true }

    override suspend fun hideBatteryBanner() {
        dataStore.edit { it[batteryBannerHiddenKey] = true }
    }

    override val notificationsAsked: Flow<Boolean> = dataStore.data.map { it[askedKey] == true }

    override suspend fun markNotificationsAsked() {
        dataStore.edit { it[askedKey] = true }
    }

    override suspend fun plan(): SurprisePlan? {
        val saved = dataStore.data.first()
        val week = saved[planWeekKey] ?: return null
        return SurprisePlan(
            LocalDate.parse(week),
            saved[planTimesKey].orEmpty().map(LocalDateTime::parse).sorted()
        )
    }

    override suspend fun savePlan(plan: SurprisePlan) {
        dataStore.edit { saved ->
            saved[planWeekKey] = plan.week.toString()
            saved[planTimesKey] = plan.times.mapTo(HashSet()) { it.toString() }
        }
    }

    override suspend fun pending(): Instant? =
        dataStore.data.first()[pendingKey]?.let(Instant::ofEpochMilli)

    override suspend fun savePending(at: Instant?) {
        dataStore.edit { saved ->
            if (at == null) saved.remove(pendingKey) else saved[pendingKey] = at.toEpochMilli()
        }
    }

    override suspend fun lastShown(): Instant? =
        dataStore.data.first()[lastShownKey]?.let(Instant::ofEpochMilli)

    override suspend fun saveLastShown(at: Instant) {
        dataStore.edit { it[lastShownKey] = at.toEpochMilli() }
    }
}
