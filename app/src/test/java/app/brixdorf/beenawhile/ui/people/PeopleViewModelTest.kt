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
        lastReachOutAt = lastReachOutAt
    )

    private fun runWithViewModel(vararg people: Person, block: suspend (PeopleViewModel) -> Unit) =
        runTest {
            val viewModel = PeopleViewModel(FakePeopleRepository(people.toList()), clock)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.people.collect {}
            }
            block(viewModel)
        }

    @Test
    fun row_showsNameAndItsFirstLetter() =
        runWithViewModel(person(1, "Arjun Kapoor")) { viewModel ->
            val row = viewModel.people.value!!.single()

            assertEquals("Arjun Kapoor", row.displayName)
            assertEquals("Arjun", row.shortName)
            assertEquals("A", row.initial)
        }

    @Test
    fun lowercaseName_getsACapitalLetter() = runWithViewModel(person(1, "mom")) { viewModel ->
        assertEquals("M", viewModel.people.value!!.single().initial)
    }

    @Test
    fun personWithoutName_showsTheNumber_andTheFallbackPicture() =
        runWithViewModel(person(1, null)) { viewModel ->
            val row = viewModel.people.value!!.single()

            assertEquals("+44 7700 900123", row.displayName)
            assertEquals("+44 7700 900123", row.shortName)
            assertEquals(null, row.initial)
        }

    @Test
    fun blankName_countsAsNoName() = runWithViewModel(person(1, "  ")) { viewModel ->
        val row = viewModel.people.value!!.single()

        assertEquals("+44 7700 900123", row.displayName)
        assertEquals("+44 7700 900123", row.shortName)
        assertEquals(null, row.initial)
    }

    @Test
    fun spacesAroundTheName_areTrimmedFirst() = runWithViewModel(
        person(1, "  mom "),
        person(2, " Arjun Kapoor")
    ) { viewModel ->
        val rows = viewModel.people.value!!

        assertEquals(listOf("mom", "Arjun Kapoor"), rows.map { it.displayName })
        assertEquals(listOf("mom", "Arjun"), rows.map { it.shortName })
        assertEquals(listOf("M", "A"), rows.map { it.initial })
    }

    @Test
    fun nameNotStartingWithALetter_getsTheFallbackPicture() = runWithViewModel(
        person(1, "🌻 Nani"),
        person(2, "2nd floor neighbour")
    ) { viewModel ->
        assertEquals(listOf(null, null), viewModel.people.value!!.map { it.initial })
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
