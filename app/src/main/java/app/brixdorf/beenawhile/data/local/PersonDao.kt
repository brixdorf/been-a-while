// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

/** A person on the list, with what the list shows about their reach-outs. */
data class PersonWithReachOuts(
    val id: Long,
    val name: String?,
    val phoneNumber: String,
    val lookupKey: String,
    val reachOutCount: Int,
    val lastReachOutAt: Long?
)

@Dao
interface PersonDao {
    @Query(
        """
        SELECT person.id, person.name, person.phoneNumber, person.lookupKey,
            COUNT(reach_out.id) AS reachOutCount, MAX(reach_out.at) AS lastReachOutAt
        FROM person LEFT JOIN reach_out ON reach_out.personId = person.id
        WHERE person.removedAt IS NULL
        GROUP BY person.id
        ORDER BY person.addedAt, person.id
        """
    )
    fun observePeople(): Flow<List<PersonWithReachOuts>>

    @Insert
    suspend fun insertPerson(person: PersonEntity): Long

    @Insert
    suspend fun insertReachOut(reachOut: ReachOutEntity): Long

    @Query("UPDATE person SET removedAt = :removedAt WHERE id = :id")
    suspend fun markRemoved(id: Long, removedAt: Long)

    /** Everyone ever added, removed people included. */
    @Query("SELECT COUNT(*) FROM person")
    suspend fun countEveryoneEverAdded(): Int
}
