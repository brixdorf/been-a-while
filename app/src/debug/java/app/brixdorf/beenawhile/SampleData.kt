// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import androidx.room3.immediateTransaction
import androidx.room3.useWriterConnection
import app.brixdorf.beenawhile.data.ReachOutMethod
import app.brixdorf.beenawhile.data.local.BeenAWhileDatabase
import app.brixdorf.beenawhile.data.local.PersonDao
import app.brixdorf.beenawhile.data.local.PersonEntity
import app.brixdorf.beenawhile.data.local.ReachOutEntity
import java.time.Clock
import java.time.Duration

/**
 * Debug builds only: fills an empty database with the people from the design spec,
 * until adding people exists. Numbers are from a range kept for TV and films (+44 7700 900xxx).
 */
suspend fun addSampleData(database: BeenAWhileDatabase, clock: Clock) {
    val dao = database.personDao()
    // One transaction, so the list shows all six at once.
    database.useWriterConnection { connection ->
        connection.immediateTransaction { addSamplePeople(dao, clock) }
    }
}

private suspend fun addSamplePeople(dao: PersonDao, clock: Clock) {
    if (dao.countEveryoneEverAdded() > 0) return
    val now = clock.instant()
    // Name, reach-outs, days since the last one.
    val samples = listOf(
        Triple("Mom", 12, 2L),
        // Not today: a reach-out today would open Today on "Reached out".
        Triple("Priya Sharma", 6, 1L),
        Triple("Arjun Kapoor", 4, 9L),
        Triple("Rohan Nair", 2, 35L),
        Triple("Sara D'Souza", 3, 17L),
        Triple(null, 0, 0L)
    )
    samples.forEachIndexed { index, (name, reachOuts, daysSinceLast) ->
        val id = dao.insertPerson(
            PersonEntity(
                name = name,
                phoneNumber = "+44 7700 90000${index + 1}",
                lookupKey = "sample-${index + 1}",
                addedAt = now.minus(Duration.ofDays(60L - index)).toEpochMilli()
            )
        )
        repeat(reachOuts) { n ->
            dao.insertReachOut(
                ReachOutEntity(
                    personId = id,
                    at = now.minus(Duration.ofDays(daysSinceLast + 4L * n)).toEpochMilli(),
                    method = if (n % 3 == 2) ReachOutMethod.WHATSAPP else ReachOutMethod.CALL
                )
            )
        }
    }
}
