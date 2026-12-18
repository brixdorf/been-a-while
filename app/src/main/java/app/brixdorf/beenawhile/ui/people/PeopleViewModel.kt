// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.people

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.data.PeopleRepository
import app.brixdorf.beenawhile.data.Person
import app.brixdorf.beenawhile.data.TimeAgo
import app.brixdorf.beenawhile.data.shortName
import app.brixdorf.beenawhile.data.timeAgo
import app.brixdorf.beenawhile.ui.components.colorIndexOf
import app.brixdorf.beenawhile.ui.components.initialOf
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One row of the people list. */
data class PersonRow(
    val id: Long,
    /** The name, or the number when the contact has no name. */
    val displayName: String,
    /** The first word of the name, or the number. */
    val shortName: String,
    /** The name's first letter, or null when it doesn't start with one (the picture shows an icon). */
    val initial: String?,
    /** Which pastel the picture uses: 0 sky, 1 mint, 2 butter, 3 peach. */
    val colorIndex: Int,
    val reachOutCount: Int,
    val lastReachOut: TimeAgo?
)

class PeopleViewModel(private val repository: PeopleRepository, private val clock: Clock) :
    ViewModel() {
    /** Null until the list has loaded. */
    val people: StateFlow<List<PersonRow>?> = repository.observePeople()
        .map { people ->
            val today = LocalDate.now(clock)
            people.map { it.toRow(today, clock.zone) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun remove(personId: Long) {
        viewModelScope.launch { repository.remove(personId) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BeenAWhileApplication).container
                PeopleViewModel(container.peopleRepository, container.clock)
            }
        }
    }
}

/** How the lists show [this] person on [today], in the phone's time zone [zone]. */
fun Person.toRow(today: LocalDate, zone: ZoneId): PersonRow {
    val name = name?.trim()?.takeIf { it.isNotEmpty() }
    val displayName = name ?: phoneNumber
    return PersonRow(
        id = id,
        displayName = displayName,
        shortName = shortName(name, phoneNumber),
        initial = initialOf(name),
        colorIndex = colorIndexOf(id),
        reachOutCount = reachOutCount,
        lastReachOut = lastReachOutAt?.let { timeAgo(it.atZone(zone).toLocalDate(), today) }
    )
}
