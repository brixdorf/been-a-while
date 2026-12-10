// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.today

import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.reminders.ReminderNotifications
import app.brixdorf.beenawhile.reminders.TurnOn
import app.brixdorf.beenawhile.reminders.popUpCanShow
import app.brixdorf.beenawhile.reminders.remindersOff
import app.brixdorf.beenawhile.reminders.turnOn
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import app.brixdorf.beenawhile.ui.theme.Paper
import app.brixdorf.beenawhile.ui.theme.Pen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Whether the reminders-off banner shows, and what its two buttons do. */
class RemindersOffBanner(val shown: Boolean, val turnOn: () -> Unit, val hide: () -> Unit)

private fun Context.remindersAreOff() = remindersOff(
    permission = ReminderNotifications.permissionGranted(this),
    appNotifications = NotificationManagerCompat.from(this).areNotificationsEnabled(),
    channel = ReminderNotifications.channelOn(this)
)

/**
 * Spec screen 23's rule: the banner shows while reminders can't, checked each time the app
 * comes back, until its X hides it for good.
 */
@Composable
fun rememberRemindersOffBanner(): RemindersOffBanner {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val repository =
        (context.applicationContext as BeenAWhileApplication).container.reminderRepository
    // Hidden until known, so it doesn't flash in.
    val hidden by repository.bannerHidden.collectAsStateWithLifecycle(initialValue = true)
    var off by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        off = context.remindersAreOff()
        onPauseOrDispose {}
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        off = context.remindersAreOff()
    }
    val scope = rememberCoroutineScope()
    val notificationManager = remember(context) { NotificationManagerCompat.from(context) }
    return RemindersOffBanner(
        shown = off && !hidden,
        turnOn = {
            scope.launch {
                val rationale =
                    activity?.shouldShowRequestPermissionRationale(POST_NOTIFICATIONS) == true
                val action = turnOn(
                    permission = ReminderNotifications.permissionGranted(context),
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

                    TurnOn.CHANNEL_SETTINGS -> context.startActivity(
                        Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            .putExtra(Settings.EXTRA_CHANNEL_ID, ReminderNotifications.CHANNEL_ID)
                    )
                }
            }
        },
        hide = { scope.launch { repository.hideBanner() } }
    )
}

/**
 * Spec screen 23's banner, on peach. It keeps light mode's ink and pen in dark mode too, as the
 * spec draws it.
 */
@Composable
fun RemindersOffCard(onTurnOn: () -> Unit, onHide: () -> Unit, modifier: Modifier = Modifier) {
    val extra = BeenAWhileTheme.extraColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(23.dp))
            .background(extra.peach)
            .padding(start = 15.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .clickable(role = Role.Button, onClick = onTurnOn)
                .padding(vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(41.dp).background(Paper, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_bell_off),
                    contentDescription = null,
                    tint = extra.onTile,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    stringResource(R.string.reminders_off_title),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = extra.onTile
                )
                Text(
                    stringResource(R.string.reminders_off_turn_on),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = extra.onTileVariant,
                    // Room for the underline inside the text's own bounds, as it fades in.
                    modifier = Modifier.drawBehind {
                        val y = size.height - 1.dp.toPx()
                        drawLine(
                            Pen,
                            Offset(0f, y),
                            Offset(size.width, y),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }.padding(bottom = 4.dp)
                )
            }
        }
        IconButton(onClick = onHide) {
            Icon(
                painterResource(R.drawable.ic_x),
                contentDescription = stringResource(R.string.reminders_off_hide),
                tint = extra.onTileVariant,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}
