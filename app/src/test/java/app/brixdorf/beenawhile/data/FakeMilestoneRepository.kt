// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import kotlinx.coroutines.flow.MutableStateFlow

/** Keeps the last milestone in memory, for tests. */
class FakeMilestoneRepository(var shown: Int = 0) : MilestoneRepository {
    override suspend fun lastShown() = shown

    override val shownFor = MutableStateFlow<Long?>(null)

    override suspend fun markShown(milestone: Int, reachOutId: Long) {
        shown = milestone
        shownFor.value = reachOutId
    }
}
