// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.reminders

import app.brixdorf.beenawhile.data.NotificationRepository
import app.brixdorf.beenawhile.data.PeopleRepository
import app.brixdorf.beenawhile.data.SetupRepository
import app.brixdorf.beenawhile.data.startDay
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/** When to ask the user to share the app: the pop-up and the notification take turns here. */
class ShareAsk(
    private val repository: NotificationRepository,
    private val setupRepository: SetupRepository,
    private val peopleRepository: PeopleRepository,
    private val clock: Clock
) {
    suspend fun due(): Boolean {
        val started = startDay(
            setupRepository.startedAt.first(),
            peopleRepository.firstAddedAt(),
            peopleRepository.observeReachOuts().first().firstOrNull()?.at,
            clock.zone
        )
        return !repository.shareNever() && shareDue(
            started,
            repository.shareAskedOn(),
            LocalDate.now(clock)
        )
    }

    /** Asked just now, or shared without being asked: the next ask is 30 days away. */
    suspend fun asked() = repository.saveShareAskedOn(LocalDate.now(clock))
}

/** Never in the first week, and at most once every 30 days. */
fun shareDue(started: LocalDate?, askedOn: LocalDate?, today: LocalDate): Boolean =
    started != null &&
        started.plusDays(7) <= today &&
        (askedOn == null || askedOn.plusDays(30) <= today)
