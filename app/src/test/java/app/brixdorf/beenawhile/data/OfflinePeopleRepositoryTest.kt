// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.data.local.BeenAWhileDatabase
import app.brixdorf.beenawhile.data.local.PersonEntity
import app.brixdorf.beenawhile.data.local.ReachOutEntity
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflinePeopleRepositoryTest {
    private val now = Instant.parse("2026-12-05T10:00:00Z")
    private lateinit var database: BeenAWhileDatabase
    private lateinit var repository: OfflinePeopleRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            BeenAWhileDatabase::class.java
        ).setDriver(AndroidSQLiteDriver()).build()
        repository = OfflinePeopleRepository(database.personDao(), Clock.fixed(now, ZoneOffset.UTC))
    }

    @After
    fun tearDown() = database.close()

    private suspend fun addPerson(name: String?, addedAt: String): Long =
        database.personDao().insertPerson(
            PersonEntity(
                name = name,
                phoneNumber = "+44 7700 900001",
                lookupKey = "key-$name",
                addedAt = Instant.parse(addedAt).toEpochMilli()
            )
        )

    private suspend fun addReachOut(
        personId: Long,
        at: String,
        method: ReachOutMethod = ReachOutMethod.CALL
    ) {
        database.personDao().insertReachOut(
            ReachOutEntity(
                personId = personId,
                at = Instant.parse(at).toEpochMilli(),
                method = method
            )
        )
    }

    private suspend fun readLong(sql: String): Long = database.useReaderConnection { connection ->
        connection.usePrepared(sql) {
            it.step()
            it.getLong(0)
        }
    }

    @Test
    fun people_comeInTheOrderTheyWereAdded_thenInTheOrderSaved() = runTest {
        addPerson("Priya Sharma", "2026-11-29T09:00:00Z")
        addPerson("Mom", "2026-11-28T09:00:00Z")
        addPerson("Arjun Kapoor", "2026-11-30T09:00:00Z")
        addPerson("Zara", "2026-11-28T09:00:00Z")
        addPerson("Aarav", "2026-11-28T09:00:00Z")

        val names = repository.observePeople().first().map { it.name }

        assertEquals(listOf("Mom", "Zara", "Aarav", "Priya Sharma", "Arjun Kapoor"), names)
    }

    @Test
    fun reachOuts_countOnlyForTheirOwnPerson_withTheLatestTime() = runTest {
        val mom = addPerson("Mom", "2026-11-28T09:00:00Z")
        val arjun = addPerson("Arjun Kapoor", "2026-11-29T09:00:00Z")
        addPerson("Priya Sharma", "2026-11-30T09:00:00Z")
        addReachOut(mom, "2026-12-03T18:00:00Z", ReachOutMethod.WHATSAPP)
        addReachOut(mom, "2026-12-01T18:00:00Z")
        addReachOut(arjun, "2026-11-30T18:00:00Z")

        val people = repository.observePeople().first()

        assertEquals(listOf(2, 1, 0), people.map { it.reachOutCount })
        assertEquals(
            listOf(
                Instant.parse("2026-12-03T18:00:00Z"),
                Instant.parse("2026-11-30T18:00:00Z"),
                null
            ),
            people.map { it.lastReachOutAt }
        )
        assertEquals(
            listOf("2026-11-28T09:00:00Z", "2026-11-29T09:00:00Z", "2026-11-30T09:00:00Z")
                .map(Instant::parse),
            people.map { it.addedAt }
        )
    }

    @Test
    fun remove_takesPersonOffTheList_butKeepsTheirReachOuts() = runTest {
        val mom = addPerson("Mom", "2026-11-28T09:00:00Z")
        val arjun = addPerson("Arjun Kapoor", "2026-11-29T09:00:00Z")
        addReachOut(mom, "2026-12-01T18:00:00Z")
        addReachOut(arjun, "2026-12-02T18:00:00Z")
        addReachOut(arjun, "2026-12-03T18:00:00Z")

        repository.remove(arjun)

        assertEquals(listOf("Mom"), repository.observePeople().first().map { it.name })
        assertEquals(3L, readLong("SELECT COUNT(*) FROM reach_out"))
        assertEquals(now.toEpochMilli(), readLong("SELECT removedAt FROM person WHERE id = $arjun"))
    }

    @Test
    fun addReachOut_savesItNow_andItComesOutOldestFirst() = runTest {
        val mom = addPerson("Mom", "2026-11-28T09:00:00Z")
        addReachOut(mom, "2026-12-01T18:00:00Z")

        val id = repository.addReachOut(mom, ReachOutMethod.WHATSAPP)

        assertEquals(
            listOf(
                ReachOut(1, mom, Instant.parse("2026-12-01T18:00:00Z"), ReachOutMethod.CALL),
                ReachOut(id, mom, now, ReachOutMethod.WHATSAPP)
            ),
            repository.observeReachOuts().first()
        )
    }

    @Test
    fun deleteReachOut_deletesOnlyThatOne() = runTest {
        val mom = addPerson("Mom", "2026-11-28T09:00:00Z")
        addReachOut(mom, "2026-12-01T18:00:00Z")
        val id = repository.addReachOut(mom, ReachOutMethod.CALL)

        repository.deleteReachOut(id)

        assertEquals(listOf(1L), repository.observeReachOuts().first().map { it.id })
        assertEquals(1, repository.observePeople().first().single().reachOutCount)
    }

    private fun picked(
        name: String?,
        number: String = "+44 7700 900001",
        key: String = "key-$name",
        previousKey: String? = null
    ) = PickedContact(key, name, number, previousLookupKey = previousKey)

    @Test
    fun save_withAnId_savesTheNewPersonUnderIt() = runTest {
        addPerson("Mom", "2026-11-28T09:00:00Z")

        repository.save(listOf(picked("Zara").copy(id = 7)))

        assertEquals(listOf(1L, 7L), repository.observePeople().first().map { it.id })
    }

    @Test
    fun save_addsNewPeople_afterThoseAlreadyThere_inTheOrderGiven() = runTest {
        addPerson("Mom", "2026-11-28T09:00:00Z")

        repository.save(listOf(picked("Zara", "+44 7700 900002"), picked(null, "+44 7700 900003")))

        val people = repository.observePeople().first()
        assertEquals(listOf("Mom", "Zara", null), people.map { it.name })
        assertEquals("+44 7700 900002", people[1].phoneNumber)
        assertEquals("key-null", people[2].lookupKey)
        assertEquals(now.toEpochMilli(), readLong("SELECT addedAt FROM person WHERE name = 'Zara'"))
    }

    @Test
    fun save_bringsBackSomeoneRemoved_withTheirReachOutsAndNewNumber() = runTest {
        val arjun = addPerson("Arjun Kapoor", "2026-11-28T09:00:00Z")
        addReachOut(arjun, "2026-12-01T18:00:00Z")
        addReachOut(arjun, "2026-12-02T18:00:00Z")
        repository.remove(arjun)

        repository.save(listOf(picked("Arjun K", "+44 7700 900099", key = "key-Arjun Kapoor")))

        val person = repository.observePeople().first().single()
        assertEquals(arjun, person.id)
        assertEquals("Arjun K", person.name)
        assertEquals("+44 7700 900099", person.phoneNumber)
        assertEquals(2, person.reachOutCount)
        assertEquals(1L, readLong("SELECT COUNT(*) FROM person"))
    }

    @Test
    fun save_forSomeoneAlreadyOnTheList_updatesThem_withoutAddingThemTwice() = runTest {
        val mom = addPerson("Mom", "2026-11-28T09:00:00Z")

        repository.save(listOf(picked("Mom", "+44 7700 900042")))

        val person = repository.observePeople().first().single()
        assertEquals(mom, person.id)
        assertEquals("+44 7700 900042", person.phoneNumber)
        assertEquals(
            Instant.parse("2026-11-28T09:00:00Z").toEpochMilli(),
            readLong("SELECT addedAt FROM person")
        )
    }

    @Test
    fun save_removesByLookupKey_keepingReachOuts_andRemovalTime() = runTest {
        addPerson("Mom", "2026-11-28T09:00:00Z")
        val arjun = addPerson("Arjun Kapoor", "2026-11-29T09:00:00Z")
        addReachOut(arjun, "2026-12-01T18:00:00Z")

        repository.save(add = listOf(picked("Zara")), remove = setOf("key-Arjun Kapoor"))

        assertEquals(listOf("Mom", "Zara"), repository.observePeople().first().map { it.name })
        assertEquals(1L, readLong("SELECT COUNT(*) FROM reach_out"))
        assertEquals(now.toEpochMilli(), readLong("SELECT removedAt FROM person WHERE id = $arjun"))
    }

    @Test
    fun save_showsEveryoneAtOnce() = runTest {
        val sizesSeen = mutableListOf<Int>()
        val watching = launch(Dispatchers.Default) {
            repository.observePeople().collect { synchronized(sizesSeen) { sizesSeen += it.size } }
        }
        withContext(Dispatchers.Default) {
            withTimeout(5_000) { while (synchronized(sizesSeen) { sizesSeen.isEmpty() }) delay(10) }
        }

        repository.save((1..5).map { picked("Person $it") })
        withContext(Dispatchers.Default) {
            withTimeout(5_000) { while (synchronized(sizesSeen) { 5 !in sizesSeen }) delay(10) }
        }
        watching.cancel()

        assertTrue("List sizes seen: $sizesSeen", sizesSeen.all { it == 0 || it == 5 })
    }

    // The picker found a merged contact (new lookup key) to be this person.
    @Test
    fun save_withTheirOldKey_takesOverThatPerson_withTheNewKey() = runTest {
        val mom = addPerson("Mom", "2026-11-28T09:00:00Z")
        addReachOut(mom, "2026-12-01T18:00:00Z")

        repository.save(
            listOf(picked("Mum", "+91 98765 43210", key = "key-merged", previousKey = "key-Mom"))
        )

        val person = repository.observePeople().first().single()
        assertEquals(mom, person.id)
        assertEquals("Mum", person.name)
        assertEquals("+91 98765 43210", person.phoneNumber)
        assertEquals("key-merged", person.lookupKey)
        assertEquals(1, person.reachOutCount)
        assertEquals(1L, readLong("SELECT COUNT(*) FROM person"))
    }

    @Test
    fun save_withTheirOldKey_bringsBackSomeoneRemoved() = runTest {
        val mom = addPerson("Mom", "2026-11-28T09:00:00Z")
        repository.remove(mom)

        repository.save(listOf(picked("Mom", key = "key-merged", previousKey = "key-Mom")))

        assertEquals(mom, repository.observePeople().first().single().id)
    }

    // Mom and Dad saved with the same home number are two people.
    @Test
    fun save_sameNumber_differentContact_addsANewPerson() = runTest {
        addPerson("Mom", "2026-11-28T09:00:00Z")

        repository.save(listOf(picked("Dad"), picked("Nani")))

        assertEquals(
            listOf("Mom", "Dad", "Nani"),
            repository.observePeople().first().map { it.name }
        )
    }

    @Test
    fun setNumbers_keepsAWhatsAppNumberApart_untilThereIsOneAgain() = runTest {
        val mom = addPerson("Mom", "2026-11-28T09:00:00Z")
        addPerson("Dad", "2026-11-29T09:00:00Z")
        suspend fun numbers() = repository.observePeople().first()
            .map { it.phoneNumber to it.whatsAppNumber }
        val dad = "+44 7700 900001" to null

        repository.setNumbers(mom, "+44 7700 900002", "+44 7700 900003")
        assertEquals(listOf("+44 7700 900002" to "+44 7700 900003", dad), numbers())

        repository.setNumbers(mom, "+44 7700 900002", null)
        assertEquals(listOf("+44 7700 900002" to null, dad), numbers())
    }

    // The picker says the number chosen there is for calls and WhatsApp.
    @Test
    fun save_keepsTheWhatsAppNumber_unlessAnotherNumberIsChosen() = runTest {
        val mom = addPerson("Mom", "2026-11-28T09:00:00Z")
        repository.setNumbers(mom, "+44 7700 900001", "+44 7700 900003")
        suspend fun whatsApp() = repository.observePeople().first().single().whatsAppNumber

        repository.remove(mom)
        repository.save(listOf(picked("Mom")))
        assertEquals("+44 7700 900003", whatsApp())

        // The same contact after a merge, its number written differently.
        repository.save(listOf(picked("Mom", "07700 900001", "key-new", previousKey = "key-Mom")))
        assertEquals("+44 7700 900003", whatsApp())

        repository.save(listOf(picked("Mom", "+44 7700 900042", "key-new")))
        assertEquals(null, whatsApp())
    }

    @Test
    fun knownPeople_isEveryoneEverAdded_onTheListFirst() = runTest {
        val old = addPerson("Old friend", "2026-11-27T09:00:00Z")
        repository.remove(old)
        addPerson("Mom", "2026-11-28T09:00:00Z")

        assertEquals(
            listOf(
                KnownPerson(2, "key-Mom", "+44 7700 900001", onList = true),
                KnownPerson(old, "key-Old friend", "+44 7700 900001", onList = false)
            ),
            repository.knownPeople()
        )
    }

    @Test
    fun firstAddedAt_countsRemovedPeople() = runTest {
        assertEquals(null, repository.firstAddedAt())
        val first = addPerson("Mom", "2026-06-01T08:00:00Z")
        addPerson("Priya", "2026-06-03T08:00:00Z")
        repository.remove(first)

        assertEquals(Instant.parse("2026-06-01T08:00:00Z"), repository.firstAddedAt())
    }
}
