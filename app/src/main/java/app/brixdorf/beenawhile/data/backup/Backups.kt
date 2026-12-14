// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data.backup

import android.net.Uri
import app.brixdorf.beenawhile.data.KnownPerson
import app.brixdorf.beenawhile.data.MilestoneRepository
import app.brixdorf.beenawhile.data.NotificationRepository
import app.brixdorf.beenawhile.data.PeopleRepository
import app.brixdorf.beenawhile.data.PickedContact
import app.brixdorf.beenawhile.data.ReminderRepository
import app.brixdorf.beenawhile.data.SetupRepository
import app.brixdorf.beenawhile.data.contacts.ContactsSource
import app.brixdorf.beenawhile.data.local.PersonDao
import app.brixdorf.beenawhile.reminders.AppAlarm
import app.brixdorf.beenawhile.reminders.NudgesTold
import app.brixdorf.beenawhile.reminders.ReminderStyle
import app.brixdorf.beenawhile.reminders.nudgeMilestone
import app.brixdorf.beenawhile.ui.picker.matchPeople
import app.brixdorf.beenawhile.ui.stats.milestoneAt
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The first 2 AM after [after]. */
fun nextDailyBackup(after: ZonedDateTime): ZonedDateTime =
    generateSequence(after.toLocalDate()) { it.plusDays(1) }
        .map { it.atTime(LocalTime.of(2, 0)).atZone(after.zone) }
        .first { it > after }

/** Saves backups, by hand and daily, and restores them. */
class Backups(
    private val files: BackupFiles,
    private val repository: BackupRepository,
    private val dao: PersonDao,
    private val peopleRepository: PeopleRepository,
    private val setupRepository: SetupRepository,
    private val reminderRepository: ReminderRepository,
    private val milestoneRepository: MilestoneRepository,
    private val notificationRepository: NotificationRepository,
    private val clock: Clock,
    private val alarm: AppAlarm
) {
    private val mutex = Mutex()

    /**
     * Saves the daily backup if it is due, also late, as when the phone was off at 2 AM, and
     * sets the alarm for the next.
     */
    suspend fun update() = mutex.withLock {
        val daily = repository.daily.first()
        if (!daily.on) {
            if (daily.next != null) {
                alarm.cancel()
                repository.update { it.copy(next = null) }
            }
            return@withLock
        }
        if (daily.next != null && daily.next <= clock.instant()) saveDaily()
        val next = nextDailyBackup(ZonedDateTime.now(clock)).toInstant()
        alarm.set(next)
        repository.update { it.copy(next = next) }
    }

    /** Uses [folder] for the daily backup, and saves the first one now, which tries it out. */
    suspend fun startDaily(folder: Uri) {
        mutex.withLock {
            withContext(Dispatchers.IO) {
                try {
                    files.keepAccess(folder)
                } catch (_: IOException) {
                    // Saving below fails too then, and says so.
                }
            }
            val name = withContext(Dispatchers.IO) { folderShown(folder, files.name(folder)) }
            repository.update { it.copy(on = true, folder = folder, folderName = name) }
            saveDaily()
        }
        update()
    }

    /** Turned on again with the folder from before, or off. */
    suspend fun setDaily(on: Boolean) {
        mutex.withLock {
            repository.update { it.copy(on = on) }
            if (on) saveDaily()
        }
        update()
    }

    private suspend fun saveDaily() {
        val folder = repository.daily.first().folder
        val today = LocalDate.now(clock)
        val text = collect().toText()
        val saved = folder != null && withContext(Dispatchers.IO) {
            try {
                val name = dailyFileName(today)
                val before = files.list(folder)
                writeNew(before[name] ?: files.create(folder, name), text)
                // Only now that the new one is there.
                val all = before.keys + name
                oldDailyFiles(all).forEach { old -> before[old]?.let(files::delete) }
                true
            } catch (_: IOException) {
                false
            }
        }
        val now = clock.instant()
        repository.update {
            if (saved) it.copy(lastSaved = now, failed = false) else it.copy(failed = true)
        }
    }

    /** Saves to [file], which Android just made where the user chose; false if it failed. */
    suspend fun save(file: Uri): Boolean {
        val text = collect().toText()
        return withContext(Dispatchers.IO) {
            try {
                writeNew(file, text)
                true
            } catch (_: IOException) {
                false
            }
        }
    }

    /** Writes [file], and doesn't leave half of one behind. */
    private fun writeNew(file: Uri, text: String) = try {
        files.write(file, text)
    } catch (e: IOException) {
        try {
            files.delete(file)
        } catch (_: IOException) {
            // Nothing more to do: the place is gone, or can't delete.
        }
        throw e
    }

    private suspend fun collect(): Backup {
        // People second: they're never deleted, so everyone reached out to is among them.
        val reachOuts = dao.observeReachOuts().first()
        return Backup(
            startedAt = setupRepository.startedAt.first()?.toEpochMilli(),
            people = dao.everyone(),
            reachOuts = reachOuts,
            reminders = reminderRepository.settings.first(),
            timesChosen = reminderRepository.timesChosen.first()
        )
    }

    suspend fun nameOf(file: Uri): String = withContext(Dispatchers.IO) {
        files.name(file).orEmpty()
    }

    /** The backup in [file], or null if it can't be used. */
    suspend fun read(file: Uri): Backup? = withContext(Dispatchers.IO) {
        try {
            files.read(file)?.let(::readBackup)
        } catch (_: IOException) {
            null
        }
    }

    /** Replaces everyone, every reach-out and the reminder settings with [backup]'s. */
    suspend fun restore(backup: Backup) {
        dao.replaceAll(backup.people, backup.reachOuts)
        setupRepository.replaceStarted(backup.startedAt)
        if (backup.timesChosen) {
            // Saving I choose is what remembers that the times are the user's own.
            reminderRepository.save(backup.reminders.copy(style = ReminderStyle.CHOOSE))
        }
        reminderRepository.save(backup.reminders)
        // Reached before, so not news again.
        val count = backup.reachOuts.size
        val milestone = (count downTo 1).firstOrNull { milestoneAt(it) != null } ?: 0
        milestoneRepository.markShown(milestone, reachOutId = 0)
        val told = notificationRepository.nudgesTold()
        notificationRepository.saveNudgesTold(
            NudgesTold(last = told.last, milestone = nudgeMilestone(count))
        )
    }

    /**
     * After a restore: people are found by their number among this phone's [contacts] and
     * linked to theirs, as contacts' IDs differ between phones. Returns who wasn't found.
     */
    suspend fun linkToContacts(
        contacts: ContactsSource,
        sameNumber: (String, String) -> Boolean
    ): List<KnownPerson> {
        val known = peopleRepository.knownPeople()
        val matches = matchPeople(contacts.loadContacts(), known, sameNumber)
        val found = matches.entries.associate { (key, match) -> match.person.id to key }
        val onList = known.filter { it.onList }
        val names = dao.everyone().associate { it.id to it.name }
        peopleRepository.save(
            onList.filter { found[it.id] != null && found[it.id] != it.lookupKey }.map {
                PickedContact(
                    lookupKey = found.getValue(it.id),
                    name = names[it.id],
                    phoneNumber = it.phoneNumber,
                    previousLookupKey = it.lookupKey
                )
            }
        )
        return onList.filter { it.id !in found }
    }

    /**
     * Links [person] to [contact], with its name and number. False if someone else ever added
     * has that contact: two people can't share one.
     */
    suspend fun relink(person: KnownPerson, contact: PickedContact): Boolean {
        val taken = peopleRepository.knownPeople()
            .any { it.id != person.id && it.lookupKey == contact.lookupKey }
        if (taken) return false
        peopleRepository.save(listOf(contact.copy(previousLookupKey = person.lookupKey)))
        return true
    }
}

/**
 * A folder on the phone's own storage as its path, "Documents/Been a While"; anywhere else by
 * its [name].
 */
private fun folderShown(folder: Uri, name: String?): String {
    val path = folder.lastPathSegment.orEmpty()
    return if (path.startsWith("primary:")) path.removePrefix("primary:") else name.orEmpty()
}
