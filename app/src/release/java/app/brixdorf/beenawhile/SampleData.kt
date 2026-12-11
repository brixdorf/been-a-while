// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import app.brixdorf.beenawhile.data.local.BeenAWhileDatabase
import java.time.Clock
import java.time.Instant

/** Release builds have no sample people; the debug build's version adds them. */
@Suppress("UNUSED_PARAMETER")
suspend fun addSampleData(database: BeenAWhileDatabase, clock: Clock): Instant? = null
