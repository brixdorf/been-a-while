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
 * The reminder alarm going off, and the moments the alarm must be set again (listed in the
 * manifest): after a restart, an app update, a clock or time zone change, and when exact
 * alarms get allowed. Each brings reminders up to date.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in actions) return
        val result = goAsync()
        val container = (context.applicationContext as BeenAWhileApplication).container
        container.appScope.launch {
            try {
                container.reminders.update()
            } finally {
                result.finish()
            }
        }
    }

    companion object {
        /** The reminder alarm's own action. */
        const val ACTION_REMIND = "app.brixdorf.beenawhile.action.REMIND"

        private val actions = setOf(
            ACTION_REMIND,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
    }
}
