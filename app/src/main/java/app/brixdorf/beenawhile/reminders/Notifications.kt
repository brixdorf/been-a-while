// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.reminders

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.NotificationManager.IMPORTANCE_DEFAULT
import android.app.NotificationManager.IMPORTANCE_NONE
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.brixdorf.beenawhile.MainActivity
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.data.GapShown
import app.brixdorf.beenawhile.data.Nudge
import app.brixdorf.beenawhile.data.gapShown

/**
 * The kinds of notification (spec screens 61 and 62). Each is its own Android channel, so it
 * has a switch in Android's settings as well as in the app's.
 */
enum class NotificationKind(
    val channelId: String,
    @StringRes val channelName: Int,
    @StringRes val description: Int
) {
    REACH_OUT(
        "reach_out_reminders",
        R.string.reminder_channel_name,
        R.string.reminder_channel_description
    ),
    WEEKLY("weekly_check_in", R.string.weekly_channel_name, R.string.weekly_channel_description),
    SHARE("share_reminders", R.string.share_channel_name, R.string.share_channel_description),
    NUDGES("nudges_and_stats", R.string.nudges_channel_name, R.string.nudges_channel_description);

    // One ID for each kind, so a new one replaces the last instead of stacking.
    val notificationId = ordinal + 1
}

/** What a tap on a notification opens. */
enum class Opens { TODAY, PEOPLE, STATS, SHARE }

object Notifications {
    /** Creates the channels; one that is there already keeps what the user chose for it. */
    fun createChannels(context: Context, kinds: Iterable<NotificationKind>) =
        context.manager().createNotificationChannels(kinds.map { it.channel(context) })

    private fun NotificationKind.channel(context: Context, importance: Int = IMPORTANCE_DEFAULT) =
        NotificationChannel(channelId, context.getString(channelName), importance)
            .also { it.description = context.getString(description) }

    /** Whether the app may post notifications at all (Android 13 asks for it). */
    fun permissionGranted(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun channelOn(context: Context, kind: NotificationKind): Boolean =
        context.manager().getNotificationChannel(kind.channelId)
            ?.let { it.importance != IMPORTANCE_NONE } == true

    /** Whether [kind] can show: allowed for the app, and its channel on. */
    fun on(context: Context, kind: NotificationKind): Boolean = permissionGranted(context) &&
        context.manager().areNotificationsEnabled() &&
        channelOn(context, kind)

    /**
     * Turns [kind]'s channel off. Android lets an app do that only until the user changes the
     * channel there; returns false if it stayed on.
     */
    fun turnOff(context: Context, kind: NotificationKind): Boolean {
        context.manager().createNotificationChannel(kind.channel(context, IMPORTANCE_NONE))
        return !channelOn(context, kind)
    }

    /** Takes [kind] out of Android's settings too, until its channel is created again. */
    fun delete(context: Context, kind: NotificationKind) =
        context.manager().deleteNotificationChannel(kind.channelId)

    /** Shows [text] as [kind]; a tap opens [opens]. */
    fun show(
        context: Context,
        kind: NotificationKind,
        text: String,
        opens: Opens,
        id: Int = kind.notificationId
    ) {
        // Checked here rather than through permissionGranted, so Lint can see it.
        if (ContextCompat.checkSelfPermission(context, POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val open = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPENS, opens.name)
                .putExtra(MainActivity.EXTRA_KIND, kind.name)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, kind.channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.notification_accent))
            .setContentText(text)
            // Two lines of text don't fit closed; opened, they all show.
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    /** The reach-out reminder: the same for every time, notes stay in the app. */
    fun showReminder(context: Context) = show(
        context,
        NotificationKind.REACH_OUT,
        context.getString(R.string.reminder_text),
        Opens.TODAY
    )

    fun showWeekly(context: Context) = show(
        context,
        NotificationKind.WEEKLY,
        context.getString(R.string.weekly_text),
        Opens.PEOPLE
    )

    fun showShare(context: Context) = show(
        context,
        NotificationKind.SHARE,
        context.getString(R.string.share_text),
        Opens.SHARE
    )

    fun showNudge(
        context: Context,
        nudge: Nudge,
        id: Int = NotificationKind.NUDGES.notificationId
    ) = show(
        context,
        NotificationKind.NUDGES,
        nudge.text(context),
        if (nudge is Nudge.Gap) Opens.TODAY else Opens.STATS,
        id
    )

    fun clear(context: Context, kind: NotificationKind) =
        NotificationManagerCompat.from(context).cancel(kind.notificationId)

    private fun Context.manager() = getSystemService(NotificationManager::class.java)
}

private fun Nudge.text(context: Context): String {
    fun plural(id: Int, count: Int, vararg args: Any) =
        context.resources.getQuantityString(id, count, count, *args)
    return when (this) {
        is Nudge.Gap -> when (val since = gapShown(days)) {
            is GapShown.Weeks -> plural(R.plurals.nudge_gap_weeks, since.count, name)
            is GapShown.Months -> plural(R.plurals.nudge_gap_months, since.count, name)
        }

        is Nudge.Month -> plural(R.plurals.nudge_month, count)

        is Nudge.Milestone -> plural(R.plurals.nudge_milestone, count)
    }
}
