// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

/** The app in every test (see robolectric.properties): it sends nothing. */
class TestApplication : BeenAWhileApplication() {
    val analytics = FakeAnalytics()

    override fun createContainer() = AppContainer(this, analytics, feedbackAddress = "")
}
