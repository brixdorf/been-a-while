// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data.contacts

import android.content.ContentResolver
import android.content.res.Resources
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.Contacts
import android.telephony.PhoneNumberUtils
import app.brixdorf.beenawhile.data.PickedContact
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads Android's contacts provider: two queries, however many contacts there are. */
class AndroidContactsSource(
    private val resolver: ContentResolver,
    private val resources: Resources
) : ContactsSource {
    override suspend fun loadContacts(): List<Contact> = withContext(Dispatchers.IO) {
        val numbers = loadNumbers()
        val uri = Contacts.CONTENT_URI.buildUpon()
            .appendQueryParameter(Contacts.EXTRA_ADDRESS_BOOK_INDEX, "true")
            .build()
        val projection = arrayOf(Contacts._ID, Contacts.LOOKUP_KEY, Contacts.DISPLAY_NAME_PRIMARY)
        resolver.query(uri, projection, null, null, Contacts.SORT_KEY_PRIMARY)?.use { cursor ->
            // The headings and how many contacts each one has, in the cursor's order.
            val titles = cursor.extras.getStringArray(Contacts.EXTRA_ADDRESS_BOOK_INDEX_TITLES)
            val counts = cursor.extras.getIntArray(Contacts.EXTRA_ADDRESS_BOOK_INDEX_COUNTS)
            val headings = if (titles != null && counts != null) {
                titles.indices.flatMap { i -> List(counts[i]) { titles[i] } }
            } else {
                null
            }
            buildList {
                while (cursor.moveToNext()) {
                    val lookupKey = cursor.getString(1) ?: continue
                    val name = cursor.getString(2)?.takeIf { it.isNotBlank() }
                    add(
                        Contact(
                            lookupKey = lookupKey,
                            name = name,
                            section = headings?.getOrNull(cursor.position) ?: firstLetter(name),
                            numbers = numbers[cursor.getLong(0)].orEmpty()
                        )
                    )
                }
            }
        }.orEmpty()
    }

    override suspend fun loadContact(lookupKey: String): Contact? = withContext(Dispatchers.IO) {
        val uri = Uri.withAppendedPath(Contacts.CONTENT_LOOKUP_URI, lookupKey)
        val projection = arrayOf(Contacts._ID, Contacts.LOOKUP_KEY, Contacts.DISPLAY_NAME_PRIMARY)
        val cursor = try {
            resolver.query(uri, projection, null, null, null)
        } catch (_: IllegalArgumentException) {
            // Not a key Android could have made, as in an edited backup.
            null
        }
        cursor?.use {
            if (!it.moveToFirst()) return@use null
            val id = it.getLong(0)
            val name = it.getString(2)?.takeIf { name -> name.isNotBlank() }
            Contact(
                lookupKey = it.getString(1) ?: lookupKey,
                name = name,
                section = firstLetter(name),
                numbers = loadNumbers(contactId = id)[id].orEmpty()
            )
        }
    }

    /**
     * Each contact's numbers, the default first, each number once however it was written. Only
     * [contactId]'s, when given.
     */
    private fun loadNumbers(contactId: Long? = null): Map<Long, List<ContactNumber>> {
        val projection = arrayOf(
            Phone.CONTACT_ID,
            Phone.NUMBER,
            Phone.NORMALIZED_NUMBER,
            Phone.TYPE,
            Phone.LABEL,
            Phone.IS_SUPER_PRIMARY
        )
        val byContact = HashMap<Long, MutableList<Pair<String, ContactNumber>>>()
        val selection = contactId?.let { "${Phone.CONTACT_ID} = $it" }
        resolver.query(Phone.CONTENT_URI, projection, selection, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val number = cursor.getString(1)?.takeIf { it.isNotBlank() } ?: continue
                val same = cursor.getString(2) ?: PhoneNumberUtils.normalizeNumber(number)
                val label = Phone.getTypeLabel(resources, cursor.getInt(3), cursor.getString(4))
                val list = byContact.getOrPut(cursor.getLong(0)) { mutableListOf() }
                val entry = same to ContactNumber(number, label.toString())
                val isDefault = cursor.getInt(5) != 0
                val existing = list.indexOfFirst { it.first == same }
                when {
                    existing >= 0 && isDefault -> {
                        list.removeAt(existing)
                        list.add(0, entry)
                    }

                    existing >= 0 -> Unit

                    isDefault -> list.add(0, entry)

                    else -> list.add(entry)
                }
            }
        }
        return byContact.mapValues { (_, list) -> list.map { it.second } }
    }

    private fun firstLetter(name: String?): String =
        name?.firstOrNull()?.takeIf { it.isLetter() }?.uppercase() ?: "#"

    override suspend fun readPicked(uri: Uri): PickedContact? = withContext(Dispatchers.IO) {
        val projection = arrayOf(Phone.LOOKUP_KEY, Phone.DISPLAY_NAME_PRIMARY, Phone.NUMBER)
        resolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val lookupKey = cursor.getString(0) ?: return@use null
            val number = cursor.getString(2)?.takeIf { it.isNotBlank() } ?: return@use null
            PickedContact(lookupKey, cursor.getString(1)?.takeIf { it.isNotBlank() }, number)
        }
    }
}
