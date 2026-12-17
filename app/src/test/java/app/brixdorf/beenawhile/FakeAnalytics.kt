// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import java.util.concurrent.CopyOnWriteArrayList

/** Keeps what would be sent, for tests. */
class FakeAnalytics : Analytics {
    val events = CopyOnWriteArrayList<AnalyticsEvent>()

    override fun track(event: AnalyticsEvent) {
        events += event
    }
}
