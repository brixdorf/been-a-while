// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.app.Application
import android.app.UiModeManager
import app.brixdorf.beenawhile.reminders.NotificationKind
import app.brixdorf.beenawhile.reminders.Notifications
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

open class BeenAWhileApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = createContainer()
        MainScope().launch {
            // Sample people's reach-outs go back two months, so stats start with them.
            addSampleData(container.database, container.clock)?.let {
                container.setupRepository.markStarted(it)
            }
        }
        container.appScope.launch {
            // Android remembers it on this phone; this covers settings restored on a new one.
            container.appearanceRepository.appearance.first()
                .apply(getSystemService(UiModeManager::class.java))
        }
        // Covers starts after the app was stopped, which cancels its alarm.
        container.appScope.launch {
            val kinds = NotificationKind.entries.toMutableList()
            if (container.notificationRepository.shareNever()) kinds -= NotificationKind.SHARE
            Notifications.createChannels(this@BeenAWhileApplication, kinds)
            container.updateAlarms()
        }
    }

    protected open fun createContainer() = AppContainer(this)
}
