// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.rules.ExternalResource

/** Marks first-time setup as done before the app starts, so it opens on Your people. */
class SetupDoneRule : ExternalResource() {
    override fun before() = runBlocking {
        ApplicationProvider.getApplicationContext<BeenAWhileApplication>()
            .container.setupRepository.markSetupDone()
    }
}
