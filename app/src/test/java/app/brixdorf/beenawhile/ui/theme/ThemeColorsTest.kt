// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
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
        // Quieter text, as on the note tiles and Room for more, which use only the tile pastels.
        listOf(extra.sky, extra.mint, extra.butter, extra.peach).forEach {
            check("quieter text on pastel $it", extra.onTileVariant, it, 4.5f)
        }
        // Its check icon too, which needs only 3:1. The text is white in both themes.
        check("Reached out", extra.onOk, extra.ok, 4.5f)
        assertTrue("Reached out's text is white", extra.onOk == Color.White)
        // The green stands out from its card, as shapes need 3:1.
        check("Reached out on card", extra.ok, extra.card, 3f)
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

    // Surprise me or I choose: the chosen half stands out from the track, as parts of a
    // control need 3:1. Light mode keeps the spec's paper on track.
    @Test
    fun darkTheme_theChosenHalfOfASwitch_standsOut() {
        val (_, extra) = colorsFor(darkTheme = true)

        val ratio = contrast(extra.switchOn, extra.track)
        assertTrue("chosen half on track is $ratio:1, needs 3:1", ratio >= 3f)
        val text = contrast(extra.onSwitchOn, extra.switchOn)
        assertTrue("text on the chosen half is $text:1, needs 4.5:1", text >= 4.5f)
    }
}
