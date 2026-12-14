// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import androidx.test.core.app.ApplicationProvider
import java.time.Duration
import kotlinx.coroutines.runBlocking
import org.junit.rules.ExternalResource

/**
 * How long to wait for the app's first screen. The first test in a run starts it cold, loading
 * Room and DataStore, which can take seconds; Compose's own wait allows one.
 */
const val APP_START_MILLIS = 5_000L

/**
 * Marks first-time setup as done before the app starts, so it opens on Today, without the
 * share pop-up, which the sample people's two months would bring, unless [askToShare].
 */
class SetupDoneRule(private val askToShare: Boolean = false) : ExternalResource() {
    override fun before() = runBlocking {
        val container =
            ApplicationProvider.getApplicationContext<BeenAWhileApplication>().container
        val started = container.clock.instant().minus(Duration.ofDays(60))
        container.setupRepository.markSetupDone(started)
        if (!askToShare) container.shareAsk.asked()
    }
}
