// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data.contacts

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.Contacts
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.data.PickedContact
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric

@RunWith(AndroidJUnit4::class)
class AndroidContactsSourceTest {
    /** Rows the fake provider returns: contacts, then their numbers. */
    class Row(val id: Long, val lookupKey: String, val name: String?)

    class Number(
        val contactId: Long,
        val number: String,
        val normalized: String?,
        val type: Int,
        val label: String? = null,
        val superPrimary: Boolean = false
    )

    /** Stands in for Android's contacts provider, answering only what the app asks. */
    class FakeContactsProvider : ContentProvider() {
        override fun onCreate() = true

        override fun query(
            uri: Uri,
            projection: Array<String>?,
            selection: String?,
            selectionArgs: Array<String>?,
            sortOrder: String?
        ): Cursor {
            val cursor = MatrixCursor(projection)
            val lookupKey = uri.path!!.substringAfter("/contacts/lookup/", "")
            // As Android's does for a key it couldn't have made.
            require(lookupKey != "nonsense")
            when {
                uri == picked -> cursor.addRow(
                    projection!!.map { pickedRow.getValue(it) }.toTypedArray()
                )

                uri.path!!.startsWith("/data/phones") -> numbers.filter {
                    selection == null || selection == "contact_id = ${it.contactId}"
                }.forEach { n ->
                    cursor.addRow(
                        projection!!.map<String, Any?> {
                            when (it) {
                                Phone.CONTACT_ID -> n.contactId
                                Phone.NUMBER -> n.number
                                Phone.NORMALIZED_NUMBER -> n.normalized
                                Phone.TYPE -> n.type
                                Phone.LABEL -> n.label
                                Phone.IS_SUPER_PRIMARY -> if (n.superPrimary) 1 else 0
                                else -> null
                            }
                        }.toTypedArray()
                    )
                }

                uri.path!!.startsWith("/contacts") -> {
                    lastSortOrder = sortOrder
                    contacts.filter {
                        lookupKey.isEmpty() || it.lookupKey == lookupKey
                    }.forEach { c ->
                        cursor.addRow(
                            projection!!.map<String, Any?> {
                                when (it) {
                                    Contacts._ID -> c.id
                                    Contacts.LOOKUP_KEY -> c.lookupKey
                                    Contacts.DISPLAY_NAME_PRIMARY -> c.name
                                    else -> null
                                }
                            }.toTypedArray()
                        )
                    }
                    if (uri.getBooleanQueryParameter(Contacts.EXTRA_ADDRESS_BOOK_INDEX, false) &&
                        index != null
                    ) {
                        cursor.extras = Bundle().apply {
                            putStringArray(
                                Contacts.EXTRA_ADDRESS_BOOK_INDEX_TITLES,
                                index!!.map { it.first }.toTypedArray()
                            )
                            putIntArray(
                                Contacts.EXTRA_ADDRESS_BOOK_INDEX_COUNTS,
                                index!!.map { it.second }.toIntArray()
                            )
                        }
                    }
                }
            }
            return cursor
        }

        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0
        override fun update(
            uri: Uri,
            values: ContentValues?,
            selection: String?,
            selectionArgs: Array<String>?
        ) = 0

        companion object {
            var contacts = listOf<Row>()
            var numbers = listOf<Number>()
            var index: List<Pair<String, Int>>? = null
            var lastSortOrder: String? = null
            val picked: Uri = Uri.withAppendedPath(Phone.CONTENT_URI, "42")
            var pickedRow = mapOf<String, Any?>()
        }
    }

    private fun source(): AndroidContactsSource {
        Robolectric.setupContentProvider(
            FakeContactsProvider::class.java,
            ContactsContract.AUTHORITY
        )
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        return AndroidContactsSource(context.contentResolver, context.resources)
    }

    @Test
    fun contacts_comeInAddressBookOrder_underTheirIndexHeadings() = runTest {
        FakeContactsProvider.contacts = listOf(
            Row(1, "k-anita", "Anita Nair"),
            Row(2, "k-arjun", "Arjun Kapoor"),
            Row(3, "k-mom", "Mom")
        )
        FakeContactsProvider.numbers = listOf(
            Number(1, "+91 99887 66554", "+919988766554", Phone.TYPE_MOBILE),
            Number(2, "+91 98765 43210", "+919876543210", Phone.TYPE_MOBILE),
            Number(3, "+44 7700 900001", "+447700900001", Phone.TYPE_HOME)
        )
        FakeContactsProvider.index = listOf("A" to 2, "M" to 1)

        val contacts = source().loadContacts()

        assertEquals(listOf("Anita Nair", "Arjun Kapoor", "Mom"), contacts.map { it.name })
        assertEquals(listOf("A", "A", "M"), contacts.map { it.section })
        assertEquals(listOf("k-anita", "k-arjun", "k-mom"), contacts.map { it.lookupKey })
        assertEquals(Contacts.SORT_KEY_PRIMARY, FakeContactsProvider.lastSortOrder)
    }

    @Test
    fun numbers_defaultFirst_eachOnce_withAndroidsTypeNames() = runTest {
        FakeContactsProvider.contacts = listOf(Row(1, "k-arjun", "Arjun Kapoor"))
        FakeContactsProvider.numbers = listOf(
            Number(1, "+91 80 4123 9876", "+918041239876", Phone.TYPE_WORK),
            Number(1, "+91 98765 43210", "+919876543210", Phone.TYPE_MOBILE, superPrimary = true),
            // The same number saved again, written differently.
            Number(1, "+919876543210", "+919876543210", Phone.TYPE_MOBILE),
            Number(1, "0118 496 0000", null, Phone.TYPE_CUSTOM, label = "Gym")
        )
        FakeContactsProvider.index = listOf("A" to 1)

        val numbers = source().loadContacts().single().numbers

        assertEquals(
            listOf(
                ContactNumber("+91 98765 43210", "Mobile"),
                ContactNumber("+91 80 4123 9876", "Work"),
                ContactNumber("0118 496 0000", "Gym")
            ),
            numbers
        )
    }

    @Test
    fun loadContact_givesThatContactWithItsNumbers_orNullWhenItIsGone() = runTest {
        FakeContactsProvider.contacts = listOf(Row(1, "k-mom", "Mom"), Row(2, "k-arjun", "Arjun"))
        FakeContactsProvider.numbers = listOf(
            Number(1, "+44 7700 900001", "+447700900001", Phone.TYPE_HOME),
            Number(2, "+91 98765 43210", "+919876543210", Phone.TYPE_MOBILE)
        )

        assertEquals(
            Contact("k-arjun", "Arjun", "A", listOf(ContactNumber("+91 98765 43210", "Mobile"))),
            source().loadContact("k-arjun")
        )
        assertEquals(null, source().loadContact("k-deleted"))
        assertEquals(null, source().loadContact("nonsense"))
    }

    @Test
    fun contactWithoutNumbers_hasNone() = runTest {
        FakeContactsProvider.contacts = listOf(Row(1, "k-meera", "Meera Khanna"))
        FakeContactsProvider.numbers = emptyList()
        FakeContactsProvider.index = listOf("M" to 1)

        assertEquals(emptyList<ContactNumber>(), source().loadContacts().single().numbers)
    }

    @Test
    fun withoutAnIndex_headingsAreTheFirstLetter_orHashWithoutOne() = runTest {
        FakeContactsProvider.contacts = listOf(
            Row(1, "k-zara", "zara"),
            Row(2, "k-none", null),
            Row(3, "k-num", "+44 7700 900003")
        )
        FakeContactsProvider.numbers = emptyList()
        FakeContactsProvider.index = null

        assertEquals(listOf("Z", "#", "#"), source().loadContacts().map { it.section })
    }

    @Test
    fun readPicked_givesTheContactAndTheNumberPicked() = runTest {
        FakeContactsProvider.pickedRow = mapOf(
            Phone.LOOKUP_KEY to "k-priya",
            Phone.DISPLAY_NAME_PRIMARY to "Priya Sharma",
            Phone.NUMBER to "+91 90000 12345"
        )

        val picked = source().readPicked(FakeContactsProvider.picked)

        assertEquals(PickedContact("k-priya", "Priya Sharma", "+91 90000 12345"), picked)
    }
}
