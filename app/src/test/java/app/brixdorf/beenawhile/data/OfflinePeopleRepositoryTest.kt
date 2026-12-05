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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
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
}
