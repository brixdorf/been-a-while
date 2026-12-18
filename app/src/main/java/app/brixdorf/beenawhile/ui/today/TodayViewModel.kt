// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.today

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.brixdorf.beenawhile.Analytics
import app.brixdorf.beenawhile.AnalyticsEvent
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.data.MilestoneRepository
import app.brixdorf.beenawhile.data.Note
import app.brixdorf.beenawhile.data.NoteRepository
import app.brixdorf.beenawhile.data.PeopleRepository
import app.brixdorf.beenawhile.data.Person
import app.brixdorf.beenawhile.data.ReachOut
import app.brixdorf.beenawhile.data.ReachOutMethod
import app.brixdorf.beenawhile.ui.people.PersonRow
import app.brixdorf.beenawhile.ui.people.toRow
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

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

/**
 * Someone reached out to today, shown for the rest of the day, with a [note] under them (null
 * while it is worked out). The note waits until the user comes back to the app: [noteShown].
 */
data class ReachedOut(val person: PersonRow, val note: Note?, val noteShown: Boolean)

/** Kept by the tabs, not by Today, so the picked person stays through tab switches. */
class TodayViewModel(
    repository: PeopleRepository,
    noteRepository: NoteRepository,
    milestones: MilestoneRepository,
    clock: Clock,
    random: Random,
    analytics: Analytics
) : ReachOutViewModel(repository, noteRepository, milestones, clock, random, analytics) {
    private data class Reveal(val pickedId: Long?, val count: Int)

    private val rounds = RevealRounds(random)
    private val reveal = MutableStateFlow(Reveal(pickedId = null, count = 0))
    private val people = repository.observePeople()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val reachOuts = repository.observeReachOuts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val today = MutableStateFlow(LocalDate.now(clock))

    /** The note for today's reach-out, with its id; chosen once, as it is kept. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val note = combine(people, reachOuts, today, ::todaysReachOut)
        .distinctUntilChanged()
        .mapLatest { reachOut ->
            reachOut?.let {
                it.id to
                    noteFor(it, reachOuts.value.orEmpty(), people.value.orEmpty())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Who a reveal from the start lands on; kept until they're revealed or removed. */
    private var nextId: Long? = null

    /** Null until the list has loaded. */
    val state: StateFlow<TodayState?> = combine(
        people,
        reveal,
        reachOuts,
        today,
        combine(note, away, milestones.shownFor, ::Triple)
    ) { people, reveal, reachOuts, today, (note, away, milestoneFor) ->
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
            reachedOut = todaysReachOut(people, reachOuts, today)?.let { reachOut ->
                ReachedOut(
                    person = rows.first { it.id == reachOut.personId },
                    note = note?.takeIf { it.first == reachOut.id }?.second,
                    // A milestone shows in place of its reach-out's note.
                    noteShown = away == null && reachOut.id != milestoneFor
                )
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The latest reach-out [today], if it was to someone on the list. */
    private fun todaysReachOut(
        people: List<Person>?,
        reachOuts: List<ReachOut>?,
        today: LocalDate
    ): ReachOut? = reachOuts
        ?.lastOrNull { it.at.atZone(clock.zone).toLocalDate() == today }
        ?.takeIf { reachOut -> people.orEmpty().any { it.id == reachOut.personId } }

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
        analytics.track(
            if (state.picked == null) {
                AnalyticsEvent.Revealed
            } else {
                AnalyticsEvent.PickedSomeoneElse
            }
        )
    }

    /** A reminder was tapped: Today asks its question again, ready for Reveal. */
    fun readyToReveal() {
        reveal.update { it.copy(pickedId = null) }
    }

    /** Saves a reach-out to who is showing, then [open]s the other app with their number. */
    fun reachOut(method: ReachOutMethod, open: (phoneNumber: String) -> Boolean) {
        val picked = state.value?.picked ?: return
        val person = people.value?.find { it.id == picked.id } ?: return
        reachOut(person, method, open)
    }

    /** On a new day, Today asks the question again. */
    override fun onResume() {
        comeBack()
        val now = LocalDate.now(clock)
        if (now != today.value) {
            today.value = now
            reveal.update { it.copy(pickedId = null) }
        }
    }

    fun isEvening(): Boolean = isEvening(LocalTime.now(clock))

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BeenAWhileApplication).container
                TodayViewModel(
                    container.peopleRepository,
                    container.noteRepository,
                    container.milestoneRepository,
                    container.clock,
                    Random.Default,
                    container.analytics
                )
            }
        }
    }
}
