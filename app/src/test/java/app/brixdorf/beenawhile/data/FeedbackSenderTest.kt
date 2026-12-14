// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import java.net.ServerSocket
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Against a small server on this computer, which answers one request. */
@RunWith(AndroidJUnit4::class)
class FeedbackSenderTest {
    private lateinit var head: List<String>
    private lateinit var body: String

    private fun sendTo(answer: String, message: String, email: String): Boolean =
        ServerSocket(0).use { server ->
            val answering = thread {
                server.accept().use { socket ->
                    val input = socket.getInputStream()
                    val bytes = StringBuilder()
                    while (!bytes.endsWith("\r\n\r\n")) bytes.append(input.read().toChar())
                    head = bytes.trim().lines()
                    val length = head.first { it.startsWith("Content-Length", true) }
                        .substringAfter(": ").toInt()
                    body = input.readNBytes(length).decodeToString()
                    socket.getOutputStream().write(
                        "HTTP/1.1 $answer\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                            .toByteArray()
                    )
                }
            }
            val sender = FeedbackSender("http://localhost:${server.localPort}/feedback", "1.0.0")
            runBlocking { sender.send(message, email) }.also { answering.join() }
        }

    @Test
    fun sendsTheMessage_asJson() {
        assertTrue(sendTo("204 No Content", " Hi \"you\"\nनमस्ते 💛 ", " me@example.com "))
        assertEquals("POST /feedback HTTP/1.1", head[0])
        assertTrue("Content-Type: application/json; charset=utf-8" in head)
        assertTrue("User-Agent: BeenAWhile" in head)
        assertEquals(
            """{"message":"Hi \"you\"\nनमस्ते 💛","email":"me@example.com",""" +
                """"appVersion":"1.0.0","androidVersion":"${android.os.Build.VERSION.RELEASE}"}""",
            body
        )
    }

    @Test
    fun noEmail_isLeftOut() {
        sendTo("200 OK", "Hi", " ")
        assertFalse(body, "email" in body)
    }

    @Test
    fun onlySuccess_countsAsSent() {
        assertFalse(sendTo("500 Server Error", "Hi", ""))
        assertFalse(sendTo("302 Found\r\nLocation: http://localhost/", "Hi", ""))
    }

    @Test
    fun noAddressOrNoAnswer_isNotSent() = runBlocking {
        assertFalse(FeedbackSender("", "1.0.0").send("Hi", ""))
        val closed = ServerSocket(0).use { it.localPort }
        assertFalse(FeedbackSender("http://localhost:$closed/", "1.0.0").send("Hi", ""))
    }
}
