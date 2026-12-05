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
    fun people_comeInTheOrderTheyWereAdded() = runTest {
        addPerson("Priya Sharma", "2026-11-29T09:00:00Z")
        addPerson("Mom", "2026-11-28T09:00:00Z")
        addPerson("Arjun Kapoor", "2026-11-30T09:00:00Z")

        val names = repository.observePeople().first().map { it.name }

        assertEquals(listOf("Mom", "Priya Sharma", "Arjun Kapoor"), names)
    }

    @Test
    fun person_carriesReachOutCountAndLastTime() = runTest {
        val mom = addPerson("Mom", "2026-11-28T09:00:00Z")
        addReachOut(mom, "2026-12-01T18:00:00Z")
        addReachOut(mom, "2026-12-03T18:00:00Z", ReachOutMethod.WHATSAPP)
        addReachOut(mom, "2026-12-02T18:00:00Z")

        val person = repository.observePeople().first().single()

        assertEquals(3, person.reachOutCount)
        assertEquals(Instant.parse("2026-12-03T18:00:00Z"), person.lastReachOutAt)
    }

    @Test
    fun reachOuts_countOnlyForTheirOwnPerson() = runTest {
        val mom = addPerson("Mom", "2026-11-28T09:00:00Z")
        val arjun = addPerson("Arjun Kapoor", "2026-11-29T09:00:00Z")
        addPerson("Priya Sharma", "2026-11-30T09:00:00Z")
        addReachOut(mom, "2026-12-01T18:00:00Z")
        addReachOut(mom, "2026-12-03T18:00:00Z")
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
    }

    @Test
    fun peopleAddedAtTheSameMoment_keepTheOrderTheyWereSaved() = runTest {
        addPerson("Zara", "2026-11-28T09:00:00Z")
        addPerson("Aarav", "2026-11-28T09:00:00Z")
        addPerson("Meera", "2026-11-28T09:00:00Z")

        val names = repository.observePeople().first().map { it.name }

        assertEquals(listOf("Zara", "Aarav", "Meera"), names)
    }

    @Test
    fun personWithoutReachOuts_hasZeroCountAndNoLastTime() = runTest {
        addPerson("Mom", "2026-11-28T09:00:00Z")

        val person = repository.observePeople().first().single()

        assertEquals(0, person.reachOutCount)
        assertEquals(null, person.lastReachOutAt)
    }

    @Test
    fun personWithoutName_keepsNumber() = runTest {
        addPerson(null, "2026-11-28T09:00:00Z")

        val person = repository.observePeople().first().single()

        assertEquals(null, person.name)
        assertEquals("+44 7700 900001", person.phoneNumber)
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
    }

    @Test
    fun remove_recordsWhenItHappened() = runTest {
        val mom = addPerson("Mom", "2026-11-28T09:00:00Z")

        repository.remove(mom)

        assertEquals(now.toEpochMilli(), readLong("SELECT removedAt FROM person WHERE id = $mom"))
    }

    private fun picked(
        name: String?,
        number: String = "+44 7700 900001",
        key: String = "key-$name"
    ) = PickedContact(lookupKey = key, name = name, phoneNumber = number)

    @Test
    fun person_carriesTheirContactsLookupKey() = runTest {
        addPerson("Mom", "2026-11-28T09:00:00Z")

        assertEquals("key-Mom", repository.observePeople().first().single().lookupKey)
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

    // A merged contact gets a new lookup key and the old one disappears from the phone.
    @Test
    fun save_matchesByNumber_whenTheirOldContactIsGone() = runTest {
        val mom = addPerson("Mom", "2026-11-28T09:00:00Z")
        addReachOut(mom, "2026-12-01T18:00:00Z")

        repository.save(
            listOf(picked("Mum", "+44 7700-900 001", key = "key-merged")),
            contactKeys = setOf("key-merged", "key-Dad")
        )

        val person = repository.observePeople().first().single()
        assertEquals(mom, person.id)
        assertEquals("Mum", person.name)
        assertEquals("key-merged", person.lookupKey)
        assertEquals(1, person.reachOutCount)
        assertEquals(1L, readLong("SELECT COUNT(*) FROM person"))
    }

    @Test
    fun save_bringsBackSomeoneRemoved_byNumber_whenTheirOldContactIsGone() = runTest {
        val mom = addPerson("Mom", "2026-11-28T09:00:00Z")
        repository.remove(mom)

        repository.save(
            listOf(picked("Mom", key = "key-merged")),
            contactKeys = setOf("key-merged")
        )

        assertEquals(mom, repository.observePeople().first().single().id)
    }

    // Mom and Dad saved with the same home number are two people.
    @Test
    fun save_sameNumber_whileTheirContactIsStillThere_addsANewPerson() = runTest {
        addPerson("Mom", "2026-11-28T09:00:00Z")

        repository.save(
            listOf(picked("Dad")),
            contactKeys = setOf("key-Mom", "key-Dad")
        )

        assertEquals(listOf("Mom", "Dad"), repository.observePeople().first().map { it.name })
    }

    // The one-by-one screen can't see the phone's contacts, so it never matches by number.
    @Test
    fun save_withoutTheContactsList_neverMatchesByNumber() = runTest {
        addPerson("Mom", "2026-11-28T09:00:00Z")

        repository.save(listOf(picked("Mum", key = "key-merged")))

        assertEquals(listOf("Mom", "Mum"), repository.observePeople().first().map { it.name })
    }

    @Test
    fun save_twoNewContactsSharingANumber_areBothAdded() = runTest {
        repository.save(
            listOf(picked("Mom"), picked("Dad")),
            contactKeys = setOf("key-Mom", "key-Dad")
        )

        assertEquals(listOf("Mom", "Dad"), repository.observePeople().first().map { it.name })
    }

    @Test
    fun save_numberMatch_prefersSomeoneStillOnTheList() = runTest {
        val old = addPerson("Mom (old)", "2026-11-27T09:00:00Z")
        repository.remove(old)
        val mom = addPerson("Mom", "2026-11-28T09:00:00Z")

        repository.save(
            listOf(picked("Mum", key = "key-merged")),
            contactKeys = setOf("key-merged")
        )

        assertEquals(mom, repository.observePeople().first().single().id)
        assertEquals(2L, readLong("SELECT COUNT(*) FROM person"))
    }
}
