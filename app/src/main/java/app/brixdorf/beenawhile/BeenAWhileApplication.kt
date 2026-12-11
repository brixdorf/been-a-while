// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.app.Application
import app.brixdorf.beenawhile.reminders.ReminderNotifications
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

class BeenAWhileApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        MainScope().launch {
            // Sample people's reach-outs go back two months, so stats start with them.
            addSampleData(container.database, container.clock)?.let {
                container.setupRepository.markStarted(it)
            }
        }
        ReminderNotifications.createChannel(this)
        // Covers starts after the app was stopped, which cancels its alarm.
        container.appScope.launch { container.reminders.update() }
    }
}
