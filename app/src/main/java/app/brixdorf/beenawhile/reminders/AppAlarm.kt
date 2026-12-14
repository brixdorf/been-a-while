// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.Instant

/** An alarm that reaches [ReminderReceiver] with [action]. Setting it again moves it. */
class AppAlarm(private val context: Context, private val action: String) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    /** Exactly on time when Android allows it, otherwise within 10 minutes. */
    fun set(at: Instant) {
        val millis = at.toEpochMilli()
        if (alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, intent())
        } else {
            alarmManager.setWindow(AlarmManager.RTC_WAKEUP, millis, WINDOW_MILLIS, intent())
        }
    }

    fun cancel() = alarmManager.cancel(intent())

    private fun intent() = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ReminderReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private companion object {
        const val WINDOW_MILLIS = 10 * 60 * 1000L
    }
}
