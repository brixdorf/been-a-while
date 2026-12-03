// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test

class TypographyTest {
    private fun assertStyle(
        style: TextStyle,
        family: FontFamily,
        weight: FontWeight,
        size: Float,
        lineHeight: Float,
        letterSpacing: Float
    ) {
        assertEquals(family, style.fontFamily)
        assertEquals(weight, style.fontWeight)
        assertEquals(size.sp, style.fontSize)
        assertEquals(lineHeight.sp, style.lineHeight)
        assertEquals(letterSpacing.sp, style.letterSpacing)
    }

    @Test
    fun displayAndHeadlineStyles_useQuicksandSemiBold() {
        assertStyle(Typography.displayMedium, Quicksand, FontWeight.SemiBold, 45f, 52f, 0f)
        assertStyle(Typography.headlineMedium, Quicksand, FontWeight.SemiBold, 28f, 36f, 0f)
        assertStyle(Typography.headlineSmall, Quicksand, FontWeight.SemiBold, 24f, 32f, 0f)
        listOf(
            Typography.displayLarge,
            Typography.displaySmall,
            Typography.headlineLarge
        ).forEach {
            assertEquals(Quicksand, it.fontFamily)
            assertEquals(FontWeight.SemiBold, it.fontWeight)
        }
    }

    @Test
    fun titleBodyAndLabelStyles_useNunitoSans() {
        assertStyle(Typography.titleMedium, NunitoSans, FontWeight.SemiBold, 16f, 24f, 0.15f)
        assertStyle(Typography.bodyMedium, NunitoSans, FontWeight.Normal, 14f, 20f, 0.25f)
        assertStyle(Typography.labelLarge, NunitoSans, FontWeight.SemiBold, 14f, 20f, 0.1f)
        assertStyle(Typography.bodySmall, NunitoSans, FontWeight.Normal, 12f, 16f, 0.4f)
        assertStyle(Typography.labelSmall, NunitoSans, FontWeight.Bold, 11f, 16f, 0.5f)
        listOf(
            Typography.titleLarge,
            Typography.titleSmall,
            Typography.bodyLarge,
            Typography.labelMedium
        ).forEach { assertEquals(NunitoSans, it.fontFamily) }
    }

    @Test
    fun penNote_usesCaveat() {
        assertEquals(Caveat, PenNote.fontFamily)
    }
}
