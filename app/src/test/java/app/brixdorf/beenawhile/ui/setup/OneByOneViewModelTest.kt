// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.setup

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.MainDispatcherRule
import app.brixdorf.beenawhile.data.FakePeopleRepository
import app.brixdorf.beenawhile.data.FakeSetupRepository
import app.brixdorf.beenawhile.data.KnownPerson
import app.brixdorf.beenawhile.data.PickedContact
import app.brixdorf.beenawhile.ui.picker.FakeContactsSource
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Robolectric, for Uri.
@RunWith(AndroidJUnit4::class)
class OneByOneViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val mom = PickedContact("k-mom", "Mom", "+44 7700 900001")
    private val priya = PickedContact("k-priya", "Priya Sharma", "+44 7700 900002")
    private val uri: Uri = Uri.parse("content://com.android.contacts/data/phones/42")

    private val contacts = FakeContactsSource()
    private var people = FakePeopleRepository()
    private val setup = FakeSetupRepository()

    private fun viewModel(inSetup: Boolean = true) =
        OneByOneViewModel(contacts, people, setup, inSetup)

    private fun OneByOneViewModel.pick(contact: PickedContact?) {
        contacts.picked = contact
        onPicked(uri)
    }

    @Test
    fun startsEmpty() {
        val viewModel = viewModel()

        assertEquals(emptyList<PickedContact>(), viewModel.added.value)
        assertFalse(viewModel.chooserMissing.value)
    }

    @Test
    fun picking_addsThePerson_inTheOrderPicked() = runTest {
        val viewModel = viewModel()

        viewModel.pick(mom)
        viewModel.pick(priya)

        assertEquals(listOf(mom.copy(id = 1), priya.copy(id = 2)), viewModel.added.value)
    }

    @Test
    fun cancellingTheChooser_addsNobody() = runTest {
        val viewModel = viewModel()

        viewModel.onPicked(null)
        viewModel.pick(null)

        assertEquals(emptyList<PickedContact>(), viewModel.added.value)
    }

    @Test
    fun pickingSomeoneAgain_keepsThemOnce_withTheNumberPickedLast() = runTest {
        val viewModel = viewModel()
        val momsWork = mom.copy(phoneNumber = "+44 20 7946 0001")

        viewModel.pick(mom)
        viewModel.pick(priya)
        viewModel.pick(momsWork)

        assertEquals(listOf(momsWork.copy(id = 1), priya.copy(id = 2)), viewModel.added.value)
    }

    @Test
    fun remove_takesThemOff() = runTest {
        val viewModel = viewModel()
        viewModel.pick(mom)
        viewModel.pick(priya)

        viewModel.remove("k-mom")

        assertEquals(listOf(priya.copy(id = 2)), viewModel.added.value)
    }

    // Avatar colours come from ids, so each person keeps theirs here and on Your people.
    @Test
    fun ids_followEveryoneEverAdded_andStayWhenSomeoneAboveIsRemoved() = runTest {
        people = FakePeopleRepository(
            known = listOf(
                KnownPerson(4, "k-dad", "+44 7700 900004", onList = true),
                KnownPerson(9, "k-old", "+44 7700 900009", onList = false)
            )
        )
        val viewModel = viewModel()
        val sara = PickedContact("k-sara", "Sara D'Souza", "+44 7700 900005")
        viewModel.pick(mom)
        viewModel.pick(priya)
        viewModel.pick(sara)

        viewModel.remove("k-priya")

        assertEquals(listOf(10L, 12L), viewModel.added.value.map { it.id })
    }

    @Test
    fun someoneAddedBefore_keepsTheirOwnId() = runTest {
        people = FakePeopleRepository(
            known = listOf(KnownPerson(3, "k-mom", "+44 7700 900001", onList = false))
        )
        val viewModel = viewModel()

        viewModel.pick(priya)
        viewModel.pick(mom)

        assertEquals(listOf(4L, 3L), viewModel.added.value.map { it.id })
    }

    @Test
    fun noChooserApp_saysSo() = runTest {
        val viewModel = viewModel()

        viewModel.onChooserMissing()
        assertTrue(viewModel.chooserMissing.value)
    }

    @Test
    fun finish_inSetup_savesEveryone_andMarksSetupDone() = runTest {
        val viewModel = viewModel(inSetup = true)
        viewModel.pick(mom)
        viewModel.pick(priya)

        viewModel.finish()

        assertEquals(
            listOf(
                FakePeopleRepository.Saved(listOf(mom.copy(id = 1), priya.copy(id = 2)), emptySet())
            ),
            people.saved
        )
        assertTrue(setup.setupDone.value)
        assertEquals(OneByOneViewModel.Done.Finished, viewModel.done.value)
    }

    @Test
    fun finish_fromYourPeople_savesWithoutTouchingSetup() = runTest {
        val viewModel = viewModel(inSetup = false)
        viewModel.pick(mom)

        viewModel.finish()

        assertEquals(
            listOf(FakePeopleRepository.Saved(listOf(mom.copy(id = 1)), emptySet())),
            people.saved
        )
        assertFalse(setup.setupDone.value)
        assertEquals(OneByOneViewModel.Done.Finished, viewModel.done.value)
    }

    // Contacts allowed in Settings: whoever was added is kept, and the picker takes over.
    @Test
    fun switchToPicker_savesWhoWasAdded_butSetupGoesOn() = runTest {
        val viewModel = viewModel(inSetup = true)
        viewModel.pick(mom)

        viewModel.switchToPicker()

        assertEquals(
            listOf(FakePeopleRepository.Saved(listOf(mom.copy(id = 1)), emptySet())),
            people.saved
        )
        assertFalse(setup.setupDone.value)
        assertEquals(OneByOneViewModel.Done.ToPicker, viewModel.done.value)
    }

    @Test
    fun switchToPicker_withNobodyAdded_savesNothing() = runTest {
        val viewModel = viewModel()

        viewModel.switchToPicker()

        assertEquals(emptyList<FakePeopleRepository.Saved>(), people.saved)
        assertEquals(OneByOneViewModel.Done.ToPicker, viewModel.done.value)
    }
}
