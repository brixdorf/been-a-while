// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.reminders

import java.time.DayOfWeek
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderRulesTest {
    // Monday 7 December 2026.
    private val monday = LocalDate.of(2026, 12, 7)
    private val thursday = monday.plusDays(3)
    private val sunday = monday.plusDays(6)

    private fun surprise(
        times: Int,
        vararg timesOfDay: TimeOfDay,
        quiet: QuietHours = QuietHours()
    ) = ReminderSettings(
        timesAWeek = times,
        timesOfDay = timesOfDay.toSet().ifEmpty { setOf(TimeOfDay.EVENINGS) },
        quietHours = quiet
    )

    private fun inABand(time: LocalTime, settings: ReminderSettings) =
        settings.timesOfDay.any { time >= it.start && time < it.end }

    @Test
    fun wholeWeek_hasAsManyAsAsked_onDifferentDays_inThatWeek() {
        for (times in ReminderSettings.TIMES_A_WEEK) {
            repeat(50) { seed ->
                val plan = planWeek(monday.atStartOfDay(), surprise(times), Random(seed))
                assertEquals(times, plan.size)
                assertEquals(times, plan.map { it.toLocalDate() }.distinct().size)
                assertTrue(plan.all { it.toLocalDate() in monday..sunday })
            }
        }
    }

    @Test
    fun timesFallInsideTheChosenTimesOfDay() {
        val settings = surprise(7, TimeOfDay.MORNINGS, TimeOfDay.AFTERNOON)
        repeat(200) { seed ->
            val plan = planWeek(monday.atStartOfDay(), settings, Random(seed))
            assertTrue(plan.all { inABand(it.toLocalTime(), settings) })
        }
    }

    @Test
    fun timesComeInOrder() {
        val plan = planWeek(monday.atStartOfDay(), surprise(5), Random(1))
        assertEquals(plan.sorted(), plan)
    }

    @Test
    fun neverInQuietHours_evenWhenTheyCoverPartOfABand() {
        // Quiet from 8 PM: only 6 to 8 PM is left of the evenings.
        val settings = surprise(7, TimeOfDay.EVENINGS, quiet = QuietHours(LocalTime.of(20, 0)))
        repeat(200) { seed ->
            val plan = planWeek(monday.atStartOfDay(), settings, Random(seed))
            assertEquals(7, plan.size)
            assertTrue(plan.all { it.toLocalTime() !in settings.quietHours })
            assertTrue(plan.all { it.toLocalTime() < LocalTime.of(20, 0) })
        }
    }

    @Test
    fun quietHoursCoveringEveryBand_planNothing() {
        val settings = surprise(3, quiet = QuietHours(LocalTime.of(17, 0), LocalTime.of(23, 0)))
        assertEquals(emptyList<LocalDateTime>(), planWeek(monday.atStartOfDay(), settings, Random))
    }

    @Test
    fun setUpMidWeek_plansTheRestOfTheWeek_withTheCountScaledToTheDaysLeft() {
        // Thursday morning: Thursday to Sunday, 4 days of 7, all with evening time left.
        val from = thursday.atTime(10, 0)
        repeat(50) { seed ->
            val seven = planWeek(from, surprise(7), Random(seed))
            assertEquals(4, seven.size)
            assertTrue(seven.all { it.toLocalDate() in thursday..sunday })
            // 3 x 4 / 7 = 1.7, rounded down.
            assertEquals(1, planWeek(from, surprise(3), Random(seed)).size)
            // 5 x 4 / 7 = 2.9, rounded down.
            assertEquals(2, planWeek(from, surprise(5), Random(seed)).size)
        }
    }

    @Test
    fun setUpMidWeek_alwaysAtLeastOne_whileATimeIsStillPossible() {
        // Sunday, 8 PM: the last evening still has time; 1 x 1 / 7 rounds down to 0.
        repeat(50) { seed ->
            val plan = planWeek(sunday.atTime(20, 0), surprise(1), Random(seed))
            assertEquals(1, plan.size)
            assertTrue(plan.single() > sunday.atTime(20, 0))
        }
        // Sunday, 10 PM: nothing is left this week.
        assertEquals(
            emptyList<LocalDateTime>(),
            planWeek(sunday.atTime(22, 0), surprise(7), Random)
        )
    }

    @Test
    fun aDayCountsAsLeftOnlyIfItsBandsStillHaveTime() {
        // Thursday 10 PM: the evening has passed, so Friday to Sunday, 3 days: 7 x 3 / 7 = 3.
        repeat(50) { seed ->
            val plan = planWeek(thursday.atTime(22, 0), surprise(7), Random(seed))
            assertEquals(3, plan.size)
            assertTrue(plan.none { it.toLocalDate() == thursday })
        }
    }

    /** Many moments, counts and times of day: the rules always hold. */
    @Test
    fun anyMoment_anySettings_theRulesHold() {
        val random = Random(42)
        val allTimesOfDay = TimeOfDay.entries
        repeat(2_000) {
            val from = monday.atStartOfDay().plusMinutes(random.nextLong(7L * 24 * 60))
            val timesOfDay = allTimesOfDay.filter { random.nextBoolean() }.ifEmpty { allTimesOfDay }
            val quiet = QuietHours(
                LocalTime.of(random.nextInt(18, 24), 0),
                LocalTime.of(random.nextInt(5, 13), 0)
            )
            val settings = surprise(random.nextInt(1, 8), *timesOfDay.toTypedArray(), quiet = quiet)
            val plan = planWeek(from, settings, Random(random.nextInt()))

            val daysLeft = (0..6).map { monday.plusDays(it.toLong()) }.count { day ->
                generateSequence(LocalTime.MIDNIGHT) { it.plusMinutes(1) }.take(24 * 60)
                    .any { time ->
                        inABand(time, settings) && time !in quiet && day.atTime(time) > from
                    }
            }
            val expected = if (daysLeft == 0) {
                0
            } else {
                (settings.timesAWeek * daysLeft / 7).coerceIn(1, daysLeft)
            }
            assertEquals("from $from, $settings", expected, plan.size)
            assertEquals(plan.size, plan.map { it.toLocalDate() }.distinct().size)
            assertTrue(plan.all { it > from && it.toLocalDate() <= sunday })
            assertTrue(plan.all { inABand(it.toLocalTime(), settings) })
            assertTrue(plan.all { it.toLocalTime() !in quiet })
        }
    }

    // I choose

    private val kolkata = ZoneId.of("Asia/Kolkata")
    private val tuesdayEvening = ChosenTime(setOf(TUESDAY), LocalTime.of(19, 30))
    private val thursdayEvening = ChosenTime(setOf(THURSDAY), LocalTime.of(20, 0))
    private val sundayMorning = ChosenTime(setOf(SUNDAY), LocalTime.of(11, 0))
    private val defaults = listOf(tuesdayEvening, thursdayEvening, sundayMorning)

    private fun at(date: LocalDate, hour: Int, minute: Int = 0, zone: ZoneId = kolkata) =
        date.atTime(hour, minute).atZone(zone)

    @Test
    fun nextTime_isTheEarliestComing() {
        assertEquals(at(monday.plusDays(1), 19, 30), nextChosenTime(defaults, at(monday, 9)))
        assertEquals(at(thursday, 20), nextChosenTime(defaults, at(thursday, 9)))
        assertEquals(at(sunday, 11), nextChosenTime(defaults, at(thursday, 21)))
    }

    @Test
    fun severalDays_comeOnEachOfThem() {
        val both = listOf(ChosenTime(setOf(TUESDAY, THURSDAY), LocalTime.of(19, 30)))
        val tuesday = at(monday.plusDays(1), 19, 30)
        val thursday = at(thursday, 19, 30)

        assertEquals(tuesday, nextChosenTime(both, at(monday, 9)))
        assertEquals(thursday, nextChosenTime(both, tuesday))
        assertEquals(tuesday.plusWeeks(1), nextChosenTime(both, thursday))
        assertEquals(thursday, latestChosenTime(both, at(sunday, 9)))
        assertEquals(tuesday, latestChosenTime(both, thursday.minusMinutes(1)))
    }

    @Test
    fun aWeeksCount_hasEachDay_butOverlapsOnce_andNoneInQuietHours() {
        assertEquals(4, ReminderSettings().chosenAWeek)
        assertEquals(0, slots().chosenAWeek)
        val weekdays = DayOfWeek.entries.take(5).toSet()
        val settings = slots(
            ChosenTime(weekdays, LocalTime.of(19, 30)),
            // Tuesday's is there already: only Saturday's is new.
            ChosenTime(setOf(TUESDAY, SATURDAY), LocalTime.of(19, 30), "After dinner"),
            ChosenTime(setOf(TUESDAY, SUNDAY), TimeOfDay.EVENINGS),
            ChosenTime(setOf(MONDAY, SUNDAY), LocalTime.of(23, 0))
        )
        assertEquals(5 + 1 + 2, settings.chosenAWeek)
    }

    @Test
    fun nextTime_laterToday_isToday_andOnTheMinute_isNextWeek() {
        assertEquals(
            at(thursday, 20),
            nextChosenTime(listOf(thursdayEvening), at(thursday, 19, 59))
        )
        assertEquals(
            at(thursday.plusWeeks(1), 20),
            nextChosenTime(listOf(thursdayEvening), at(thursday, 20))
        )
    }

    @Test
    fun nextTime_withNoTimes_isNone() {
        assertNull(nextChosenTime(emptyList(), at(monday, 9)))
    }

    @Test
    fun nextTime_acrossADaylightSavingChange_staysAtTheSameClockTime() {
        val london = ZoneId.of("Europe/London")
        // Clocks go forward at 1 AM on Sunday 28 March 2027.
        val saturday = LocalDate.of(2027, 3, 27)
        val next = nextChosenTime(listOf(sundayMorning), at(saturday, 12, zone = london))!!
        assertEquals(LocalDateTime.of(2027, 3, 28, 11, 0), next.toLocalDateTime())
        // 23 hours on the clock after Saturday noon, but only 22 pass: the clock skips one.
        assertEquals(Duration.ofHours(22), Duration.between(at(saturday, 12, zone = london), next))
        // A time that doesn't exist that night comes an hour later, as the clock jumps.
        val night = ChosenTime(setOf(SUNDAY), LocalTime.of(1, 30))
        assertEquals(
            LocalDateTime.of(2027, 3, 28, 2, 30),
            nextChosenTime(listOf(night), at(saturday, 12, zone = london))!!.toLocalDateTime()
        )
    }

    @Test
    fun nextTime_afterATimeZoneChange_isAtTheSameClockTimeInTheNewZone() {
        val tuesday = monday.plusDays(1)
        val inKolkata = at(tuesday, 12)
        assertEquals(at(tuesday, 19, 30), nextChosenTime(listOf(tuesdayEvening), inKolkata))
        // The same moment, with the phone now in New York: 1:30 AM there, Tuesday.
        val newYork = ZoneId.of("America/New_York")
        val inNewYork = inKolkata.withZoneSameInstant(newYork)
        assertEquals(
            at(tuesday, 19, 30, zone = newYork),
            nextChosenTime(listOf(tuesdayEvening), inNewYork)
        )
    }

    @Test
    fun latestTime_isTheMostRecentPassed() {
        assertEquals(at(thursday, 20), latestChosenTime(defaults, at(thursday, 21)))
        assertEquals(at(thursday, 20), latestChosenTime(defaults, at(thursday, 20)))
        assertEquals(
            at(sunday.minusWeeks(1), 11),
            latestChosenTime(defaults, at(monday, 9))
        )
        assertNull(latestChosenTime(emptyList(), at(monday, 9)))
    }

    // I choose, time slots

    private val thursdayEvenings = ChosenTime(setOf(THURSDAY), TimeOfDay.EVENINGS)

    private fun slots(vararg times: ChosenTime, quiet: QuietHours = QuietHours()) =
        ReminderSettings(ReminderStyle.CHOOSE, quietHours = quiet, chosenTimes = times.toList())

    @Test
    fun slots_comeOnTheirDay_insideTheSlot_outsideQuietHours() {
        val settings = slots(
            ChosenTime(setOf(MONDAY), TimeOfDay.MORNINGS),
            thursdayEvening,
            thursdayEvenings,
            // The same slot again, with a note, is still one reminder.
            thursdayEvenings.copy(note = "After dinner"),
            ChosenTime(setOf(SUNDAY), TimeOfDay.AFTERNOON),
            quiet = QuietHours(LocalTime.of(20, 0), LocalTime.of(10, 30))
        )
        val plans = List(300) { planSlots(monday.atStartOfDay(), settings, null, Random(it)) }

        plans.forEach { plan ->
            assertEquals(listOf(monday, thursday, sunday), plan.map { it.toLocalDate() })
            val (morning, evening, afternoon) = plan.map { it.toLocalTime() }
            assertTrue(morning >= LocalTime.of(10, 30) && morning < LocalTime.of(11, 0))
            assertTrue(evening >= LocalTime.of(18, 0) && evening < LocalTime.of(20, 0))
            assertTrue(afternoon >= LocalTime.of(12, 0) && afternoon < LocalTime.of(16, 0))
        }
        assertTrue(plans.map { it[1] }.distinct().size > 50)
    }

    @Test
    fun aSlotOnSeveralDays_comesOncePerDay_atItsOwnTime_alsoWhenTwoOverlap() {
        val settings = slots(
            ChosenTime(setOf(MONDAY, THURSDAY), TimeOfDay.EVENINGS),
            ChosenTime(setOf(THURSDAY, SUNDAY), TimeOfDay.EVENINGS, "After dinner")
        )
        val plans = List(50) { planSlots(monday.atStartOfDay(), settings, null, Random(it)) }

        plans.forEach { plan ->
            assertEquals(listOf(monday, thursday, sunday), plan.map { it.toLocalDate() })
        }
        assertTrue(plans.any { plan -> plan.distinctBy { it.toLocalTime() }.size > 1 })
        // Once Thursday's came, only Sunday's is left.
        assertEquals(
            listOf(sunday),
            plan(settings, thursday.atTime(20, 0), lastShown = thursday.atTime(19, 0))
                .map { it.toLocalDate() }
        )
    }

    @Test
    fun aSlotAllInQuietHours_neverComes() {
        val settings = slots(
            thursdayEvenings,
            quiet = QuietHours(LocalTime.of(18, 0), LocalTime.of(8, 0))
        )

        assertEquals(emptyList<LocalDateTime>(), plan(settings, monday.atStartOfDay()))
        assertTrue(settings.isQuiet(thursdayEvenings))
        assertFalse(slots().isQuiet(thursdayEvenings))
    }

    private fun plan(
        settings: ReminderSettings,
        from: LocalDateTime,
        lastShown: LocalDateTime? = null
    ) = planSlots(from, settings, lastShown, Random(1))

    @Test
    fun aSlotPlannedWhileItRuns_comesInWhatIsLeftOfIt_unlessItCameAlready() {
        val settings = slots(thursdayEvenings)
        val from = thursday.atTime(21, 28)

        assertEquals(listOf(thursday.atTime(21, 29)), plan(settings, from))
        assertEquals(
            emptyList<LocalDateTime>(),
            plan(settings, from, lastShown = thursday.atTime(18, 0))
        )
        // One in the morning was another reminder.
        assertEquals(1, plan(settings, from, lastShown = thursday.atTime(9, 0)).size)
        assertEquals(emptyList<LocalDateTime>(), plan(settings, thursday.atTime(21, 29)))
    }

    @Test
    fun exactTimes_leaveSlotsOut() {
        assertNull(nextChosenTime(listOf(thursdayEvenings), at(monday, 9)))
        assertNull(latestChosenTime(listOf(thursdayEvenings), at(monday, 9)))
        assertFalse(slots(thursdayEvenings).needExactAlarms)
        assertTrue(slots(thursdayEvenings, sundayMorning).needExactAlarms)
    }

    // Missed while the phone was off

    @Test
    fun missed_underTwoHoursAgo_shows() {
        val now = at(thursday, 20)
        assertTrue(showMissedReminder(now.minusMinutes(119).toInstant(), now, QuietHours()))
        assertTrue(showMissedReminder(now.toInstant(), now, QuietHours()))
    }

    @Test
    fun missed_twoHoursAgoOrMore_isSkipped() {
        val now = at(thursday, 20)
        assertFalse(showMissedReminder(now.minusHours(2).toInstant(), now, QuietHours()))
        assertFalse(showMissedReminder(now.minusDays(3).toInstant(), now, QuietHours()))
    }

    @Test
    fun missed_inQuietHours_isSkipped() {
        val now = at(thursday, 22, 15)
        assertFalse(showMissedReminder(now.minusMinutes(30).toInstant(), now, QuietHours()))
        val earlyMorning = at(thursday, 7, 59)
        assertFalse(showMissedReminder(earlyMorning.toInstant(), earlyMorning, QuietHours()))
        val eight = at(thursday, 8)
        assertTrue(showMissedReminder(eight.minusMinutes(5).toInstant(), eight, QuietHours()))
    }

    // Reminders-off banner

    @Test
    fun turnThemOn_asksAndroid_whileItsPopUpCanStillShow() {
        assertEquals(
            TurnOn.ASK,
            turnOn(permission = false, popUpCanShow = true, appNotifications = false)
        )
    }

    @Test
    fun turnThemOn_opensTheAppsSettings_whenThePopUpCantShow_orTheAppIsBlocked() {
        assertEquals(
            TurnOn.APP_SETTINGS,
            turnOn(permission = false, popUpCanShow = false, appNotifications = false)
        )
        assertEquals(
            TurnOn.APP_SETTINGS,
            turnOn(permission = true, popUpCanShow = false, appNotifications = false)
        )
    }

    @Test
    fun turnThemOn_opensTheChannelsPage_whenOnlyTheChannelIsOff() {
        assertEquals(
            TurnOn.CHANNEL_SETTINGS,
            turnOn(permission = true, popUpCanShow = false, appNotifications = true)
        )
    }

    @Test
    fun thePopUpCanShow_beforeEverAsking_andAfterOneNo() {
        assertTrue(popUpCanShow(asked = false, rationale = false))
        assertTrue(popUpCanShow(asked = true, rationale = true))
        // Asked, and no reason to explain: Android won't show it again.
        assertFalse(popUpCanShow(asked = true, rationale = false))
    }

    @Test
    fun backToSurpriseMe_movesToTimesOfDayWithRoomOutsideQuietHours() {
        val settings = ReminderSettings(
            style = ReminderStyle.CHOOSE,
            quietHours = QuietHours(LocalTime.of(17, 0), LocalTime.of(10, 0))
        )

        val surprise = settings.asSurprise()

        assertEquals(setOf(TimeOfDay.MORNINGS, TimeOfDay.AFTERNOON), surprise.timesOfDay)
        assertTrue(
            planWeek(LocalDate.of(2026, 12, 7).atStartOfDay(), surprise, Random(1)).size == 3
        )
        // With room already, the times of day stay.
        assertEquals(ReminderSettings(), ReminderSettings().asSurprise())
    }
}
