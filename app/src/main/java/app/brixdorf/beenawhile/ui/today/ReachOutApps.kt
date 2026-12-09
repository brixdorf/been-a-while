// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.today

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.telephony.TelephonyManager
import androidx.core.net.toUri

/** Whether the phone can make calls: it has calling, and a SIM ready in one of its slots. */
internal fun Context.canMakeCalls(): Boolean {
    if (!packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY_CALLING)) return false
    val telephony = getSystemService(TelephonyManager::class.java) ?: return false
    return (0 until telephony.activeModemCount).any {
        telephony.getSimState(it) == TelephonyManager.SIM_STATE_READY
    }
}

/** The phone's dialer with [number] filled in; needs no call permission. */
internal fun dialIntent(number: String) =
    Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))

/**
 * A WhatsApp chat with [internationalNumber] (digits only, country code first), through
 * WhatsApp's click-to-chat link. Never a browser: with WhatsApp and WhatsApp Business both
 * installed, Android asks which.
 */
internal fun whatsAppIntent(internationalNumber: String) =
    Intent(Intent.ACTION_VIEW, "https://wa.me/$internationalNumber".toUri())
        .addCategory(Intent.CATEGORY_BROWSABLE)
        .addFlags(Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER)

/** Opens [intent]; false when no app on the phone can. */
internal fun Context.tryToOpen(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
}
