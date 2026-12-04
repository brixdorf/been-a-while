// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.people

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** How long ago something happened, as the people list shows it. */
sealed interface TimeAgo {
    data object Today : TimeAgo

    data object Yesterday : TimeAgo

    data class Days(val count: Int) : TimeAgo

    data class Weeks(val count: Int) : TimeAgo

    data class Months(val count: Int) : TimeAgo
}

/** Days under 30, then whole weeks up to 8, then months of 30 days. Counts calendar days. */
fun timeAgo(then: LocalDate, today: LocalDate): TimeAgo {
    val days = ChronoUnit.DAYS.between(then, today).toInt()
    return when {
        days <= 0 -> TimeAgo.Today
        days == 1 -> TimeAgo.Yesterday
        days < 30 -> TimeAgo.Days(days)
        days < 63 -> TimeAgo.Weeks(days / 7)
        else -> TimeAgo.Months(days / 30)
    }
}
