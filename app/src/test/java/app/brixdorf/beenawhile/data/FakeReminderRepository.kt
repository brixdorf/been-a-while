// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import app.brixdorf.beenawhile.reminders.ReminderSettings
import app.brixdorf.beenawhile.reminders.ReminderStyle
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow

/** Keeps reminder settings and state in memory, for tests. */
class FakeReminderRepository(settings: ReminderSettings = ReminderSettings()) : ReminderRepository {
    override val settings = MutableStateFlow(settings)
    override val timesChosen = MutableStateFlow(false)
    override val bannerHidden = MutableStateFlow(false)
    override val batteryBannerHidden = MutableStateFlow(false)
    override val notificationsAsked = MutableStateFlow(false)
    var plan: SurprisePlan? = null
    var pending: Instant? = null

    override suspend fun save(settings: ReminderSettings) {
        if (settings.style == ReminderStyle.CHOOSE) timesChosen.value = true
        this.settings.value = settings
        plan = null
    }

    override suspend fun hideBanner() {
        bannerHidden.value = true
    }

    override suspend fun hideBatteryBanner() {
        batteryBannerHidden.value = true
    }

    override suspend fun markNotificationsAsked() {
        notificationsAsked.value = true
    }

    override suspend fun plan() = plan

    override suspend fun savePlan(plan: SurprisePlan) {
        this.plan = plan
    }

    override suspend fun pending() = pending

    override suspend fun savePending(at: Instant?) {
        pending = at
    }

    var lastShown: Instant? = null

    override suspend fun lastShown() = lastShown

    override suspend fun saveLastShown(at: Instant) {
        lastShown = at
    }
}
