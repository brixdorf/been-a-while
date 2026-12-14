// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.settings

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.reminders.NotificationKind
import app.brixdorf.beenawhile.reminders.Notifications
import app.brixdorf.beenawhile.reminders.Nudge
import app.brixdorf.beenawhile.ui.openChannelSettings
import app.brixdorf.beenawhile.ui.rememberTurnOnNotifications
import kotlinx.coroutines.launch

/** The kinds of notification that are [on], and [set] to turn one on or off. */
class NotificationSwitches(
    val on: Set<NotificationKind>,
    val set: (NotificationKind, Boolean) -> Unit
)

private fun Context.kindsOn(): Set<NotificationKind> =
    NotificationKind.entries.filter { Notifications.on(this, it) }.toSet()

/**
 * The switches show Android's own channels, read again each time the app comes back, so the
 * two never differ. Where Android leaves a change to the user, its page opens instead.
 */
@Composable
fun rememberNotificationSwitches(): NotificationSwitches {
    val context = LocalContext.current
    val container = (context.applicationContext as BeenAWhileApplication).container
    val scope = rememberCoroutineScope()
    var on by remember { mutableStateOf(context.kindsOn()) }
    LifecycleResumeEffect(Unit) {
        on = context.kindsOn()
        onPauseOrDispose {}
    }
    val askAndroid = rememberTurnOnNotifications(onAnswer = { on = context.kindsOn() })
    return NotificationSwitches(on) { kind, turnOn ->
        scope.launch {
            if (turnOn) {
                if (kind == NotificationKind.SHARE) {
                    container.notificationRepository.saveShareNever(false)
                }
                // Back, if "Never ask again" took it out of Android's settings.
                Notifications.createChannels(context, listOf(kind))
                if (!Notifications.on(context, kind)) askAndroid(kind)
            } else if (!Notifications.turnOff(context, kind)) {
                context.openChannelSettings(kind)
            }
            on = context.kindsOn()
        }
    }
}

/** Debug app only: [kind]'s notification with made-up numbers, all three of them for nudges. */
fun Context.showSample(kind: NotificationKind) = when (kind) {
    NotificationKind.REACH_OUT -> Notifications.showReminder(this)

    NotificationKind.WEEKLY -> Notifications.showWeekly(this)

    NotificationKind.SHARE -> Notifications.showShare(this)

    NotificationKind.NUDGES ->
        listOf(Nudge.Gap(1, "Mom", 21), Nudge.Month(25), Nudge.Milestone(50))
            .forEachIndexed { index, nudge ->
                Notifications.showNudge(this, nudge, id = 100 + index)
            }
}
