// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import app.brixdorf.beenawhile.data.AnalyticsRepository
import app.brixdorf.beenawhile.data.MemorySettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class AnalyticsTest {
    @Test
    fun offMeansNoEvents() = runBlocking {
        val repository = AnalyticsRepository(MemorySettings())
        val sent = FakeAnalytics()
        val job = Job()
        val analytics = SwitchedAnalytics(repository.on, sent, CoroutineScope(job))

        suspend fun track(event: AnalyticsEvent) {
            analytics.track(event)
            job.children.toList().joinAll()
        }

        track(AnalyticsEvent.AppStarted)
        repository.save(false)
        track(AnalyticsEvent.Revealed)

        assertEquals(listOf(AnalyticsEvent.AppStarted), sent.events)
    }
}
