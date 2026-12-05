// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import app.brixdorf.beenawhile.data.local.PersonDao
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
     * lookup keys are in [remove] (their reach-outs stay). [contactKeys] is every contact on the
     * phone, when known: someone not matched by lookup key then takes over a person with the same
     * number whose own contact is gone from the phone, as after contacts are merged.
     */
    suspend fun save(
        add: List<PickedContact>,
        remove: Set<String> = emptySet(),
        contactKeys: Set<String>? = null
    )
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
                lastReachOutAt = it.lastReachOutAt?.let(Instant::ofEpochMilli)
            )
        }
    }

    override suspend fun remove(personId: Long) = dao.markRemoved(personId, clock.millis())

    override suspend fun save(
        add: List<PickedContact>,
        remove: Set<String>,
        contactKeys: Set<String>?
    ) = dao.save(add, remove, clock.millis(), contactKeys)
}
