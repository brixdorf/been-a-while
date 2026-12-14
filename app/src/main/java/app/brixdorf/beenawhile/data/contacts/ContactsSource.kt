// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data.contacts

import android.net.Uri
import app.brixdorf.beenawhile.data.PickedContact

/** One of the contact's numbers, with Android's name for its type ("Mobile", "Work"). */
data class ContactNumber(val number: String, val label: String)

/** A contact on the phone, as the picker shows it. */
data class Contact(
    val lookupKey: String,
    /** Null when the contact has no name. */
    val name: String?,
    /** The heading it is listed under, from Android's address book index. */
    val section: String,
    /** Each number once, the contact's default number first. Empty when it has none. */
    val numbers: List<ContactNumber>
)

interface ContactsSource {
    /** Every contact on the phone, in the address book's order. Needs the contacts permission. */
    suspend fun loadContacts(): List<Contact>

    /**
     * The contact with [lookupKey], also after it was renamed or merged into another, or null
     * when it is gone. Needs the contacts permission.
     */
    suspend fun loadContact(lookupKey: String): Contact?

    /**
     * The contact behind a number picked in Android's own chooser, which needs no permission,
     * or null when it can't be read.
     */
    suspend fun readPicked(uri: Uri): PickedContact?
}
