// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.today

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.telephony.TelephonyManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class ReachOutAppsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val telephony = shadowOf(context.getSystemService(TelephonyManager::class.java))

    private fun phone(calling: Boolean, vararg simStates: Int) {
        shadowOf(context.packageManager)
            .setSystemFeature(PackageManager.FEATURE_TELEPHONY_CALLING, calling)
        telephony.setActiveModemCount(simStates.size)
        simStates.forEachIndexed { slot, state -> telephony.setSimState(slot, state) }
    }

    @Test
    fun canMakeCalls_withCallingAndASim() {
        phone(calling = true, TelephonyManager.SIM_STATE_READY)

        assertTrue(context.canMakeCalls())
    }

    @Test
    fun canMakeCalls_withTheSimInTheSecondSlot() {
        phone(calling = true, TelephonyManager.SIM_STATE_ABSENT, TelephonyManager.SIM_STATE_READY)

        assertTrue(context.canMakeCalls())
    }

    @Test
    fun cantMakeCalls_withoutASim() {
        phone(calling = true, TelephonyManager.SIM_STATE_ABSENT, TelephonyManager.SIM_STATE_ABSENT)

        assertFalse(context.canMakeCalls())
    }

    @Test
    fun cantMakeCalls_withoutCalling() {
        // As on a tablet without a phone line.
        phone(calling = false, TelephonyManager.SIM_STATE_READY)

        assertFalse(context.canMakeCalls())
    }

    @Test
    fun dial_fillsInTheNumber() {
        val intent = dialIntent("+91 98765 43210")

        assertEquals(Intent.ACTION_DIAL, intent.action)
        assertEquals("tel:%2B91%2098765%2043210", intent.dataString)
        assertEquals("+91 98765 43210", intent.data?.schemeSpecificPart)
    }

    @Test
    fun whatsApp_opensClickToChat_neverInABrowser() {
        val intent = whatsAppIntent("919876543210")

        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("https://wa.me/919876543210", intent.dataString)
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER != 0)
    }

    @Test
    fun tryToOpen_opensTheApp() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val intent = dialIntent("+91 98765 43210")

        assertTrue(activity.tryToOpen(intent))
        assertEquals(intent, shadowOf(activity).nextStartedActivity)
    }

    @Test
    fun tryToOpen_withNoAppToOpenIt_isFalse() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        shadowOf(activity.application).checkActivities(true)

        assertFalse(activity.tryToOpen(dialIntent("+91 98765 43210")))
    }

    @Test
    fun hasWhatsApp_findsWhatsAppOrWhatsAppBusiness() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(context.hasWhatsApp())

        shadowOf(context.packageManager).installPackage(
            PackageInfo().apply { packageName = "com.whatsapp.w4b" }
        )

        assertTrue(context.hasWhatsApp())
    }
}
