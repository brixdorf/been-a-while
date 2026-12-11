// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreMilestoneRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "settings.preferences_pb") }

    /** A repository on [file], as the app would have after starting again. */
    private fun <T> withRepository(block: suspend (MilestoneRepository) -> T): T {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val dataStore = PreferenceDataStoreFactory.create(scope = scope) { file }
        return try {
            runBlocking { block(DataStoreMilestoneRepository(dataStore)) }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun noMilestone_isShownAtFirst() {
        assertEquals(0, withRepository { it.lastShown() })
        assertEquals(null, withRepository { it.shownFor.first() })
    }

    @Test
    fun theLastMilestoneShown_isRemembered_afterTheAppStartsAgain() {
        withRepository { it.markShown(50, reachOutId = 7) }

        assertEquals(50, withRepository { it.lastShown() })
        assertEquals(7L, withRepository { it.shownFor.first() })
    }
}
