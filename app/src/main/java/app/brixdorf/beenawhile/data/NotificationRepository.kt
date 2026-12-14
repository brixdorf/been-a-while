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
import app.brixdorf.beenawhile.reminders.NudgesTold
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first

/** What the notifications other than reach-out reminders keep between runs. */
interface NotificationRepository {
    /** When the daily check's alarm goes off, or null with none set. */
    suspend fun pending(): Instant?

    suspend fun savePending(at: Instant?)

    suspend fun nudgesTold(): NudgesTold

    suspend fun saveNudgesTold(told: NudgesTold)

    /** The day the app last asked to be shared, or was. */
    suspend fun shareAskedOn(): LocalDate?

    suspend fun saveShareAskedOn(day: LocalDate)

    /** True after "Never ask again", until share reminders are turned on in Settings. */
    suspend fun shareNever(): Boolean

    suspend fun saveShareNever(never: Boolean)
}

class DataStoreNotificationRepository(private val dataStore: DataStore<Preferences>) :
    NotificationRepository {
    private val pendingKey = longPreferencesKey("daily_check_pending")
    private val lastKey = stringPreferencesKey("nudge_last")
    private val milestoneKey = intPreferencesKey("nudge_milestone")
    private val monthKey = stringPreferencesKey("nudge_month")

    // Each "3|2026-12-14": a person's id and the day.
    private val gapsKey = stringSetPreferencesKey("nudge_gaps")
    private val shareAskedKey = stringPreferencesKey("share_asked_on")
    private val shareNeverKey = booleanPreferencesKey("share_never")

    private suspend fun saved() = dataStore.data.first()

    override suspend fun pending(): Instant? = saved()[pendingKey]?.let(Instant::ofEpochMilli)

    override suspend fun savePending(at: Instant?) {
        dataStore.edit { saved ->
            if (at == null) saved.remove(pendingKey) else saved[pendingKey] = at.toEpochMilli()
        }
    }

    override suspend fun nudgesTold(): NudgesTold {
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

    override suspend fun saveNudgesTold(told: NudgesTold) {
        dataStore.edit { saved ->
            told.last?.let { saved[lastKey] = it.toString() }
            saved[milestoneKey] = told.milestone
            told.month?.let { saved[monthKey] = it.toString() }
            saved[gapsKey] = told.gaps.mapTo(HashSet()) { (id, day) -> "$id|$day" }
        }
    }

    override suspend fun shareAskedOn(): LocalDate? = saved()[shareAskedKey]?.let(LocalDate::parse)

    override suspend fun saveShareAskedOn(day: LocalDate) {
        dataStore.edit { it[shareAskedKey] = day.toString() }
    }

    override suspend fun shareNever(): Boolean = saved()[shareNeverKey] == true

    override suspend fun saveShareNever(never: Boolean) {
        dataStore.edit { it[shareNeverKey] = never }
    }
}
