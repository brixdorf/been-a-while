// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreNoteRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "settings.preferences_pb") }

    /** A repository on [file], as the app would have after starting again. */
    private fun <T> withRepository(block: suspend (NoteRepository) -> T): T {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val dataStore = PreferenceDataStoreFactory.create(scope = scope) { file }
        return try {
            runBlocking { block(DataStoreNoteRepository(dataStore)) }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun aNewReachOut_choosesGivenTheLastKind() {
        val lastKinds = mutableListOf<String?>()

        withRepository { notes ->
            assertEquals(
                "WEEK",
                notes.kindFor(1) {
                    lastKinds += it
                    "WEEK"
                }
            )
            assertEquals(
                "GAP",
                notes.kindFor(2) {
                    lastKinds += it
                    "GAP"
                }
            )
        }

        assertEquals(listOf(null, "WEEK"), lastKinds)
    }

    @Test
    fun theSameReachOut_keepsItsKind_afterTheAppStartsAgain() {
        withRepository { it.kindFor(1) { "WEEK" } }

        val kind = withRepository { it.kindFor(1) { error("chosen already") } }

        assertEquals("WEEK", kind)
    }
}
