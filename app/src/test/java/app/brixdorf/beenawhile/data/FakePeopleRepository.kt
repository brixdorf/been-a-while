// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Keeps people in memory, for tests. */
class FakePeopleRepository(
    people: List<Person> = emptyList(),
    /** Everyone ever added; by default, [people]. */
    private val known: List<KnownPerson> = people.map {
        KnownPerson(it.id, it.lookupKey, it.phoneNumber, true)
    }
) : PeopleRepository {
    private val people = MutableStateFlow(people)

    override fun observePeople(): Flow<List<Person>> = people

    override suspend fun knownPeople() = known

    override suspend fun save(add: List<PickedContact>, remove: Set<String>) {
        saved += Saved(add, remove)
    }

    /** Each call to [save], in order. */
    val saved = mutableListOf<Saved>()

    data class Saved(val add: List<PickedContact>, val remove: Set<String>)

    /** Every reach-out saved, oldest first. */
    val reachOuts = MutableStateFlow<List<ReachOut>>(emptyList())

    /** When [addReachOut] saves, by default 9 Dec 2026, 10:00 in India. */
    var now: Instant = Instant.parse("2026-12-09T04:30:00Z")

    override fun observeReachOuts(): Flow<List<ReachOut>> = reachOuts

    /** By default, when the first of the starting people was added. */
    var firstAdded: Instant? = people.minOfOrNull { it.addedAt }

    override suspend fun firstAddedAt() = firstAdded

    override suspend fun addReachOut(personId: Long, method: ReachOutMethod): Long {
        val id = (reachOuts.value.maxOfOrNull { it.id } ?: 0) + 1
        reachOuts.update { it + ReachOut(id, personId, now, method) }
        return id
    }

    override suspend fun deleteReachOut(id: Long) = reachOuts.update { list ->
        list.filterNot { it.id == id }
    }

    override suspend fun setName(personId: Long, name: String?) =
        change(personId) { it.copy(name = name) }

    override suspend fun setNumbers(personId: Long, phoneNumber: String, whatsAppNumber: String?) =
        change(personId) { it.copy(phoneNumber = phoneNumber, whatsAppNumber = whatsAppNumber) }

    private fun change(personId: Long, change: (Person) -> Person) = people.update { list ->
        list.map { if (it.id == personId) change(it) else it }
    }

    override suspend fun remove(personId: Long) = people.update { list ->
        list.filterNot {
            it.id ==
                personId
        }
    }
}
