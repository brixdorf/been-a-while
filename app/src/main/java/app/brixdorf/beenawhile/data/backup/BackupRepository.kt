// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data.backup

import android.net.Uri
import androidx.core.net.toUri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The daily backup: off until the user turns it on and picks [folder]. */
data class DailyBackup(
    val on: Boolean = false,
    val folder: Uri? = null,
    /** The folder as shown, such as "Documents/Been a While". */
    val folderName: String = "",
    val lastSaved: Instant? = null,
    /** The last try didn't work, as when the folder was deleted. */
    val failed: Boolean = false,
    /** When the next one is due. */
    val next: Instant? = null
)

class BackupRepository(private val dataStore: DataStore<Preferences>) {
    private val onKey = booleanPreferencesKey("backup_daily")
    private val folderKey = stringPreferencesKey("backup_folder")
    private val folderNameKey = stringPreferencesKey("backup_folder_name")
    private val lastSavedKey = longPreferencesKey("backup_last_saved")
    private val failedKey = booleanPreferencesKey("backup_failed")
    private val nextKey = longPreferencesKey("backup_next")

    val daily: Flow<DailyBackup> = dataStore.data.map { it.daily() }

    private fun Preferences.daily() = DailyBackup(
        on = this[onKey] == true,
        folder = this[folderKey]?.toUri(),
        folderName = this[folderNameKey].orEmpty(),
        lastSaved = this[lastSavedKey]?.let(Instant::ofEpochMilli),
        failed = this[failedKey] == true,
        next = this[nextKey]?.let(Instant::ofEpochMilli)
    )

    suspend fun update(change: (DailyBackup) -> DailyBackup) {
        dataStore.edit { saved ->
            val new = change(saved.daily())
            saved[onKey] = new.on
            new.folder?.let { saved[folderKey] = it.toString() }
            saved[folderNameKey] = new.folderName
            new.lastSaved?.let { saved[lastSavedKey] = it.toEpochMilli() }
            saved[failedKey] = new.failed
            new.next.let {
                if (it == null) saved.remove(nextKey) else saved[nextKey] = it.toEpochMilli()
            }
        }
    }
}
