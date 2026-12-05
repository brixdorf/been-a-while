// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import kotlinx.coroutines.flow.MutableStateFlow

/** Keeps the setup flag in memory, for tests. */
class FakeSetupRepository(done: Boolean = false) : SetupRepository {
    override val setupDone = MutableStateFlow(done)

    override suspend fun markSetupDone() {
        setupDone.value = true
    }
}
