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
    fun theAppsOwnLicence_isTheProjects() {
        assertEquals(File("../LICENSE").readText(), appLicence(context).text)
    }
}
