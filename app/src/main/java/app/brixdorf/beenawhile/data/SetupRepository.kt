// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Whether first-time setup has been finished, so it shows only once. */
interface SetupRepository {
    val setupDone: Flow<Boolean>

    suspend fun markSetupDone()
}

class DataStoreSetupRepository(private val dataStore: DataStore<Preferences>) : SetupRepository {
    private val key = booleanPreferencesKey("setup_done")

    override val setupDone: Flow<Boolean> = dataStore.data.map { it[key] == true }

    override suspend fun markSetupDone() {
        dataStore.edit { it[key] = true }
    }
}
