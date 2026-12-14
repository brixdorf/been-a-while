// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import app.brixdorf.beenawhile.R

/** The app icon in a rounded square. */
@Composable
fun AppIcon(size: Dp, corner: Dp) {
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(corner)),
        contentAlignment = Alignment.Center
    ) {
        // The icon's layers are 108 units wide; the middle 72 show, as on the home screen.
        listOf(R.drawable.ic_launcher_background, R.drawable.ic_launcher_foreground).forEach {
            Image(
                painterResource(it),
                contentDescription = null,
                Modifier.requiredSize(size * 1.5f)
            )
        }
    }
}
