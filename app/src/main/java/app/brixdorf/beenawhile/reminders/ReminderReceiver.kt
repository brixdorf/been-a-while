// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.reminders

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.brixdorf.beenawhile.BeenAWhileApplication
import kotlinx.coroutines.launch

/**
 * The app's alarms going off, and the moments they must be set again (listed in the
 * manifest): after a restart, an app update, a clock or time zone change, and when exact
 * alarms get allowed. Each brings all of them up to date.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in actions) return
        val result = goAsync()
        val container = (context.applicationContext as BeenAWhileApplication).container
        container.appScope.launch {
            try {
                container.updateAlarms()
            } finally {
                result.finish()
            }
        }
    }

    companion object {
        /** The alarms' own actions: the reminder, the daily check and the daily backup. */
        const val ACTION_REMIND = "app.brixdorf.beenawhile.action.REMIND"
        const val ACTION_DAILY_CHECK = "app.brixdorf.beenawhile.action.DAILY_CHECK"
        const val ACTION_BACKUP = "app.brixdorf.beenawhile.action.BACKUP"

        private val actions = setOf(
            ACTION_REMIND,
            ACTION_DAILY_CHECK,
            ACTION_BACKUP,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
    }
}
