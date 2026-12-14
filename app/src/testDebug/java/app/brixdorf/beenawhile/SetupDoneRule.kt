// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.content.pm.PackageManager
import android.telephony.TelephonyManager
import androidx.test.core.app.ApplicationProvider
import java.time.Duration
import kotlinx.coroutines.runBlocking
import org.junit.rules.ExternalResource
import org.robolectric.Shadows.shadowOf

/**
 * How long to wait for the app's first screen. The first test in a run starts it cold, loading
 * Room and DataStore, which can take seconds; Compose's own wait allows one.
 */
const val APP_START_MILLIS = 5_000L

/**
 * Marks first-time setup as done before the app starts, so it opens on Today. The share pop-up
 * stays away from reach-outs, though the sample people's two months would bring it, unless
 * [askToShare], on a phone that can call.
 */
class SetupDoneRule(private val askToShare: Boolean = false) : ExternalResource() {
    override fun before() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<BeenAWhileApplication>()
        val container = app.container
        val started = container.clock.instant().minus(Duration.ofDays(60))
        container.setupRepository.markSetupDone(started)
        if (askToShare) {
            shadowOf(app.packageManager)
                .setSystemFeature(PackageManager.FEATURE_TELEPHONY_CALLING, true)
            shadowOf(app.getSystemService(TelephonyManager::class.java))
                .setSimState(0, TelephonyManager.SIM_STATE_READY)
        } else {
            container.shareAsk.asked()
        }
    }
}
