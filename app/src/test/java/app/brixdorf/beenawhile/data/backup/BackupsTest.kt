// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data.backup

import android.app.AlarmManager
import android.app.Application
import android.net.Uri
import androidx.core.net.toUri
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.data.FakeMilestoneRepository
import app.brixdorf.beenawhile.data.FakeNotificationRepository
import app.brixdorf.beenawhile.data.FakeReminderRepository
import app.brixdorf.beenawhile.data.FakeSetupRepository
import app.brixdorf.beenawhile.data.OfflinePeopleRepository
import app.brixdorf.beenawhile.data.PickedContact
import app.brixdorf.beenawhile.data.ReachOutMethod
import app.brixdorf.beenawhile.data.contacts.Contact
import app.brixdorf.beenawhile.data.contacts.ContactNumber
import app.brixdorf.beenawhile.data.contacts.ContactsSource
import app.brixdorf.beenawhile.data.local.BeenAWhileDatabase
import app.brixdorf.beenawhile.data.local.PersonEntity
import app.brixdorf.beenawhile.data.local.ReachOutEntity
import app.brixdorf.beenawhile.reminders.AppAlarm
import app.brixdorf.beenawhile.reminders.ReminderSettings
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

/** Saving and restoring, with a real database and files kept in memory. */
@RunWith(AndroidJUnit4::class)
class BackupsTest {
    @get:Rule
    val temp = TemporaryFolder()

    /** One folder's files, which can stop working as when the folder is deleted. */
    private class MemoryFiles : BackupFiles {
        val texts = LinkedHashMap<String, String>()
        var broken = false

        private fun <T> check(value: T): T = if (broken) throw IOException() else value

        override fun write(file: Uri, text: String) {
            texts[check(file.lastPathSegment!!)] = text
        }

        override fun read(file: Uri) = check(texts[file.lastPathSegment])

        override fun name(uri: Uri) = uri.lastPathSegment

        override fun keepAccess(folder: Uri) = check(Unit)

        override fun list(folder: Uri) = check(texts.keys.associateWith { "file:///$it".toUri() })

        override fun create(folder: Uri, name: String): Uri = check("file:///$name".toUri())

        override fun delete(file: Uri) {
            texts.remove(check(file.lastPathSegment))
        }
    }

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val alarms = shadowOf(context.getSystemService(AlarmManager::class.java))
    private val zone = ZoneId.of("Asia/Kolkata")
    private val monday = LocalDate.of(2026, 12, 14)
    private var now = monday.atTime(18, 0).atZone(zone)
    private val clock = object : Clock() {
        override fun getZone(): ZoneId = this@BackupsTest.zone

        override fun withZone(zone: ZoneId): Clock = this

        override fun instant(): Instant = now.toInstant()
    }

    private val database = Room.inMemoryDatabaseBuilder(context, BeenAWhileDatabase::class.java)
        .setDriver(AndroidSQLiteDriver()).build()
    private val dao = database.personDao()
    private val people = OfflinePeopleRepository(dao, clock)
    private val setup = FakeSetupRepository(done = true, startedAt = Instant.ofEpochMilli(1_000))
    private val reminders = FakeReminderRepository(ReminderSettings(timesAWeek = 4))
    private val milestones = FakeMilestoneRepository()
    private val files = MemoryFiles()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val repository by lazy {
        BackupRepository(
            PreferenceDataStoreFactory.create(scope = scope) {
                File(temp.root, "settings.preferences_pb")
            }
        )
    }
    private val backups by lazy {
        Backups(
            files,
            repository,
            dao,
            people,
            setup,
            reminders,
            milestones,
            FakeNotificationRepository(),
            clock,
            AppAlarm(context, "backup")
        )
    }
    private val folder = "content://docs/tree/primary%3ADocuments%2FBeen%20a%20While".toUri()

    @After
    fun tearDown() {
        database.close()
        scope.cancel()
    }

    private suspend fun add(id: Long, name: String, number: String, removed: Boolean = false) =
        dao.insertPerson(
            PersonEntity(id, name, number, "old-$id", id, if (removed) 99 else null)
        )

    private suspend fun daily() = repository.daily.first()

    private fun contact(key: String, name: String, number: String) =
        Contact(key, name, name.take(1), listOf(ContactNumber(number, "Mobile")))

    private class Contacts(private vararg val contacts: Contact) : ContactsSource {
        override suspend fun loadContacts() = contacts.toList()

        override suspend fun readPicked(uri: Uri): PickedContact? = null
    }

    @Test
    fun restore_replacesEverything_withWhatWasSaved() = runBlocking<Unit> {
        add(1, "Mom", "111 1111")
        add(2, "Old friend", "222 2222", removed = true)
        repeat(12) {
            dao.insertReachOut(ReachOutEntity(0, 1L + it % 2, 100L + it, ReachOutMethod.CALL))
        }
        val everyone = dao.everyone()
        val reachOuts = dao.observeReachOuts().first()
        assertTrue(backups.save("file:///saved.json".toUri()))

        // Then the phone changes: someone new, other settings.
        add(3, "Someone new", "333 3333")
        people.addReachOut(3, ReachOutMethod.WHATSAPP)
        reminders.settings.value = ReminderSettings(timesAWeek = 1)
        setup.replaceStarted(5_000)

        backups.restore(backups.read("file:///saved.json".toUri())!!)

        assertEquals(everyone, dao.everyone())
        assertEquals(reachOuts, dao.observeReachOuts().first())
        assertEquals(ReminderSettings(timesAWeek = 4), reminders.settings.value)
        assertEquals(Instant.ofEpochMilli(1_000), setup.startedAt.value)
        // The 10 reached before isn't celebrated again.
        assertEquals(10, milestones.shown)
    }

    @Test
    fun aBadFile_isRefused() = runBlocking<Unit> {
        files.texts["bad.json"] = "{"
        assertNull(backups.read("file:///bad.json".toUri()))
        files.broken = true
        assertNull(backups.read("file:///bad.json".toUri()))
        assertFalse(backups.save("file:///saved.json".toUri()))
    }

    @Test
    fun onANewPhone_peopleAreFoundByNumber_andTheRestAreMissing() = runBlocking<Unit> {
        add(1, "Mom", "111 1111")
        add(2, "Rohan", "222 2222")
        add(3, "Removed", "333 3333", removed = true)
        val contacts = Contacts(
            contact("new-mom", "Mum", "1111111"),
            contact("new-removed", "Removed", "333 3333")
        )

        val missing = backups.linkToContacts(contacts) { a, b ->
            a.filter(Char::isDigit) == b.filter(Char::isDigit)
        }

        assertEquals(listOf(2L), missing.map { it.id })
        val mom = people.observePeople().first().first()
        // Linked, under the name they had; nobody removed came back.
        assertEquals("new-mom" to "Mom", mom.lookupKey to mom.name)
        assertEquals(listOf(1L, 2L), people.observePeople().first().map { it.id })

        assertFalse(backups.relink(missing[0], PickedContact("new-mom", "Mum", "111 1111")))
        assertTrue(backups.relink(missing[0], PickedContact("new-ro", "Rohan N", "444 4444")))
        val rohan = people.observePeople().first()[1]
        assertEquals(
            listOf("2", "new-ro", "Rohan N", "444 4444"),
            rohan.run {
                listOf("$id", lookupKey, name, phoneNumber)
            }
        )
    }

    @Test
    fun daily_savesAtOnce_thenEveryNight_andKeeps7() = runBlocking<Unit> {
        files.texts["been-a-while-2020-01-01.json"] = "mine"
        backups.startDaily(folder)
        assertEquals("Documents/Been a While", daily().folderName)
        assertEquals(setOf("been-a-while-2020-01-01.json", dailyFileName(monday)), files.texts.keys)

        repeat(9) {
            now = monday.plusDays(it + 1L).atTime(2, 0).atZone(zone)
            assertEquals(
                now.toInstant().toEpochMilli(),
                alarms.scheduledAlarms.single().triggerAtTime
            )
            backups.update()
            // The app opening later that day saves nothing more.
            now = now.plusHours(8)
            backups.update()
        }

        assertEquals(
            listOf("been-a-while-2020-01-01.json") +
                (3L..9L).map { dailyFileName(monday.plusDays(it)) },
            files.texts.keys.sorted()
        )
        assertEquals(monday.plusDays(9).atTime(2, 0).atZone(zone).toInstant(), daily().lastSaved)
    }

    @Test
    fun daily_missedWhileOff_isSavedLater() = runBlocking<Unit> {
        backups.startDaily(folder)
        now = monday.plusDays(1).atTime(9, 0).atZone(zone)
        backups.update()
        assertTrue(dailyFileName(monday.plusDays(1)) in files.texts)
    }

    @Test
    fun daily_saysWhenTheFolderStopsWorking_untilItWorksAgain() = runBlocking<Unit> {
        backups.startDaily(folder)
        val saved = daily().lastSaved
        files.broken = true
        now = monday.plusDays(1).atTime(2, 0).atZone(zone)
        backups.update()
        assertTrue(daily().failed)
        assertEquals(saved, daily().lastSaved)

        files.broken = false
        now = monday.plusDays(2).atTime(2, 0).atZone(zone)
        backups.update()
        assertFalse(daily().failed)
    }

    @Test
    fun daily_turnedOff_setsNoAlarm_andSavesNothing() = runBlocking<Unit> {
        backups.update()
        assertEquals(0, alarms.scheduledAlarms.size)
        backups.startDaily(folder)
        backups.setDaily(false)
        assertEquals(0, alarms.scheduledAlarms.size)
        now = monday.plusDays(1).atTime(2, 0).atZone(zone)
        backups.update()
        assertEquals(setOf(dailyFileName(monday)), files.texts.keys)
        // On again keeps the folder.
        backups.setDaily(true)
        assertEquals(folder, daily().folder)
        assertEquals(1, alarms.scheduledAlarms.size)
    }
}
