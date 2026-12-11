// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreSetupRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val setupEnd = Instant.parse("2026-06-14T13:00:00Z")

    /** A repository on [file], as the app would have after starting again. */
    private fun <T> withRepository(file: File, block: suspend (SetupRepository) -> T): T {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val dataStore = PreferenceDataStoreFactory.create(scope = scope) { file }
        return try {
            runBlocking { block(DataStoreSetupRepository(dataStore)) }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun setup_isNotDoneAtFirst() = runTest {
        val file = File(folder.root, "settings.preferences_pb")

        assertEquals(false, withRepository(file) { it.setupDone.first() })
    }

    @Test
    fun setupDone_isRemembered_afterTheAppStartsAgain() = runTest {
        val file = File(folder.root, "settings.preferences_pb")

        withRepository(file) { it.markSetupDone(setupEnd) }

        assertEquals(true, withRepository(file) { it.setupDone.first() })
    }

    @Test
    fun theStart_isWhenSetupEnded_afterTheAppStartsAgain() = runTest {
        val file = File(folder.root, "settings.preferences_pb")

        withRepository(file) { it.markSetupDone(setupEnd) }

        assertEquals(setupEnd, withRepository(file) { it.startedAt.first() })
    }

    @Test
    fun theStart_isNotSaved_forInstallsFromBeforeIt() = runTest {
        val file = File(folder.root, "settings.preferences_pb")

        assertEquals(null, withRepository(file) { it.startedAt.first() })
    }

    @Test
    fun aSavedStart_staysWhenSetupEnds() = runTest {
        val file = File(folder.root, "settings.preferences_pb")
        val sampleStart = Instant.parse("2026-04-01T00:00:00Z")

        withRepository(file) {
            it.markStarted(sampleStart)
            it.markSetupDone(setupEnd)
            it.markStarted(setupEnd)
        }

        assertEquals(sampleStart, withRepository(file) { it.startedAt.first() })
    }
}
