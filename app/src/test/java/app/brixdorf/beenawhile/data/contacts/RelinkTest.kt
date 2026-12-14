// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data.contacts

import android.app.Application
import android.net.Uri
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.data.OfflinePeopleRepository
import app.brixdorf.beenawhile.data.PickedContact
import app.brixdorf.beenawhile.data.local.BeenAWhileDatabase
import app.brixdorf.beenawhile.ui.picker.FakeContactsSource
import app.brixdorf.beenawhile.ui.picker.contact
import java.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RelinkTest {
    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Application>(),
        BeenAWhileDatabase::class.java
    ).setDriver(AndroidSQLiteDriver()).build()
    private val people = OfflinePeopleRepository(database.personDao(), Clock.systemUTC())
    private val contacts = FakeContactsSource()
    private var mayRead = true
    private val relink = Relink(people, contacts, { a, b -> a == b }, { mayRead })

    @After
    fun tearDown() = database.close()

    private suspend fun link(personId: Long, key: String, name: String, number: String): Boolean? {
        contacts.picked = PickedContact(key, name, number)
        return relink.link(personId, Uri.EMPTY)
    }

    private suspend fun addMomAndRohan() = people.save(
        listOf(PickedContact("mom", "Mom", "111", id = 1), PickedContact("ro", "Ro", "222", id = 2))
    )

    private suspend fun rohan() = people.observePeople().first()[1]

    @Test
    fun link_takesTheNewContactsNameAndNumber_butNotOneSomeoneElseHas() = runTest {
        addMomAndRohan()

        assertEquals(false, link(2, "mom", "Mom", "111"))
        assertEquals(true, link(2, "new-ro", "Rohan N", "444"))

        assertEquals(
            listOf(2L, "new-ro", "Rohan N", "444"),
            rohan().run { listOf(id, lookupKey, name, phoneNumber) }
        )
    }

    @Test
    fun theWhatsAppNumber_staysOnlyIfTheNewContactHasIt() = runTest {
        addMomAndRohan()
        contacts.contacts = listOf(
            contact("Both", "444", "999", key = "both"),
            contact("One", "555", key = "one")
        )
        people.setNumbers(2, "222", "999")

        link(2, "both", "Both", "444")
        assertEquals("999", rohan().whatsAppNumber)
        // Picked for calls too: one number again.
        link(2, "both", "Both", "999")
        assertEquals(null, rohan().whatsAppNumber)

        people.setNumbers(2, "444", "999")
        link(2, "one", "One", "555")
        assertEquals(null, rohan().whatsAppNumber)
    }

    @Test
    fun withoutThePermission_theWhatsAppNumberStaysOnlyWithTheSameContact() = runTest {
        mayRead = false
        addMomAndRohan()
        people.setNumbers(2, "222", "999")

        link(2, "ro", "Ro", "333")
        assertEquals("333" to "999", rohan().run { phoneNumber to whatsAppNumber })

        link(2, "other", "Other", "555")
        assertEquals("555" to null, rohan().run { phoneNumber to whatsAppNumber })
    }
}
