// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import android.content.Context
import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager
import java.util.Locale

/**
 * Compares phone numbers the way Android does, so "98765 43210" and "+91 98765 43210" are the
 * same number in India. [countryIso] is the two-letter country code numbers without one are in.
 */
class PhoneNumbers(private val countryIso: String) {
    fun same(a: String, b: String): Boolean = PhoneNumberUtils.areSamePhoneNumber(a, b, countryIso)

    companion object {
        /** The country of the phone's network, else its SIM, else its language settings. */
        fun countryOf(context: Context): String {
            val telephony = context.getSystemService(TelephonyManager::class.java)
            return listOfNotNull(
                telephony?.networkCountryIso,
                telephony?.simCountryIso,
                Locale.getDefault().country
            ).firstOrNull { it.isNotBlank() }.orEmpty().uppercase(Locale.ROOT)
        }
    }
}
