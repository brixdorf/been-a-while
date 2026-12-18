// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The settings file, kept in memory for tests, so a save is seen at once. */
class MemorySettings : DataStore<Preferences> {
    private val saved = MutableStateFlow(emptyPreferences())
    private val lock = Mutex()

    override val data = saved

    override suspend fun updateData(
        transform: suspend (t: Preferences) -> Preferences
    ): Preferences = lock.withLock { transform(saved.value).also { saved.value = it } }
}

/** What [this] holds now. */
fun <T> Flow<T>.now(): T = runBlocking { first() }
