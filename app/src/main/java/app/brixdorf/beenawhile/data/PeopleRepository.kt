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
}

class OfflinePeopleRepository(private val dao: PersonDao, private val clock: Clock) :
    PeopleRepository {
    override fun observePeople(): Flow<List<Person>> = dao.observePeople().map { rows ->
        rows.map {
            Person(
                id = it.id,
                name = it.name,
                phoneNumber = it.phoneNumber,
                reachOutCount = it.reachOutCount,
                lastReachOutAt = it.lastReachOutAt?.let(Instant::ofEpochMilli)
            )
        }
    }

    override suspend fun remove(personId: Long) = dao.markRemoved(personId, clock.millis())
}
