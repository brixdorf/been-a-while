// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.theme

import androidx.compose.ui.graphics.Color

// Colours from the design spec (been-a-while-all-screens.html), named as in its CSS.

// Light
val Chalk = Color(0xFFF6F5F1)
val Paper = Color(0xFFFFFFFF)
val Ink = Color(0xFF1E1F24)
val Ink2 = Color(0xFF5E606A)
val Ink3 = Color(0xFF686A73)
val Hair = Color(0xFFE7E5DE)
val Track = Color(0xFFEBE9E2)
val PageBg = Color(0xFFEFEEE9)
val Rule = Color(0xFFDCDAD2)
val Pen = Color(0xFF2B5BD7)
val Sky = Color(0xFFCFE8F6)
val Mint = Color(0xFFD9EEC9)
val Butter = Color(0xFFFBE7A1)
val Peach = Color(0xFFF8D5C6)

val ButterDeep = Color(0xFFE9BE3A)
val SkyDeep = Color(0xFF6FB6E4)
val MintDeep = Color(0xFF7CC18A)

// The remove icon: the spec's --peach-d (#EF9F86) made darker, same hue, to reach 3:1 on paper.
val PeachDeep = Color(0xFFE7704B)

// Dark (warm greys)
val ChalkDark = Color(0xFF1A1718)
val MileDark = Color(0xFF1D1A1B)
val PaperDark = Color(0xFF262223)
val RaisedDark = Color(0xFF302B2C)
val HairDark = Color(0xFF3A3436)
val GhostDark = Color(0xFF463F41)
val InkDark = Color(0xFFF4EFE9)
val Ink2Dark = Color(0xFFCFC8C3)
val Ink3Dark = Color(0xFFA59D99)
val PenDark = Color(0xFF9DB6FF)
val PeachAccentDark = Color(0xFFF6BBA5)
val SkyDark = Color(0xFF93C3E2)
val MintDark = Color(0xFFA5CF92)
val ButterDark = Color(0xFFE6C76A)
val PeachDark = Color(0xFFE4A993)

// Quieter text on the pastel tiles in dark mode (the spec's --ink2 on pastels).
val Ink2OnPastelDark = Color(0xFF44464F)

// Dark mode pastels for avatars, brighter than the tiles (the spec's dark --sky, --mint, --butter;
// its --peach is PeachAccentDark).
val SkyBrightDark = Color(0xFFA9D7F3)
val MintBrightDark = Color(0xFFB9E2A6)
val ButterBrightDark = Color(0xFFF7DA7A)
val PeachDDark = Color(0xFFF5A68C)
val ButterDeepDark = Color(0xFFF3CD57)
val SkyDeepDark = Color(0xFF8FCAF0)
val TrackDark = Color(0xFF2E2A2B)
val MintDeepDark = Color(0xFF8FD49B)

// The welcome screen's glows in dark mode: the spec's sky, peach and butter, mostly see-through.
val SkyGlowDark = Color(0x42A9D7F3)
val PeachGlowDark = Color(0x47F6BBA5)
val ButterGlowDark = Color(0x2EF7DA7A)

// The milestone screen's glows in dark mode: the spec's peach, sky and butter, see-through.
val PeachMileGlowDark = Color(0x5CF6BBA5)
val SkyMileGlowDark = Color(0x42A9D7F3)
val ButterMileGlowDark = Color(0x33F7DA7A)

// The milestone badge's halo: white at 50% in light mode, butter at 18% in dark.
val BadgeHalo = Color(0x80FFFFFF)
val BadgeHaloDark = Color(0x2EF7DA7A)

// "Reached out" (the spec's light --ok), with white on it, in both modes: the spec's dark
// #3F9B66 gives white only 3.4:1.
val Ok = Color(0xFF2E7D4F)

// The WhatsApp button's icon (the spec's green, lighter in dark mode).
val WhatsAppGreen = Color(0xFF1F8F4E)
val WhatsAppGreenDark = Color(0xFF5FD08F)
