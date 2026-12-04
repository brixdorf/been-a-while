// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Keeps people in memory, for tests. */
class FakePeopleRepository(people: List<Person> = emptyList()) : PeopleRepository {
    private val people = MutableStateFlow(people)

    override fun observePeople(): Flow<List<Person>> = people

    override suspend fun remove(personId: Long) = people.update { list ->
        list.filterNot {
            it.id ==
                personId
        }
    }
}
