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
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupFormatTest {
    private val backup = Backup(
        startedAt = 1_700_000_000_000,
        people = listOf(
            PersonEntity(
                1,
                "Mom \"Ma\" 💛",
                "+44 7700 900001",
                "key-1",
                1_700_000_000_000,
                whatsAppNumber = "+44 7700 900009"
            ),
            PersonEntity(4, null, "+44 7700 900002", "key-4", 1_700_000_000_001, removedAt = 5)
        ),
        reachOuts = listOf(
            ReachOutEntity(1, 1, 1_700_000_100_000, ReachOutMethod.CALL),
            ReachOutEntity(3, 4, 1_700_000_200_000, ReachOutMethod.WHATSAPP)
        ),
        reminders = ReminderSettings(
            style = ReminderStyle.CHOOSE,
            timesAWeek = 5,
            timesOfDay = setOf(TimeOfDay.MORNINGS, TimeOfDay.EVENINGS),
            quietHours = QuietHours(LocalTime.of(21, 30), LocalTime.of(7, 0)),
            chosenTimes = listOf(
                ChosenTime(setOf(DayOfWeek.MONDAY), LocalTime.of(7, 5), "Café | early"),
                ChosenTime(setOf(DayOfWeek.FRIDAY, DayOfWeek.SUNDAY), TimeOfDay.AFTERNOON, "Tea")
            )
        ),
        timesChosen = true
    )

    private val text = backup.toText()

    private fun changed(from: String, to: String): String {
        assertNotEquals("$from isn't in the file", text, text.replace(from, to))
        return text.replace(from, to)
    }

    @Test
    fun whatIsSaved_isReadBack() {
        assertEquals(backup, readBackup(text))
    }

    /** Version 1 as first released: files people have must open forever. */
    @Test
    fun theFirstVersionsFile_stillOpens() {
        val file = """
            {"app": "Been a While", "version": 1, "startedAt": 1700000000000,
             "people": [{"id": 1, "name": "Mom", "phoneNumber": "+44 7700 900001",
                         "lookupKey": "key-1", "addedAt": 1700000000000}],
             "reachOuts": [{"id": 1, "personId": 1, "at": 1700000100000, "method": "CALL"}],
             "reminders": {"style": "SURPRISE", "timesAWeek": 3, "timesOfDay": ["EVENINGS"],
                           "quietFrom": "22:00", "quietTo": "08:00", "timesChosen": false,
                           "chosenTimes": [{"days": ["TUESDAY"], "time": "19:30", "note": ""}]}}
        """
        val read = readBackup(file)!!
        assertEquals("Mom", read.people.single().name)
        assertEquals(ReachOutMethod.CALL, read.reachOuts.single().method)
        assertEquals(LocalTime.of(19, 30), read.reminders.chosenTimes.single().time)
    }

    @Test
    fun filesThatArentBackups_cantBeUsed() {
        listOf("", "hello", "{}", "[]", "null", "{\"app\": \"Been a While\"}").forEach {
            assertNull(it, readBackup(it))
        }
        assertNull(readBackup(changed("\"app\": \"Been a While\"", "\"app\": \"Other\"")))
    }

    @Test
    fun aDamagedFile_cantBeUsed() {
        // Cut off at any point.
        (0 until text.length step 25).forEach { assertNull(readBackup(text.take(it))) }
        // A reach-out to nobody, two people with one ID, and values out of range.
        assertNull(readBackup(changed("\"personId\": 4", "\"personId\": 9")))
        assertNull(readBackup(changed("\"id\": 4", "\"id\": 1")))
        assertNull(readBackup(changed("\"WHATSAPP\"", "\"PIGEON\"")))
        assertNull(readBackup(changed("\"21:30\"", "\"25:30\"")))
        assertNull(readBackup(changed("\"AFTERNOON\"", "\"TEATIME\"")))
        assertNull(readBackup(text.replace(Regex("\"MONDAY\""), "")))
        assertNull(readBackup(changed("\"timesAWeek\": 5", "\"timesAWeek\": 0")))
    }

    @Test
    fun aNewerAppsFile_cantBeUsed_butSmallAdditionsCan() {
        assertNull(readBackup(changed("\"version\": 1", "\"version\": 2")))
        assertEquals(
            backup,
            readBackup(changed("\"version\": 1", "\"version\": 1, \"extra\": [1]"))
        )
    }

    @Test
    fun oldDailyFiles_areAllButTheNewest7_andNeverFilesTheUserSaved() {
        val day = LocalDate.of(2026, 12, 14)
        val daily = (0L..8L).map { dailyFileName(day.minusDays(it)) }
        val others = listOf(backupFileName(day.minusYears(1)), "notes.json", "photo.jpg")

        assertEquals(daily.takeLast(2).toSet(), oldDailyFiles((daily + others).shuffled()).toSet())
        assertEquals(emptyList<String>(), oldDailyFiles(daily.take(7) + others))
    }

    @Test
    fun nextDailyBackup_isTheNext2AM() {
        val zone = ZoneId.of("Asia/Kolkata")
        val day = LocalDate.of(2026, 12, 14)
        fun at(hour: Int) = nextDailyBackup(day.atTime(hour, 0).atZone(zone)).toLocalDateTime()
        assertEquals(day.atTime(2, 0), at(1))
        assertEquals(day.plusDays(1).atTime(2, 0), at(2))
        assertEquals(day.plusDays(1).atTime(2, 0), at(22))
    }
}
