// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui

import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.reminders.NotificationKind
import app.brixdorf.beenawhile.reminders.Notifications
import app.brixdorf.beenawhile.reminders.TurnOn
import app.brixdorf.beenawhile.reminders.popUpCanShow
import app.brixdorf.beenawhile.reminders.turnOn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * What turning a kind of notification on does when the app can't do it alone: Android's
 * pop-up if it can still show, else the page in Android's settings that has the switch.
 * [onAnswer] runs after the pop-up.
 */
@Composable
fun rememberTurnOnNotifications(onAnswer: () -> Unit): (NotificationKind) -> Unit {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val repository =
        (context.applicationContext as BeenAWhileApplication).container.reminderRepository
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        onAnswer()
    }
    val scope = rememberCoroutineScope()
    val notificationManager = remember(context) { NotificationManagerCompat.from(context) }
    return { kind ->
        scope.launch {
            val rationale =
                activity?.shouldShowRequestPermissionRationale(POST_NOTIFICATIONS) == true
            val action = turnOn(
                permission = Notifications.permissionGranted(context),
                popUpCanShow = popUpCanShow(repository.notificationsAsked.first(), rationale),
                appNotifications = notificationManager.areNotificationsEnabled()
            )
            when (action) {
                TurnOn.ASK -> {
                    repository.markNotificationsAsked()
                    ask.launch(POST_NOTIFICATIONS)
                }

                TurnOn.APP_SETTINGS -> context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                )

                TurnOn.CHANNEL_SETTINGS -> context.openChannelSettings(kind)
            }
        }
    }
}

/** Android's own page for one kind of notification. */
fun Context.openChannelSettings(kind: NotificationKind) = startActivity(
    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        .putExtra(Settings.EXTRA_CHANNEL_ID, kind.channelId)
)
