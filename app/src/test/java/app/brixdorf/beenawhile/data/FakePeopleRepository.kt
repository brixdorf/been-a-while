// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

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

    override suspend fun remove(personId: Long) = people.update { list ->
        list.filterNot {
            it.id ==
                personId
        }
    }
}
