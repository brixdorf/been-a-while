// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data.local

import androidx.room3.AutoMigration
import androidx.room3.Database
import androidx.room3.RoomDatabase

@Database(
    entities = [PersonEntity::class, ReachOutEntity::class],
    version = 2,
    // 2 added person.whatsAppNumber.
    autoMigrations = [AutoMigration(from = 1, to = 2)]
)
abstract class BeenAWhileDatabase : RoomDatabase() {
    abstract fun personDao(): PersonDao
}
