// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.brixdorf.beenawhile.R

// Each font is one variable font file; the weight axis picks the weight.
private fun variableFont(resId: Int, weight: FontWeight) = Font(
    resId,
    weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
)

val Quicksand = FontFamily(variableFont(R.font.quicksand, FontWeight.SemiBold))

val NunitoSans = FontFamily(
    variableFont(R.font.nunito_sans, FontWeight.Normal),
    variableFont(R.font.nunito_sans, FontWeight.SemiBold),
    variableFont(R.font.nunito_sans, FontWeight.Bold)
)

val Caveat = FontFamily(variableFont(R.font.caveat, FontWeight.Bold))

/** Hand-written pen notes. Colour them with colorScheme.tertiary (the pen blue). */
val PenNote = TextStyle(
    fontFamily = Caveat,
    fontWeight = FontWeight.Bold,
    fontSize = 24.sp,
    lineHeight = 28.sp
)

// Starts from Material's defaults so their line height settings stay.
// Bold (700) is only for primary buttons, selected tabs and items, and small labels.
private val base = Typography()

private fun TextStyle.heading() = copy(fontFamily = Quicksand, fontWeight = FontWeight.SemiBold)

private fun TextStyle.text(weight: FontWeight) = copy(fontFamily = NunitoSans, fontWeight = weight)

val Typography = Typography(
    displayLarge = base.displayLarge.heading(),
    displayMedium = base.displayMedium.heading().copy(
        fontSize = 45.sp,
        lineHeight = 52.sp,
        letterSpacing = 0.sp
    ),
    displaySmall = base.displaySmall.heading(),
    headlineLarge = base.headlineLarge.heading(),
    headlineMedium = base.headlineMedium.heading().copy(
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.sp
    ),
    headlineSmall = base.headlineSmall.heading().copy(
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = base.titleLarge.text(FontWeight.SemiBold),
    titleMedium = base.titleMedium.text(FontWeight.SemiBold).copy(
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    titleSmall = base.titleSmall.text(FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.text(FontWeight.Normal),
    bodyMedium = base.bodyMedium.text(FontWeight.Normal).copy(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    ),
    bodySmall = base.bodySmall.text(FontWeight.Normal).copy(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),
    labelLarge = base.labelLarge.text(FontWeight.SemiBold).copy(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = base.labelMedium.text(FontWeight.SemiBold),
    labelSmall = base.labelSmall.text(FontWeight.Bold).copy(
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    )
)
