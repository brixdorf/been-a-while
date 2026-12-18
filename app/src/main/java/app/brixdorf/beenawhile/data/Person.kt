// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import java.time.Instant

enum class ReachOutMethod { CALL, WHATSAPP }

/** One tap on Call or WhatsApp: the app can't know whether the call connected. */
data class ReachOut(val id: Long, val personId: Long, val at: Instant, val method: ReachOutMethod)

/** A contact picked to be one of your people, with the number to use for them. */
data class PickedContact(
    val lookupKey: String,
    val name: String?,
    val phoneNumber: String,
    /** The lookup key stored for this person, when the picker matched them by number. */
    val previousLookupKey: String? = null,
    /**
     * The person's id, chosen on adding so their avatar colour shows before saving: their own
     * if added before, otherwise the id they'll be saved under. Null lets the database choose.
     */
    val id: Long? = null
)

/** Someone ever added, as the picker needs them to match people to contacts. */
data class KnownPerson(
    val id: Long,
    val lookupKey: String,
    val phoneNumber: String,
    val onList: Boolean,
    val whatsAppNumber: String? = null
)

data class Person(
    val id: Long,
    val name: String?,
    val phoneNumber: String,
    /** Android's lookup key for their contact. */
    val lookupKey: String,
    val reachOutCount: Int,
    val lastReachOutAt: Instant?,
    val addedAt: Instant,
    /** The number for WhatsApp when it isn't [phoneNumber]. */
    val whatsAppNumber: String? = null
) {
    fun numberFor(method: ReachOutMethod): String = when (method) {
        ReachOutMethod.CALL -> phoneNumber
        ReachOutMethod.WHATSAPP -> whatsAppNumber ?: phoneNumber
    }
}

/** The first word of [name], or [number] when there is no name. */
fun shortName(name: String?, number: String): String =
    name?.trim()?.substringBefore(' ')?.takeIf { it.isNotEmpty() } ?: number
