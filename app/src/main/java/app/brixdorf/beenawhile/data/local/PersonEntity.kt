// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data.local

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * Someone the user picked. Removing them sets [removedAt] instead of deleting the row,
 * so their reach-outs and the totals never change.
 */
@Entity(tableName = "person")
data class PersonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Null when the contact has no name; the app shows the number instead. */
    val name: String?,
    val phoneNumber: String,
    /** Android's lookup key for the contact, to find it again if its id changes. */
    val lookupKey: String,
    /** Milliseconds since 1970 (UTC), like every time in the database. */
    val addedAt: Long,
    val removedAt: Long? = null,
    /** The number for WhatsApp when it isn't [phoneNumber]; null uses [phoneNumber] for both. */
    val whatsAppNumber: String? = null
)
