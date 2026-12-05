// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.data.OfflinePeopleRepository
import app.brixdorf.beenawhile.data.local.BeenAWhileDatabase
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
class SampleDataTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-05T10:00:00Z"), ZoneOffset.UTC)
    private lateinit var database: BeenAWhileDatabase
    private lateinit var repository: OfflinePeopleRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            BeenAWhileDatabase::class.java
        ).setDriver(AndroidSQLiteDriver()).build()
        repository = OfflinePeopleRepository(database.personDao(), clock)
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun emptyDatabase_getsTheSamplePeople() = runTest {
        addSampleData(database, clock)

        val people = repository.observePeople().first()
        assertEquals(
            listOf("Mom", "Priya Sharma", "Arjun Kapoor", "Rohan Nair", "Sara D'Souza", null),
            people.map { it.name }
        )
        assertEquals(listOf(12, 6, 4, 2, 3, 0), people.map { it.reachOutCount })
    }

    @Test
    fun samplePeople_appearAllAtOnce() = runTest {
        val sizesSeen = mutableListOf<Int>()
        val watching = launch(Dispatchers.Default) {
            repository.observePeople().collect { synchronized(sizesSeen) { sizesSeen += it.size } }
        }
        // Waits until the list is being watched before adding anyone.
        withContext(Dispatchers.Default) {
            withTimeout(5_000) { while (synchronized(sizesSeen) { sizesSeen.isEmpty() }) delay(10) }
        }

        addSampleData(database, clock)
        withContext(Dispatchers.Default) {
            withTimeout(5_000) { while (synchronized(sizesSeen) { 6 !in sizesSeen }) delay(10) }
        }
        watching.cancel()

        assertTrue("List sizes seen: $sizesSeen", sizesSeen.all { it == 0 || it == 6 })
    }

    @Test
    fun secondStart_addsNothingMore() = runTest {
        addSampleData(database, clock)
        addSampleData(database, clock)

        assertEquals(6, repository.observePeople().first().size)
    }

    @Test
    fun afterRemovingEveryone_theyDoNotComeBack() = runTest {
        addSampleData(database, clock)
        repository.observePeople().first().forEach { repository.remove(it.id) }

        addSampleData(database, clock)

        assertEquals(0, repository.observePeople().first().size)
    }
}
