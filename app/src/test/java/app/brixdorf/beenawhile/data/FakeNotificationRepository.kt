// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import app.brixdorf.beenawhile.reminders.NudgesTold
import java.time.Instant
import java.time.LocalDate

class FakeNotificationRepository : NotificationRepository {
    var pending: Instant? = null
    var told = NudgesTold()
    var shareAskedOn: LocalDate? = null
    var shareNever = false

    override suspend fun pending() = pending

    override suspend fun savePending(at: Instant?) {
        pending = at
    }

    override suspend fun nudgesTold() = told

    override suspend fun saveNudgesTold(told: NudgesTold) {
        this.told = told
    }

    override suspend fun shareAskedOn() = shareAskedOn

    override suspend fun saveShareAskedOn(day: LocalDate) {
        shareAskedOn = day
    }

    override suspend fun shareNever() = shareNever

    override suspend fun saveShareNever(never: Boolean) {
        shareNever = never
    }
}
