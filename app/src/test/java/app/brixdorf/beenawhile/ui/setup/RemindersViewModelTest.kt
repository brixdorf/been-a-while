// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.setup

import app.brixdorf.beenawhile.MainDispatcherRule
import app.brixdorf.beenawhile.data.FakeReminderRepository
import app.brixdorf.beenawhile.reminders.ChosenTime
import app.brixdorf.beenawhile.reminders.ReminderSettings
import app.brixdorf.beenawhile.reminders.ReminderStyle
import app.brixdorf.beenawhile.reminders.TimeOfDay
import java.time.Clock
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import kotlin.random.Random
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test

class RemindersViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeReminderRepository()

    // Thursday 10 December 2026.
    private val clock =
        Clock.fixed(Instant.parse("2026-12-10T09:00:00Z"), ZoneId.of("Europe/London"))

    private fun viewModel() = RemindersViewModel(repository, clock, Random(1))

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
    fun theSampleWeek_followsTheSettings_andShuffleDrawsAnother() {
        val viewModel = viewModel()
        assertEquals(3, viewModel.state.value!!.sample.size)
        viewModel.changeTimesAWeek(2)
        val sample = viewModel.state.value!!.sample
        assertEquals(5, sample.map { it.dayOfWeek }.distinct().size)

        viewModel.shuffle()

        assertNotEquals(sample, viewModel.state.value!!.sample)
        assertEquals(5, viewModel.state.value!!.sample.size)
    }

    @Test
    fun eachDayTicked_becomesItsOwnReminder_inWeekOrder() {
        val viewModel = viewModel()

        viewModel.saveTimes(null, setOf(WEDNESDAY, MONDAY), sevenThirty, "  After dinner ")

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

        viewModel.saveTimes(thursday, setOf(FRIDAY, THURSDAY), LocalTime.of(18, 0), "")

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
}
