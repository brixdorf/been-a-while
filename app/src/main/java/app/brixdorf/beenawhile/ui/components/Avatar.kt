// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme

/** Avatar colours go by person id: the first person sky, then mint, butter, peach. */
fun colorIndexOf(personId: Long): Int = ((personId - 1) % 4).toInt()

/** The name's first letter, capitalised, or null when it doesn't start with a letter. */
fun initialOf(name: String?): String? = name?.firstOrNull()?.takeIf { it.isLetter() }?.uppercase()

/**
 * A first letter on a pastel circle, or a person icon when there is no letter. [colorIndex]
 * picks the pastel: 0 sky, 1 mint, 2 butter, 3 peach.
 */
@Composable
fun Avatar(
    initial: String?,
    colorIndex: Int,
    size: Dp = 56.dp,
    letterSize: TextUnit = 19.sp,
    iconSize: Dp = 24.dp
) {
    val extra = BeenAWhileTheme.extraColors
    Box(
        modifier = Modifier
            .size(size)
            .background(extra.avatars[colorIndex], CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (initial != null) {
            Text(
                initial,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = letterSize,
                    lineHeight = letterSize * 1.25f
                ),
                color = extra.onTile
            )
        } else {
            Icon(
                painterResource(R.drawable.ic_user),
                contentDescription = null,
                tint = extra.onTile,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
