// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.today

import java.time.LocalDate
import java.time.LocalTime
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RevealRoundsTest {
    private val today = LocalDate.parse("2026-12-09")

    /** Always draws [ticket], so the weighted pick is known. */
    private class FixedRandom(private val ticket: Int) : Random() {
        override fun nextBits(bitCount: Int) = error("not used")

        override fun nextInt(until: Int) = ticket
    }

    @Test
    fun weight_isOnePlusDaysSince_upToSixty() {
        assertEquals(1, revealWeight(today, today))
        assertEquals(2, revealWeight(today.minusDays(1), today))
        assertEquals(24, revealWeight(today.minusDays(23), today))
        assertEquals(60, revealWeight(today.minusDays(59), today))
        assertEquals(60, revealWeight(today.minusDays(60), today))
        assertEquals(60, revealWeight(today.minusYears(3), today))
    }

    @Test
    fun weight_afterTheClockWentBack_isOne() {
        assertEquals(1, revealWeight(today.plusDays(2), today))
    }

    @Test
    fun evening_startsAtFivePm() {
        assertFalse(isEvening(LocalTime.parse("00:00")))
        assertFalse(isEvening(LocalTime.parse("16:59")))
        assertTrue(isEvening(LocalTime.parse("17:00")))
        assertTrue(isEvening(LocalTime.parse("23:59")))
    }

    @Test
    fun pick_givesEachPersonTicketsByWeight() {
        val people = listOf(Candidate(1, 1), Candidate(2, 60), Candidate(3, 5))

        fun pickWith(ticket: Int) = RevealRounds(FixedRandom(ticket)).pick(people, onScreen = null)

        assertEquals(1L, pickWith(0))
        assertEquals(2L, pickWith(1))
        assertEquals(2L, pickWith(60))
        assertEquals(3L, pickWith(61))
        assertEquals(3L, pickWith(65))
    }

    @Test
    fun pick_comesUpInProportionToWeight() {
        val rounds = RevealRounds(Random(7))
        val people = listOf(Candidate(1, 1), Candidate(2, 3))

        val picks = List(40_000) { rounds.pick(people, onScreen = null) }

        assertEquals(0.75, picks.count { it == 2L } / 40_000.0, 0.01)
    }

    @Test
    fun pickAgain_showsEveryoneOnceBeforeAnyoneTwice() {
        val people = (1L..7L).map { Candidate(it, it.toInt() * 8) }
        repeat(200) { seed ->
            val rounds = RevealRounds(Random(seed))
            var onScreen = rounds.pick(people, onScreen = null)
            val round = mutableListOf(onScreen)
            repeat(6) {
                onScreen = rounds.pick(people, onScreen)
                round += onScreen
            }
            assertEquals((1L..7L).toSet(), round.toSet())
        }
    }

    @Test
    fun newRound_neverStartsWithThePersonOnScreen_andShowsEveryoneAgain() {
        val people = (1L..4L).map { Candidate(it, 60) }
        repeat(200) { seed ->
            val rounds = RevealRounds(Random(seed))
            var onScreen = rounds.pick(people, onScreen = null)
            repeat(3) { onScreen = rounds.pick(people, onScreen) }
            val lastOfRound = onScreen

            val nextRound = mutableListOf<Long>()
            repeat(4) {
                onScreen = rounds.pick(people, onScreen)
                nextRound += onScreen
            }

            assertNotEquals(lastOfRound, nextRound.first())
            assertEquals((1L..4L).toSet(), nextRound.toSet())
        }
    }

    @Test
    fun twoPeople_pickAgain_takesTurns() {
        val people = listOf(Candidate(1, 1), Candidate(2, 60))
        val rounds = RevealRounds(Random(3))
        var onScreen = rounds.pick(people, onScreen = null)

        repeat(10) {
            val next = rounds.pick(people, onScreen)
            assertNotEquals(onScreen, next)
            onScreen = next
        }
    }

    @Test
    fun revealFromTheStart_beginsANewRound() {
        val people = listOf(Candidate(1, 1), Candidate(2, 1))
        // Ticket 0 is always the first one still to be shown.
        val rounds = RevealRounds(FixedRandom(0))

        assertEquals(1L, rounds.pick(people, onScreen = null))
        assertEquals(1L, rounds.pick(people, onScreen = null))
        assertEquals(2L, rounds.pick(people, onScreen = 1))
    }

    @Test
    fun someoneAddedMidRound_canComeUp_andSomeoneRemovedNever() {
        val rounds = RevealRounds(FixedRandom(0))
        val first = rounds.pick(listOf(Candidate(1, 1), Candidate(2, 1)), onScreen = null)

        val next = rounds.pick(listOf(Candidate(3, 1), Candidate(1, 1)), onScreen = first)

        assertEquals(1L, first)
        assertEquals(3L, next)
    }

    @Test
    fun ring_upToSeven_showsEveryoneInOrder() {
        val people = (1..7).toList()

        assertEquals(people, ringOf(people, picked = 4, Random(1)))
    }

    @Test
    fun ring_overSeven_showsSevenDifferentPeople_includingWhoWillBePicked() {
        val people = (1..20).toList()
        repeat(200) { seed ->
            val picked = people[seed % 20]
            val ring = ringOf(people, picked, Random(seed))

            assertEquals(7, ring.size)
            assertEquals(7, ring.toSet().size)
            assertTrue(picked in ring)
        }
    }

    @Test
    fun ring_overSeven_isARandomSeven_notTheFirstSevenAdded() {
        val people = (1..20).toList()
        val seen = (0 until 200).flatMap { ringOf(people, picked = null, Random(it)) }.toSet()

        assertEquals(people.toSet(), seen)
        assertEquals(7, ringOf(people, picked = null, Random(3)).toSet().size)
    }
}
