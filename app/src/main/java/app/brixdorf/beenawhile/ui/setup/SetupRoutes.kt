// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.setup

import android.Manifest.permission.POST_NOTIFICATIONS
import android.Manifest.permission.READ_CONTACTS
import android.app.Activity
import android.app.AlarmManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.brixdorf.beenawhile.AnalyticsEvent
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.data.PickedContact
import app.brixdorf.beenawhile.reminders.Notifications
import app.brixdorf.beenawhile.reminders.ReminderSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

fun Context.mayReadContacts() =
    ContextCompat.checkSelfPermission(this, READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

/** Spec screen 3: asks Android for contacts when "Show my contacts" is tapped. */
@Composable
fun ContactsAskRoute(
    onBack: () -> Unit,
    onContactsAllowed: () -> Unit,
    onContactsRefused: () -> Unit,
    onOneByOne: () -> Unit
) {
    val askForContacts = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { allowed -> if (allowed) onContactsAllowed() else onContactsRefused() }
    ContactsAskScreen(
        onBack = onBack,
        onShowContacts = { askForContacts.launch(READ_CONTACTS) },
        onOneByOne = onOneByOne
    )
}

/** Android's own chooser for one phone number. It needs no permission. */
internal class PickPhoneNumber : ActivityResultContract<Unit, Uri?>() {
    override fun createIntent(context: Context, input: Unit) =
        Intent(Intent.ACTION_PICK, Phone.CONTENT_URI)

    override fun parseResult(resultCode: Int, intent: Intent?) =
        intent?.data?.takeIf { resultCode == Activity.RESULT_OK }
}

/**
 * Spec screen 5. If contacts get allowed in Settings while it's open, [onContactsAllowed] hands
 * over to the picker.
 */
@Composable
fun OneByOneRoute(
    inSetup: Boolean,
    onBack: () -> Unit,
    onDone: () -> Unit,
    onContactsAllowed: (added: List<PickedContact>) -> Unit,
    viewModel: OneByOneViewModel = viewModel(factory = OneByOneViewModel.Factory)
) {
    val context = LocalContext.current
    val added by viewModel.added.collectAsStateWithLifecycle()
    val chooserMissing by viewModel.chooserMissing.collectAsStateWithLifecycle()
    val finished by viewModel.finished.collectAsStateWithLifecycle()
    val pickNumber = rememberLauncherForActivityResult(PickPhoneNumber(), viewModel::onPicked)
    val allowedAtStart = rememberSaveable { context.mayReadContacts() }

    LifecycleResumeEffect(Unit) {
        // Who was added goes along to the picker, still unsaved.
        if (!allowedAtStart && context.mayReadContacts()) onContactsAllowed(viewModel.added.value)
        onPauseOrDispose {}
    }
    LaunchedEffect(finished) {
        if (finished) {
            // Handled once: coming back here from the next setup step mustn't move on again.
            viewModel.onFinishHandled()
            onDone()
        }
    }

    OneByOneScreen(
        inSetup = inSetup,
        added = added,
        chooserMissing = chooserMissing,
        onBack = onBack,
        onAdd = {
            try {
                pickNumber.launch(Unit)
            } catch (_: ActivityNotFoundException) {
                viewModel.onChooserMissing()
            }
        },
        onRemove = viewModel::remove,
        onOpenSettings = {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
            )
        },
        onContinue = viewModel::finish
    )
}

/**
 * Spec screens 10 to 15. After Continue, asks for exact alarms if they're needed and off, then
 * goes on to [onNext].
 */
@Composable
fun RemindersRoute(
    onBack: () -> Unit,
    onNext: () -> Unit,
    viewModel: RemindersViewModel = viewModel(factory = RemindersViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val exactAsk = rememberExactAsk(onNext)

    state?.let {
        RemindersScreen(
            state = it,
            exactAsk = exactAsk.shown,
            onBack = onBack,
            onStyle = viewModel::setStyle,
            onChangeTimesAWeek = viewModel::changeTimesAWeek,
            onToggle = viewModel::toggle,
            onSaveTime = viewModel::saveTime,
            onDelete = viewModel::delete,
            onContinue = {
                scope.launch {
                    viewModel.save().join()
                    exactAsk.askOrGoOn(it.settings)
                }
            },
            onOpenExactSettings = exactAsk::openSettings,
            onSkipExact = exactAsk::skip,
            onCloseExact = exactAsk::close
        )
    }
}

/** Spec screen 15's question, and what comes after it: [onNext]. */
internal class ExactAsk(
    private val context: Context,
    private val showing: MutableState<Boolean>,
    private val settings: ActivityResultLauncher<Intent>,
    private val onNext: () -> Unit
) {
    val shown: Boolean get() = showing.value

    /** Asks if [reminders] need exact alarms that are off, on Android 14 and newer. */
    fun askOrGoOn(reminders: ReminderSettings) {
        val ask = reminders.needExactAlarms &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            !context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
        if (ask) showing.value = true else onNext()
    }

    fun openSettings() {
        close()
        settings.launch(
            Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.fromParts("package", context.packageName, null)
            )
        )
    }

    fun skip() {
        close()
        onNext()
    }

    fun close() {
        showing.value = false
    }
}

/** Coming back from Android's page goes on to [onNext] either way. */
@Composable
internal fun rememberExactAsk(onNext: () -> Unit): ExactAsk {
    val settings = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { onNext() }
    return ExactAsk(
        LocalContext.current,
        rememberSaveable { mutableStateOf(false) },
        settings,
        onNext
    )
}

/**
 * Spec screens 17 and 18. Allow reminders asks Android; whatever the answer, and after Not now,
 * setup is done and the first reminder is set.
 */
@Composable
fun NotificationsAskRoute(onBack: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    val container = (context.applicationContext as BeenAWhileApplication).container
    val scope = rememberCoroutineScope()
    fun finish() {
        scope.launch {
            container.setupRepository.markSetupDone(container.clock.instant())
            container.analytics.track(
                AnalyticsEvent.setupFinished(
                    container.reminderRepository.settings.first().style,
                    notifications = Notifications.permissionGranted(context)
                )
            )
            container.appScope.launch { container.updateAlarms() }
            onDone()
        }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        finish()
    }
    NotificationsAskScreen(
        onBack = onBack,
        onAllow = {
            scope.launch {
                container.reminderRepository.markNotificationsAsked()
                ask.launch(POST_NOTIFICATIONS)
            }
        },
        onNotNow = ::finish
    )
}
