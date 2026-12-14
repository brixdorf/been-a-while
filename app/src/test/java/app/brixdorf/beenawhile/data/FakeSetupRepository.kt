// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow

/** Keeps the setup flag and the start in memory, for tests. */
class FakeSetupRepository(done: Boolean = false, startedAt: Instant? = null) : SetupRepository {
    override val setupDone = MutableStateFlow(done)

    override val startedAt = MutableStateFlow(startedAt)

    override suspend fun markSetupDone(at: Instant) {
        setupDone.value = true
        markStarted(at)
    }

    override suspend fun markStarted(at: Instant) {
        if (startedAt.value == null) startedAt.value = at
    }

    override suspend fun replaceStarted(at: Long?) {
        startedAt.value = at?.let(Instant::ofEpochMilli)
    }
}
