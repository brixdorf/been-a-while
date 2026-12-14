// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryHelpTest {
    @Test
    fun everyPhoneButGooglesOwn_getsTheHelp() {
        listOf("samsung", "Xiaomi", "OnePlus", "motorola", "").forEach {
            assertTrue(it, needsBatteryHelp(it))
        }
        assertFalse(needsBatteryHelp("Google"))
        assertFalse(needsBatteryHelp("google"))
    }
}
