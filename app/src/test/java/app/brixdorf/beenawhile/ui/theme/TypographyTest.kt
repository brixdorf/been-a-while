// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.ResourceFont
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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

    // Each font file is variable and defaults to its lightest weight, so a style only gets
    // its weight if the family has a font for it with the weight axis set to match.
    @Test
    fun everyStyle_hasAFontSetToItsWeight() {
        val styles = with(Typography) {
            mapOf(
                "displayLarge" to displayLarge,
                "displayMedium" to displayMedium,
                "displaySmall" to displaySmall,
                "headlineLarge" to headlineLarge,
                "headlineMedium" to headlineMedium,
                "headlineSmall" to headlineSmall,
                "titleLarge" to titleLarge,
                "titleMedium" to titleMedium,
                "titleSmall" to titleSmall,
                "bodyLarge" to bodyLarge,
                "bodyMedium" to bodyMedium,
                "bodySmall" to bodySmall,
                "labelLarge" to labelLarge,
                "labelMedium" to labelMedium,
                "labelSmall" to labelSmall,
                "PenNote" to PenNote
            )
        }
        styles.forEach { (name, style) ->
            val weight = style.fontWeight!!
            val font = (style.fontFamily as FontListFontFamily).fonts
                .singleOrNull { it.weight == weight } as ResourceFont?
            assertNotNull("$name has no font for weight ${weight.weight}", font)
            assertEquals(
                "$name's font is not set to weight ${weight.weight}",
                FontVariation.Settings(FontVariation.weight(weight.weight)),
                font!!.variationSettings
            )
        }
    }
}
