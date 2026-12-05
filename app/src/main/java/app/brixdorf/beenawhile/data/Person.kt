// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import java.time.Instant

enum class ReachOutMethod { CALL, WHATSAPP }

data class Person(
    val id: Long,
    val name: String?,
    val phoneNumber: String,
    val reachOutCount: Int,
    val lastReachOutAt: Instant?
)
