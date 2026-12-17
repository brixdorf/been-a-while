// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.brixdorf.beenawhile.Analytics
import app.brixdorf.beenawhile.AnalyticsEvent
import app.brixdorf.beenawhile.data.MilestoneRepository
import app.brixdorf.beenawhile.data.NoteRepository
import app.brixdorf.beenawhile.data.PeopleRepository
import app.brixdorf.beenawhile.data.Person
import app.brixdorf.beenawhile.data.ReachOut
import app.brixdorf.beenawhile.data.ReachOutMethod
import app.brixdorf.beenawhile.ui.stats.milestoneAt
import java.time.Clock
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * What a tap on Call or WhatsApp does, the same on Today and on someone's page: it saves a
 * reach-out and opens the other app; when the user is back, Undo is offered, after a milestone
 * (spec screen 41) if it reached one.
 */
abstract class ReachOutViewModel(
    protected val repository: PeopleRepository,
    private val noteRepository: NoteRepository,
    protected val milestones: MilestoneRepository,
    protected val clock: Clock,
    private val random: Random,
    protected val analytics: Analytics
) : ViewModel() {
    private val _away = MutableStateFlow<Away?>(null)

    /**
     * Set from a tap on Call or WhatsApp until the user comes back to the app, holding the
     * reach-out's id once it is saved and the other app opened, and the milestone it reached,
     * if one not shown before.
     */
    protected val away: StateFlow<Away?> = _away

    protected data class Away(val reachOutId: Long? = null, val milestone: Int? = null)

    private val _milestone = MutableStateFlow<Int?>(null)

    /** The milestone to show full screen, until Keep going. */
    val milestone: StateFlow<Int?> = _milestone

    /** The reach-out Undo is offered for once the milestone closes. */
    private var undoAfterMilestone: Long? = null

    /** Whether the reach-out the user last came back from reached a milestone. */
    private var reachedMilestone = false

    private val _undo = MutableStateFlow<Long?>(null)

    /** The reach-out the user can undo, set when they come back to the app after it. */
    val undo: StateFlow<Long?> = _undo

    /**
     * Saves a reach-out to [person], then [open]s the other app with their number. Each tap
     * counts, as the app can't know if the call connected; if the app can't open, the reach-out
     * isn't kept.
     */
    protected fun reachOut(
        person: Person,
        method: ReachOutMethod,
        open: (phoneNumber: String) -> Boolean
    ) {
        if (_away.value != null) return
        _away.value = Away()
        viewModelScope.launch {
            val id = repository.addReachOut(person.id, method)
            val milestone = milestoneAt(repository.observeReachOuts().first().size)
                ?.takeIf { it > milestones.lastShown() }
            if (open(person.numberFor(method))) {
                _away.value = Away(id, milestone)
                analytics.track(AnalyticsEvent.reachedOut(method))
            } else {
                repository.deleteReachOut(id)
                _away.value = null
            }
        }
    }

    /** The app is back on screen. */
    abstract fun onResume()

    /**
     * After a reach-out, offers Undo, once, or shows the milestone it reached. Returns the
     * reach-out whose note can show; a milestone shows in place of its reach-out's note.
     */
    protected fun comeBack(): Long? {
        val (id, milestone) = _away.value ?: return null
        if (id == null) return null
        _away.value = null
        reachedMilestone = milestone != null
        if (milestone == null) {
            _undo.value = id
            return id
        }
        _milestone.value = milestone
        analytics.track(AnalyticsEvent.milestoneReached(milestone))
        undoAfterMilestone = id
        viewModelScope.launch { milestones.markShown(milestone, id) }
        return null
    }

    /** The Undo offer is over; [undo] when the user took it, which deletes the reach-out. */
    fun closeUndo(undo: Boolean) {
        val id = _undo.value ?: return
        _undo.value = null
        if (undo) {
            analytics.track(AnalyticsEvent.ReachOutUndone)
            viewModelScope.launch { repository.deleteReachOut(id) }
        }
    }

    /**
     * Whether the share pop-up may follow the Undo offer: never with a milestone, nor with the
     * user leaving for another reach-out.
     */
    fun mayAskToShare(): Boolean = !reachedMilestone && away.value == null

    /** Keep going: the milestone closes, and its reach-out can be undone. */
    fun closeMilestone() {
        _milestone.value = null
        _undo.value = undoAfterMilestone ?: return
        undoAfterMilestone = null
    }

    /** Debug app only: shows [milestone] without saving anything. */
    fun showMilestone(milestone: Int) {
        _milestone.value = milestone
    }

    /**
     * A note whose rule [reachOut] passes, at random, never of the last kind shown; the same
     * one again for the same reach-out.
     */
    protected suspend fun noteFor(
        reachOut: ReachOut,
        reachOuts: List<ReachOut>,
        people: List<Person>
    ): Note {
        val notes = notesFor(
            reachOut,
            reachOuts,
            onList = people.map { it.id }.toSet(),
            zone = clock.zone,
            firstDayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek
        )
        val kind = noteRepository.kindFor(reachOut.id) { last ->
            chooseNote(notes, last?.let(NoteKind::valueOf), random).kind.name
        }
        // A note kept from earlier today whose rule no longer passes, as after someone was
        // removed, becomes the thanks note.
        return notes.find { it.kind.name == kind } ?: Note(NoteKind.THANKS)
    }
}
