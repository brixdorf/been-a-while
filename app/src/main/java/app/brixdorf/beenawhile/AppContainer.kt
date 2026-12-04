// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import app.brixdorf.beenawhile.data.OfflinePeopleRepository
import app.brixdorf.beenawhile.data.PeopleRepository
import app.brixdorf.beenawhile.data.local.BeenAWhileDatabase
import java.time.Clock

/** Creates the app's shared objects once, and hands them to whoever needs them. */
class AppContainer(context: Context) {
    /** The phone's clock and time zone. */
    val clock: Clock = Clock.systemDefaultZone()

    val database: BeenAWhileDatabase = Room.databaseBuilder(
        context,
        BeenAWhileDatabase::class.java,
        "been_a_while.db"
    ).setDriver(AndroidSQLiteDriver()).build()

    val peopleRepository: PeopleRepository = OfflinePeopleRepository(database.personDao(), clock)
}
