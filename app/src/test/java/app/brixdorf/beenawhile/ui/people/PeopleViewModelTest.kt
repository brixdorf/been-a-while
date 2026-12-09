// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.people

import app.brixdorf.beenawhile.MainDispatcherRule
import app.brixdorf.beenawhile.data.FakePeopleRepository
import app.brixdorf.beenawhile.data.Person
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PeopleViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    // 5 Dec 2026, 10:00 in India.
    private val clock = Clock.fixed(
        Instant.parse("2026-12-05T04:30:00Z"),
        ZoneId.of("Asia/Kolkata")
    )

    private fun person(
        id: Long,
        name: String?,
        reachOutCount: Int = 0,
        lastReachOutAt: Instant? = null
    ) = Person(
        id = id,
        name = name,
        phoneNumber = "+44 7700 900123",
        lookupKey = "key-$id",
        reachOutCount = reachOutCount,
        lastReachOutAt = lastReachOutAt,
        addedAt = Instant.parse("2026-11-28T09:00:00Z")
    )

    private fun runWithViewModel(vararg people: Person, block: suspend (PeopleViewModel) -> Unit) =
        runTest {
            val viewModel = PeopleViewModel(FakePeopleRepository(people.toList()), clock)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.people.collect {}
            }
            block(viewModel)
        }

    // Spaces around a name are trimmed first; a blank name counts as none, and then the number
    // shows; a name not starting with a letter gets the person icon (initial null).
    @Test
    fun names_giveTheShownName_theShortName_andTheLetter() = runWithViewModel(
        person(1, "Arjun Kapoor"),
        person(2, "mom"),
        person(3, null),
        person(4, "  "),
        person(5, "  mom "),
        person(6, " Arjun Kapoor"),
        person(7, "🌻 Nani"),
        person(8, "2nd floor neighbour")
    ) { viewModel ->
        val number = "+44 7700 900123"
        assertEquals(
            listOf(
                Triple("Arjun Kapoor", "Arjun", "A"),
                Triple("mom", "mom", "M"),
                Triple(number, number, null),
                Triple(number, number, null),
                Triple("mom", "mom", "M"),
                Triple("Arjun Kapoor", "Arjun", "A"),
                Triple("🌻 Nani", "🌻", null),
                Triple("2nd floor neighbour", "2nd", null)
            ),
            viewModel.people.value!!.map { Triple(it.displayName, it.shortName, it.initial) }
        )
    }

    @Test
    fun colours_goRoundTheFourPastels_byPerson() = runWithViewModel(
        person(1, "A"),
        person(2, "B"),
        person(5, "C")
    ) { viewModel ->
        // The first person added (id 1) gets sky, as in the spec.
        assertEquals(listOf(0, 1, 0), viewModel.people.value!!.map { it.colorIndex })
    }

    @Test
    fun reachOuts_carryCountAndHowLongAgo_inThePhonesTimeZone() = runWithViewModel(
        // 4 Dec 23:30 UTC is already 5 Dec in India.
        person(
            1,
            "Mom",
            reachOutCount = 12,
            lastReachOutAt = Instant.parse("2026-12-04T23:30:00Z")
        ),
        person(
            2,
            "Priya",
            reachOutCount = 6,
            lastReachOutAt = Instant.parse("2026-11-18T12:00:00Z")
        ),
        person(3, "Arjun")
    ) { viewModel ->
        val rows = viewModel.people.value!!

        assertEquals(listOf(12, 6, 0), rows.map { it.reachOutCount })
        assertEquals(listOf(TimeAgo.Today, TimeAgo.Days(17), null), rows.map { it.lastReachOut })
    }

    @Test
    fun remove_takesThePersonOffTheList() =
        runWithViewModel(person(1, "Mom"), person(2, "Arjun")) { viewModel ->
            viewModel.remove(2)

            assertEquals(listOf("Mom"), viewModel.people.value!!.map { it.displayName })
        }
}
