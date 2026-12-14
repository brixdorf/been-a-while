// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.setup

import app.brixdorf.beenawhile.MainDispatcherRule
import app.brixdorf.beenawhile.data.FakeReminderRepository
import app.brixdorf.beenawhile.reminders.ChosenTime
import app.brixdorf.beenawhile.reminders.ReminderSettings
import app.brixdorf.beenawhile.reminders.ReminderStyle
import app.brixdorf.beenawhile.reminders.TimeOfDay
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RemindersViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeReminderRepository()

    private fun viewModel() = RemindersViewModel(repository)

    private val RemindersViewModel.settings get() = state.value!!.settings

    private val sevenThirty = LocalTime.of(19, 30)

    @Test
    fun startsWithWhatWasSaved() {
        val saved = ReminderSettings(style = ReminderStyle.CHOOSE, timesAWeek = 6)
        repository.settings.value = saved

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

    @Test
    fun eachDayTicked_becomesItsOwnReminder_inWeekOrder() {
        val viewModel = viewModel()

        viewModel.saveTimes(
            null,
            listOf(WEDNESDAY, MONDAY).map { ChosenTime(it, sevenThirty, "After dinner") }
        )

        assertEquals(
            listOf(
                ChosenTime(MONDAY, sevenThirty, "After dinner"),
                ChosenTime(TUESDAY, sevenThirty),
                ChosenTime(WEDNESDAY, sevenThirty, "After dinner"),
                ChosenTime(THURSDAY, LocalTime.of(20, 0)),
                ChosenTime(SUNDAY, LocalTime.of(11, 0))
            ),
            viewModel.settings.chosenTimes
        )
    }

    @Test
    fun editing_replacesTheTime_withOnePerDayTicked() {
        val viewModel = viewModel()
        val thursday = ChosenTime(THURSDAY, LocalTime.of(20, 0))

        viewModel.saveTimes(
            thursday,
            listOf(FRIDAY, THURSDAY).map { ChosenTime(it, LocalTime.of(18, 0)) }
        )

        assertEquals(
            listOf(
                ChosenTime(TUESDAY, sevenThirty),
                ChosenTime(THURSDAY, LocalTime.of(18, 0)),
                ChosenTime(FRIDAY, LocalTime.of(18, 0)),
                ChosenTime(SUNDAY, LocalTime.of(11, 0))
            ),
            viewModel.settings.chosenTimes
        )
    }

    @Test
    fun deleting_removesOnlyThatTime() {
        val viewModel = viewModel()

        viewModel.delete(ChosenTime(TUESDAY, sevenThirty))

        assertEquals(listOf(THURSDAY, SUNDAY), viewModel.settings.chosenTimes.map { it.day })
    }

    @Test
    fun continue_savesTheSettings() = runTest {
        val viewModel = viewModel()
        viewModel.setStyle(ReminderStyle.CHOOSE)
        viewModel.changeTimesAWeek(1)

        viewModel.save().join()

        assertEquals(
            ReminderSettings(style = ReminderStyle.CHOOSE, timesAWeek = 4),
            repository.settings.value
        )
    }

    // Spec screen 44: nothing is empty, and 47: times set before come back.
    @Test
    fun switchingToIChoose_startsWithAsManyTimesAsSurpriseMeHad_onlyTheFirstTime() {
        repository.settings.value = ReminderSettings(timesAWeek = 5)
        val first = RemindersViewModel(repository, switching = true)
        assertEquals(5, first.state.value!!.startedWith)
        assertEquals(5, first.settings.chosenTimes.map { it.day }.distinct().size)
        assertEquals(ReminderStyle.SURPRISE, repository.settings.value.style)

        first.delete(first.settings.chosenTimes.first())
        first.save()
        repository.settings.value = repository.settings.value.asSurprise()
        val again = RemindersViewModel(repository, switching = true)

        assertEquals(null, again.state.value!!.startedWith)
        assertEquals(first.settings, again.settings)
    }
}
