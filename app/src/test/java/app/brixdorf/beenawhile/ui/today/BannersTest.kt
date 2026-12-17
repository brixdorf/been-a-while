// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.today

import org.junit.Assert.assertEquals
import org.junit.Test

class BannersTest {
    private fun banner(
        remindersOff: Boolean = false,
        remindersOffHidden: Boolean = false,
        batteryLimited: Boolean = false,
        batteryHidden: Boolean = false
    ) = bannerFor(remindersOff, remindersOffHidden, batteryLimited, batteryHidden)

    @Test
    fun eachProblem_hasItsBanner_untilHidden() {
        assertEquals(null, banner())
        assertEquals(Banner.REMINDERS_OFF, banner(remindersOff = true))
        assertEquals(null, banner(remindersOff = true, remindersOffHidden = true))
        assertEquals(Banner.BATTERY, banner(batteryLimited = true))
        assertEquals(null, banner(batteryLimited = true, batteryHidden = true))
    }

    @Test
    fun remindersOffWins_alsoOnceHidden() {
        assertEquals(Banner.REMINDERS_OFF, banner(remindersOff = true, batteryLimited = true))
        assertEquals(
            null,
            banner(remindersOff = true, remindersOffHidden = true, batteryLimited = true)
        )
        // Hiding the one doesn't hide the other.
        assertEquals(Banner.BATTERY, banner(remindersOffHidden = true, batteryLimited = true))
    }
}
