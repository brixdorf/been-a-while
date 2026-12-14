// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui

import android.content.Context
import android.content.Intent
import app.brixdorf.beenawhile.R

/** The app on Google Play. */
const val PLAY_STORE_URL =
    "https://play.google.com/store/apps/details?id=app.brixdorf.beenawhile"

/** Opens Android's share sheet (spec screen 53) with a message and the app's link. */
fun Context.shareApp() {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TITLE, getString(R.string.app_name))
        .putExtra(Intent.EXTRA_TEXT, getString(R.string.share_message, PLAY_STORE_URL))
    startActivity(Intent.createChooser(send, null))
}

/** The app's version, such as "1.0.0". */
fun Context.appVersion(): String =
    packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
