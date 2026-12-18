// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.content.Context
import app.brixdorf.beenawhile.data.ReachOutMethod
import app.brixdorf.beenawhile.reminders.NotificationKind
import app.brixdorf.beenawhile.reminders.ReminderStyle
import com.aptabase.Aptabase
import com.aptabase.InitOptions
import com.aptabase.TrackingMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Something counted, anonymously. These are all there are, and they are made only from fixed
 * choices and milestones, so nothing about a person can be sent. A change here may need the
 * Data safety form on Google Play changed too.
 */
@ConsistentCopyVisibility
data class AnalyticsEvent private constructor(
    val name: String,
    val props: Map<String, Any> = emptyMap()
) {
    companion object {
        /** Opened afresh, not brought back from the background. */
        val AppStarted = AnalyticsEvent("app_started")

        val SetupStarted = AnalyticsEvent("setup_started")

        fun setupFinished(style: ReminderStyle, notifications: Boolean) = AnalyticsEvent(
            "setup_finished",
            mapOf(
                "reminders" to style.name.lowercase(),
                "notifications" to if (notifications) "on" else "off"
            )
        )

        val Revealed = AnalyticsEvent("revealed")

        val PickedSomeoneElse = AnalyticsEvent("picked_someone_else")

        fun reachedOut(method: ReachOutMethod) =
            AnalyticsEvent("reached_out", mapOf("method" to method.name.lowercase()))

        val ReachOutUndone = AnalyticsEvent("reach_out_undone")

        fun notificationOpened(kind: NotificationKind) =
            AnalyticsEvent("notification_opened", mapOf("kind" to kind.name.lowercase()))

        fun milestoneReached(milestone: Int) =
            AnalyticsEvent("milestone_reached", mapOf("milestone" to milestone))
    }
}

/** Counts how the app is used. */
fun interface Analytics {
    fun track(event: AnalyticsEvent)
}

/**
 * Passes events on to [to] while [on], in the background and in order; while off, [to] is
 * never used, so Aptabase is not even started.
 */
class SwitchedAnalytics(
    private val on: Flow<Boolean>,
    private val to: Analytics,
    private val scope: CoroutineScope
) : Analytics {
    // One at a time, so events go in order.
    private val dispatcher = Dispatchers.IO.limitedParallelism(1)

    override fun track(event: AnalyticsEvent) {
        scope.launch(dispatcher) { if (on.first()) to.track(event) }
    }
}

/**
 * Sends to Romit's own Aptabase server, and the only place that uses Aptabase. Offline, or
 * with the server down, an event is simply lost.
 */
class AptabaseAnalytics(context: Context) : Analytics {
    private val aptabase by lazy {
        // Aptabase's own check would count the benchmark build as a release.
        val release = BuildConfig.BUILD_TYPE == "release"
        Aptabase.instance.apply {
            initialize(
                context,
                "A-SH-6500009754",
                InitOptions(
                    host = "https://app-stats.romitraj.dev",
                    trackingMode = if (release) TrackingMode.asRelease else TrackingMode.asDebug
                )
            )
        }
    }

    override fun track(event: AnalyticsEvent) = aptabase.trackEvent(event.name, event.props)
}
