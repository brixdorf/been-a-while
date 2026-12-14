// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.brixdorf.beenawhile.R

/** The square back button in the top corner of setup screens (spec's "iconbtn"). */
@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconSquareButton(R.drawable.ic_arrow_left, stringResource(R.string.back), onClick, modifier)
}

/** The top of a setup screen: back, and which [step] of setup it is; null outside setup. */
@Composable
fun SetupTop(step: Int?, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        BackButton(onClick = onBack)
        if (step != null) {
            Text(
                stringResource(R.string.setup_step, step),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** A rounded square button with one icon, on paper with a hairline. */
@Composable
fun IconSquareButton(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(48.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Icon(
            painterResource(icon),
            contentDescription = label,
            modifier = Modifier.padding(13.dp).size(22.dp)
        )
    }
}

/** The main button: ink in light mode, peach in dark mode. */
@Composable
fun InkButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        ButtonContent(text, icon, FontWeight.Bold)
    }
}

/** The quieter button: paper with a hairline. */
@Composable
fun SoftButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null
) {
    val colors = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.surfaceContainerHigh,
            contentColor = colors.onSurface
        ),
        border = BorderStroke(1.5.dp, colors.outlineVariant),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        ButtonContent(text, icon, FontWeight.SemiBold)
    }
}

@Composable
private fun ButtonContent(text: String, @DrawableRes icon: Int?, weight: FontWeight) {
    if (icon != null) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
        Text(text, fontWeight = weight, modifier = Modifier.padding(start = 10.dp))
    } else {
        Text(text, fontWeight = weight)
    }
}

/** A text button underlined in pen blue (spec's "linkish"). */
@Composable
fun PenLinkButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelLarge,
    enabled: Boolean = true
) {
    val pen = MaterialTheme.colorScheme.tertiary
    // The underline draws in once the button can be used.
    val progress = rememberDrawIn(shown = enabled)
    TextButton(onClick = onClick, modifier = modifier, enabled = enabled) {
        Text(
            text,
            style = style,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            // The spec's underline sits about 5dp below the baseline: the line's bottom edge.
            modifier = Modifier.drawBehind {
                val y = size.height
                if (progress.value > 0f) {
                    drawLine(
                        pen,
                        Offset(0f, y),
                        Offset(size.width * progress.value, y),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        )
    }
}
