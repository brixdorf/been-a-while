// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data.local

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import app.brixdorf.beenawhile.data.ReachOutMethod

/** One call or WhatsApp message. Every stat is counted from this table. */
@Entity(
    tableName = "reach_out",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"]
        )
    ],
    indices = [Index("personId")]
)
data class ReachOutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personId: Long,
    val at: Long,
    val method: ReachOutMethod
)
