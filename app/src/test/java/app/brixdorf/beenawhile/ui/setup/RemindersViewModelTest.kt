// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.setup

import app.brixdorf.beenawhile.MainDispatcherRule
import app.brixdorf.beenawhile.data.MemorySettings
import app.brixdorf.beenawhile.data.ReminderRepository
import app.brixdorf.beenawhile.data.now
import app.brixdorf.beenawhile.reminders.ChosenTime
import app.brixdorf.beenawhile.reminders.ReminderSettings
import app.brixdorf.beenawhile.reminders.ReminderStyle
import app.brixdorf.beenawhile.reminders.TimeOfDay
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalTime
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RemindersViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = ReminderRepository(MemorySettings())

    private fun viewModel() = RemindersViewModel(repository, repository::save)

    private val RemindersViewModel.settings get() = state.value!!.settings

    private val sevenThirty = LocalTime.of(19, 30)

    @Test
    fun startsWithWhatWasSaved() {
        val saved = ReminderSettings(style = ReminderStyle.CHOOSE, timesAWeek = 6)
        runBlocking { repository.save(saved) }

        assertEquals(saved, viewModel().settings)
    }

    @Test
    fun timesAWeek_staysFromOneToSeven() {
        val viewModel = viewModel()
        repeat(10) { viewModel.changeTimesAWeek(1) }
        assertEquals(7, viewModel.settings.timesAWeek)
        repeat(10) { viewModel.changeTimesAWeek(-1) }
        assertEquals(1, viewModel.settings.timesAWeek)
    }

    @Test
    fun timesOfDay_turnOnAndOff_butNeverAllOff() {
        val viewModel = viewModel()
        viewModel.toggle(TimeOfDay.MORNINGS)
        assertEquals(setOf(TimeOfDay.MORNINGS, TimeOfDay.EVENINGS), viewModel.settings.timesOfDay)
        viewModel.toggle(TimeOfDay.EVENINGS)
        viewModel.toggle(TimeOfDay.MORNINGS)
        assertEquals(setOf(TimeOfDay.MORNINGS), viewModel.settings.timesOfDay)
    }

    private val weekdayEvenings = ChosenTime(setOf(TUESDAY, THURSDAY), sevenThirty)
    private val saturday = ChosenTime(setOf(SATURDAY), LocalTime.of(11, 0))
    private val sunday = ChosenTime(setOf(SUNDAY), LocalTime.of(18, 0))

    @Test
    fun severalDays_areOneReminder_inWeekOrderByItsFirstDay() {
        val viewModel = viewModel()
        val added = ChosenTime(setOf(SATURDAY, WEDNESDAY), sevenThirty, "After dinner")

        viewModel.saveTime(null, added)

        assertEquals(
            listOf(weekdayEvenings, added, saturday, sunday),
            viewModel.settings.chosenTimes
        )
    }

    @Test
    fun editing_replacesTheReminder_andTheSameOneTwiceIsKeptOnce() {
        val viewModel = viewModel()
        val changed = ChosenTime(setOf(MONDAY, FRIDAY), LocalTime.of(18, 0))

        viewModel.saveTime(saturday, changed)
        assertEquals(listOf(changed, weekdayEvenings, sunday), viewModel.settings.chosenTimes)

        viewModel.saveTime(null, changed.copy(days = setOf(FRIDAY, MONDAY)))
        assertEquals(listOf(changed, weekdayEvenings, sunday), viewModel.settings.chosenTimes)
    }

    @Test
    fun deleting_removesOnlyThatReminder() {
        val viewModel = viewModel()

        viewModel.delete(weekdayEvenings)

        assertEquals(listOf(saturday, sunday), viewModel.settings.chosenTimes)
    }

    @Test
    fun continue_savesTheSettings() = runTest {
        val viewModel = viewModel()
        viewModel.setStyle(ReminderStyle.CHOOSE)
        viewModel.changeTimesAWeek(1)

        viewModel.save().join()

        assertEquals(
            ReminderSettings(style = ReminderStyle.CHOOSE, timesAWeek = 4),
            repository.settings.now()
        )
    }

    // Spec screen 44: nothing is empty, and 47: times set before come back.
    @Test
    fun switchingToIChoose_startsWithTheSuggestions_onlyTheFirstTime() {
        runBlocking { repository.save(ReminderSettings(timesAWeek = 5, chosenTimes = emptyList())) }
        val first = RemindersViewModel(repository, repository::save, switching = true)
        assertEquals(true, first.state.value!!.suggested)
        assertEquals(listOf(weekdayEvenings, saturday, sunday), first.settings.chosenTimes)
        assertEquals(ReminderStyle.SURPRISE, repository.settings.now().style)

        first.delete(saturday)
        first.save()
        runBlocking { repository.save(repository.settings.now().asSurprise()) }
        val again = RemindersViewModel(repository, repository::save, switching = true)

        assertEquals(false, again.state.value!!.suggested)
        assertEquals(first.settings, again.settings)
    }
}
