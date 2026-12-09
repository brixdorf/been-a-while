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
