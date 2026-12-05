// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.picker

import app.brixdorf.beenawhile.MainDispatcherRule
import app.brixdorf.beenawhile.data.FakePeopleRepository
import app.brixdorf.beenawhile.data.FakeSetupRepository
import app.brixdorf.beenawhile.data.Person
import app.brixdorf.beenawhile.data.PickedContact
import app.brixdorf.beenawhile.data.contacts.Contact
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PickerViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val anita = contact("Anita Nair", "+91 99887 66554")
    private val arjun = contact("Arjun Kapoor", "+91 98765 43210", "+91 80 4123 9876")
    private val jose = contact("José Silva", "+351 912 345 678")
    private val meera = contact("Meera Khanna")
    private val mom = contact("Mom", "+44 7700 900001")
    private val all = listOf(anita, arjun, jose, meera, mom)

    private val people = FakePeopleRepository()
    private val setup = FakeSetupRepository()

    private fun person(id: Long, c: Contact, number: String) = Person(
        id = id,
        name = c.name,
        phoneNumber = number,
        lookupKey = c.lookupKey,
        reachOutCount = 0,
        lastReachOutAt = null
    )

    private fun run(
        contacts: List<Contact> = all,
        current: List<Person> = emptyList(),
        inSetup: Boolean = true,
        block: suspend (PickerViewModel, FakePeopleRepository) -> Unit
    ) = runTest {
        val repository = FakePeopleRepository(current)
        val viewModel = PickerViewModel(
            FakeContactsSource(contacts),
            repository,
            setup,
            inSetup,
            workDispatcher = mainDispatcherRule.dispatcher
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.items.collect {}
        }
        block(viewModel, repository)
    }

    private fun PickerViewModel.titles() = items.value!!.map {
        when (it) {
            is PickerItem.Heading -> "# ${it.title}"
            is PickerItem.Row -> it.contact.name ?: it.contact.numbers.first().number
        }
    }

    @Test
    fun contacts_showUnderTheirHeadings_inOrder() = run { viewModel, _ ->
        assertEquals(
            listOf(
                "# A",
                "Anita Nair",
                "Arjun Kapoor",
                "# J",
                "José Silva",
                "# M",
                "Meera Khanna",
                "Mom"
            ),
            viewModel.titles()
        )
    }

    @Test
    fun rows_haveTheFirstLetter_andAPastelInTurn() = run { viewModel, _ ->
        val rows = viewModel.items.value!!.filterIsInstance<PickerItem.Row>()

        assertEquals(listOf("A", "A", "J", "M", "M"), rows.map { it.initial })
        assertEquals(listOf(0, 1, 2, 3, 0), rows.map { it.colorIndex })
    }

    @Test
    fun contactWithoutAName_hasNoLetter() =
        run(listOf(contact(null, "+44 7700 900009", key = "k-x"))) {
                viewModel,
                _
            ->
            assertNull((viewModel.items.value!!.last() as PickerItem.Row).initial)
        }

    @Test
    fun nothingIsPickedAtFirst_inSetup() = run { viewModel, _ ->
        assertEquals(emptyMap<String, String>(), viewModel.picked.value)
    }

    @Test
    fun fromYourPeople_currentPeopleStartTicked_withTheirNumbers() = run(
        current = listOf(person(1, arjun, "+91 80 4123 9876"), person(2, mom, "+44 7700 900001")),
        inSetup = false
    ) { viewModel, _ ->
        assertEquals(
            mapOf("k-Arjun Kapoor" to "+91 80 4123 9876", "k-Mom" to "+44 7700 900001"),
            viewModel.picked.value
        )
    }

    @Test
    fun tickingAContactWithOneNumber_picksIt_andTickingAgainUnpicks() = run { viewModel, _ ->
        viewModel.toggle(mom)
        assertEquals(mapOf("k-Mom" to "+44 7700 900001"), viewModel.picked.value)

        viewModel.toggle(mom)
        assertEquals(emptyMap<String, String>(), viewModel.picked.value)
    }

    @Test
    fun contactWithoutANumber_cannotBePicked() = run { viewModel, _ ->
        viewModel.toggle(meera)

        assertEquals(emptyMap<String, String>(), viewModel.picked.value)
        assertNull(viewModel.numberChoice.value)
    }

    @Test
    fun contactWithSeveralNumbers_asksWhichOne_withTheDefaultChosen() = run { viewModel, _ ->
        viewModel.toggle(arjun)

        assertEquals(NumberChoice(arjun, "+91 98765 43210"), viewModel.numberChoice.value)
        assertEquals(emptyMap<String, String>(), viewModel.picked.value)

        viewModel.chooseNumber("+91 80 4123 9876")
        assertNull(viewModel.numberChoice.value)
        assertEquals(mapOf("k-Arjun Kapoor" to "+91 80 4123 9876"), viewModel.picked.value)
    }

    @Test
    fun closingTheNumberQuestion_leavesTheContactUnticked() = run { viewModel, _ ->
        viewModel.toggle(arjun)

        viewModel.dismissNumberChoice()

        assertNull(viewModel.numberChoice.value)
        assertEquals(emptyMap<String, String>(), viewModel.picked.value)
    }

    @Test
    fun theChosenNumber_isRemembered_whenTickedAgain() = run { viewModel, _ ->
        viewModel.toggle(arjun)
        viewModel.chooseNumber("+91 80 4123 9876")
        viewModel.toggle(arjun)

        viewModel.toggle(arjun)

        assertEquals("+91 80 4123 9876", viewModel.numberChoice.value!!.preselected)
    }

    @Test
    fun aCurrentPersonsNumber_isTheOneChosen_whenTickedAgain() = run(
        current = listOf(person(1, arjun, "+91 80 4123 9876")),
        inSetup = false
    ) { viewModel, _ ->
        viewModel.toggle(arjun)

        viewModel.toggle(arjun)

        assertEquals("+91 80 4123 9876", viewModel.numberChoice.value!!.preselected)
    }

    @Test
    fun search_ignoresCapitalsAndAccents_andKeepsHeadingsWithMatches() = run { viewModel, _ ->
        viewModel.onQueryChange("JOSE")
        assertEquals(listOf("# J", "José Silva"), viewModel.titles())

        viewModel.onQueryChange("na")
        assertEquals(listOf("# A", "Anita Nair", "# M", "Meera Khanna"), viewModel.titles())

        viewModel.onQueryChange("nobody")
        assertEquals(emptyList<String>(), viewModel.titles())

        viewModel.onQueryChange("")
        assertEquals(8, viewModel.titles().size)
    }

    @Test
    fun search_keepsTheTicks() = run { viewModel, _ ->
        viewModel.toggle(mom)

        viewModel.onQueryChange("anita")

        assertEquals(mapOf("k-Mom" to "+44 7700 900001"), viewModel.picked.value)
    }

    @Test
    fun saveInSetup_addsThePicksInListOrder_andFinishesSetup() = run { viewModel, repository ->
        viewModel.toggle(mom)
        viewModel.toggle(anita)

        viewModel.save()

        assertEquals(
            listOf(
                FakePeopleRepository.Saved(
                    add = listOf(
                        PickedContact("k-Anita Nair", "Anita Nair", "+91 99887 66554"),
                        PickedContact("k-Mom", "Mom", "+44 7700 900001")
                    ),
                    remove = emptySet()
                )
            ),
            repository.saved
        )
        assertTrue(setup.setupDone.first())
        assertTrue(viewModel.saved.value)
    }

    @Test
    fun saveFromYourPeople_addsNewAndChanged_removesUnticked_andLeavesSetupAlone() = run(
        current = listOf(
            person(1, arjun, "+91 98765 43210"),
            person(2, mom, "+44 7700 900001"),
            person(3, anita, "+91 99887 66554")
        ),
        inSetup = false
    ) { viewModel, repository ->
        viewModel.toggle(arjun) // untick
        viewModel.toggle(arjun) // tick again, with a new number
        viewModel.chooseNumber("+91 80 4123 9876")
        viewModel.toggle(mom) // untick
        viewModel.toggle(jose) // new

        viewModel.save()

        assertEquals(
            listOf(
                FakePeopleRepository.Saved(
                    add = listOf(
                        PickedContact("k-Arjun Kapoor", "Arjun Kapoor", "+91 80 4123 9876"),
                        PickedContact("k-José Silva", "José Silva", "+351 912 345 678")
                    ),
                    remove = setOf("k-Mom")
                )
            ),
            repository.saved
        )
        assertEquals(false, setup.setupDone.first())
        assertTrue(viewModel.saved.value)
    }

    @Test
    fun peopleNotInContacts_areLeftAlone() = run(
        current = listOf(person(9, contact("Gone", "+1", key = "k-gone"), "+1")),
        inSetup = false
    ) { viewModel, repository ->
        viewModel.toggle(mom)

        viewModel.save()

        assertEquals(emptySet<String>(), repository.saved.single().remove)
    }

    @Test
    fun searchingFiveThousandContacts_isQuick() {
        val entries = pickerEntries(manyContacts(5_000))
        repeat(5) { pickerItems(entries, "name 012") }

        val times = List(20) {
            val start = System.nanoTime()
            pickerItems(entries, "name 012")
            (System.nanoTime() - start) / 1_000_000.0
        }.sorted()

        // Well under one 16 ms frame, and it runs off the main thread anyway.
        assertTrue("Median ${times[10]} ms", times[10] < 8.0)
    }

    // So someone whose contact was merged into another is matched by number, not added twice.
    @Test
    fun save_givesEveryContactOnThePhone() = run { viewModel, repository ->
        viewModel.toggle(mom)

        viewModel.save()

        assertEquals(listOf(all.map { it.lookupKey }.toSet()), repository.savedContactKeys)
    }
}
