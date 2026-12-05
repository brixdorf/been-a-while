// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.picker

import androidx.lifecycle.ViewModel
import app.brixdorf.beenawhile.data.PeopleRepository
import app.brixdorf.beenawhile.data.SetupRepository
import app.brixdorf.beenawhile.data.contacts.Contact
import app.brixdorf.beenawhile.data.contacts.ContactsSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** One line of the picker: a heading letter, or a contact. */
sealed interface PickerItem {
    val key: String

    data class Heading(val title: String) : PickerItem {
        override val key = "heading:$title"
    }

    data class Row(
        val contact: Contact,
        /** The name's first letter, or null when it doesn't start with one (an icon shows). */
        val initial: String?,
        /** Which pastel the picture uses: 0 sky, 1 mint, 2 butter, 3 peach. */
        val colorIndex: Int
    ) : PickerItem {
        override val key = contact.lookupKey
    }
}

/** A contact with several numbers, waiting for one to be chosen. */
data class NumberChoice(val contact: Contact, val preselected: String)

/**
 * Spec screens 7 and 8: contacts to tick, with search. [inSetup] is true during first-time
 * setup; otherwise it opens from Your people with the current people ticked.
 */
class PickerViewModel(
    private val contactsSource: ContactsSource,
    private val peopleRepository: PeopleRepository,
    private val setupRepository: SetupRepository,
    private val inSetup: Boolean,
    private val workDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    val query: StateFlow<String> = MutableStateFlow("")

    /** Headings and contacts matching [query]; null while contacts load. */
    val items: StateFlow<List<PickerItem>?> = MutableStateFlow(null)

    /** Ticked contacts: lookup key to the number chosen for them. */
    val picked: StateFlow<Map<String, String>> = MutableStateFlow(emptyMap())

    val numberChoice: StateFlow<NumberChoice?> = MutableStateFlow(null)

    /** True once the picks are saved. */
    val saved: StateFlow<Boolean> = MutableStateFlow(false)

    fun onQueryChange(query: String) = Unit

    fun toggle(contact: Contact) = Unit

    fun chooseNumber(number: String) = Unit

    fun dismissNumberChoice() = Unit

    fun save() = Unit
}

/** A contact made ready for searching. */
class PickerEntry(val row: PickerItem.Row, val searchText: String)

internal fun pickerEntries(contacts: List<Contact>): List<PickerEntry> = emptyList()

internal fun pickerItems(entries: List<PickerEntry>, query: String): List<PickerItem> = emptyList()
