// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data.contacts

import android.net.Uri
import app.brixdorf.beenawhile.data.PeopleRepository

/** Re-link: gives someone on the list another contact, picked in Android's chooser. */
class Relink(
    private val people: PeopleRepository,
    private val contacts: ContactsSource,
    private val sameNumber: (String, String) -> Boolean,
    private val mayReadContacts: () -> Boolean
) {
    /**
     * Links the person to the contact behind [picked], with its name and number. Their WhatsApp
     * number stays only if the contact has it too. False if someone else ever added has that
     * contact: two people can't share one. Null when it can't be read.
     */
    suspend fun link(personId: Long, picked: Uri): Boolean? {
        val contact = contacts.readPicked(picked) ?: return null
        val known = people.knownPeople()
        val person = known.find { it.id == personId } ?: return null
        if (known.any { it.id != personId && it.lookupKey == contact.lookupKey }) return false
        people.save(listOf(contact.copy(previousLookupKey = person.lookupKey)))

        val whatsApp = person.whatsAppNumber ?: return true
        val inContact = if (mayReadContacts()) {
            contacts.loadContact(contact.lookupKey)?.numbers.orEmpty()
                .any { sameNumber(it.number, whatsApp) }
        } else {
            contact.lookupKey == person.lookupKey
        }
        if (!inContact || sameNumber(contact.phoneNumber, whatsApp)) {
            people.setNumbers(personId, contact.phoneNumber, null)
        }
        return true
    }
}
