// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Whether first-time setup has been finished, so it shows only once. */
interface SetupRepository {
    val setupDone: Flow<Boolean>

    suspend fun markSetupDone()
}

class DataStoreSetupRepository(private val dataStore: DataStore<Preferences>) : SetupRepository {
    override val setupDone: Flow<Boolean> = flowOf(false)

    override suspend fun markSetupDone() = Unit
}
