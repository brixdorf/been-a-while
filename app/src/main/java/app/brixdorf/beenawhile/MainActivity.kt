// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import app.brixdorf.beenawhile.reminders.NotificationKind
import app.brixdorf.beenawhile.reminders.Opens
import app.brixdorf.beenawhile.ui.BeenAWhileApp
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme

class MainActivity : ComponentActivity() {
    private val tap = mutableStateOf<NotificationTap?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as BeenAWhileApplication).container
        // Only a fresh start: after rotating, the tap was already handled.
        if (savedInstanceState == null) {
            container.analytics.track(AnalyticsEvent.AppStarted)
            readTap(intent)
            // The app's own launch screen shows the same icon in the same place, so Android's
            // goes at once, without its fade.
            splashScreen.setOnExitAnimationListener { it.remove() }
        }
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
        intent.getStringExtra(EXTRA_KIND)?.let {
            (application as BeenAWhileApplication).container.analytics
                .track(AnalyticsEvent.notificationOpened(NotificationKind.valueOf(it)))
        }
    }

    companion object {
        /** Set by a notification: the name of what it [Opens]. */
        const val EXTRA_OPENS = "opens"

        /** Set by a notification: the name of its [NotificationKind], to count the tap. */
        const val EXTRA_KIND = "kind"
    }
}

/** A tap on a notification. Not a data class: two in a row on the same kind both count. */
class NotificationTap(val opens: Opens)
