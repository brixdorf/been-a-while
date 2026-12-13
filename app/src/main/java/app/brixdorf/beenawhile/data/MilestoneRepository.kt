// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** The last milestone shown (spec screen 41), so each shows once, and the reach-out it was for. */
interface MilestoneRepository {
    /** The highest milestone shown, 0 before any. */
    suspend fun lastShown(): Int

    /** The reach-out that reached the last milestone shown: its note stays hidden. */
    val shownFor: Flow<Long?>

    suspend fun markShown(milestone: Int, reachOutId: Long)
}

class DataStoreMilestoneRepository(private val dataStore: DataStore<Preferences>) :
    MilestoneRepository {
    private val shownKey = intPreferencesKey("milestone_shown")
    private val reachOutKey = longPreferencesKey("milestone_reach_out")

    override suspend fun lastShown(): Int = dataStore.data.first()[shownKey] ?: 0

    override val shownFor: Flow<Long?> = dataStore.data.map { it[reachOutKey] }

    override suspend fun markShown(milestone: Int, reachOutId: Long) {
        dataStore.edit {
            it[shownKey] = milestone
            it[reachOutKey] = reachOutId
        }
    }
}
