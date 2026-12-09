// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.data.PeopleRepository
import app.brixdorf.beenawhile.ui.people.PersonRow
import app.brixdorf.beenawhile.ui.people.toRow
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * What Today shows. [picked] is who the reveal landed on (always the only person, when there
 * is one), or null before the first reveal. [reveals] counts reveals, so each new one plays.
 */
data class TodayState(val people: List<PersonRow>, val picked: PersonRow?, val reveals: Int)

/** Kept by the tabs, not by Today, so the picked person stays through tab switches. */
class TodayViewModel(repository: PeopleRepository, private val clock: Clock, random: Random) :
    ViewModel() {
    private data class Reveal(val pickedId: Long?, val count: Int)

    private val rounds = RevealRounds(random)
    private val reveal = MutableStateFlow(Reveal(pickedId = null, count = 0))
    private val people = repository.observePeople()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Null until the list has loaded. */
    val state: StateFlow<TodayState?> = combine(people, reveal) { people, reveal ->
        people?.let {
            val today = LocalDate.now(clock)
            val rows = people.map { it.toRow(today, clock.zone) }
            TodayState(
                people = rows,
                picked = rows.singleOrNull() ?: rows.find { it.id == reveal.pickedId },
                reveals = reveal.count
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Picks someone: from the start when nobody is showing, otherwise someone else. */
    fun reveal() {
        val people = people.value ?: return
        val today = LocalDate.now(clock)
        val candidates = people.map {
            val since = (it.lastReachOutAt ?: it.addedAt).atZone(clock.zone).toLocalDate()
            Candidate(it.id, revealWeight(since, today))
        }
        val picked = rounds.pick(candidates, onScreen = state.value?.picked?.id)
        reveal.update { Reveal(picked, it.count + 1) }
    }

    fun isEvening(): Boolean = isEvening(LocalTime.now(clock))

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BeenAWhileApplication).container
                TodayViewModel(container.peopleRepository, container.clock, Random.Default)
            }
        }
    }
}
