// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.settings

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LicencesTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    // Fails when a library comes with a licence whose text isn't in the licences folder.
    private val credits = allCredits(context)

    @Test
    fun everyCredit_hasItsMakerAndLicenceText() {
        (credits + appLicence(context)).forEach {
            assertTrue(it.name, it.by.isNotBlank() && it.licenceName.isNotBlank())
            assertTrue(it.name, it.text.length > 1_000)
        }
        // A row opens its licence by name.
        assertEquals(credits.size, credits.distinctBy { it.name }.size)
    }

    @Test
    fun everyLibraryInTheApp_hasALicence() {
        readLibraries(context).libraries.forEach { assertTrue(it.uniqueId, it.licenses.any()) }
    }

    @Test
    fun librariesOfOneProduct_shareARow() {
        val names = credits.map { it.name }
        assertTrue(
            "$names",
            names.containsAll(listOf("Jetpack Compose", "Room", "Kotlin", "Figtree", "AndroidX"))
        )
        fun library(id: String) = Library(id, id, licenses = listOf("Apache-2.0"))
        assertEquals(
            listOf("Jetpack Compose", "org.new:library"),
            Libraries(
                listOf(
                    library("org.new:library"),
                    library("androidx.compose.ui:ui"),
                    library("androidx.compose.runtime:runtime")
                ),
                mapOf("Apache-2.0" to LicenceName("Apache License 2.0"))
            ).toCredits { "text" }.map { it.name }
        )
    }

    @Test
    fun theAppsOwnLicence_isTheProjects() {
        assertEquals(File("../LICENSE").readText(), appLicence(context).text)
    }

    @Test
    fun licenceParagraphs_joinLines_andKeepHeadings() {
        assertEquals(
            listOf(
                Paragraph("Copyright 2022 Someone", false),
                Paragraph("PREAMBLE", true),
                Paragraph("The goals are to stimulate development.", false),
                Paragraph(
                    "THE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS " +
                        "OR IMPLIED.",
                    false
                )
            ),
            licenceParagraphs(
                """
                Copyright 2022 Someone

                ----------
                PREAMBLE
                The goals are to stimulate
                development.

                THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS
                OR IMPLIED.
                """.trimIndent()
            )
        )
    }
}
