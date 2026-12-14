// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.data.KnownPerson
import app.brixdorf.beenawhile.data.backup.Backup
import app.brixdorf.beenawhile.data.backup.Backups
import app.brixdorf.beenawhile.data.backup.DailyBackup
import app.brixdorf.beenawhile.data.contacts.ContactsSource
import app.brixdorf.beenawhile.data.contacts.Relink
import app.brixdorf.beenawhile.ui.components.colorIndexOf
import app.brixdorf.beenawhile.ui.components.initialOf
import app.brixdorf.beenawhile.ui.setup.mayReadContacts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The dialog over Backup and restore, if any. */
sealed interface RestoreStep {
    /** Spec screen 56: nothing is replaced before Restore is tapped. */
    data class Confirm(val fileName: String, val backup: Backup) : RestoreStep

    /** Spec screen 57. */
    data class BadFile(val fileName: String) : RestoreStep

    /** Spec screen 58. */
    data class Restored(val people: Int, val reachOuts: Int, val missing: List<MissingPerson>) :
        RestoreStep
}

/** Someone restored whose number no contact on this phone has. */
data class MissingPerson(
    val person: KnownPerson,
    val displayName: String,
    val initial: String?,
    /** The contact picked for them is already someone else here. */
    val taken: Boolean = false
) {
    val colorIndex = colorIndexOf(person.id)
}

/** Spec screens 55 to 58. Saving and restoring run in [appScope], so leaving can't cut them. */
class BackupViewModel(
    private val backups: Backups,
    dailyBackup: Flow<DailyBackup>,
    private val contacts: ContactsSource,
    private val relink: Relink,
    private val sameNumber: (String, String) -> Boolean,
    private val mayReadContacts: () -> Boolean,
    private val updateAlarms: suspend () -> Unit,
    private val appScope: CoroutineScope
) : ViewModel() {
    /** Null until loaded. */
    val daily: StateFlow<DailyBackup?> =
        dailyBackup.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _step = MutableStateFlow<RestoreStep?>(null)
    val step: StateFlow<RestoreStep?> = _step

    private val _saved = MutableStateFlow<Boolean?>(null)

    /** Whether the last Save worked, until it has been said. */
    val saved: StateFlow<Boolean?> = _saved

    private var restoring = false

    fun setDaily(on: Boolean) {
        appScope.launch { backups.setDaily(on) }
    }

    fun onFolder(folder: Uri) {
        appScope.launch { backups.startDaily(folder) }
    }

    fun save(file: Uri) {
        appScope.launch { _saved.value = backups.save(file) }
    }

    fun onSavedSaid() {
        _saved.value = null
    }

    fun open(file: Uri) {
        viewModelScope.launch {
            val name = backups.nameOf(file)
            val backup = backups.read(file)
            _step.value = if (backup == null) {
                RestoreStep.BadFile(name)
            } else {
                RestoreStep.Confirm(name, backup)
            }
        }
    }

    fun closeStep() {
        _step.value = null
    }

    fun restore(backup: Backup) {
        if (restoring) return
        restoring = true
        val missing = appScope.async {
            backups.restore(backup)
            updateAlarms()
            // Without the permission there is no telling who is missing.
            if (mayReadContacts()) backups.linkToContacts(contacts, sameNumber) else emptyList()
        }
        viewModelScope.launch {
            val names = backup.people.associate { it.id to it.name }
            _step.value = RestoreStep.Restored(
                people = backup.people.count { it.removedAt == null },
                reachOuts = backup.reachOuts.size,
                missing = missing.await().map {
                    MissingPerson(it, names[it.id] ?: it.phoneNumber, initialOf(names[it.id]))
                }
            )
            restoring = false
        }
    }

    /** [picked]: from Android's chooser, for [missing]. */
    fun relink(missing: KnownPerson, picked: Uri) {
        viewModelScope.launch {
            val linked = relink.link(missing.id, picked) ?: return@launch
            _step.update { step ->
                if (step !is RestoreStep.Restored) return@update step
                step.copy(
                    missing = if (linked) {
                        step.missing.filterNot { it.person.id == missing.id }
                    } else {
                        step.missing.map {
                            if (it.person.id == missing.id) it.copy(taken = true) else it
                        }
                    }
                )
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as BeenAWhileApplication
                val container = app.container
                BackupViewModel(
                    container.backups,
                    container.dailyBackup,
                    container.contactsSource,
                    container.relink,
                    container.phoneNumbers::same,
                    mayReadContacts = { app.mayReadContacts() },
                    updateAlarms = container::updateAlarms,
                    container.appScope
                )
            }
        }
    }
}
