// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data.local

import android.telephony.PhoneNumberUtils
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
     * Adds [add] (bringing back anyone removed, with their reach-outs, and updating names and
     * numbers) and removes [remove] by lookup key, all at once. With [contactKeys], every
     * contact on the phone, someone not found by lookup key takes over a person with the same
     * number whose own contact is gone, preferring people still on the list.
     */
    @Transaction
    suspend fun save(
        add: List<PickedContact>,
        remove: Set<String>,
        now: Long,
        contactKeys: Set<String>? = null
    ) {
        if (remove.isNotEmpty()) markRemovedByLookupKey(remove, now)
        add.forEach { contact ->
            val existing = findByLookupKey(contact.lookupKey)
                ?: contactKeys?.let { keys ->
                    val number = PhoneNumberUtils.normalizeNumber(contact.phoneNumber)
                    everyone().firstOrNull {
                        it.lookupKey !in keys &&
                            PhoneNumberUtils.normalizeNumber(it.phoneNumber) == number
                    }
                }
            if (existing == null) {
                insertPerson(
                    PersonEntity(
                        name = contact.name,
                        phoneNumber = contact.phoneNumber,
                        lookupKey = contact.lookupKey,
                        addedAt = now
                    )
                )
            } else {
                updatePerson(
                    existing.copy(
                        name = contact.name,
                        lookupKey = contact.lookupKey,
                        phoneNumber = contact.phoneNumber,
                        removedAt = null
                    )
                )
            }
        }
    }

    /** Everyone ever added, removed people included. */
    @Query("SELECT COUNT(*) FROM person")
    suspend fun countEveryoneEverAdded(): Int
}
