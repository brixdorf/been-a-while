// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import app.brixdorf.beenawhile.data.local.PersonDao
import app.brixdorf.beenawhile.data.local.ReachOutEntity
import java.time.Clock
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface PeopleRepository {
    /** Everyone on the list, in the order they were added. */
    fun observePeople(): Flow<List<Person>>

    /** Takes someone off the list. Their reach-outs stay. */
    suspend fun remove(personId: Long)

    /**
     * In one go: adds [add] to the list, bringing back anyone removed earlier with their
     * reach-outs and updating names and numbers, and takes off the people whose contacts'
     * lookup keys are in [remove] (their reach-outs stay).
     */
    suspend fun save(add: List<PickedContact>, remove: Set<String> = emptySet())

    suspend fun setName(personId: Long, name: String?)

    /** [whatsAppNumber]: null uses [phoneNumber] for both. */
    suspend fun setNumbers(personId: Long, phoneNumber: String, whatsAppNumber: String?)

    /** Everyone ever added, people on the list first, then by when they were added. */
    suspend fun knownPeople(): List<KnownPerson>

    /** When the first person was ever added, removed people included; null before anyone. */
    suspend fun firstAddedAt(): Instant?

    /** Every reach-out, removed people's included, oldest first. */
    fun observeReachOuts(): Flow<List<ReachOut>>

    /** Saves a reach-out to [personId] now, and returns its id. */
    suspend fun addReachOut(personId: Long, method: ReachOutMethod): Long

    suspend fun deleteReachOut(id: Long)
}

class OfflinePeopleRepository(private val dao: PersonDao, private val clock: Clock) :
    PeopleRepository {
    override fun observePeople(): Flow<List<Person>> = dao.observePeople().map { rows ->
        rows.map {
            Person(
                id = it.id,
                name = it.name,
                phoneNumber = it.phoneNumber,
                lookupKey = it.lookupKey,
                reachOutCount = it.reachOutCount,
                lastReachOutAt = it.lastReachOutAt?.let(Instant::ofEpochMilli),
                addedAt = Instant.ofEpochMilli(it.addedAt),
                whatsAppNumber = it.whatsAppNumber
            )
        }
    }

    override suspend fun remove(personId: Long) = dao.markRemoved(personId, clock.millis())

    override suspend fun save(add: List<PickedContact>, remove: Set<String>) =
        dao.save(add, remove, clock.millis())

    override suspend fun knownPeople(): List<KnownPerson> = dao.everyone().map {
        KnownPerson(
            it.id,
            it.lookupKey,
            it.phoneNumber,
            onList = it.removedAt == null,
            whatsAppNumber = it.whatsAppNumber
        )
    }

    override suspend fun setName(personId: Long, name: String?) = dao.setName(personId, name)

    override suspend fun setNumbers(personId: Long, phoneNumber: String, whatsAppNumber: String?) =
        dao.setNumbers(personId, phoneNumber, whatsAppNumber)

    override suspend fun firstAddedAt(): Instant? = dao.firstAddedAt()?.let(Instant::ofEpochMilli)

    override fun observeReachOuts(): Flow<List<ReachOut>> = dao.observeReachOuts().map { rows ->
        rows.map { ReachOut(it.id, it.personId, Instant.ofEpochMilli(it.at), it.method) }
    }

    override suspend fun addReachOut(personId: Long, method: ReachOutMethod): Long =
        dao.insertReachOut(
            ReachOutEntity(personId = personId, at = clock.millis(), method = method)
        )

    override suspend fun deleteReachOut(id: Long) = dao.deleteReachOut(id)
}
