// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import android.app.UiModeManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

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
