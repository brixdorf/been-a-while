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
import app.brixdorf.beenawhile.data.KnownPerson
import app.brixdorf.beenawhile.data.PickedContact
import app.brixdorf.beenawhile.data.ReachOutMethod
import app.brixdorf.beenawhile.data.backup.DailyBackup
import app.brixdorf.beenawhile.data.contacts.Contact
import app.brixdorf.beenawhile.data.contacts.ContactNumber
import app.brixdorf.beenawhile.reminders.ChosenTime
import app.brixdorf.beenawhile.reminders.ReminderSettings
import app.brixdorf.beenawhile.reminders.ReminderStyle
import app.brixdorf.beenawhile.reminders.TimeOfDay
import app.brixdorf.beenawhile.ui.people.PeopleScreen
import app.brixdorf.beenawhile.ui.people.PersonRow
import app.brixdorf.beenawhile.ui.people.TimeAgo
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
import app.brixdorf.beenawhile.ui.stats.DayPart
import app.brixdorf.beenawhile.ui.stats.MilestoneScreen
import app.brixdorf.beenawhile.ui.stats.MonthBar
import app.brixdorf.beenawhile.ui.stats.MonthStats
import app.brixdorf.beenawhile.ui.stats.MoreOftenRow
import app.brixdorf.beenawhile.ui.stats.StatsScreen
import app.brixdorf.beenawhile.ui.stats.StatsState
import app.brixdorf.beenawhile.ui.stats.UsualTime
import app.brixdorf.beenawhile.ui.stats.YearBar
import app.brixdorf.beenawhile.ui.stats.YearStats
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import app.brixdorf.beenawhile.ui.today.Banner
import app.brixdorf.beenawhile.ui.today.Note
import app.brixdorf.beenawhile.ui.today.NoteKind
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

    protected fun capture(name: String, actions: () -> Unit = {}, content: @Composable () -> Unit) {
        composeTestRule.setContent { BeenAWhileTheme { Surface { content() } } }
        actions()
        composeTestRule.waitForIdle()
        captureScreenRoboImage("${name}_$mode.png")
    }

    // The spec's screen 7 contacts, all made up.
    private val arjun = contact("Arjun Kapoor", "+91 98765 43210", "+91 80 4123 9876")
    private val contacts = listOf(
        contact("Aai", "+91 99000 00001"),
        contact("Anita Nair", "+91 99887 66554"),
        arjun,
        contact("Dad", "+91 99000 00002"),
        contact("Meera Khanna"),
        contact("Mom", "+44 7700 900001"),
        contact("Priya Sharma", "+44 7700 900002"),
        contact("Rohan Nair", "+91 90000 11111"),
        contact("Sara D'Souza", "+91 90000 22222")
    )

    // Enough for the letter rail, with some letters left out and an accent.
    private val manyContacts = contacts + listOf(
        "Bela", "Chitra Rao", "Dev Anand", "Divya", "Élodie Martin", "Esha", "Farhan", "Gita",
        "Harsh", "Imran Sheikh", "Jaya", "Kabir", "Kavya", "Leela", "Lucas", "Neha", "Nikhil",
        "Ravi", "Tara", "Uma", "Vikram", "Yusuf", "+91 98000 12345"
    ).map { contact(it, "+91 99000 00003") }

    private fun picker(
        name: String,
        numberChoice: NumberChoice? = null,
        contacts: List<Contact> = this.contacts,
        actions: () -> Unit = {}
    ) = capture(name, actions) {
        PickerScreen(
            inSetup = true,
            items = pickerItems(pickerEntries(contacts), ""),
            query = "",
            picked = mapOf(
                "k-Aai" to "+91 99000 00001",
                "k-Mom" to "+44 7700 900001",
                "k-Priya Sharma" to "+44 7700 900002"
            ),
            numberChoice = numberChoice,
            onBack = {},
            onQueryChange = {},
            onToggle = {},
            onChooseNumber = {},
            onDismissNumberChoice = {},
            onContinue = {}
        )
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

    protected fun people(name: String, list: List<PersonRow>? = people, actions: () -> Unit = {}) =
        capture(name, actions) {
            PeopleScreen(people = list, onRemove = {}, onAdd = {}, onOpen = {})
        }

    private fun tap(text: String) = composeTestRule.onNodeWithText(text).performClick()

    // Spec screens 32 to 36.
    protected val arjunsPage = PersonState(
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
    protected val rohansPage = arjunsPage.copy(
        person = people[3],
        addedOn = LocalDate.of(2025, 3, 14),
        numbers = emptyList(),
        phoneLabel = null,
        missing = true
    )

    protected fun person(
        name: String,
        state: PersonState = arjunsPage,
        sheet: PersonSheet? = null
    ) = capture(name) {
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
        PersonSheets(
            sheet,
            state,
            onChangeNumber = {},
            onNumber = { _, _ -> },
            onNumberSet = {},
            onOneNumber = {},
            onRelink = {},
            onAskRemove = {},
            onRemove = {},
            onClose = {}
        )
    }

    @Test
    fun person() = person("person")

    @Test
    fun personBack() = person(
        "person_note",
        arjunsPage.copy(
            person = people[2].copy(reachOutCount = 5, lastReachOut = TimeAgo.Today),
            lastMethod = ReachOutMethod.WHATSAPP,
            note = Note(NoteKind.PERSON_COUNT, 5)
        )
    )

    @Test
    fun personNeverReached() = person(
        "person_no_reach_outs",
        arjunsPage.copy(person = people[5], lastMethod = null, longestGap = null)
    )

    @Test
    fun personEdit() = person("person_edit", sheet = PersonSheet.Edit)

    @Test
    fun personTwoNumbers() = person(
        "person_edit_two_numbers",
        arjunsPage.copy(whatsAppNumber = "+44 7700 900123"),
        PersonSheet.Edit
    )

    @Test
    fun personPickANumber() = person(
        "person_number",
        arjunsPage.copy(whatsAppNumber = "+44 7700 900123"),
        PersonSheet.Number(ReachOutMethod.WHATSAPP, arjunsPage.numbers!!, "+44 7700 900123")
    )

    @Test
    fun personMissing() = person("person_missing", rohansPage)

    @Test
    fun personMissingEdit() = person("person_missing_edit", rohansPage, PersonSheet.Edit)

    private val priya = PersonRow(2, "Priya Sharma", "Priya", "P", 1, 6, TimeAgo.Days(23))

    protected fun today(name: String, state: TodayState, banner: Banner? = null) = capture(name) {
        // The same 7 round the ring every run.
        TodayScreen(
            state,
            evening = false,
            hasWhatsApp = true,
            canCall = true,
            onReveal = {},
            onCall = {},
            onWhatsApp = {},
            onAdd = {},
            onSettings = {},
            banner = banner,
            random = Random(7)
        )
    }

    protected fun todayIdle(name: String) = today(name, TodayState(people, null, 0))

    // More than the ring's 7.
    private val twelve = (1L..12L).map {
        val name = "ABCDEFGHJKLM"[it.toInt() - 1].toString()
        PersonRow(it, name, name, name, ((it - 1) % 4).toInt(), 1, TimeAgo.Days(3))
    }

    protected fun todayIdleManyPeople(name: String) = today(name, TodayState(twelve, null, 0))

    // A short name, to show its pen circle is still wider than tall.
    private val sai = PersonRow(7, "Sai", "Sai", "S", 2, 3, TimeAgo.Days(23))

    protected fun todayResult(name: String) = today(name, TodayState(people, priya, 1))

    protected fun todayOnePerson(name: String) = today(name, TodayState(listOf(sai), sai, 0))

    protected fun todayEmpty(name: String) = today(name, TodayState(emptyList(), null, 0))

    /**
     * Spec screens 25 and 26 with [note], and the snackbar (shown at the bottom, as there is no
     * bottom bar).
     */
    protected fun todayReachedOut(name: String, note: Note = Note(NoteKind.MONTH, 25)) =
        capture(name) {
            val snackbars = remember { SnackbarHostState() }
            LaunchedEffect(Unit) { snackbars.showSnackbar("Counted as a reach-out", "Undo") }
            Box {
                TodayScreen(
                    TodayState(people, priya, 1, reachedOut = ReachedOut(priya, note, true)),
                    evening = false,
                    hasWhatsApp = true,
                    canCall = true,
                    onReveal = {},
                    onCall = {},
                    onWhatsApp = {},
                    onAdd = {},
                    onSettings = {}
                )
                SnackbarHost(snackbars, Modifier.align(Alignment.BottomCenter)) { UndoSnackbar(it) }
            }
        }

    @Test
    fun todayIdle() = todayIdle("today_idle")

    @Test
    fun todayIdleManyPeople() = todayIdleManyPeople("today_idle_many_people")

    @Test
    fun todayResult() = todayResult("today_result")

    @Test
    fun todayOnePerson() = todayOnePerson("today_one_person")

    @Test
    fun todayEmpty() = todayEmpty("today_empty")

    @Test
    fun todayReachedOut() = todayReachedOut("today_reached_out")

    @Test
    fun todayReachedOutThanks() = todayReachedOut("today_reached_out_thanks", Note(NoteKind.THANKS))

    @Test
    fun todayRemindersOff() =
        today("today_reminders_off", TodayState(people, null, 0), Banner.REMINDERS_OFF)

    @Test
    fun todayBatteryBanner() =
        today("today_battery_banner", TodayState(people, null, 0), Banner.BATTERY)

    // Spec screens 37 to 41, with the spec's numbers.

    private fun row(id: Long, name: String, colorIndex: Int) =
        PersonRow(id, name, name, name.take(1), colorIndex, 0, null)

    private val statsPeople = listOf(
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

    private val november = YearMonth.of(2026, 11)

    private val statsReady = StatsState.Ready(
        month = MonthStats(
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
            backInTouch = BackInTouch(listOf(statsPeople[2], statsPeople[3]), 61),
            firsts = listOf(statsPeople[5], statsPeople[6]),
            moreOften = MoreOftenRow(statsPeople[1], 4, 1)
        ),
        circle = CircleStats(
            bars = listOf(
                CircleBar(statsPeople[2], 4, null),
                CircleBar(statsPeople[4], 5, null),
                CircleBar(statsPeople[0], 12, null),
                CircleBar(statsPeople[8], 1, 41),
                CircleBar(statsPeople[1], 6, null),
                CircleBar(statsPeople[7], 2, 35),
                CircleBar(statsPeople[3], 3, null)
            ),
            longestGap = 61
        ),
        year = YearStats(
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
            backInTouch = listOf(2, 3, 7, 8, 4).map { statsPeople[it] },
            everyDays = 2,
            fullestDay = DayMemory(LocalDate.of(2026, 11, 8), statsPeople.take(3))
        )
    )

    protected fun stats(name: String, tab: Int, state: StatsState = statsReady) = capture(name) {
        StatsScreen(state, onShowMonth = {}, startTab = tab)
    }

    @Test
    fun statsMonth() = stats("stats_month", 0)

    @Test
    fun statsCircle() = stats("stats_circle", 1)

    @Test
    fun statsYear() = stats("stats_year", 2)

    /** Nothing to show yet but the totals, as in the first days. */
    @Test
    fun statsYearFewReachOuts() = stats(
        "stats_year_few",
        2,
        statsReady.copy(
            year = statsReady.year.copy(
                best = null,
                backInTouchTimes = 0,
                backInTouch = emptyList(),
                everyDays = null,
                fullestDay = null
            )
        )
    )

    /** The tabs' box halfway to Year, its corners as round as at rest. */
    @Test
    fun statsTabsSliding() {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            BeenAWhileTheme {
                Surface { StatsScreen(statsReady, onShowMonth = {}) }
            }
        }
        composeTestRule.mainClock.advanceTimeBy(2_000)
        composeTestRule.onNode(hasText("Year") and isSelectable()).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(96)
        composeTestRule.waitForIdle()
        captureScreenRoboImage("stats_tabs_sliding_$mode.png")
    }

    @Test
    fun statsDayOne() = stats("stats_day_one", 0, StatsState.DayOne)

    @Test
    fun milestone() = capture("milestone") { MilestoneScreen(50, onKeepGoing = {}, onShare = {}) }

    protected fun settings(
        name: String,
        style: ReminderStyle = ReminderStyle.SURPRISE,
        actions: () -> Unit = {}
    ) = capture(name, actions) {
        SettingsScreen(
            state = SettingsState(ReminderSettings(style = style), Appearance.SYSTEM),
            version = "1.0.0",
            onBack = {},
            onReminders = {},
            onStyle = {},
            onAppearance = {},
            onShare = {},
            links = SettingsLinks()
        )
    }

    @Test
    fun settings() = settings("settings")

    @Test
    fun settingsFurtherDown() = settings("settings_further_down", ReminderStyle.CHOOSE) {
        composeTestRule.onNodeWithText("Been a While 1.0.0").performScrollTo()
    }

    @Test
    fun settingsStyle() = settings("settings_style") { tap("Style") }

    @Test
    fun settingsHowOften() = settings("settings_how_often") { tap("How often") }

    @Test
    fun settingsTimesOfDay() = settings("settings_times_of_day") { tap("Times of day") }

    @Test
    fun settingsQuietHours() = settings("settings_quiet_hours") { tap("Quiet hours") }

    @Test
    fun settingsAppearance() = settings("settings_appearance") {
        composeTestRule.onNodeWithText("Appearance").performScrollTo().performClick()
    }

    @Test
    fun yourTimes() = capture("settings_your_times") {
        YourTimesScreen(
            // One of them in the default quiet hours.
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

    protected fun feedback(
        name: String,
        message: String = "",
        status: FeedbackStatus = FeedbackStatus.WRITING
    ) = capture(name) {
        FeedbackScreen(message, "", status, {}, {}, {}, {})
    }

    @Test
    fun feedback() = feedback("feedback")

    @Test
    fun feedbackNotSent() = feedback(
        "feedback_not_sent",
        "Could the ring show photos?",
        FeedbackStatus.NOT_SENT
    )

    @Test
    fun feedbackSent() = feedback("feedback_sent", status = FeedbackStatus.SENT)

    @Test
    fun privacy() = capture("privacy") { PrivacyScreen(onBack = {}, onFullPolicy = {}) }

    private fun credit(name: String, licence: String) =
        Credit(name, licence, "SIL Open Font License 1.1", "Erik Kennedy", licenceText)

    private val licenceText = File("../licences/Figtree-OFL.txt").readText()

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

    private fun backup(name: String, daily: DailyBackup) = capture(name) {
        BackupScreen(
            daily,
            today = LocalDate.of(2026, 12, 14),
            zone = ZoneOffset.UTC,
            onBack = {},
            onDaily = {},
            onChangeFolder = {},
            onSave = {},
            onRestore = {}
        )
    }

    private val dailyOn = DailyBackup(
        on = true,
        folderName = "Documents/Been a While",
        lastSaved = Instant.parse("2026-12-14T02:04:00Z")
    )

    @Test
    fun backupOff() = backup("backup_off", DailyBackup())

    @Test
    fun backupOn() = backup("backup_on", dailyOn)

    @Test
    fun backupFailed() = backup("backup_failed", dailyOn.copy(failed = true))

    @Test
    fun restoreConfirm() = capture("restore_confirm") {
        ConfirmRestoreDialog("been-a-while-2026-12-02.json", onRestore = {}, onCancel = {})
    }

    @Test
    fun restoreBadFile() = capture("restore_bad_file") {
        BadFileDialog("been-a-while-backup (1).json", onChooseAnother = {}, onCancel = {})
    }

    @Test
    fun restored() = capture("restored") {
        fun missing(id: Long, name: String, taken: Boolean) = MissingPerson(
            KnownPerson(id, "key-$id", "+44 7700 90000$id", onList = true),
            name,
            name.take(1),
            taken
        )
        RestoredDialog(
            RestoreStep.Restored(
                people = 7,
                reachOuts = 142,
                missing = listOf(missing(4, "Rohan Nair", false), missing(5, "Sara", true))
            ),
            onRelink = {},
            onDone = {}
        )
    }

    @Test
    fun sharePopUp() = capture("share_pop_up") {
        SharePopUp(onShare = {}, onLater = {}, onNever = {})
    }

    @Test
    fun batteryHelp() = batteryHelp("settings_battery_help", unrestricted = false)

    @Test
    fun batteryAllSet() = batteryHelp("settings_battery_all_set", unrestricted = true)

    protected fun batteryHelp(name: String, unrestricted: Boolean) = capture(name) {
        BatteryHelpScreen(unrestricted, direct = true, onBack = {}, onOpen = {})
    }

    @Test
    fun launch() = capture("launch") { LaunchScreen(onDone = {}) }

    @Test
    fun welcome() = capture("setup_welcome") { WelcomeScreen(onNext = {}) }

    // The spec's times on screen 11.
    private val spec11 = ReminderSettings().let {
        it.copy(
            chosenTimes = listOf(it.chosenTimes[0].copy(note = "After dinner")) +
                it.chosenTimes.drop(1)
        )
    }

    protected fun reminders(
        name: String,
        style: ReminderStyle,
        exactAsk: Boolean = false,
        actions: () -> Unit = {}
    ) = capture(name, actions) {
        RemindersScreen(
            state = RemindersState(spec11.copy(style = style)),
            exactAsk = exactAsk,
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
    fun remindersSurpriseMe() = reminders("setup_reminders_surprise", ReminderStyle.SURPRISE)

    @Test
    fun remindersIChoose() = reminders("setup_reminders_choose", ReminderStyle.CHOOSE)

    @Test
    fun remindersAddTime() =
        reminders("setup_reminders_add_time", ReminderStyle.CHOOSE) { tap("Add a time") }

    @Test
    fun remindersAddSlot() = reminders("setup_reminders_add_slot", ReminderStyle.CHOOSE) {
        tap("Add a time")
        tap("Evenings")
    }

    @Test
    fun remindersEditTime() = reminders("setup_reminders_edit_time", ReminderStyle.CHOOSE) {
        composeTestRule.onNode(hasContentDescription("Edit Tuesday", substring = true))
            .performClick()
    }

    @Test
    fun remindersExactAsk() =
        reminders("setup_reminders_exact", ReminderStyle.CHOOSE, exactAsk = true)

    @Test
    fun notificationsAsk() = capture("setup_notifications") {
        NotificationsAskScreen(onBack = {}, onAllow = {}, onNotNow = {})
    }

    @Test
    fun contactsAsk() = capture("setup_contacts") {
        ContactsAskScreen(onBack = {}, onShowContacts = {}, onOneByOne = {})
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

    @Test
    fun picker() = picker("setup_picker")

    @Test
    fun pickerWithRail() = picker("picker_rail", contacts = manyContacts)

    @Test
    fun pickerDraggingAlongTheRail() = picker("picker_rail_drag", contacts = manyContacts) {
        composeTestRule.onNodeWithTag("letter rail").performTouchInput {
            down(topCenter)
            // K, the eleventh of 27.
            moveTo(Offset(centerX, height * 10.5f / 27))
        }
    }

    @Test
    fun numberSheet() = picker("setup_number", NumberChoice(arjun, "+91 98765 43210"))

    @Test
    fun peopleList() = people("people_list")

    @Test
    fun peopleEditMode() = people("people_edit") { tap("Edit") }

    @Test
    fun peopleEmpty() = people("people_empty", emptyList())

    @Test
    fun removeSheet() = people("people_remove_sheet") {
        tap("Edit")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Remove Arjun Kapoor").performClick()
    }
}

class LightScreenshotTest : ScreenshotTest("light") {
    @Config(fontScale = 2.0f)
    @Test
    fun batteryHelpAtTheLargestFont() =
        batteryHelp("settings_battery_help_largest_font", unrestricted = false)

    @Config(fontScale = 2.0f)
    @Test
    fun settingsAtTheLargestFont() = settings("settings_largest_font")

    @Config(fontScale = 2.0f)
    @Test
    fun remindersAddTimeAtTheLargestFont() =
        reminders("setup_reminders_add_time_largest_font", ReminderStyle.CHOOSE) {
            composeTestRule.onNodeWithText("Add a time").performScrollTo().performClick()
        }

    @Config(fontScale = 2.0f)
    @Test
    fun personMissingAtTheLargestFont() = person("person_missing_largest_font", rohansPage)

    @Config(fontScale = 2.0f)
    @Test
    fun personEditAtTheLargestFont() = person(
        "person_edit_largest_font",
        arjunsPage.copy(whatsAppNumber = "+44 7700 900123"),
        PersonSheet.Edit
    )

    @Config(fontScale = 2.0f)
    @Test
    fun todayIdleAtTheLargestFont() = todayIdle("today_idle_largest_font")

    @Config(fontScale = 2.0f)
    @Test
    fun todayResultAtTheLargestFont() = todayResult("today_result_largest_font")

    @Config(fontScale = 2.0f)
    @Test
    fun todayOnePersonAtTheLargestFont() = todayOnePerson("today_one_person_largest_font")

    @Config(fontScale = 2.0f)
    @Test
    fun todayIdleManyPeopleAtTheLargestFont() =
        todayIdleManyPeople("today_idle_many_people_largest_font")

    @Config(fontScale = 2.0f)
    @Test
    fun todayEmptyAtTheLargestFont() = todayEmpty("today_empty_largest_font")

    @Config(fontScale = 2.0f)
    @Test
    fun todayReachedOutAtTheLargestFont() =
        todayReachedOut("today_reached_out_largest_font", Note(NoteKind.THANKS))

    // A hyphenated name, a word too long for any line, and a short name. 2.0 is the largest
    // font size Android offers (Android 14 and newer).
    @Config(fontScale = 2.0f)
    @Test
    fun peopleAtTheLargestFont() = people(
        "people_largest_font",
        listOf(
            PersonRow(
                1,
                "Mary-Jane Venkataraghavan Iyer",
                "Mary-Jane",
                "M",
                0,
                128,
                TimeAgo.Months(11)
            ),
            PersonRow(2, "Wolfeschlegelsteinhausenbergerdorff", "W", "W", 1, 3, TimeAgo.Days(4)),
            PersonRow(3, "Arjun Kapoor", "Arjun", "A", 2, 4, TimeAgo.Yesterday)
        )
    )
}

@Config(qualifiers = "+night")
class DarkScreenshotTest : ScreenshotTest("dark")
