// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import app.brixdorf.beenawhile.data.AppearanceRepository
import app.brixdorf.beenawhile.data.DataStoreMilestoneRepository
import app.brixdorf.beenawhile.data.DataStoreNoteRepository
import app.brixdorf.beenawhile.data.DataStoreNotificationRepository
import app.brixdorf.beenawhile.data.DataStoreReminderRepository
import app.brixdorf.beenawhile.data.DataStoreSetupRepository
import app.brixdorf.beenawhile.data.FeedbackSender
import app.brixdorf.beenawhile.data.MilestoneRepository
import app.brixdorf.beenawhile.data.NoteRepository
import app.brixdorf.beenawhile.data.NotificationRepository
import app.brixdorf.beenawhile.data.OfflinePeopleRepository
import app.brixdorf.beenawhile.data.PeopleRepository
import app.brixdorf.beenawhile.data.PhoneNumbers
import app.brixdorf.beenawhile.data.ReminderRepository
import app.brixdorf.beenawhile.data.SetupRepository
import app.brixdorf.beenawhile.data.backup.AndroidBackupFiles
import app.brixdorf.beenawhile.data.backup.BackupRepository
import app.brixdorf.beenawhile.data.backup.Backups
import app.brixdorf.beenawhile.data.backup.DailyBackup
import app.brixdorf.beenawhile.data.contacts.AndroidContactsSource
import app.brixdorf.beenawhile.data.contacts.ContactsSource
import app.brixdorf.beenawhile.data.contacts.Relink
import app.brixdorf.beenawhile.data.local.BeenAWhileDatabase
import app.brixdorf.beenawhile.reminders.AppAlarm
import app.brixdorf.beenawhile.reminders.DailyCheck
import app.brixdorf.beenawhile.reminders.NotificationKind
import app.brixdorf.beenawhile.reminders.Notifications
import app.brixdorf.beenawhile.reminders.ReminderReceiver
import app.brixdorf.beenawhile.reminders.ReminderScheduler
import app.brixdorf.beenawhile.reminders.ShareAsk
import app.brixdorf.beenawhile.ui.FEEDBACK_URL
import app.brixdorf.beenawhile.ui.appVersion
import app.brixdorf.beenawhile.ui.setup.mayReadContacts
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow

/** Creates the app's shared objects once, and hands them to whoever needs them. */
class AppContainer(
    context: Context,
    analytics: Analytics? = null,
    feedbackAddress: String = FEEDBACK_URL
) {
    val clock: Clock = PhoneClock

    /** For work that outlives any screen, such as a reminder alarm going off. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Tests bring their own, so they send nothing. */
    val analytics = analytics ?: AptabaseAnalytics(context, appScope)

    val database: BeenAWhileDatabase = Room.databaseBuilder(
        context,
        BeenAWhileDatabase::class.java,
        "been_a_while.db"
    ).setDriver(AndroidSQLiteDriver()).build()

    val peopleRepository: PeopleRepository = OfflinePeopleRepository(database.personDao(), clock)

    // One store for every setting: two on the same file would clash.
    private val settings =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }

    /** Tests pass an empty address, so they send nothing. */
    val feedback = FeedbackSender(feedbackAddress, context.appVersion())

    val setupRepository: SetupRepository = DataStoreSetupRepository(settings)

    val noteRepository: NoteRepository = DataStoreNoteRepository(settings)

    val milestoneRepository: MilestoneRepository = DataStoreMilestoneRepository(settings)

    val reminderRepository: ReminderRepository = DataStoreReminderRepository(settings)

    val appearanceRepository = AppearanceRepository(settings)

    val notificationRepository: NotificationRepository =
        DataStoreNotificationRepository(settings)

    val reminders = ReminderScheduler(context, reminderRepository, setupRepository, clock)

    val shareAsk = ShareAsk(notificationRepository, setupRepository, peopleRepository, clock)

    private val dailyCheck = DailyCheck(
        context,
        notificationRepository,
        reminderRepository,
        peopleRepository,
        setupRepository,
        shareAsk,
        clock
    )

    private val backupRepository = BackupRepository(settings)

    val dailyBackup: Flow<DailyBackup> = backupRepository.daily

    val backups = Backups(
        AndroidBackupFiles(context.contentResolver),
        backupRepository,
        database.personDao(),
        peopleRepository,
        setupRepository,
        reminderRepository,
        milestoneRepository,
        notificationRepository,
        clock,
        AppAlarm(context, ReminderReceiver.ACTION_BACKUP)
    )

    /** Shows what is due and sets every alarm again. Reminders first: see [DailyCheck]. */
    suspend fun updateAlarms() {
        reminders.update()
        dailyCheck.update()
        backups.update()
    }

    /** "Never ask again": no more asking to share, in the app or as a notification. */
    suspend fun neverAskToShare(context: Context) {
        notificationRepository.saveShareNever(true)
        if (!Notifications.turnOff(context, NotificationKind.SHARE)) {
            Notifications.delete(context, NotificationKind.SHARE)
        }
    }

    val phoneNumbers = PhoneNumbers(PhoneNumbers.countryOf(context))

    val contactsSource: ContactsSource =
        AndroidContactsSource(context.contentResolver, context.resources)

    val relink =
        Relink(peopleRepository, contactsSource, phoneNumbers::same) { context.mayReadContacts() }
}

/**
 * The phone's clock, in its time zone at each moment: unlike Clock.systemDefaultZone(), it
 * follows a time zone change while the app runs.
 */
private object PhoneClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()

    override fun withZone(zone: ZoneId): Clock = system(zone)

    override fun instant(): Instant = Instant.now()
}
