// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.people

import org.junit.Assert.assertEquals
import org.junit.Test

class WrapWordsTest {
    // A line fits when it has at most [width] characters (an emoji counts as one).
    private fun wrap(text: String, width: Int) =
        wrapWords(text, maxLines = 2) { it.codePointCount(0, it.length) <= width }

    @Test
    fun shortText_staysOnOneLine() = assertEquals(WrappedText("Mom", cut = false), wrap("Mom", 10))

    @Test
    fun longerText_wrapsBetweenWords() = assertEquals(
        WrappedText("Venkataraghavan\nSubramanian Iyer", cut = false),
        wrap("Venkataraghavan Subramanian Iyer", 16)
    )

    @Test
    fun moreThanTwoLines_endsAfterAWholeWordWithEllipsis() = assertEquals(
        WrappedText("Anna Maria\nLucia…", cut = true),
        wrap("Anna Maria Lucia Rossi", 10)
    )

    @Test
    fun ellipsisThatDoesNotFit_dropsTheLastWordOfTheLine() = assertEquals(
        WrappedText("Anna Maria\nLucia…", cut = true),
        wrap("Anna Maria Lucia Bona Rossi", 10)
    )

    @Test
    fun wordTooLongForTheLine_isCutWithEllipsis_andNothingFollows() = assertEquals(
        WrappedText("Venkata…", cut = true),
        wrap("Venkataraghavan Iyer", 8)
    )

    @Test
    fun wordTooLongOnTheSecondLine_isCutThere() = assertEquals(
        WrappedText("Dr\nVenkata…", cut = true),
        wrap("Dr Venkataraghavan", 8)
    )

    @Test
    fun extraSpaces_areIgnored() =
        assertEquals(WrappedText("Mom Dad", cut = false), wrap("Mom  Dad", 10))

    @Test
    fun cuttingAWord_neverSplitsAnEmoji() =
        assertEquals(WrappedText("🌻🌻…", cut = true), wrap("🌻🌻🌻🌻", 3))
}
