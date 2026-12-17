// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.today

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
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
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.reminders.NotificationKind
import app.brixdorf.beenawhile.reminders.Notifications
import app.brixdorf.beenawhile.ui.rememberTurnOnNotifications
import app.brixdorf.beenawhile.ui.settings.needsBatteryHelp
import app.brixdorf.beenawhile.ui.settings.rememberBatteryUnrestricted
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import app.brixdorf.beenawhile.ui.theme.Paper
import app.brixdorf.beenawhile.ui.theme.Pen
import kotlinx.coroutines.launch

/**
 * What gets in the way of reminders, said in a banner at the top of Today: its [title], and
 * [fix] for what tapping it does.
 */
enum class Banner(@DrawableRes val icon: Int, @StringRes val title: Int, @StringRes val fix: Int) {
    /** Spec screen 23. */
    REMINDERS_OFF(
        R.drawable.ic_bell_off,
        R.string.reminders_off_title,
        R.string.reminders_off_turn_on
    ),

    /** The phone may stop the app in the background; opens the battery help. */
    BATTERY(R.drawable.ic_battery_2, R.string.battery_banner_title, R.string.battery_banner_fix)
}

/** The banner to show, never two: battery use doesn't matter while reminders are off. */
internal fun bannerFor(
    remindersOff: Boolean,
    remindersOffHidden: Boolean,
    batteryLimited: Boolean,
    batteryHidden: Boolean
): Banner? = when {
    remindersOff -> Banner.REMINDERS_OFF.takeIf { !remindersOffHidden }
    batteryLimited && !batteryHidden -> Banner.BATTERY
    else -> null
}

/** The banner [shown], if any, and what a banner's two buttons do. */
class TodayBanner(val shown: Banner?, val fix: (Banner) -> Unit, val hide: (Banner) -> Unit)

private fun Context.remindersAreOff() = !Notifications.on(this, NotificationKind.REACH_OUT)

/**
 * Each banner shows while its problem is there, checked each time the app comes back, until its
 * X hides it for good.
 */
@Composable
fun rememberTodayBanner(onBatteryHelp: () -> Unit): TodayBanner {
    val context = LocalContext.current
    val repository =
        (context.applicationContext as BeenAWhileApplication).container.reminderRepository
    // Hidden until known, so neither flashes in.
    val remindersOffHidden by
        repository.bannerHidden.collectAsStateWithLifecycle(initialValue = true)
    val batteryHidden by
        repository.batteryBannerHidden.collectAsStateWithLifecycle(initialValue = true)
    var off by remember { mutableStateOf(context.remindersAreOff()) }
    LifecycleResumeEffect(Unit) {
        off = context.remindersAreOff()
        onPauseOrDispose {}
    }
    val unrestricted = rememberBatteryUnrestricted()
    val turnOn = rememberTurnOnNotifications(onAnswer = { off = context.remindersAreOff() })
    val scope = rememberCoroutineScope()
    return TodayBanner(
        shown = bannerFor(
            remindersOff = off,
            remindersOffHidden = remindersOffHidden,
            batteryLimited = needsBatteryHelp() && !unrestricted,
            batteryHidden = batteryHidden
        ),
        fix = {
            when (it) {
                Banner.REMINDERS_OFF -> turnOn(NotificationKind.REACH_OUT)
                Banner.BATTERY -> onBatteryHelp()
            }
        },
        hide = {
            scope.launch {
                when (it) {
                    Banner.REMINDERS_OFF -> repository.hideBanner()
                    Banner.BATTERY -> repository.hideBatteryBanner()
                }
            }
        }
    )
}

/**
 * Spec screen 23's banner, on peach. It keeps light mode's ink and pen in dark mode too, as the
 * spec draws it.
 */
@Composable
fun BannerCard(
    banner: Banner,
    onFix: () -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                .clickable(role = Role.Button, onClick = onFix)
                .padding(vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(41.dp).background(Paper, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(banner.icon),
                    contentDescription = null,
                    tint = extra.onTile,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    stringResource(banner.title),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = extra.onTile
                )
                Text(
                    stringResource(banner.fix),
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
