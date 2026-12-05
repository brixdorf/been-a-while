// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThemeColorsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun colorsFor(darkTheme: Boolean): Pair<ColorScheme, ExtraColors> {
        lateinit var scheme: ColorScheme
        lateinit var extra: ExtraColors
        composeTestRule.setContent {
            BeenAWhileTheme(darkTheme = darkTheme) {
                scheme = MaterialTheme.colorScheme
                extra = BeenAWhileTheme.extraColors
            }
        }
        composeTestRule.waitForIdle()
        return scheme to extra
    }

    // WCAG contrast ratio between two colours.
    private fun contrast(a: Color, b: Color): Float {
        val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (light + 0.05f) / (dark + 0.05f)
    }

    @Test
    fun lightTheme_usesDesignColours() {
        val (scheme, extra) = colorsFor(darkTheme = false)

        assertEquals(Color(0xFFF6F5F1), scheme.surface)
        assertEquals(Color(0xFFF6F5F1), scheme.background)
        assertEquals(Color(0xFFFFFFFF), scheme.surfaceContainerLowest)
        // Dialogs, sheets and the bottom bar sit on paper in light mode.
        assertEquals(Color(0xFFFFFFFF), scheme.surfaceContainerHigh)
        assertEquals(Color(0xFF1E1F24), scheme.primary)
        assertEquals(Color(0xFF1E1F24), scheme.onSurface)
        assertEquals(Color(0xFF686A73), scheme.onSurfaceVariant)
        assertEquals(Color(0xFFFFFFFF), extra.card)
        assertEquals(Color(0xFFCFE8F6), extra.sky)
        assertEquals(Color(0xFFD9EEC9), extra.mint)
        assertEquals(Color(0xFFFBE7A1), extra.butter)
        assertEquals(Color(0xFFF8D5C6), extra.peach)
        // Avatars use the tile pastels in light mode.
        assertEquals(
            listOf(Color(0xFFCFE8F6), Color(0xFFD9EEC9), Color(0xFFFBE7A1), Color(0xFFF8D5C6)),
            extra.avatars
        )
        // Darker than the spec's --peach-d (#EF9F86, 2.1:1), so the remove icon reaches 3:1 on cards.
        assertEquals(Color(0xFFE7704B), extra.peachDeep)
        assertTrue(contrast(extra.peachDeep, extra.card) >= 3f)
    }

    @Test
    fun darkTheme_usesWarmGreysAndPeach() {
        val (scheme, extra) = colorsFor(darkTheme = true)

        assertEquals(Color(0xFF1A1718), scheme.surface)
        assertEquals(Color(0xFF1A1718), scheme.background)
        assertEquals(Color(0xFF262223), scheme.surfaceContainer)
        assertEquals(Color(0xFF302B2C), scheme.surfaceContainerHigh)
        assertEquals(Color(0xFF3A3436), scheme.surfaceContainerHighest)
        assertEquals(Color(0xFFF4EFE9), scheme.onSurface)
        assertEquals(Color(0xFFF6BBA5), scheme.primary)
        assertEquals(Color(0xFF1E1F24), scheme.onPrimary)
        assertEquals(Color(0xFF262223), extra.card)
        assertEquals(Color(0xFF93C3E2), extra.sky)
        assertEquals(Color(0xFFA5CF92), extra.mint)
        assertEquals(Color(0xFFE6C76A), extra.butter)
        assertEquals(Color(0xFFE4A993), extra.peach)
        assertEquals(Color(0xFF1E1F24), extra.onTile)
        // Avatars stay brighter than the tiles in dark mode, as in the spec.
        assertEquals(
            listOf(Color(0xFFA9D7F3), Color(0xFFB9E2A6), Color(0xFFF7DA7A), Color(0xFFF6BBA5)),
            extra.avatars
        )
        assertEquals(Color(0xFFF5A68C), extra.peachDeep)
    }

    // Android's rule, and the spec's: text 4.5:1, icons 3:1.
    private fun assertReadable(scheme: ColorScheme, extra: ExtraColors) {
        fun check(name: String, foreground: Color, background: Color, minimum: Float) {
            val ratio = contrast(foreground, background)
            assertTrue("$name is $ratio:1, needs $minimum:1", ratio >= minimum)
        }
        val backgrounds = mapOf(
            "screen" to scheme.surface,
            "card" to extra.card,
            "sheet" to scheme.surfaceContainerHigh
        )
        val texts = mapOf(
            "text" to scheme.onSurface,
            "faint text" to scheme.onSurfaceVariant,
            "secondary text" to scheme.secondary,
            "pen" to scheme.tertiary
        )
        backgrounds.forEach { (backgroundName, background) ->
            texts.forEach { (textName, text) ->
                check("$textName on $backgroundName", text, background, 4.5f)
            }
        }
        // The remove icon only appears on cards (edit mode).
        check("remove icon on card", extra.peachDeep, extra.card, 3f)
        val pastels = listOf(extra.sky, extra.mint, extra.butter, extra.peach) + extra.avatars
        pastels.forEach { check("text on pastel $it", extra.onTile, it, 4.5f) }
        check("button text", scheme.onPrimary, scheme.primary, 4.5f)
        check("peach container", scheme.onPrimaryContainer, scheme.primaryContainer, 4.5f)
        check("sky container", scheme.onSecondaryContainer, scheme.secondaryContainer, 4.5f)
        check("butter container", scheme.onTertiaryContainer, scheme.tertiaryContainer, 4.5f)
    }

    @Test
    fun lightTheme_textAndIconsAreReadable() {
        val (scheme, extra) = colorsFor(darkTheme = false)
        assertReadable(scheme, extra)
    }

    @Test
    fun darkTheme_textAndIconsAreReadable() {
        val (scheme, extra) = colorsFor(darkTheme = true)
        assertReadable(scheme, extra)
    }
}
