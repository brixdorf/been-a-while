// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import java.time.Instant

enum class ReachOutMethod { CALL, WHATSAPP }

/** A contact picked to be one of your people, with the number to use for them. */
data class PickedContact(
    val lookupKey: String,
    val name: String?,
    val phoneNumber: String,
    /** The lookup key stored for this person, when the picker matched them by number. */
    val previousLookupKey: String? = null
)

/** Someone ever added, as the picker needs them to match people to contacts. */
data class KnownPerson(val lookupKey: String, val phoneNumber: String, val onList: Boolean)

data class Person(
    val id: Long,
    val name: String?,
    val phoneNumber: String,
    /** Android's lookup key for their contact. */
    val lookupKey: String,
    val reachOutCount: Int,
    val lastReachOutAt: Instant?
)
