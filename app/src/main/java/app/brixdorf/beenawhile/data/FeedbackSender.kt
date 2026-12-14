// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import android.os.Build
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** The longest message that can be sent. */
const val FEEDBACK_LIMIT = 2_000

/** Sends feedback as JSON to [address], with the versions of the app and Android. */
class FeedbackSender(private val address: String, private val appVersion: String) {
    /** True once the server has taken it (an answer from 200 to 299). */
    suspend fun send(message: String, email: String): Boolean = withContext(Dispatchers.IO) {
        val body = buildJsonObject {
            put("message", message.trim())
            if (email.isNotBlank()) put("email", email.trim())
            put("appVersion", appVersion)
            put("androidVersion", Build.VERSION.RELEASE)
        }.toString().toByteArray()
        try {
            val connection = URL(address).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = TIMEOUT_MILLIS
                connection.readTimeout = TIMEOUT_MILLIS
                // Following one would ask for the new page instead of sending the feedback there.
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                // Android's own also names the phone's model.
                connection.setRequestProperty("User-Agent", "BeenAWhile")
                connection.doOutput = true
                connection.setFixedLengthStreamingMode(body.size)
                connection.outputStream.use { it.write(body) }
                connection.responseCode in 200..299
            } finally {
                connection.disconnect()
            }
        } catch (_: IOException) {
            // No internet, no answer in time, or no address yet.
            false
        }
    }
}

private const val TIMEOUT_MILLIS = 15_000
