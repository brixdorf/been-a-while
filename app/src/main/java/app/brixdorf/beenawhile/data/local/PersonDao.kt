// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import app.brixdorf.beenawhile.data.PickedContact
import kotlinx.coroutines.flow.Flow

/** A person on the list, with what the list shows about their reach-outs. */
data class PersonWithReachOuts(
    val id: Long,
    val name: String?,
    val phoneNumber: String,
    val whatsAppNumber: String?,
    val lookupKey: String,
    val reachOutCount: Int,
    val lastReachOutAt: Long?,
    val addedAt: Long
)

@Dao
interface PersonDao {
    @Query(
        """
        SELECT person.id, person.name, person.phoneNumber, person.whatsAppNumber,
            person.lookupKey,
            COUNT(reach_out.id) AS reachOutCount, MAX(reach_out.at) AS lastReachOutAt,
            person.addedAt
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

    @Query("DELETE FROM reach_out WHERE id = :id")
    suspend fun deleteReachOut(id: Long)

    /** Every reach-out, removed people's included, oldest first. */
    @Query("SELECT * FROM reach_out ORDER BY at, id")
    fun observeReachOuts(): Flow<List<ReachOutEntity>>

    @Query("UPDATE person SET name = :name WHERE id = :id")
    suspend fun setName(id: Long, name: String?)

    @Query(
        "UPDATE person SET phoneNumber = :phoneNumber, whatsAppNumber = :whatsAppNumber WHERE id = :id"
    )
    suspend fun setNumbers(id: Long, phoneNumber: String, whatsAppNumber: String?)

    @Query("UPDATE person SET removedAt = :removedAt WHERE id = :id")
    suspend fun markRemoved(id: Long, removedAt: Long)

    @Query("SELECT * FROM person WHERE lookupKey = :lookupKey LIMIT 1")
    suspend fun findByLookupKey(lookupKey: String): PersonEntity?

    @Update
    suspend fun updatePerson(person: PersonEntity)

    @Query(
        "UPDATE person SET removedAt = :removedAt WHERE removedAt IS NULL AND lookupKey IN (:lookupKeys)"
    )
    suspend fun markRemovedByLookupKey(lookupKeys: Set<String>, removedAt: Long)

    /** Everyone ever added, removed people included, first added first. */
    @Query("SELECT * FROM person ORDER BY removedAt IS NOT NULL, addedAt, id")
    suspend fun everyone(): List<PersonEntity>

    /**
     * Adds [add] (bringing back anyone removed, with their reach-outs, and updating names,
     * numbers and lookup keys) and removes [remove] by lookup key, all at once. A contact with
     * a previous lookup key takes over the person stored under it. Another number chosen for the
     * same contact is for WhatsApp too, as the picker says.
     */
    @Transaction
    suspend fun save(add: List<PickedContact>, remove: Set<String>, now: Long) {
        if (remove.isNotEmpty()) markRemovedByLookupKey(remove, now)
        add.forEach { contact ->
            val existing = findByLookupKey(contact.previousLookupKey ?: contact.lookupKey)
            if (existing == null) {
                insertPerson(
                    PersonEntity(
                        id = contact.id ?: 0,
                        name = contact.name,
                        phoneNumber = contact.phoneNumber,
                        lookupKey = contact.lookupKey,
                        addedAt = now
                    )
                )
            } else {
                val sameNumbers = contact.previousLookupKey != null ||
                    contact.phoneNumber == existing.phoneNumber
                updatePerson(
                    existing.copy(
                        name = contact.name,
                        lookupKey = contact.lookupKey,
                        phoneNumber = contact.phoneNumber,
                        removedAt = null,
                        whatsAppNumber = existing.whatsAppNumber.takeIf { sameNumbers }
                    )
                )
            }
        }
    }

    @Query("DELETE FROM reach_out")
    suspend fun deleteReachOuts()

    @Query("DELETE FROM person")
    suspend fun deletePeople()

    @Insert
    suspend fun insertPeople(people: List<PersonEntity>)

    @Insert
    suspend fun insertReachOuts(reachOuts: List<ReachOutEntity>)

    /** Restoring a backup: all of it, or on any failure none. */
    @Transaction
    suspend fun replaceAll(people: List<PersonEntity>, reachOuts: List<ReachOutEntity>) {
        deleteReachOuts()
        deletePeople()
        insertPeople(people)
        insertReachOuts(reachOuts)
    }

    /** When the first person was ever added, removed people included; null before anyone. */
    @Query("SELECT MIN(addedAt) FROM person")
    suspend fun firstAddedAt(): Long?

    /** Everyone ever added, removed people included. */
    @Query("SELECT COUNT(*) FROM person")
    suspend fun countEveryoneEverAdded(): Int
}
