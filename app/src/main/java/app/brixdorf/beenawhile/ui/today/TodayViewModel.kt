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
import app.brixdorf.beenawhile.data.Person
import app.brixdorf.beenawhile.data.ReachOutMethod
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
import kotlinx.coroutines.launch

/**
 * What Today shows. [picked] is who the reveal landed on (always the only person, when there
 * is one), or null before the first reveal. [reveals] counts reveals, so each new one plays.
 * [next] is who a reveal from the start will land on, chosen while Today waits so the ring can
 * hold them; it is never shown. [reachedOut], when set, shows instead of the reveal.
 */
data class TodayState(
    val people: List<PersonRow>,
    val picked: PersonRow?,
    val reveals: Int,
    val next: PersonRow? = null,
    val reachedOut: ReachedOut? = null
)

/** Someone reached out to today, shown for the rest of the day. */
data class ReachedOut(val person: PersonRow)

/** Kept by the tabs, not by Today, so the picked person stays through tab switches. */
class TodayViewModel(
    private val repository: PeopleRepository,
    private val clock: Clock,
    random: Random
) : ViewModel() {
    private data class Reveal(val pickedId: Long?, val count: Int)

    private val rounds = RevealRounds(random)
    private val reveal = MutableStateFlow(Reveal(pickedId = null, count = 0))
    private val people = repository.observePeople()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val reachOuts = repository.observeReachOuts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val today = MutableStateFlow(LocalDate.now(clock))

    /**
     * Set from a tap on Call or WhatsApp until the user comes back to the app, holding the
     * reach-out's id once it is saved and the other app opened.
     */
    private val away = MutableStateFlow<Away?>(null)

    private data class Away(val reachOutId: Long? = null)

    private val _undo = MutableStateFlow<Long?>(null)

    /** The reach-out the user can undo, set when they come back to the app after it. */
    val undo: StateFlow<Long?> = _undo

    /** Who a reveal from the start lands on; kept until they're revealed or removed. */
    private var nextId: Long? = null

    /** Null until the list has loaded. */
    val state: StateFlow<TodayState?> = combine(
        people,
        reveal,
        reachOuts,
        today
    ) { people, reveal, reachOuts, today ->
        if (people == null || reachOuts == null) return@combine null
        val rows = people.map { it.toRow(today, clock.zone) }
        val picked = rows.singleOrNull() ?: rows.find { it.id == reveal.pickedId }
        if (picked == null && rows.size > 1 && rows.none { it.id == nextId }) {
            nextId = rounds.pick(candidates(people), onScreen = null)
        }
        TodayState(
            people = rows,
            picked = picked,
            reveals = reveal.count,
            next = if (picked == null) rows.find { it.id == nextId } else null,
            reachedOut = reachOuts
                .lastOrNull { it.at.atZone(clock.zone).toLocalDate() == today }
                ?.let { reachOut -> rows.find { it.id == reachOut.personId } }
                ?.let(::ReachedOut)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun candidates(people: List<Person>): List<Candidate> {
        val today = LocalDate.now(clock)
        return people.map {
            val since = (it.lastReachOutAt ?: it.addedAt).atZone(clock.zone).toLocalDate()
            Candidate(it.id, revealWeight(since, today))
        }
    }

    /** Reveals who was chosen while Today waited, or, with someone showing, someone else. */
    fun reveal() {
        val people = people.value ?: return
        val state = state.value ?: return
        val picked = when (val onScreen = state.picked) {
            null -> state.next?.id ?: return
            else -> rounds.pick(candidates(people), onScreen = onScreen.id)
        }
        reveal.update { Reveal(picked, it.count + 1) }
    }

    /**
     * Saves a reach-out to who is showing, then [open]s the other app with their number. Each
     * tap counts, as the app can't know if the call connected; if the app can't open, the
     * reach-out isn't kept.
     */
    fun reachOut(method: ReachOutMethod, open: (phoneNumber: String) -> Boolean) {
        val picked = state.value?.picked ?: return
        val person = people.value?.find { it.id == picked.id } ?: return
        if (away.value != null) return
        away.value = Away()
        viewModelScope.launch {
            val id = repository.addReachOut(person.id, method)
            if (open(person.phoneNumber)) {
                away.value = Away(id)
            } else {
                repository.deleteReachOut(id)
                away.value = null
            }
        }
    }

    /**
     * The app is back on screen: after a reach-out, Undo is offered, once. On a new day, Today
     * asks the question again.
     */
    fun onResume() {
        away.value?.reachOutId?.let {
            away.value = null
            _undo.value = it
        }
        val now = LocalDate.now(clock)
        if (now != today.value) {
            today.value = now
            reveal.update { it.copy(pickedId = null) }
        }
    }

    /** The Undo offer is over; [undo] when the user took it, which deletes the reach-out. */
    fun closeUndo(undo: Boolean) {
        val id = _undo.value ?: return
        _undo.value = null
        if (undo) viewModelScope.launch { repository.deleteReachOut(id) }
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
