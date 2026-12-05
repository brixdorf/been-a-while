// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.setup

import android.net.Uri
import androidx.lifecycle.ViewModel
import app.brixdorf.beenawhile.data.PeopleRepository
import app.brixdorf.beenawhile.data.PickedContact
import app.brixdorf.beenawhile.data.SetupRepository
import app.brixdorf.beenawhile.data.contacts.ContactsSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class OneByOneViewModel(
    private val contactsSource: ContactsSource,
    private val peopleRepository: PeopleRepository,
    private val setupRepository: SetupRepository,
    private val inSetup: Boolean
) : ViewModel() {
    enum class Done { Finished, ToPicker }

    val added: StateFlow<List<PickedContact>> = MutableStateFlow(emptyList())
    val chooserMissing: StateFlow<Boolean> = MutableStateFlow(false)
    val done: StateFlow<Done?> = MutableStateFlow(null)

    fun onPicked(uri: Uri?) = Unit

    fun onChooserMissing() = Unit

    fun remove(lookupKey: String) = Unit

    fun finish() = Unit

    fun switchToPicker() = Unit
}
