// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

/** Keeps the last note in memory, for tests. */
class FakeNoteRepository(var reachOutId: Long? = null, var kind: String? = null) : NoteRepository {
    override suspend fun kindFor(reachOutId: Long, choose: (lastKind: String?) -> String): String {
        if (this.reachOutId != reachOutId) {
            kind = choose(kind)
            this.reachOutId = reachOutId
        }
        return kind!!
    }
}
