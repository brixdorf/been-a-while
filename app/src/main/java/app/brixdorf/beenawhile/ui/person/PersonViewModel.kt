// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.person

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.brixdorf.beenawhile.Analytics
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.data.MilestoneRepository
import app.brixdorf.beenawhile.data.NoteRepository
import app.brixdorf.beenawhile.data.PeopleRepository
import app.brixdorf.beenawhile.data.ReachOutMethod
import app.brixdorf.beenawhile.data.contacts.Contact
import app.brixdorf.beenawhile.data.contacts.ContactNumber
import app.brixdorf.beenawhile.data.contacts.ContactsSource
import app.brixdorf.beenawhile.data.contacts.Relink
import app.brixdorf.beenawhile.ui.people.PersonRow
import app.brixdorf.beenawhile.ui.people.toRow
import app.brixdorf.beenawhile.ui.setup.mayReadContacts
import app.brixdorf.beenawhile.ui.stats.longestGap
import app.brixdorf.beenawhile.ui.today.Note
import app.brixdorf.beenawhile.ui.today.ReachOutViewModel
import java.time.Clock
import java.time.LocalDate
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What someone's page shows. */
data class PersonState(
    val person: PersonRow,
    val addedOn: LocalDate,
    val today: LocalDate,
    val lastMethod: ReachOutMethod?,
    /** In days; null until two reach-outs are at least a day apart. */
    val longestGap: Int?,
    val phoneNumber: String,
    /** The calls number's type in the contact, such as "Mobile", when that can be read. */
    val phoneLabel: String?,
    /** Null when WhatsApp uses [phoneNumber]. */
    val whatsAppNumber: String?,
    /** The contact's numbers; null without the contacts permission. */
    val numbers: List<ContactNumber>?,
    /** Spec screen 36: the contact was deleted, or a number saved here isn't in it any more. */
    val missing: Boolean,
    /** The note for the reach-out the user just came back from. */
    val note: Note?
) {
    /** Without the permission, Android's chooser shows the numbers instead. */
    val canChangeNumbers get() = numbers == null || numbers.isNotEmpty()
}

/** The sheet over the page, if any. */
sealed interface PersonSheet {
    /** Spec screens 33 and 34. */
    data object Edit : PersonSheet

    /** Spec screen 35: the number for [method], starting with [preselected], if it's listed. */
    data class Number(
        val method: ReachOutMethod,
        val numbers: List<ContactNumber>,
        val preselected: String?
    ) : PersonSheet

    /** Spec screen 31. */
    data object Remove : PersonSheet
}

/** Spec screens 32 to 36: the page of the person with [id]. */
class PersonViewModel(
    private val id: Long,
    repository: PeopleRepository,
    noteRepository: NoteRepository,
    milestones: MilestoneRepository,
    private val contacts: ContactsSource,
    private val relink: Relink,
    private val sameNumber: (String, String) -> Boolean,
    private val mayReadContacts: () -> Boolean,
    clock: Clock,
    random: Random,
    analytics: Analytics
) : ReachOutViewModel(repository, noteRepository, milestones, clock, random, analytics) {
    private val people = repository.observePeople()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val reachOuts = repository.observeReachOuts()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val today = MutableStateFlow(LocalDate.now(clock))

    /** Counts returns to the app, where the contact may have changed. */
    private val checks = MutableStateFlow(0)

    /** The contact under [lookupKey]: null when it's gone, or when reading isn't [allowed]. */
    private data class Check(val lookupKey: String, val allowed: Boolean, val contact: Contact?)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val check = combine(
        people.filterNotNull().map { it.find { person -> person.id == id }?.lookupKey },
        checks,
        ::Pair
    )
        .distinctUntilChanged()
        .mapLatest { (lookupKey, _) -> lookupKey?.let { checkContact(it) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** The reach-out the user came back from, whose note shows. */
    private val backFrom = MutableStateFlow<Long?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val note = combine(backFrom, reachOuts) { id, all -> all?.find { it.id == id } }
        .distinctUntilChanged()
        .mapLatest { reachOut ->
            reachOut?.let { noteFor(it, reachOuts.value.orEmpty(), people.value.orEmpty()) }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Null until loaded, and once the person is off the list: see [gone]. */
    val state: StateFlow<PersonState?> = combine(
        people,
        reachOuts,
        check,
        today,
        note
    ) { people, reachOuts, check, today, note ->
        val person = people?.find { it.id == id } ?: return@combine null
        if (reachOuts == null || check == null) return@combine null
        val theirs = reachOuts.filter { it.personId == id }
        // Just re-linked: their new contact is still being read.
        val checked = check.lookupKey == person.lookupKey
        val numbers = check.contact?.numbers.orEmpty()
        fun listed(number: String) = numbers.find { sameNumber(it.number, number) }
        val saved = listOfNotNull(person.phoneNumber, person.whatsAppNumber)
        PersonState(
            person = person.toRow(today, clock.zone),
            addedOn = person.addedAt.atZone(clock.zone).toLocalDate(),
            today = today,
            lastMethod = theirs.lastOrNull()?.method,
            longestGap = longestGap(theirs, clock.zone)?.takeIf { it > 0 },
            phoneNumber = person.phoneNumber,
            phoneLabel = listed(person.phoneNumber)?.label,
            whatsAppNumber = person.whatsAppNumber,
            numbers = if (check.allowed) numbers else null,
            missing = check.allowed && checked && saved.any { listed(it) == null },
            note = note
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** The person isn't on the list any more. */
    val gone: StateFlow<Boolean> = people.map { it != null && it.none { p -> p.id == id } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _sheet = MutableStateFlow<PersonSheet?>(null)
    val sheet: StateFlow<PersonSheet?> = _sheet

    private val _message = MutableStateFlow<Int?>(null)

    /** Something to say once, as a text resource. */
    @get:StringRes
    val message: StateFlow<Int?> = _message

    private fun person() = people.value?.find { it.id == id }

    /** Reads the contact, and takes over its name, which can only be changed there. */
    private suspend fun checkContact(lookupKey: String): Check {
        if (!mayReadContacts()) return Check(lookupKey, allowed = false, contact = null)
        val contact = contacts.loadContact(lookupKey)
        val person = person()
        if (contact != null && person != null && contact.name != person.name) {
            repository.setName(id, contact.name)
        }
        return Check(lookupKey, allowed = true, contact = contact)
    }

    /** Saves a reach-out, then [open]s the other app with the number for [method]. */
    fun reachOut(method: ReachOutMethod, open: (phoneNumber: String) -> Boolean) {
        val person = person() ?: return
        backFrom.value = null
        reachOut(person, method, open)
    }

    override fun onResume() {
        checks.update { it + 1 }
        today.value = LocalDate.now(clock)
        comeBack()?.let { backFrom.value = it }
    }

    fun openEdit() {
        _sheet.value = PersonSheet.Edit
    }

    fun openRemove() {
        _sheet.value = PersonSheet.Remove
    }

    fun openNumbers(method: ReachOutMethod) {
        val person = person() ?: return
        val numbers = state.value?.numbers ?: return
        val current = person.numberFor(method)
        _sheet.value = PersonSheet.Number(
            method,
            numbers,
            numbers.find { sameNumber(it.number, current) }?.number
        )
    }

    fun closeSheet() {
        _sheet.value = null
    }

    /** The same number for calls and WhatsApp goes back to one number. */
    fun setNumber(method: ReachOutMethod, number: String) {
        val person = person() ?: return
        val calls = if (method == ReachOutMethod.CALL) number else person.phoneNumber
        val whatsApp = if (method == ReachOutMethod.WHATSAPP) number else person.whatsAppNumber
        viewModelScope.launch {
            repository.setNumbers(id, calls, whatsApp?.takeUnless { sameNumber(it, calls) })
        }
    }

    fun useOneNumber() {
        val person = person() ?: return
        viewModelScope.launch { repository.setNumbers(id, person.phoneNumber, null) }
    }

    /** [picked]: a number for [method] from Android's chooser, which shows every contact's. */
    fun onNumberPicked(method: ReachOutMethod, picked: Uri) {
        viewModelScope.launch {
            val contact = contacts.readPicked(picked) ?: return@launch
            if (contact.lookupKey == person()?.lookupKey) {
                setNumber(method, contact.phoneNumber)
                openEdit()
            } else {
                _message.value = R.string.person_other_contact
            }
        }
    }

    /** [picked]: their new contact, from Android's chooser. */
    fun onRelinked(picked: Uri) {
        viewModelScope.launch {
            if (relink.link(id, picked) == false) _message.value = R.string.restored_taken
        }
    }

    fun onChooserMissing() {
        _message.value = R.string.no_app
    }

    fun onMessageShown() {
        _message.value = null
    }

    fun remove() {
        viewModelScope.launch { repository.remove(id) }
    }

    companion object {
        fun factory(id: Long) = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as BeenAWhileApplication
                val container = app.container
                PersonViewModel(
                    id,
                    container.peopleRepository,
                    container.noteRepository,
                    container.milestoneRepository,
                    container.contactsSource,
                    container.relink,
                    container.phoneNumbers::same,
                    mayReadContacts = { app.mayReadContacts() },
                    container.clock,
                    Random.Default,
                    container.analytics
                )
            }
        }
    }
}
