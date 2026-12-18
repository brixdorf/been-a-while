// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.picker

import app.brixdorf.beenawhile.data.contacts.Contact
import org.junit.Assert.assertEquals
import org.junit.Test

class LetterIndexTest {
    private fun under(section: String, name: String?) =
        Contact("k-$section-$name", name, section, emptyList())

    @Test
    fun accentedLetters_areUnderTheirBaseLetter() {
        mapOf(
            "É" to "Élodie",
            "é" to "élodie",
            // The same É, typed as two characters.
            "E\u0301" to "E\u0301lodie",
            // Android's own index already does this, but not in every language.
            "E" to "Élodie"
        ).forEach { (section, name) -> assertEquals(name, "E", letterOf(under(section, name))) }
        assertEquals("A", letterOf(under("Å", "Åsa")))
        assertEquals("S", letterOf(under("Š", "Šárka")))
        assertEquals("N", letterOf(under("Ñ", "Ñusta")))
    }

    @Test
    fun namesWithoutAFirstLetter_areUnderHash() {
        listOf(
            under("#", "+44 7700 900003"),
            under("#", "24h Taxi"),
            under("…", "(Work) Bob"),
            under("", "🌸 Asha"),
            under("#", null)
        ).forEach { assertEquals("${it.name}", "#", letterOf(it)) }
    }

    @Test
    fun theAddressBooksLetter_winsOverTheNames() {
        // Sorted by how it sounds, as Android does for some languages.
        assertEquals("Z", letterOf(under("Z", "张伟")))
        assertEquals("O", letterOf(under("O", "Øystein")))
    }

    @Test
    fun namesInAnotherScript_areUnderTheirOwnLetter() {
        assertEquals("Б", letterOf(under("Б", "Борис")))
        // Android has no heading for Devanagari on a phone in English.
        assertEquals("अ", letterOf(under("…", "अनिता")))
    }
}
