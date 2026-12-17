// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.picker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.data.KnownPerson
import app.brixdorf.beenawhile.data.PeopleRepository
import app.brixdorf.beenawhile.data.PickedContact
import app.brixdorf.beenawhile.data.contacts.Contact
import app.brixdorf.beenawhile.data.contacts.ContactsSource
import app.brixdorf.beenawhile.ui.components.initialOf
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
 * Spec screens 7 and 8: contacts to tick, with search, the people on the list ticked at the
 * start.
 */
class PickerViewModel(
    private val contactsSource: ContactsSource,
    private val peopleRepository: PeopleRepository,
    /** Contacts to start ticked, unsaved: lookup key to number. */
    private val ticked: Map<String, String>,
    /** Whether two phone numbers are the same, in the phone's country. */
    private val sameNumber: (String, String) -> Boolean,
    private val workDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    private val entries = MutableStateFlow<List<PickerEntry>?>(null)

    /** Who each contact is, for contacts found to be someone ever added. */
    private var matches = emptyMap<String, Match>()

    /** Contacts ticked when the picker opened (people on the list): lookup key to number. */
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

    val saved: StateFlow<Boolean> = _saved.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded =
                withContext(workDispatcher) { pickerEntries(contactsSource.loadContacts()) }
            val known = peopleRepository.knownPeople()
            matches = withContext(workDispatcher) {
                matchPeople(loaded.map { it.row.contact }, known, sameNumber)
            }
            startingPicks = matches.filterValues { it.person.onList }.mapValues { it.value.number }
            chosenNumbers.putAll(startingPicks + ticked)
            _picked.value = startingPicks + ticked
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
                val remembered =
                    chosenNumbers[key]?.takeIf { n -> contact.numbers.any { it.number == n } }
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
        val add = contacts.mapNotNull { contact ->
            val key = contact.lookupKey
            val number = picked[key] ?: return@mapNotNull null
            // Someone matched by number takes their new lookup key, even with nothing else new.
            val previousKey = matches[key]?.person?.lookupKey?.takeIf { it != key }
            if (number == startingPicks[key] && previousKey == null) return@mapNotNull null
            PickedContact(key, contact.name, number, previousKey)
        }
        // Only contacts ticked at the start and then unticked; never anyone not recognised.
        val remove = (startingPicks.keys - picked.keys)
            .mapTo(HashSet()) { matches[it]?.person?.lookupKey ?: it }
        viewModelScope.launch {
            peopleRepository.save(add, remove)
            // Everyone ticked is now saved under their contact's own key, so a later Continue
            // (after coming back in setup) starts from them.
            startingPicks = picked
            matches = emptyMap()
            _saved.value = true
        }
    }

    /** The screen has moved on after [saved]. */
    fun onSavedHandled() {
        _saved.value = false
    }

    companion object {
        fun factory(ticked: Map<String, String>) = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BeenAWhileApplication).container
                PickerViewModel(
                    container.contactsSource,
                    container.peopleRepository,
                    ticked,
                    container.phoneNumbers::same
                )
            }
        }
    }
}

/** A contact found to be [person]; [number] is the one to tick them with. */
class Match(val person: KnownPerson, val number: String)

/**
 * Finds which contacts are people ever added: by lookup key, else by number, but only for a
 * person whose own contact is gone from the phone (as after contacts are merged), and only
 * when exactly one contact not matched yet has that number. Two would be a guess (Mom and Dad
 * can share a landline), and a possible duplicate is better than the wrong person.
 * [known] comes people on the list first, so they win a number over people removed.
 */
internal fun matchPeople(
    contacts: List<Contact>,
    known: List<KnownPerson>,
    sameNumber: (String, String) -> Boolean
): Map<String, Match> {
    val keys = contacts.mapTo(HashSet()) { it.lookupKey }
    val matches = HashMap<String, Match>()
    val gone = known.filter { person ->
        val found = person.lookupKey in keys
        if (found) matches.putIfAbsent(person.lookupKey, Match(person, person.phoneNumber))
        !found
    }
    if (gone.isEmpty()) return matches
    // The same number always ends in the same digits, so only those pairs go to the slower
    // full comparison.
    fun ending(number: String) = number.filter(Char::isDigit).takeLast(7)
    val endings = contacts.associateWith { contact -> contact.numbers.map { ending(it.number) } }
    for (person in gone) {
        val personEnding = ending(person.phoneNumber)
        val candidates = contacts.mapNotNull { contact ->
            if (contact.lookupKey in matches) return@mapNotNull null
            val number = contact.numbers.withIndex().firstOrNull { (i, n) ->
                endings.getValue(contact)[i] == personEnding &&
                    sameNumber(n.number, person.phoneNumber)
            }?.value?.number ?: return@mapNotNull null
            contact to number
        }
        candidates.singleOrNull()?.let { (contact, number) ->
            matches[contact.lookupKey] = Match(person, number)
        }
    }
    return matches
}

/** A contact made ready for searching. */
class PickerEntry(val row: PickerItem.Row, val letter: String, val searchText: String)

/** [contacts] by letter, in the address book's order under each. */
internal fun pickerEntries(contacts: List<Contact>): List<PickerEntry> {
    val byLetter = contacts.groupBy(::letterOf)
    val listed = inListOrder(byLetter.keys).flatMap { letter ->
        byLetter.getValue(letter).map { letter to it }
    }
    return listed.mapIndexed { index, (letter, contact) ->
        val name = contact.name
        PickerEntry(
            row = PickerItem.Row(
                contact = contact,
                initial = initialOf(name),
                colorIndex = index % 4
            ),
            letter = letter,
            searchText = searchable(name ?: contact.numbers.firstOrNull()?.number.orEmpty())
        )
    }
}

/** The contacts whose name contains [query], ignoring capitals and accents, under headings. */
internal fun pickerItems(entries: List<PickerEntry>, query: String): List<PickerItem> {
    val wanted = searchable(query.trim())
    val items = ArrayList<PickerItem>(entries.size + 30)
    var heading: String? = null
    for (entry in entries) {
        if (wanted.isNotEmpty() && !entry.searchText.contains(wanted)) continue
        if (entry.letter != heading) {
            items += PickerItem.Heading(entry.letter)
            heading = entry.letter
        }
        items += entry.row
    }
    return items
}

private fun searchable(text: String): String = withoutAccents(text).lowercase(Locale.ROOT)
