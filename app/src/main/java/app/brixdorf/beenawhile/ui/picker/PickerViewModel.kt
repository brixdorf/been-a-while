// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.picker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.data.PeopleRepository
import app.brixdorf.beenawhile.data.PickedContact
import app.brixdorf.beenawhile.data.SetupRepository
import app.brixdorf.beenawhile.data.contacts.Contact
import app.brixdorf.beenawhile.data.contacts.ContactsSource
import java.text.Normalizer
import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    /** Whether two phone numbers are the same, in the phone's country. */
    private val sameNumber: (String, String) -> Boolean,
    private val workDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    private val entries = MutableStateFlow<List<PickerEntry>?>(null)

    /** The people on the list when the picker opened: lookup key to their number. */
    private var startingPicks = emptyMap<String, String>()

    /** Numbers chosen for contacts with several, kept if they are unticked and ticked again. */
    private val chosenNumbers = mutableMapOf<String, String>()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    /** Headings and contacts matching [query]; null while contacts load. */
    val items: StateFlow<List<PickerItem>?> = combine(entries, _query) { entries, query ->
        entries?.let { pickerItems(it, query) }
    }
        .flowOn(workDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _picked = MutableStateFlow(emptyMap<String, String>())

    /** Ticked contacts: lookup key to the number chosen for them. */
    val picked: StateFlow<Map<String, String>> = _picked.asStateFlow()

    private val _numberChoice = MutableStateFlow<NumberChoice?>(null)
    val numberChoice: StateFlow<NumberChoice?> = _numberChoice.asStateFlow()

    private val _saved = MutableStateFlow(false)

    /** True once the picks are saved. */
    val saved: StateFlow<Boolean> = _saved.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded =
                withContext(workDispatcher) { pickerEntries(contactsSource.loadContacts()) }
            val keys = loaded.mapTo(HashSet()) { it.row.contact.lookupKey }
            startingPicks = peopleRepository.observePeople().first()
                .filter { it.lookupKey in keys }
                .associate { it.lookupKey to it.phoneNumber }
            chosenNumbers.putAll(startingPicks)
            _picked.value = startingPicks
            entries.value = loaded
        }
    }

    fun onQueryChange(query: String) {
        _query.value = query
    }

    fun toggle(contact: Contact) {
        val key = contact.lookupKey
        when {
            key in _picked.value -> _picked.update { it - key }

            contact.numbers.size == 1 -> _picked.update { it + (key to contact.numbers[0].number) }

            contact.numbers.size > 1 -> {
                val remembered = chosenNumbers[key]?.takeIf { n ->
                    contact.numbers.any {
                        it.number ==
                            n
                    }
                }
                _numberChoice.value = NumberChoice(contact, remembered ?: contact.numbers[0].number)
            }
        }
    }

    fun chooseNumber(number: String) {
        val contact = _numberChoice.value?.contact ?: return
        chosenNumbers[contact.lookupKey] = number
        _picked.update { it + (contact.lookupKey to number) }
        _numberChoice.value = null
    }

    fun dismissNumberChoice() {
        _numberChoice.value = null
    }

    fun save() {
        val picked = _picked.value
        val contacts = entries.value.orEmpty().map { it.row.contact }
        val add = contacts
            .filter { c -> picked[c.lookupKey]?.let { it != startingPicks[c.lookupKey] } == true }
            .map { PickedContact(it.lookupKey, it.name, picked.getValue(it.lookupKey)) }
        val remove = startingPicks.keys - picked.keys
        viewModelScope.launch {
            peopleRepository.save(add, remove)
            if (inSetup) setupRepository.markSetupDone()
            _saved.value = true
        }
    }

    companion object {
        fun factory(inSetup: Boolean) = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BeenAWhileApplication).container
                PickerViewModel(
                    container.contactsSource,
                    container.peopleRepository,
                    container.setupRepository,
                    inSetup,
                    container.phoneNumbers::same
                )
            }
        }
    }
}

/** A contact made ready for searching. */
class PickerEntry(val row: PickerItem.Row, val searchText: String)

internal fun pickerEntries(contacts: List<Contact>): List<PickerEntry> =
    contacts.mapIndexed { index, contact ->
        val name = contact.name
        PickerEntry(
            row = PickerItem.Row(
                contact = contact,
                initial = name?.first()?.takeIf { it.isLetter() }?.uppercase(),
                colorIndex = index % 4
            ),
            searchText = searchable(name ?: contact.numbers.firstOrNull()?.number.orEmpty())
        )
    }

/** The contacts whose name contains [query], ignoring capitals and accents, under headings. */
internal fun pickerItems(entries: List<PickerEntry>, query: String): List<PickerItem> {
    val wanted = searchable(query.trim())
    val items = ArrayList<PickerItem>(entries.size + 30)
    var heading: String? = null
    for (entry in entries) {
        if (wanted.isNotEmpty() && !entry.searchText.contains(wanted)) continue
        val section = entry.row.contact.section
        if (section != heading) {
            items += PickerItem.Heading(section)
            heading = section
        }
        items += entry.row
    }
    return items
}

private val accents = Regex("\\p{Mn}+")

private fun searchable(text: String): String =
    accents.replace(Normalizer.normalize(text, Normalizer.Form.NFD), "").lowercase(Locale.ROOT)
