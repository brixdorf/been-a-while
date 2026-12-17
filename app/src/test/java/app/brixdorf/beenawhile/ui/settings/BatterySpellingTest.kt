// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.settings

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.brixdorf.beenawhile.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment

/** The battery help names Android's options as the phone's own battery page spells them. */
@RunWith(AndroidJUnit4::class)
class BatterySpellingTest {
    @Test
    fun optimized_isSpelledAsThePhoneDoes() {
        mapOf(
            "en-rUS" to "Optimized",
            "en-rCA" to "Optimized",
            "en-rGB" to "Optimised",
            "en-rIN" to "Optimised",
            "en-rAU" to "Optimised"
        ).forEach { (locale, spelling) ->
            RuntimeEnvironment.setQualifiers(locale)
            val context = ApplicationProvider.getApplicationContext<Application>()
            assertEquals(locale, spelling, context.getString(R.string.battery_optimized))
        }
    }
}
