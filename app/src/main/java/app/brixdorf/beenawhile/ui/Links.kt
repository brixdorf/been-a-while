// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.R
import kotlinx.coroutines.launch

/** The app on Google Play. */
const val PLAY_STORE_URL =
    "https://play.google.com/store/apps/details?id=app.brixdorf.beenawhile"

/** The app's source code. */
const val SOURCE_CODE_URL = "https://github.com/brixdorf/been-a-while"

/** Romit's email address and website, in the note on About. */
const val EMAIL = "hi@romitraj.dev"
const val WEBSITE_URL = "https://romitraj.dev"

/** The full privacy policy: the source code's page until the website is ready. */
const val PRIVACY_POLICY_URL = SOURCE_CODE_URL

/** Where feedback is sent (HTTPS): Romit's own feedback server. */
const val FEEDBACK_URL = "https://app-feedback.romitraj.dev/been-a-while"

/** Opens a web page in the browser. */
fun Context.openPage(url: String) = open(Intent(Intent.ACTION_VIEW, url.toUri()))

/** Opens the email app with a new email to [EMAIL]. */
fun Context.writeEmail() = open(Intent(Intent.ACTION_SENDTO, "mailto:$EMAIL".toUri()))

private fun Context.open(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show()
    }
}

/** Opens the share sheet, from anywhere in the app; the next ask to share then waits. */
@Composable
fun rememberShareApp(): () -> Unit {
    val context = LocalContext.current
    return {
        val container = (context.applicationContext as BeenAWhileApplication).container
        container.appScope.launch { container.shareAsk.asked() }
        context.shareApp()
    }
}

/** Opens Android's share sheet (spec screen 53) with a message and the app's link. */
private fun Context.shareApp() {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TITLE, getString(R.string.app_name))
        .putExtra(Intent.EXTRA_TEXT, getString(R.string.share_message, PLAY_STORE_URL))
    startActivity(Intent.createChooser(send, null))
}

/** The app's version, such as "1.0.0". */
fun Context.appVersion(): String =
    packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()

/** True in the debug app only, which has ways to test things by hand. */
fun Context.isDebuggable(): Boolean = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
