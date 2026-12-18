// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.person

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.FakeAnalytics
import app.brixdorf.beenawhile.MainDispatcherRule
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.data.MemorySettings
import app.brixdorf.beenawhile.data.MilestoneRepository
import app.brixdorf.beenawhile.data.NoteRepository
import app.brixdorf.beenawhile.data.Person
import app.brixdorf.beenawhile.data.PickedContact
import app.brixdorf.beenawhile.data.ReachOutMethod
import app.brixdorf.beenawhile.data.ReachOutMethod.CALL
import app.brixdorf.beenawhile.data.ReachOutMethod.WHATSAPP
import app.brixdorf.beenawhile.data.TestClock
import app.brixdorf.beenawhile.data.contacts.Relink
import app.brixdorf.beenawhile.data.reachOuts
import app.brixdorf.beenawhile.data.testPeople
import app.brixdorf.beenawhile.ui.picker.FakeContactsSource
import app.brixdorf.beenawhile.ui.picker.contact
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.random.Random
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PersonViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    // 9 Dec 2026, 10:00 in India.
    private val now = Instant.parse("2026-12-09T04:30:00Z")
    private val clock = Clock.fixed(now, ZoneId.of("Asia/Kolkata"))

    private fun person(id: Long, name: String, whatsApp: String? = null) = Person(
        id = id,
        name = name,
        phoneNumber = "111",
        lookupKey = "k-$name",
        reachOutCount = 0,
        lastReachOutAt = null,
        // Already 1 Jan 2026 in India.
        addedAt = Instant.parse("2025-12-31T20:00:00Z"),
        whatsAppNumber = whatsApp
    )

    private val peopleClock = TestClock(now)
    private val people =
        testPeople(listOf(person(1, "Mom"), person(2, "Arjun")), clock = peopleClock)
    private val milestones = MilestoneRepository(MemorySettings())
    private val contacts =
        FakeContactsSource(listOf(contact("Arjun", "111", "222", "333"), contact("Mom", "111")))
    private var mayRead = true

    private fun viewModel(id: Long = 2) = PersonViewModel(
        id,
        people,
        NoteRepository(MemorySettings()),
        milestones,
        contacts,
        Relink(people, contacts, { a, b -> a == b }, { mayRead }),
        { a, b -> a == b },
        { mayRead },
        clock,
        Random(1),
        FakeAnalytics()
    )

    private suspend fun reachedOut(personId: Long, daysAgo: Long, method: ReachOutMethod) {
        peopleClock.now = now.minus(Duration.ofDays(daysAgo))
        people.addReachOut(personId, method)
        peopleClock.now = now
    }

    private val PersonViewModel.shown get() = state.value!!

    @Test
    fun card_countsOnlyTheirReachOuts() = runTest {
        reachedOut(2, 60, CALL)
        reachedOut(1, 40, CALL)
        reachedOut(2, 19, CALL)
        reachedOut(2, 9, WHATSAPP)
        reachedOut(1, 2, CALL)

        val state = viewModel().shown

        assertEquals(41, state.longestGap)
        assertEquals(WHATSAPP, state.lastMethod)
        assertEquals("2026-01-01", state.addedOn.toString())
    }

    @Test
    fun longestGap_waitsForTwoReachOutsOnDifferentDays() = runTest {
        val viewModel = viewModel()
        assertNull(viewModel.shown.longestGap)
        reachedOut(2, 0, CALL)
        reachedOut(2, 0, CALL)
        assertNull(viewModel.shown.longestGap)
    }

    @Test
    fun missing_whenTheContactIsGone_orASavedNumberIsntInIt() {
        val viewModel = viewModel()
        assertFalse(viewModel.shown.missing)

        contacts.contacts = listOf(contact("Arjun", "222"))
        viewModel.onResume()
        assertTrue(viewModel.shown.missing)
        // The number can be changed to one the contact has.
        assertTrue(viewModel.shown.canChangeNumbers)
        viewModel.setNumber(CALL, "222")
        assertFalse(viewModel.shown.missing)

        viewModel.setNumber(WHATSAPP, "999")
        assertTrue(viewModel.shown.missing)
        viewModel.useOneNumber()
        assertFalse(viewModel.shown.missing)

        contacts.contacts = emptyList()
        viewModel.onResume()
        assertTrue(viewModel.shown.missing)
        assertFalse(viewModel.shown.canChangeNumbers)
        assertFalse("Nothing is removed on its own", viewModel.gone.value)
    }

    @Test
    fun withoutThePermission_nobodyIsMissing() {
        mayRead = false
        contacts.contacts = emptyList()
        val state = viewModel().shown

        assertFalse(state.missing)
        assertNull(state.numbers)
        assertTrue(state.canChangeNumbers)
    }

    @Test
    fun aNameChangedInContacts_changesHere() {
        val viewModel = viewModel()
        contacts.contacts = listOf(contact("Arjun K", "111", key = "k-Arjun"))

        viewModel.onResume()

        assertEquals("Arjun K", viewModel.shown.person.displayName)
    }

    @Test
    fun theSameNumberForBoth_isOneNumberAgain() {
        val viewModel = viewModel()
        fun numbers() = viewModel.shown.run { phoneNumber to whatsAppNumber }

        viewModel.setNumber(WHATSAPP, "222")
        assertEquals("111" to "222", numbers())
        viewModel.setNumber(CALL, "333")
        assertEquals("333" to "222", numbers())
        viewModel.setNumber(WHATSAPP, "333")
        assertEquals("333" to null, numbers())

        viewModel.setNumber(WHATSAPP, "111")
        viewModel.setNumber(CALL, "111")
        assertEquals("111" to null, numbers())

        viewModel.setNumber(WHATSAPP, "222")
        viewModel.useOneNumber()
        assertEquals("111" to null, numbers())
    }

    @Test
    fun numberChoice_startsOnTheOneInUse() {
        val viewModel = viewModel()
        fun preselected(method: ReachOutMethod): String? {
            viewModel.openNumbers(method)
            return (viewModel.sheet.value as PersonSheet.Number).preselected
        }

        assertEquals("111", preselected(WHATSAPP))
        viewModel.setNumber(WHATSAPP, "222")
        assertEquals("222", preselected(WHATSAPP))
        assertEquals("111", preselected(CALL))

        contacts.contacts = listOf(contact("Arjun", "444"))
        viewModel.onResume()
        assertNull(preselected(CALL))
    }

    @Test
    fun aNumberFromAndroidsChooser_mustBeTheirs() {
        mayRead = false
        val viewModel = viewModel()

        contacts.picked = PickedContact("k-Mom", "Mom", "777")
        viewModel.onNumberPicked(WHATSAPP, Uri.EMPTY)
        assertEquals(R.string.person_other_contact, viewModel.message.value)
        assertNull(viewModel.shown.whatsAppNumber)

        contacts.picked = PickedContact("k-Arjun", "Arjun", "222")
        viewModel.onNumberPicked(WHATSAPP, Uri.EMPTY)
        assertEquals("222", viewModel.shown.whatsAppNumber)
        assertEquals(PersonSheet.Edit, viewModel.sheet.value)
    }

    @Test
    fun relink_toSomeoneElsesContact_saysSo() {
        val viewModel = viewModel()
        contacts.picked = PickedContact("k-Mom", "Mom", "111")

        viewModel.onRelinked(Uri.EMPTY)

        assertEquals(R.string.restored_taken, viewModel.message.value)
        assertEquals(
            listOf("k-Mom", "k-Arjun"),
            runBlocking { people.knownPeople() }.map { it.lookupKey }
        )
    }

    @Test
    fun comingBack_offersUndo_andShowsTheNote_untilUndone() {
        val viewModel = viewModel()
        val opened = mutableListOf<String>()
        viewModel.setNumber(WHATSAPP, "222")

        viewModel.reachOut(WHATSAPP) { opened.add(it) }
        assertEquals(listOf("222"), opened)
        assertEquals(2L, people.reachOuts.single().personId)
        assertNull(viewModel.shown.note)
        assertNull(viewModel.undo.value)

        viewModel.onResume()
        assertNotNull(viewModel.shown.note)
        assertNotNull(viewModel.undo.value)

        viewModel.closeUndo(undo = true)
        assertNull(viewModel.shown.note)
        assertTrue(people.reachOuts.isEmpty())
    }

    @Test
    fun aMilestone_showsInPlaceOfTheNote_beforeUndo() = runTest {
        repeat(9) { reachedOut(1, 9L - it, CALL) }
        val viewModel = viewModel()

        viewModel.reachOut(CALL) { true }
        viewModel.onResume()
        assertEquals(10, viewModel.milestone.value)
        assertNull(viewModel.undo.value)

        viewModel.closeMilestone()
        assertNotNull(viewModel.undo.value)
        assertNull(viewModel.shown.note)
    }

    @Test
    fun remove_makesThePersonGone() {
        val viewModel = viewModel()
        assertFalse(viewModel.gone.value)

        viewModel.remove()

        assertTrue(viewModel.gone.value)
    }
}
