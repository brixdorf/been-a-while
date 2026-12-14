// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.data.ReminderRepository
import app.brixdorf.beenawhile.reminders.ChosenTime
import app.brixdorf.beenawhile.reminders.ReminderSettings
import app.brixdorf.beenawhile.reminders.ReminderStyle
import app.brixdorf.beenawhile.reminders.TimeOfDay
import app.brixdorf.beenawhile.reminders.chosenTimeOrder
import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The reminder settings being set. [startedWith]: how many times the app filled in, when
 * Settings switches to I choose for the first time.
 */
data class RemindersState(val settings: ReminderSettings, val startedWith: Int? = null)

/**
 * Spec screens 10 to 14, and 44 from Settings: how reminders are timed. Saved only on Continue
 * or Save. [switching]: Settings is switching to I choose, with the times from last time, or
 * as many as Surprise me had.
 */
class RemindersViewModel(
    private val repository: ReminderRepository,
    private val switching: Boolean = false
) : ViewModel() {
    private val _state = MutableStateFlow<RemindersState?>(null)

    /** Null until the saved settings have loaded. */
    val state: StateFlow<RemindersState?> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = repository.settings.first()
            _state.value = when {
                !switching -> RemindersState(saved)

                repository.timesChosen.first() ->
                    RemindersState(saved.copy(style = ReminderStyle.CHOOSE))

                else -> RemindersState(
                    saved.copy(
                        style = ReminderStyle.CHOOSE,
                        chosenTimes = ReminderSettings.startingTimes(saved.timesAWeek)
                    ),
                    startedWith = saved.timesAWeek
                )
            }
        }
    }

    private fun change(change: (ReminderSettings) -> ReminderSettings) {
        _state.update { state -> state?.copy(settings = change(state.settings)) }
    }

    fun setStyle(style: ReminderStyle) = change { it.copy(style = style) }

    fun changeTimesAWeek(by: Int) = change {
        it.copy(timesAWeek = (it.timesAWeek + by).coerceIn(ReminderSettings.TIMES_A_WEEK))
    }

    /** Turns [timeOfDay] on or off; the last one on stays on. */
    fun toggle(timeOfDay: TimeOfDay) = change {
        val timesOfDay = it.timesOfDay.toMutableSet()
        if (!timesOfDay.add(timeOfDay) && timesOfDay.size > 1) timesOfDay.remove(timeOfDay)
        it.copy(timesOfDay = timesOfDay)
    }

    /** Adds a reminder at [time] on each of [days], in place of [replacing] when editing. */
    fun saveTimes(replacing: ChosenTime?, days: Set<DayOfWeek>, time: LocalTime, note: String) =
        change { settings ->
            val added = days.map { ChosenTime(it, time, note.trim()) }
            val times = (settings.chosenTimes - setOfNotNull(replacing) + added).distinct()
            settings.copy(chosenTimes = times.sortedWith(chosenTimeOrder))
        }

    fun delete(time: ChosenTime) = change { it.copy(chosenTimes = it.chosenTimes - time) }

    fun save(): Job = viewModelScope.launch {
        _state.value?.let { repository.save(it.settings) }
    }

    companion object {
        val Factory = factory(switching = false)

        fun factory(switching: Boolean) = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BeenAWhileApplication).container
                RemindersViewModel(container.reminderRepository, switching)
            }
        }
    }
}
