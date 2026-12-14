// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import app.brixdorf.beenawhile.reminders.NudgesTold
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreNotificationRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    /** A repository on the same file each time, as the app would have after starting again. */
    private fun <T> withRepository(block: suspend (NotificationRepository) -> T): T {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val dataStore = PreferenceDataStoreFactory.create(scope = scope) {
            File(folder.root, "settings.preferences_pb")
        }
        return try {
            runBlocking { block(DataStoreNotificationRepository(dataStore)) }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun nothingSaved_nothingTold() {
        assertEquals(NudgesTold(), withRepository { it.nudgesTold() })
        assertNull(withRepository { it.pending() })
        assertNull(withRepository { it.shareAskedOn() })
        assertEquals(false, withRepository { it.shareNever() })
    }

    @Test
    fun everything_isRemembered_afterTheAppStartsAgain() {
        val day = LocalDate.of(2026, 12, 14)
        val told = NudgesTold(day, 50, YearMonth.of(2026, 12), mapOf(3L to day, 12L to day))
        val pending = Instant.parse("2026-12-15T05:30:00Z")
        withRepository {
            it.saveNudgesTold(told)
            it.savePending(pending)
            it.saveShareAskedOn(day)
            it.saveShareNever(true)
        }

        assertEquals(told, withRepository { it.nudgesTold() })
        assertEquals(pending, withRepository { it.pending() })
        assertEquals(day, withRepository { it.shareAskedOn() })
        assertTrue(withRepository { it.shareNever() })
    }
}
