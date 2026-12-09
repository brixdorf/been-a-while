// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.setup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.data.PeopleRepository
import app.brixdorf.beenawhile.data.PickedContact
import app.brixdorf.beenawhile.data.SetupRepository
import app.brixdorf.beenawhile.data.contacts.ContactsSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Spec screen 5: people added one at a time with Android's chooser. [inSetup] is true during
 * first-time setup; otherwise it opens from Your people.
 */
class OneByOneViewModel(
    private val contactsSource: ContactsSource,
    private val peopleRepository: PeopleRepository,
    private val setupRepository: SetupRepository,
    private val inSetup: Boolean
) : ViewModel() {
    enum class Done { Finished, ToPicker }

    private val _added = MutableStateFlow(emptyList<PickedContact>())

    /** Who was picked so far, in the order picked. */
    val added: StateFlow<List<PickedContact>> = _added.asStateFlow()

    /** The last id given to someone new here; ids of people removed again stay used. */
    private var lastNewId: Long? = null

    private val _chooserMissing = MutableStateFlow(false)

    /** True when no app on the phone could pick a contact. */
    val chooserMissing: StateFlow<Boolean> = _chooserMissing.asStateFlow()

    private val _done = MutableStateFlow<Done?>(null)
    val done: StateFlow<Done?> = _done.asStateFlow()

    /** The chooser's answer: a picked number, or null when it was closed without a pick. */
    fun onPicked(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            val picked = contactsSource.readPicked(uri) ?: return@launch
            val list = _added.value
            val at = list.indexOfFirst { it.lookupKey == picked.lookupKey }
            if (at >= 0) {
                _added.value = list.toMutableList().apply { set(at, picked.copy(id = list[at].id)) }
                return@launch
            }
            val known = peopleRepository.knownPeople()
            val id = known.find { it.lookupKey == picked.lookupKey }?.id
                ?: ((lastNewId ?: known.maxOfOrNull { it.id } ?: 0) + 1).also { lastNewId = it }
            _added.value = list + picked.copy(id = id)
        }
    }

    fun onChooserMissing() {
        _chooserMissing.value = true
    }

    fun remove(lookupKey: String) {
        _added.update { list -> list.filterNot { it.lookupKey == lookupKey } }
    }

    /** Saves whoever was added; during setup, that ends it. */
    fun finish() {
        viewModelScope.launch {
            peopleRepository.save(_added.value)
            if (inSetup) setupRepository.markSetupDone()
            _done.value = Done.Finished
        }
    }

    /** Contacts were allowed in Settings: keeps whoever was added, then the picker takes over. */
    fun switchToPicker() {
        viewModelScope.launch {
            if (_added.value.isNotEmpty()) peopleRepository.save(_added.value)
            _done.value = Done.ToPicker
        }
    }

    companion object {
        fun factory(inSetup: Boolean) = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BeenAWhileApplication).container
                OneByOneViewModel(
                    container.contactsSource,
                    container.peopleRepository,
                    container.setupRepository,
                    inSetup
                )
            }
        }
    }
}
