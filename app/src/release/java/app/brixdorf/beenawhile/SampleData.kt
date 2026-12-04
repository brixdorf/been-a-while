// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import app.brixdorf.beenawhile.data.local.PersonDao
import java.time.Clock

/** Release builds have no sample people; the debug build's version adds them. */
@Suppress("UNUSED_PARAMETER")
suspend fun addSampleData(dao: PersonDao, clock: Clock) = Unit
