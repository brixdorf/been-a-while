// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.today

import android.content.Context
import android.media.AudioManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.reminders.NotificationKind
import app.brixdorf.beenawhile.reminders.Notifications
import app.brixdorf.beenawhile.ui.components.InkButton
import app.brixdorf.beenawhile.ui.components.SoftButton
import app.brixdorf.beenawhile.ui.settings.AppDialog

/** Whether a call, on the phone or in an app, is going on or ringing. */
private fun Context.inCall(): Boolean =
    getSystemService(AudioManager::class.java).mode != AudioManager.MODE_NORMAL

/** Whether it's time to ask about sharing, share reminders are on, and nobody is on a call. */
internal suspend fun Context.shareAskDue(): Boolean =
    (applicationContext as BeenAWhileApplication).container.shareAsk.due() &&
        Notifications.channelOn(this, NotificationKind.SHARE) &&
        !inCall()

/** Spec screen 27. Closing it any way but [onNever] is "Remind me later". */
@Composable
fun SharePopUp(onShare: () -> Unit, onLater: () -> Unit, onNever: () -> Unit) {
    AppDialog(onDismiss = onLater) {
        Image(
            painterResource(R.drawable.illustration_share),
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(150.dp)
        )
        Text(
            stringResource(R.string.share_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Text(
            stringResource(R.string.share_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            InkButton(
                stringResource(R.string.share_now),
                onClick = onShare,
                icon = R.drawable.ic_share,
                modifier = Modifier.fillMaxWidth()
            )
            SoftButton(
                stringResource(R.string.share_later),
                onClick = onLater,
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(onClick = onNever) {
                Text(
                    stringResource(R.string.share_never),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
