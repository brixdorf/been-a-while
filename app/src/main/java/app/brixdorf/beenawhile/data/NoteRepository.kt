// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * Remembers the kind of the last note shown after a reach-out, so the next one is a different
 * kind, and the same note shows again for the same reach-out (after the app restarts, say).
 */
interface NoteRepository {
    /**
     * The kind of note for the reach-out [reachOutId]: the one kept for it, or, for a new
     * reach-out, the one [choose] picks given the last kind shown (null before any), then kept.
     */
    suspend fun kindFor(reachOutId: Long, choose: (lastKind: String?) -> String): String
}

class DataStoreNoteRepository(private val dataStore: DataStore<Preferences>) : NoteRepository {
    private val reachOutKey = longPreferencesKey("last_note_reach_out")
    private val kindKey = stringPreferencesKey("last_note_kind")

    override suspend fun kindFor(reachOutId: Long, choose: (lastKind: String?) -> String): String {
        val kept = dataStore.edit { settings ->
            if (settings[reachOutKey] != reachOutId) {
                settings[kindKey] = choose(settings[kindKey])
                settings[reachOutKey] = reachOutId
            }
        }
        return checkNotNull(kept[kindKey])
    }
}
