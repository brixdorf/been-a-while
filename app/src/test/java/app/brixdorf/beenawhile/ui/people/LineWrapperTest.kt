// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.people

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

// Robolectric, because wrapping uses Android's line-break rules (android.icu).
@RunWith(AndroidJUnit4::class)
class LineWrapperTest {
    private val measured = mutableListOf<String>()

    // Each character is as wide as the font size, so widths are easy to work out.
    private val wrapper = LineWrapper { text, style ->
        measured += text
        (text.length * style.fontSize.value).toInt()
    }
    private val small = TextStyle(fontSize = 10.sp)
    private val large = TextStyle(fontSize = 20.sp)

    @Test
    fun sameTextFontSizeAndWidth_isMeasuredOnlyTheFirstTime() {
        val first = wrapper.wrap("Arjun Kapoor", small, 60)
        val measuredOnce = measured.size

        val again = wrapper.wrap("Arjun Kapoor", small, 60)

        assertEquals(first, again)
        assertEquals(measuredOnce, measured.size)
    }

    @Test
    fun eachText_isMeasuredOnce_evenForDifferentWidths() {
        wrapper.wrap("Arjun Kapoor", small, 60)
        wrapper.wrap("Arjun Kapoor", small, 70)
        wrapper.width("9 days", small)
        wrapper.width("9 days", small)

        assertEquals(measured.distinct(), measured)
    }

    @Test
    fun newWidthOrFontSize_isWrappedForThatWidthAndSize() {
        // "Arjun Kapoor" is 120 px at size 10 and 240 px at size 20.
        assertEquals("Arjun\nKapoor", wrapper.wrap("Arjun Kapoor", small, 60).text)
        assertEquals("Arjun Kapoor", wrapper.wrap("Arjun Kapoor", small, 200).text)
        assertEquals("Arjun\nKapoor", wrapper.wrap("Arjun Kapoor", large, 200).text)
    }
}
