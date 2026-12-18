// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import app.brixdorf.beenawhile.data.local.BeenAWhileDatabase
import app.brixdorf.beenawhile.data.local.PersonEntity
import app.brixdorf.beenawhile.data.local.ReachOutEntity
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/** A clock tests set by hand: [now], by default 9 Dec 2026, 4:30 UTC (10:00 in India). */
class TestClock(
    var now: Instant = Instant.parse("2026-12-09T04:30:00Z"),
    private val zone: ZoneId = ZoneOffset.UTC
) : Clock() {
    override fun getZone(): ZoneId = zone

    override fun withZone(zone: ZoneId): Clock = TestClock(now, zone)

    override fun instant(): Instant = now
}

/**
 * The real people store on a new database in memory, with [people] on the list and the
 * [known] ones not among them added too (off the list unless [KnownPerson.onList]). It saves
 * reach-outs at [clock]'s time, and answers at once.
 */
fun testPeople(
    people: List<Person> = emptyList(),
    known: List<KnownPerson> = emptyList(),
    clock: Clock = TestClock()
): PeopleRepository {
    val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Context>(),
        BeenAWhileDatabase::class.java
    ).setDriver(AndroidSQLiteDriver()).setQueryCoroutineContext(Dispatchers.Unconfined).build()
    val repository = PeopleRepository(database.personDao(), clock)
    val rows = people.map {
        PersonEntity(
            it.id,
            it.name,
            it.phoneNumber,
            it.lookupKey,
            it.addedAt.toEpochMilli(),
            whatsAppNumber = it.whatsAppNumber
        )
    } + known.filter { k -> people.none { it.id == k.id } }.map {
        PersonEntity(
            it.id,
            null,
            it.phoneNumber,
            it.lookupKey,
            addedAt = 0,
            removedAt = if (it.onList) null else 0,
            whatsAppNumber = it.whatsAppNumber
        )
    }
    runBlocking { repository.replaceAll(rows, emptyList()) }
    return repository
}

/** Every reach-out now, oldest first. */
val PeopleRepository.reachOuts: List<ReachOut> get() = observeReachOuts().now()

/** Puts [reachOuts] in place of every reach-out. */
fun PeopleRepository.setReachOuts(reachOuts: List<ReachOut>) = runBlocking {
    replaceAll(
        everyone(),
        reachOuts.map { ReachOutEntity(it.id, it.personId, it.at.toEpochMilli(), it.method) }
    )
}
