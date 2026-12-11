// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Surfaces differ by tone, not by shadow. surfaceContainerHigh is for things that float
// (dialogs, sheets, the bottom bar): paper in light mode, raised in dark mode, as in the spec.
// Containers use the tile pastels, always with dark text on them.
private val LightColorScheme = lightColorScheme(
    primary = Ink,
    onPrimary = Chalk,
    primaryContainer = Peach,
    onPrimaryContainer = Ink,
    inversePrimary = PeachAccentDark,
    secondary = Ink2,
    onSecondary = Paper,
    secondaryContainer = Sky,
    onSecondaryContainer = Ink,
    tertiary = Pen,
    onTertiary = Paper,
    tertiaryContainer = Butter,
    onTertiaryContainer = Ink,
    background = Chalk,
    onBackground = Ink,
    surface = Chalk,
    onSurface = Ink,
    surfaceVariant = Rule,
    onSurfaceVariant = Ink3,
    inverseSurface = Ink,
    inverseOnSurface = Chalk,
    outline = Ink3,
    outlineVariant = Hair,
    surfaceBright = Chalk,
    surfaceDim = Rule,
    surfaceContainerLowest = Paper,
    surfaceContainerLow = PageBg,
    surfaceContainer = Track,
    surfaceContainerHigh = Paper,
    surfaceContainerHighest = Rule
)

private val DarkColorScheme = darkColorScheme(
    primary = PeachAccentDark,
    onPrimary = Ink,
    primaryContainer = PeachDark,
    onPrimaryContainer = Ink,
    inversePrimary = Ink,
    secondary = Ink2Dark,
    onSecondary = Ink,
    secondaryContainer = SkyDark,
    onSecondaryContainer = Ink,
    tertiary = PenDark,
    onTertiary = Ink,
    tertiaryContainer = ButterDark,
    onTertiaryContainer = Ink,
    background = ChalkDark,
    onBackground = InkDark,
    surface = ChalkDark,
    onSurface = InkDark,
    surfaceVariant = HairDark,
    onSurfaceVariant = Ink3Dark,
    inverseSurface = InkDark,
    inverseOnSurface = ChalkDark,
    outline = Ink3Dark,
    outlineVariant = HairDark,
    surfaceBright = GhostDark,
    surfaceDim = ChalkDark,
    surfaceContainerLowest = ChalkDark,
    surfaceContainerLow = MileDark,
    surfaceContainer = PaperDark,
    surfaceContainerHigh = RaisedDark,
    surfaceContainerHighest = HairDark
)

/** Colours Material 3 has no role for: cards, the big pastel tiles and avatars. */
@Immutable
data class ExtraColors(
    val card: Color,
    val sky: Color,
    val mint: Color,
    val butter: Color,
    val peach: Color,
    val onTile: Color,
    /** Quieter text on the pastels. */
    val onTileVariant: Color,
    /** Avatar backgrounds, in turn: sky, mint, butter, peach. Text on them is [onTile]. */
    val avatars: List<Color>,
    /** The remove icon in edit mode (the spec's --peach-d; darker in light mode for contrast). */
    val peachDeep: Color,
    /** Icons on butter cards (the spec's --butter-d). */
    val butterDeep: Color,
    /** Borders of chosen sky things, like a chosen time of day (the spec's --sky-d). */
    val skyDeep: Color,
    /** Behind switches between options, and the time picker's dial (the spec's --track). */
    val track: Color,
    /**
     * The chosen half of a switch on [track], and [onSwitchOn], its text and icon: paper in
     * light mode as in the spec; bright sky in dark mode, where the spec's raised grey hardly
     * differs from the track.
     */
    val switchOn: Color,
    val onSwitchOn: Color,
    /** The welcome screen's glows, top left, right and bottom: sky, peach, butter. */
    val welcomeGlows: List<Color>,
    /** The WhatsApp part of the calls bar (the spec's --mint-d). */
    val mintDeep: Color,
    /** The bars on Your circle: the spec's --mint-d in light mode, its bright mint in dark. */
    val circleBar: Color,
    /**
     * The milestone screen's background, then its glows: peach top left, sky bottom right,
     * butter in the middle.
     */
    val milestone: List<Color>,
    /** The milestone badge, its halo, and its number. */
    val badge: Color,
    val badgeHalo: Color,
    /** The WhatsApp button's icon. */
    val whatsApp: Color,
    /** "Reached out" (the spec's --ok); [onOk], its text and icon, on it. */
    val ok: Color,
    val onOk: Color,
    /** The snackbar's action: butter on ink in light mode, pen blue on light ink in dark. */
    val snackbarAction: Color
)

private val LightExtraColors = ExtraColors(
    card = Paper,
    sky = Sky,
    mint = Mint,
    butter = Butter,
    peach = Peach,
    onTile = Ink,
    onTileVariant = Ink2,
    avatars = listOf(Sky, Mint, Butter, Peach),
    peachDeep = PeachDeep,
    butterDeep = ButterDeep,
    skyDeep = SkyDeep,
    track = Track,
    switchOn = Paper,
    onSwitchOn = Ink,
    welcomeGlows = listOf(Sky, Peach, Butter),
    mintDeep = MintDeep,
    circleBar = MintDeep,
    milestone = listOf(Butter, Peach, Sky, Color.Transparent),
    badge = Paper,
    badgeHalo = BadgeHalo,
    whatsApp = WhatsAppGreen,
    ok = Ok,
    onOk = Paper,
    snackbarAction = Butter
)

private val DarkExtraColors = ExtraColors(
    card = PaperDark,
    sky = SkyDark,
    mint = MintDark,
    butter = ButterDark,
    peach = PeachDark,
    onTile = Ink,
    onTileVariant = Ink2OnPastelDark,
    avatars = listOf(SkyBrightDark, MintBrightDark, ButterBrightDark, PeachAccentDark),
    peachDeep = PeachDDark,
    butterDeep = ButterDeepDark,
    skyDeep = SkyDeepDark,
    track = TrackDark,
    switchOn = SkyBrightDark,
    onSwitchOn = Ink,
    welcomeGlows = listOf(SkyGlowDark, PeachGlowDark, ButterGlowDark),
    mintDeep = MintDeepDark,
    circleBar = MintBrightDark,
    milestone = listOf(MileDark, PeachMileGlowDark, SkyMileGlowDark, ButterMileGlowDark),
    badge = ButterBrightDark,
    badgeHalo = BadgeHaloDark,
    whatsApp = WhatsAppGreenDark,
    ok = Ok,
    onOk = Paper,
    snackbarAction = Pen
)

private val LocalExtraColors = staticCompositionLocalOf { LightExtraColors }

object BeenAWhileTheme {
    val extraColors: ExtraColors
        @Composable get() = LocalExtraColors.current
}

@Composable
fun BeenAWhileTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalExtraColors provides if (darkTheme) DarkExtraColors else LightExtraColors
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = Typography,
            content = content
        )
    }
}
