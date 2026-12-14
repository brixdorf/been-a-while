// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.picker

import android.net.Uri
import app.brixdorf.beenawhile.data.PickedContact
import app.brixdorf.beenawhile.data.contacts.Contact
import app.brixdorf.beenawhile.data.contacts.ContactNumber
import app.brixdorf.beenawhile.data.contacts.ContactsSource

/** Made-up contacts, for tests. */
class FakeContactsSource(
    var contacts: List<Contact> = emptyList(),
    /** What Android's chooser gives back. */
    var picked: PickedContact? = null
) : ContactsSource {
    override suspend fun loadContacts() = contacts

    override suspend fun loadContact(lookupKey: String) =
        contacts.find { it.lookupKey == lookupKey }

    override suspend fun readPicked(uri: Uri) = picked
}

fun contact(name: String?, vararg numbers: String, key: String = "k-$name") = Contact(
    lookupKey = key,
    name = name,
    section = name?.first()?.uppercase() ?: "#",
    numbers = numbers.mapIndexed { i, n -> ContactNumber(n, if (i == 0) "Mobile" else "Work") }
)
