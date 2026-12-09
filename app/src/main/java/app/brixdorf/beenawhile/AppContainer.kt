// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import app.brixdorf.beenawhile.data.DataStoreNoteRepository
import app.brixdorf.beenawhile.data.DataStoreSetupRepository
import app.brixdorf.beenawhile.data.NoteRepository
import app.brixdorf.beenawhile.data.OfflinePeopleRepository
import app.brixdorf.beenawhile.data.PeopleRepository
import app.brixdorf.beenawhile.data.PhoneNumbers
import app.brixdorf.beenawhile.data.SetupRepository
import app.brixdorf.beenawhile.data.contacts.AndroidContactsSource
import app.brixdorf.beenawhile.data.contacts.ContactsSource
import app.brixdorf.beenawhile.data.local.BeenAWhileDatabase
import java.time.Clock

/** Creates the app's shared objects once, and hands them to whoever needs them. */
class AppContainer(context: Context) {
    val clock: Clock = Clock.systemDefaultZone()

    val database: BeenAWhileDatabase = Room.databaseBuilder(
        context,
        BeenAWhileDatabase::class.java,
        "been_a_while.db"
    ).setDriver(AndroidSQLiteDriver()).build()

    val peopleRepository: PeopleRepository = OfflinePeopleRepository(database.personDao(), clock)

    // One store for every setting: two on the same file would clash.
    private val settings =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }

    val setupRepository: SetupRepository = DataStoreSetupRepository(settings)

    val noteRepository: NoteRepository = DataStoreNoteRepository(settings)

    val phoneNumbers = PhoneNumbers(PhoneNumbers.countryOf(context))

    val contactsSource: ContactsSource =
        AndroidContactsSource(context.contentResolver, context.resources)
}
