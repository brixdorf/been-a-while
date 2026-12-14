// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import app.brixdorf.beenawhile.reminders.Opens
import app.brixdorf.beenawhile.ui.BeenAWhileApp
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme

class MainActivity : ComponentActivity() {
    private val tap = mutableStateOf<NotificationTap?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Only a fresh start: after rotating, the tap was already handled.
        if (savedInstanceState == null) {
            readTap(intent)
            // The app's own launch screen shows the same icon in the same place, so Android's
            // goes at once, without its fade.
            splashScreen.setOnExitAnimationListener { it.remove() }
        }
        val container = (application as BeenAWhileApplication).container
        setContent {
            BeenAWhileTheme {
                BeenAWhileApp(container.setupRepository, tap.value)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readTap(intent)
    }

    private fun readTap(intent: Intent) {
        val opens = intent.getStringExtra(EXTRA_OPENS) ?: return
        tap.value = NotificationTap(Opens.valueOf(opens))
    }

    companion object {
        /** Set by a notification: the name of what it [Opens]. */
        const val EXTRA_OPENS = "opens"
    }
}

/** A tap on a notification. Not a data class: two in a row on the same kind both count. */
class NotificationTap(val opens: Opens)
