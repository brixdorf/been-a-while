// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.today

import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlin.random.Random

/** Someone the reveal can land on, and how likely they are to come up. */
data class Candidate(val id: Long, val weight: Int)

/** The most a person's weight can reach: 60, about two months without a reach-out. */
const val MAX_REVEAL_WEIGHT = 60

/**
 * 1 plus the calendar days since [since] (their last reach-out, or when they were added), at
 * most [MAX_REVEAL_WEIGHT], so people not reached for longest come up more often.
 */
fun revealWeight(since: LocalDate, today: LocalDate): Int =
    (1 + ChronoUnit.DAYS.between(since, today)).coerceIn(1, MAX_REVEAL_WEIGHT.toLong()).toInt()

/** The ring shows at most this many people. */
const val RING_SIZE = 7

/**
 * Who sits round the ring: everyone, in order, up to [RING_SIZE]; with more, a random
 * [RING_SIZE] in random places, always including [picked].
 */
fun <T> ringOf(people: List<T>, picked: T?, random: Random): List<T> {
    if (people.size <= RING_SIZE) return people
    val others = people.filter { it != picked }.shuffled(random)
    val ring = if (picked == null) others.take(RING_SIZE) else others.take(RING_SIZE - 1) + picked
    return ring.shuffled(random)
}

/** From 5 PM the question asks about tonight instead of today. */
fun isEvening(time: LocalTime): Boolean = time.hour >= 17

/**
 * Picks people at random by weight. Within a round nobody comes up twice; once everyone has,
 * a new round starts, but never with the person on screen.
 */
class RevealRounds(private val random: Random) {
    private val shown = mutableSetOf<Long>()

    /**
     * Picks from [candidates] (never empty). [onScreen] is the person showing now, or null for
     * a reveal from the start, which begins a new round.
     */
    fun pick(candidates: List<Candidate>, onScreen: Long?): Long {
        if (onScreen == null) shown.clear()
        var choices = candidates.filter { it.id !in shown }
        if (choices.isEmpty()) {
            shown.clear()
            choices = candidates.filter { it.id != onScreen }
        }
        return weighted(choices).also { shown += it }
    }

    private fun weighted(choices: List<Candidate>): Long {
        var ticket = random.nextInt(choices.sumOf { it.weight })
        for (candidate in choices) {
            ticket -= candidate.weight
            if (ticket < 0) return candidate.id
        }
        error("A ticket is always below the total weight")
    }
}
