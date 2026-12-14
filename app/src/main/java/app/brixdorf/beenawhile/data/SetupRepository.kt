// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Whether first-time setup has been finished, so it shows only once, and when. */
interface SetupRepository {
    val setupDone: Flow<Boolean>

    /**
     * When the user started: setup's end, where stats count "since you started" from. Null for
     * installs that finished setup before this was saved.
     */
    val startedAt: Flow<Instant?>

    /** Marks setup done [at] that moment, which becomes the start unless one is saved. */
    suspend fun markSetupDone(at: Instant)

    /** Saves [at] as the start, unless one is saved already. */
    suspend fun markStarted(at: Instant)

    /** A restored backup's start, milliseconds since 1970, in place of this phone's. */
    suspend fun replaceStarted(at: Long?)
}

class DataStoreSetupRepository(private val dataStore: DataStore<Preferences>) : SetupRepository {
    private val key = booleanPreferencesKey("setup_done")
    private val startedKey = longPreferencesKey("started_at")

    override val setupDone: Flow<Boolean> = dataStore.data.map { it[key] == true }

    override val startedAt: Flow<Instant?> =
        dataStore.data.map { settings -> settings[startedKey]?.let(Instant::ofEpochMilli) }

    override suspend fun markSetupDone(at: Instant) {
        dataStore.edit {
            it[key] = true
            if (it[startedKey] == null) it[startedKey] = at.toEpochMilli()
        }
    }

    override suspend fun markStarted(at: Instant) {
        dataStore.edit { if (it[startedKey] == null) it[startedKey] = at.toEpochMilli() }
    }

    override suspend fun replaceStarted(at: Long?) {
        dataStore.edit { if (at == null) it.remove(startedKey) else it[startedKey] = at }
    }
}
