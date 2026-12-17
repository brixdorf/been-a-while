// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data.backup

import app.brixdorf.beenawhile.data.ReachOutMethod
import app.brixdorf.beenawhile.data.local.PersonEntity
import app.brixdorf.beenawhile.data.local.ReachOutEntity
import app.brixdorf.beenawhile.reminders.ChosenTime
import app.brixdorf.beenawhile.reminders.QuietHours
import app.brixdorf.beenawhile.reminders.ReminderSettings
import app.brixdorf.beenawhile.reminders.ReminderStyle
import app.brixdorf.beenawhile.reminders.TimeOfDay
import app.brixdorf.beenawhile.reminders.chosenTimeOrder
import java.time.DateTimeException
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Everything a backup holds: everyone ever added, every reach-out, and the reminders. */
data class Backup(
    val startedAt: Long?,
    val people: List<PersonEntity>,
    val reachOuts: List<ReachOutEntity>,
    val reminders: ReminderSettings,
    /** Whether the user ever chose their own times; see ReminderRepository. */
    val timesChosen: Boolean
)

private const val APP = "Been a While"

/**
 * Raise it when an older app could no longer read the file rightly; adding something an older
 * app can ignore doesn't need it.
 */
private const val VERSION = 1

// The file's own shape, apart from the app's classes, so those can change and old files still
// open. Times are milliseconds since 1970 (UTC), as in the database.

@Serializable
private data class BackupFile(
    val app: String,
    val version: Int,
    val startedAt: Long? = null,
    val people: List<FilePerson>,
    val reachOuts: List<FileReachOut>,
    val reminders: FileReminders
)

@Serializable
private data class FilePerson(
    val id: Long,
    val name: String? = null,
    val phoneNumber: String,
    val lookupKey: String,
    val addedAt: Long,
    val removedAt: Long? = null,
    val whatsAppNumber: String? = null
)

@Serializable
private data class FileReachOut(val id: Long, val personId: Long, val at: Long, val method: String)

@Serializable
private data class FileReminders(
    val style: String,
    val timesAWeek: Int,
    val timesOfDay: List<String>,
    val quietFrom: String,
    val quietTo: String,
    val chosenTimes: List<FileTime>,
    val timesChosen: Boolean
)

@Serializable
private data class FileTime(
    val days: List<String>,
    /** A slot's start, for a time slot. */
    val time: String,
    val note: String,
    val slot: String? = null
)

private val json = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
}

fun Backup.toText(): String = json.encodeToString(
    BackupFile(
        app = APP,
        version = VERSION,
        startedAt = startedAt,
        people = people.map {
            FilePerson(
                it.id,
                it.name,
                it.phoneNumber,
                it.lookupKey,
                it.addedAt,
                it.removedAt,
                it.whatsAppNumber
            )
        },
        reachOuts = reachOuts.map { FileReachOut(it.id, it.personId, it.at, it.method.name) },
        reminders = FileReminders(
            style = reminders.style.name,
            timesAWeek = reminders.timesAWeek,
            timesOfDay = reminders.timesOfDay.sorted().map { it.name },
            quietFrom = reminders.quietHours.start.toString(),
            quietTo = reminders.quietHours.end.toString(),
            chosenTimes = reminders.chosenTimes.map {
                FileTime(
                    it.days.sorted().map { day ->
                        day.name
                    },
                    it.time.toString(),
                    it.note,
                    it.slot?.name
                )
            },
            timesChosen = timesChosen
        )
    )
)

/**
 * Reads a backup, checking all of it, so nothing on the phone changes for a bad one. Null if
 * [text] isn't one, is damaged, or came from a newer version of the app.
 */
fun readBackup(text: String): Backup? = try {
    json.decodeFromString<BackupFile>(text).toBackup()
} catch (_: IllegalArgumentException) {
    // Not JSON, not this shape, a check below failed, or a name no enum has.
    null
} catch (_: DateTimeException) {
    null
}

private fun BackupFile.toBackup(): Backup {
    require(app == APP && version in 1..VERSION)
    val ids = people.mapTo(HashSet()) { it.id }
    require(ids.size == people.size && ids.all { it > 0 })
    require(reachOuts.distinctBy { it.id }.size == reachOuts.size)
    require(reachOuts.all { it.id > 0 && it.personId in ids })
    require(reminders.timesAWeek in ReminderSettings.TIMES_A_WEEK)
    require(reminders.timesOfDay.isNotEmpty())
    require(reminders.chosenTimes.all { it.days.isNotEmpty() })
    return Backup(
        startedAt = startedAt,
        people = people.map {
            PersonEntity(
                it.id,
                it.name,
                it.phoneNumber,
                it.lookupKey,
                it.addedAt,
                it.removedAt,
                it.whatsAppNumber
            )
        },
        reachOuts = reachOuts.map {
            ReachOutEntity(it.id, it.personId, it.at, ReachOutMethod.valueOf(it.method))
        },
        reminders = ReminderSettings(
            style = ReminderStyle.valueOf(reminders.style),
            timesAWeek = reminders.timesAWeek,
            timesOfDay = reminders.timesOfDay.mapTo(LinkedHashSet(), TimeOfDay::valueOf),
            quietHours = QuietHours(
                LocalTime.parse(reminders.quietFrom),
                LocalTime.parse(reminders.quietTo)
            ),
            chosenTimes = reminders.chosenTimes
                .map {
                    val days = it.days.mapTo(LinkedHashSet(), DayOfWeek::valueOf)
                    if (it.slot != null) {
                        ChosenTime(days, TimeOfDay.valueOf(it.slot), it.note)
                    } else {
                        ChosenTime(days, LocalTime.parse(it.time), it.note)
                    }
                }
                .sortedWith(chosenTimeOrder)
        ),
        timesChosen = reminders.timesChosen
    )
}

/** The name Save suggests. */
fun backupFileName(day: LocalDate) = "been-a-while-$day.json"

/** The daily ones' own name, so clearing old ones never touches a file the user saved. */
fun dailyFileName(day: LocalDate) = "been-a-while-daily-$day.json"

private val dailyName = Regex("""been-a-while-daily-\d{4}-\d{2}-\d{2}\.json""")

const val DAILY_FILES_KEPT = 7

/** Which of the folder's files [names] to delete: daily ones past the newest 7. */
fun oldDailyFiles(names: Collection<String>): List<String> =
    names.filter(dailyName::matches).sortedDescending().drop(DAILY_FILES_KEPT)
