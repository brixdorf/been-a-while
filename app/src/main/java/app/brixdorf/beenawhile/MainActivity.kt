// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf
import app.brixdorf.beenawhile.ui.BeenAWhileApp
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme

class MainActivity : ComponentActivity() {
    /** Counts taps on a reminder, so each one opens Today. */
    private val reminderTaps = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Only a fresh start: after rotating, the tap was already handled.
        if (savedInstanceState == null) countReminderTap(intent)
        val container = (application as BeenAWhileApplication).container
        setContent {
            BeenAWhileTheme {
                BeenAWhileApp(container.setupRepository, reminderTaps = reminderTaps.intValue)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        countReminderTap(intent)
    }

    private fun countReminderTap(intent: Intent) {
        if (intent.getBooleanExtra(EXTRA_OPEN_TODAY, false)) reminderTaps.intValue++
    }

    companion object {
        /** Set by the reminder: open Today, ready to reveal. */
        const val EXTRA_OPEN_TODAY = "open_today"
    }
}
