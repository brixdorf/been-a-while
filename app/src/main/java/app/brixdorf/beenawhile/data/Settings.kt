// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import android.app.UiModeManager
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
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Whether first-time setup has been finished, so it shows only once, and when. */
class SetupRepository(private val dataStore: DataStore<Preferences>) {
    private val key = booleanPreferencesKey("setup_done")
    private val startedKey = longPreferencesKey("started_at")

    val setupDone: Flow<Boolean> = dataStore.data.map { it[key] == true }

    /**
     * When the user started: setup's end, where stats count "since you started" from. Null for
     * installs that finished setup before this was saved.
     */
    val startedAt: Flow<Instant?> =
        dataStore.data.map { settings -> settings[startedKey]?.let(Instant::ofEpochMilli) }

    /** Marks setup done [at] that moment, which becomes the start unless one is saved. */
    suspend fun markSetupDone(at: Instant) {
        dataStore.edit {
            it[key] = true
            if (it[startedKey] == null) it[startedKey] = at.toEpochMilli()
        }
    }

    /** Saves [at] as the start, unless one is saved already. */
    suspend fun markStarted(at: Instant) {
        dataStore.edit { if (it[startedKey] == null) it[startedKey] = at.toEpochMilli() }
    }

    /** A restored backup's start, milliseconds since 1970, in place of this phone's. */
    suspend fun replaceStarted(at: Long?) {
        dataStore.edit { if (at == null) it.remove(startedKey) else it[startedKey] = at }
    }
}

/**
 * Remembers the kind of the last note shown after a reach-out, so the next one is a different
 * kind, and the same note shows again for the same reach-out (after the app restarts, say).
 */
class NoteRepository(private val dataStore: DataStore<Preferences>) {
    private val reachOutKey = longPreferencesKey("last_note_reach_out")
    private val kindKey = stringPreferencesKey("last_note_kind")

    /**
     * The kind of note for the reach-out [reachOutId]: the one kept for it, or, for a new
     * reach-out, the one [choose] picks given the last kind shown (null before any), then kept.
     */
    suspend fun kindFor(reachOutId: Long, choose: (lastKind: NoteKind?) -> NoteKind): NoteKind {
        val kept = dataStore.edit { settings ->
            if (settings[reachOutKey] != reachOutId) {
                settings[kindKey] = choose(settings[kindKey]?.let(NoteKind::valueOf)).name
                settings[reachOutKey] = reachOutId
            }
        }
        return NoteKind.valueOf(checkNotNull(kept[kindKey]))
    }
}

/** The last milestone shown (spec screen 41), so each shows once, and the reach-out it was for. */
class MilestoneRepository(private val dataStore: DataStore<Preferences>) {
    private val shownKey = intPreferencesKey("milestone_shown")
    private val reachOutKey = longPreferencesKey("milestone_reach_out")

    /** The highest milestone shown, 0 before any. */
    suspend fun lastShown(): Int = dataStore.data.first()[shownKey] ?: 0

    /** The reach-out that reached the last milestone shown: its note stays hidden. */
    val shownFor: Flow<Long?> = dataStore.data.map { it[reachOutKey] }

    suspend fun markShown(milestone: Int, reachOutId: Long) {
        dataStore.edit {
            it[shownKey] = milestone
            it[reachOutKey] = reachOutId
        }
    }
}

/** What the notifications other than reach-out reminders keep between runs. */
class NotificationRepository(private val dataStore: DataStore<Preferences>) {
    private val pendingKey = longPreferencesKey("daily_check_pending")
    private val lastKey = stringPreferencesKey("nudge_last")
    private val milestoneKey = intPreferencesKey("nudge_milestone")
    private val monthKey = stringPreferencesKey("nudge_month")

    // Each "3|2026-12-14": a person's id and the day.
    private val gapsKey = stringSetPreferencesKey("nudge_gaps")
    private val shareAskedKey = stringPreferencesKey("share_asked_on")
    private val shareNeverKey = booleanPreferencesKey("share_never")

    private suspend fun saved() = dataStore.data.first()

    /** When the daily check's alarm goes off, or null with none set. */
    suspend fun pending(): Instant? = saved()[pendingKey]?.let(Instant::ofEpochMilli)

    suspend fun savePending(at: Instant?) {
        dataStore.edit { saved ->
            if (at == null) saved.remove(pendingKey) else saved[pendingKey] = at.toEpochMilli()
        }
    }

    suspend fun nudgesTold(): NudgesTold {
        val saved = saved()
        return NudgesTold(
            last = saved[lastKey]?.let(LocalDate::parse),
            milestone = saved[milestoneKey] ?: 0,
            month = saved[monthKey]?.let(YearMonth::parse),
            gaps = saved[gapsKey].orEmpty().associate { line ->
                val (id, day) = line.split('|')
                id.toLong() to LocalDate.parse(day)
            }
        )
    }

    suspend fun saveNudgesTold(told: NudgesTold) {
        dataStore.edit { saved ->
            told.last?.let { saved[lastKey] = it.toString() }
            saved[milestoneKey] = told.milestone
            told.month?.let { saved[monthKey] = it.toString() }
            saved[gapsKey] = told.gaps.mapTo(HashSet()) { (id, day) -> "$id|$day" }
        }
    }

    /** The day the app last asked to be shared, or was. */
    suspend fun shareAskedOn(): LocalDate? = saved()[shareAskedKey]?.let(LocalDate::parse)

    suspend fun saveShareAskedOn(day: LocalDate) {
        dataStore.edit { it[shareAskedKey] = day.toString() }
    }

    /** True after "Never ask again", until share reminders are turned on in Settings. */
    suspend fun shareNever(): Boolean = saved()[shareNeverKey] == true

    suspend fun saveShareNever(never: Boolean) {
        dataStore.edit { it[shareNeverKey] = never }
    }
}

/**
 * One week of reminders at random times, for Surprise me or for I choose's time slots: the
 * [week]'s Monday, and the [times], in order.
 */
data class SurprisePlan(val week: LocalDate, val times: List<LocalDateTime>)

/**
 * The reminder settings, and what the scheduler keeps between runs. Dates and times are kept
 * as local ones, so 7:30 PM stays 7:30 PM wherever the phone is.
 */
class ReminderRepository(private val dataStore: DataStore<Preferences>) {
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

    val settings: Flow<ReminderSettings> = dataStore.data.map { saved ->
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

    /** Saves [settings]; a plan made with the old ones is dropped. */
    suspend fun save(settings: ReminderSettings) {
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

    /** True once reminders came at the user's own times, which are kept from then on. */
    val timesChosen: Flow<Boolean> = dataStore.data.map { it[timesChosenKey] == true }

    /** True once the reminders-off banner's X was tapped. */
    val bannerHidden: Flow<Boolean> = dataStore.data.map { it[bannerHiddenKey] == true }

    suspend fun hideBanner() {
        dataStore.edit { it[bannerHiddenKey] = true }
    }

    /** True once the battery banner's X was tapped. */
    val batteryBannerHidden: Flow<Boolean> =
        dataStore.data.map { it[batteryBannerHiddenKey] == true }

    suspend fun hideBatteryBanner() {
        dataStore.edit { it[batteryBannerHiddenKey] = true }
    }

    /** True once the app has asked Android for the notification permission. */
    val notificationsAsked: Flow<Boolean> = dataStore.data.map { it[askedKey] == true }

    suspend fun markNotificationsAsked() {
        dataStore.edit { it[askedKey] = true }
    }

    suspend fun plan(): SurprisePlan? {
        val saved = dataStore.data.first()
        val week = saved[planWeekKey] ?: return null
        return SurprisePlan(
            LocalDate.parse(week),
            saved[planTimesKey].orEmpty().map(LocalDateTime::parse).sorted()
        )
    }

    suspend fun savePlan(plan: SurprisePlan) {
        dataStore.edit { saved ->
            saved[planWeekKey] = plan.week.toString()
            saved[planTimesKey] = plan.times.mapTo(HashSet()) { it.toString() }
        }
    }

    /** When the alarm that is set goes off, or null with none set. */
    suspend fun pending(): Instant? = dataStore.data.first()[pendingKey]?.let(Instant::ofEpochMilli)

    suspend fun savePending(at: Instant?) {
        dataStore.edit { saved ->
            if (at == null) saved.remove(pendingKey) else saved[pendingKey] = at.toEpochMilli()
        }
    }

    /** When a reminder last showed, or null before any. */
    suspend fun lastShown(): Instant? =
        dataStore.data.first()[lastShownKey]?.let(Instant::ofEpochMilli)

    suspend fun saveLastShown(at: Instant) {
        dataStore.edit { it[lastShownKey] = at.toEpochMilli() }
    }
}

/** Light, dark, or the phone's own choice. Stored by name: never rename. */
enum class Appearance(private val nightMode: Int) {
    // Android's name for "no choice of the app's own".
    SYSTEM(UiModeManager.MODE_NIGHT_AUTO),
    LIGHT(UiModeManager.MODE_NIGHT_NO),
    DARK(UiModeManager.MODE_NIGHT_YES);

    /** Android remembers it too, so the launch screen is already right the next time. */
    fun apply(uiModeManager: UiModeManager) = uiModeManager.setApplicationNightMode(nightMode)
}

class AppearanceRepository(private val dataStore: DataStore<Preferences>) {
    private val key = stringPreferencesKey("appearance")

    val appearance: Flow<Appearance> =
        dataStore.data.map { it[key]?.let(Appearance::valueOf) ?: Appearance.SYSTEM }

    suspend fun save(appearance: Appearance) {
        dataStore.edit { it[key] = appearance.name }
    }
}

/** Whether anonymous counts are sent ("Help improve the app"); on unless turned off. */
class AnalyticsRepository(private val dataStore: DataStore<Preferences>) {
    private val key = booleanPreferencesKey("analytics_on")

    val on: Flow<Boolean> = dataStore.data.map { it[key] != false }

    suspend fun save(on: Boolean) {
        dataStore.edit { it[key] = on }
    }
}
