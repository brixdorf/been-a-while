// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppIdTest {
    // Google Play ties the app to this ID for good, so it must never change.
    @Test
    fun appId_staysTheSame() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("app.brixdorf.beenawhile", context.packageName)
    }
}
