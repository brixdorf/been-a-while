// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.data.Appearance
import app.brixdorf.beenawhile.data.DayPart
import app.brixdorf.beenawhile.data.KnownPerson
import app.brixdorf.beenawhile.data.Note
import app.brixdorf.beenawhile.data.NoteKind
import app.brixdorf.beenawhile.data.PickedContact
import app.brixdorf.beenawhile.data.ReachOutMethod
import app.brixdorf.beenawhile.data.TimeAgo
import app.brixdorf.beenawhile.data.UsualTime
import app.brixdorf.beenawhile.data.backup.DailyBackup
import app.brixdorf.beenawhile.data.contacts.Contact
import app.brixdorf.beenawhile.data.contacts.ContactNumber
import app.brixdorf.beenawhile.reminders.ChosenTime
import app.brixdorf.beenawhile.reminders.ReminderSettings
import app.brixdorf.beenawhile.reminders.ReminderStyle
import app.brixdorf.beenawhile.reminders.TimeOfDay
import app.brixdorf.beenawhile.ui.people.PeopleScreen
import app.brixdorf.beenawhile.ui.people.PersonRow
import app.brixdorf.beenawhile.ui.person.PersonScreen
import app.brixdorf.beenawhile.ui.person.PersonSheet
import app.brixdorf.beenawhile.ui.person.PersonSheets
import app.brixdorf.beenawhile.ui.person.PersonState
import app.brixdorf.beenawhile.ui.picker.NumberChoice
import app.brixdorf.beenawhile.ui.picker.PickerScreen
import app.brixdorf.beenawhile.ui.picker.contact
import app.brixdorf.beenawhile.ui.picker.pickerEntries
import app.brixdorf.beenawhile.ui.picker.pickerItems
import app.brixdorf.beenawhile.ui.settings.AboutScreen
import app.brixdorf.beenawhile.ui.settings.BackupScreen
import app.brixdorf.beenawhile.ui.settings.BadFileDialog
import app.brixdorf.beenawhile.ui.settings.BatteryHelpScreen
import app.brixdorf.beenawhile.ui.settings.ConfirmRestoreDialog
import app.brixdorf.beenawhile.ui.settings.Credit
import app.brixdorf.beenawhile.ui.settings.FeedbackScreen
import app.brixdorf.beenawhile.ui.settings.FeedbackStatus
import app.brixdorf.beenawhile.ui.settings.LicenceScreen
import app.brixdorf.beenawhile.ui.settings.MissingPerson
import app.brixdorf.beenawhile.ui.settings.PrivacyScreen
import app.brixdorf.beenawhile.ui.settings.RestoreStep
import app.brixdorf.beenawhile.ui.settings.RestoredDialog
import app.brixdorf.beenawhile.ui.settings.SettingsLinks
import app.brixdorf.beenawhile.ui.settings.SettingsScreen
import app.brixdorf.beenawhile.ui.settings.SettingsState
import app.brixdorf.beenawhile.ui.settings.YourTimesScreen
import app.brixdorf.beenawhile.ui.setup.ContactsAskScreen
import app.brixdorf.beenawhile.ui.setup.NotificationsAskScreen
import app.brixdorf.beenawhile.ui.setup.OneByOneScreen
import app.brixdorf.beenawhile.ui.setup.RemindersScreen
import app.brixdorf.beenawhile.ui.setup.RemindersState
import app.brixdorf.beenawhile.ui.setup.WelcomeScreen
import app.brixdorf.beenawhile.ui.stats.BackInTouch
import app.brixdorf.beenawhile.ui.stats.CircleBar
import app.brixdorf.beenawhile.ui.stats.CircleStats
import app.brixdorf.beenawhile.ui.stats.DayMemory
import app.brixdorf.beenawhile.ui.stats.MilestoneScreen
import app.brixdorf.beenawhile.ui.stats.MonthBar
import app.brixdorf.beenawhile.ui.stats.MonthStats
import app.brixdorf.beenawhile.ui.stats.MoreOftenRow
import app.brixdorf.beenawhile.ui.stats.StatsScreen
import app.brixdorf.beenawhile.ui.stats.StatsState
import app.brixdorf.beenawhile.ui.stats.YearBar
import app.brixdorf.beenawhile.ui.stats.YearStats
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import app.brixdorf.beenawhile.ui.today.Banner
import app.brixdorf.beenawhile.ui.today.ReachedOut
import app.brixdorf.beenawhile.ui.today.SharePopUp
import app.brixdorf.beenawhile.ui.today.TodayScreen
import app.brixdorf.beenawhile.ui.today.TodayState
import app.brixdorf.beenawhile.ui.today.UndoSnackbar
import com.github.takahirom.roborazzi.captureScreenRoboImage
import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneOffset
import kotlin.random.Random
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** One image per screen, to compare with the spec's mockups. Images: app/src/test/screenshots. */
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// The test phone's size, drawn at twice the pixels so the images are sharp.
@Config(qualifiers = "w411dp-h891dp-xhdpi")
@RunWith(AndroidJUnit4::class)
abstract class ScreenshotTest(private val mode: String) {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun capture(name: String, content: @Composable () -> Unit) {
        composeTestRule.setContent { BeenAWhileTheme { Surface { content() } } }
        composeTestRule.waitForIdle()
        captureScreenRoboImage("${name}_$mode.png")
    }

    // The spec's list, plus someone saved without a name.
    private val people = listOf(
        PersonRow(1, "Mom", "Mom", "M", 0, 12, TimeAgo.Days(2)),
        PersonRow(2, "Priya Sharma", "Priya", "P", 1, 6, TimeAgo.Today),
        PersonRow(3, "Arjun Kapoor", "Arjun", "A", 2, 4, TimeAgo.Days(9)),
        PersonRow(4, "Rohan Nair", "Rohan", "R", 3, 2, TimeAgo.Weeks(5)),
        PersonRow(5, "Sara D'Souza", "Sara", "S", 0, 3, TimeAgo.Days(17)),
        PersonRow(6, "+44 7700 900006", "+44 7700 900006", null, 1, 0, null)
    )

    @Test
    fun launch() = capture("launch") { LaunchScreen(onDone = {}) }

    @Test
    fun welcome() = capture("setup_welcome") { WelcomeScreen(onNext = {}) }

    @Test
    fun contactsAsk() = capture("setup_contacts") {
        ContactsAskScreen(onBack = {}, onShowContacts = {}, onOneByOne = {})
    }

    // The spec's screen 7 contacts, all made up.
    @Test
    fun picker() = capture("setup_picker") {
        val contacts = listOf(
            contact("Aai", "+91 99000 00001"),
            contact("Anita Nair", "+91 99887 66554"),
            contact("Arjun Kapoor", "+91 98765 43210", "+91 80 4123 9876"),
            contact("Dad", "+91 99000 00002"),
            contact("Meera Khanna"),
            contact("Mom", "+44 7700 900001"),
            contact("Priya Sharma", "+44 7700 900002"),
            contact("Rohan Nair", "+91 90000 11111"),
            contact("Sara D'Souza", "+91 90000 22222")
        )
        PickerScreen(
            inSetup = true,
            items = pickerItems(pickerEntries(contacts), ""),
            query = "",
            picked = mapOf(
                "k-Aai" to "+91 99000 00001",
                "k-Mom" to "+44 7700 900001",
                "k-Priya Sharma" to "+44 7700 900002"
            ),
            numberChoice = null,
            onBack = {},
            onQueryChange = {},
            onToggle = {},
            onChooseNumber = {},
            onDismissNumberChoice = {},
            onContinue = {}
        )
    }

    @Test
    fun oneByOne() = capture("setup_one_by_one") {
        OneByOneScreen(
            inSetup = true,
            added = listOf(
                PickedContact("1", "Mom", "+44 7700 900001", id = 1),
                PickedContact("2", "Priya Sharma", "+44 7700 900002", id = 2),
                PickedContact("3", null, "+44 7700 900003", id = 3)
            ),
            chooserMissing = false,
            onBack = {},
            onAdd = {},
            onRemove = {},
            onOpenSettings = {},
            onContinue = {}
        )
    }

    // The spec's times on screen 11.
    @Test
    fun reminders() = capture("setup_reminders_surprise") {
        val settings = ReminderSettings().let {
            it.copy(
                chosenTimes = listOf(it.chosenTimes[0].copy(note = "After dinner")) +
                    it.chosenTimes.drop(1)
            )
        }
        RemindersScreen(
            state = RemindersState(settings),
            exactAsk = false,
            onBack = {},
            onStyle = {},
            onChangeTimesAWeek = {},
            onToggle = {},
            onSaveTime = { _, _ -> },
            onDelete = {},
            onContinue = {},
            onOpenExactSettings = {},
            onSkipExact = {},
            onCloseExact = {}
        )
    }

    @Test
    fun notificationsAsk() = capture("setup_notifications") {
        NotificationsAskScreen(onBack = {}, onAllow = {}, onNotNow = {})
    }

    @Test
    fun today() = capture("today_idle") {
        // The same 7 round the ring every run.
        TodayScreen(
            TodayState(people, null, 0),
            evening = false,
            hasWhatsApp = true,
            canCall = true,
            onReveal = {},
            onCall = {},
            onWhatsApp = {},
            onAdd = {},
            onSettings = {},
            random = Random(7)
        )
    }

    @Test
    fun people() = capture("people_list") {
        PeopleScreen(people = people, onRemove = {}, onAdd = {}, onOpen = {})
    }

    // Spec screens 32 to 36.
    @Test
    fun person() = capture("person") {
        val state = PersonState(
            person = people[2],
            addedOn = LocalDate.of(2026, 11, 29),
            today = LocalDate.of(2026, 12, 14),
            lastMethod = ReachOutMethod.CALL,
            longestGap = 41,
            phoneNumber = "+91 98765 43210",
            phoneLabel = "Mobile",
            whatsAppNumber = null,
            numbers = listOf(
                ContactNumber("+91 98765 43210", "Mobile"),
                ContactNumber("+91 80 4123 9876", "Work"),
                ContactNumber("+44 7700 900123", "UK")
            ),
            missing = false,
            note = null
        )
        PersonScreen(
            state,
            hasWhatsApp = true,
            canCall = true,
            onBack = {},
            onEdit = {},
            onCall = {},
            onWhatsApp = {},
            onRelink = {},
            onRemove = {}
        )
    }

    // Spec screens 37 to 41, with the spec's numbers.
    @Test
    fun stats() = capture("stats_month") {
        fun row(id: Long, name: String, colorIndex: Int) =
            PersonRow(id, name, name, name.take(1), colorIndex, 0, null)
        val people = listOf(
            row(1, "Mom", 0),
            row(2, "Priya", 1),
            row(3, "Arjun", 2),
            row(4, "Sara", 0),
            row(5, "Kabir", 2),
            row(6, "Tara", 3),
            row(7, "Dev", 1),
            row(8, "Rohan", 3),
            row(9, "Neha", 1)
        )
        val november = YearMonth.of(2026, 11)
        val month = MonthStats(
            month = november,
            count = 25,
            upFrom = 17,
            best = true,
            bars = listOf(9, 12, 11, 15, 17, 25).mapIndexed { i, count ->
                MonthBar(YearMonth.of(2026, 6 + i), count)
            },
            usual = UsualTime(weekends = false, DayPart.EVENINGS),
            calls = 18,
            whatsApp = 7,
            previous = YearMonth.of(2026, 10),
            next = null,
            backInTouch = BackInTouch(listOf(people[2], people[3]), 61),
            firsts = listOf(people[5], people[6]),
            moreOften = MoreOftenRow(people[1], 4, 1)
        )
        val circle = CircleStats(
            bars = listOf(
                CircleBar(people[2], 4, null),
                CircleBar(people[4], 5, null),
                CircleBar(people[0], 12, null),
                CircleBar(people[8], 1, 41),
                CircleBar(people[1], 6, null),
                CircleBar(people[7], 2, 35),
                CircleBar(people[3], 3, null)
            ),
            longestGap = 61
        )
        val year = YearStats(
            year = 2026,
            total = 89,
            startedIn = YearMonth.of(2026, 6),
            bars = (1..12).map {
                val counts = mapOf(6 to 9, 7 to 12, 8 to 11, 9 to 15, 10 to 17, 11 to 25)
                YearBar(YearMonth.of(2026, it), counts[it] ?: 0, faint = it !in 6..11)
            },
            best = MonthBar(november, 25),
            reached = 9,
            onList = 9,
            backInTouchTimes = 6,
            backInTouch = listOf(2, 3, 7, 8, 4).map { people[it] },
            everyDays = 2,
            fullestDay = DayMemory(LocalDate.of(2026, 11, 8), people.take(3))
        )
        StatsScreen(StatsState.Ready(month, circle, year), onShowMonth = {}, startTab = 0)
    }

    @Test
    fun milestone() = capture("milestone") { MilestoneScreen(50, onKeepGoing = {}, onShare = {}) }

    @Test
    fun settings() = capture("settings") {
        SettingsScreen(
            state = SettingsState(ReminderSettings(), Appearance.SYSTEM),
            version = "1.0.0",
            onBack = {},
            onReminders = {},
            onStyle = {},
            onAppearance = {},
            onShare = {},
            links = SettingsLinks()
        )
    }

    // One of them in the default quiet hours.
    @Test
    fun yourTimes() = capture("settings_your_times") {
        YourTimesScreen(
            RemindersState(
                ReminderSettings(
                    chosenTimes = ReminderSettings.STARTING_TIMES.take(1) +
                        ChosenTime(
                            setOf(DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY),
                            TimeOfDay.EVENINGS,
                            "After dinner"
                        ) +
                        ChosenTime(DayOfWeek.entries.toSet(), LocalTime.of(13, 0)) +
                        ChosenTime(setOf(DayOfWeek.SUNDAY), LocalTime.of(22, 30))
                ),
                suggested = true
            ),
            onBack = {},
            onSaveTime = { _, _ -> },
            onDelete = {},
            onSave = {}
        )
    }

    @Test
    fun batteryHelp() = capture("settings_battery_help") {
        BatteryHelpScreen(unrestricted = false, direct = true, onBack = {}, onOpen = {})
    }

    @Test
    fun backup() = capture("backup_off") {
        BackupScreen(
            DailyBackup(),
            today = LocalDate.of(2026, 12, 14),
            zone = ZoneOffset.UTC,
            onBack = {},
            onDaily = {},
            onChangeFolder = {},
            onSave = {},
            onRestore = {}
        )
    }

    @Test
    fun feedback() = capture("feedback") {
        FeedbackScreen("", "", FeedbackStatus.WRITING, {}, {}, {}, {})
    }

    @Test
    fun privacy() = capture("privacy") { PrivacyScreen(onBack = {}, onFullPolicy = {}) }

    private val licenceText = File("../licences/Figtree-OFL.txt").readText()

    private fun credit(name: String, licence: String) =
        Credit(name, licence, "SIL Open Font License 1.1", "Erik Kennedy", licenceText)

    @Test
    fun about() = capture("about") {
        AboutScreen(
            version = "1.0.0",
            credits = listOf(
                credit("Jetpack Compose", "Apache 2.0"),
                credit("Room", "Apache 2.0"),
                credit("Tabler Icons", "MIT"),
                credit("Humaaans", "CC0"),
                credit("Figtree", "OFL 1.1")
            ),
            onBack = {},
            onEmail = {},
            onWebsite = {},
            onSource = {},
            onLicence = {}
        )
    }

    @Test
    fun licence() = capture("licence") { LicenceScreen(credit("Figtree", "OFL 1.1"), onBack = {}) }
}

class LightScreenshotTest : ScreenshotTest("light")

@Config(qualifiers = "+night")
class DarkScreenshotTest : ScreenshotTest("dark")
