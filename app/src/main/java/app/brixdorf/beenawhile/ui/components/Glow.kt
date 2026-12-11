// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale

/**
 * A soft glow of [color] around [center], like the spec's radial gradients: [width] and
 * [height] are parts of the drawing's width and height, and it has faded out at [fade] of them.
 */
fun DrawScope.drawGlow(color: Color, center: Offset, width: Float, height: Float, fade: Float) {
    val radius = size.height * height
    scale(scaleX = size.width * width / radius, scaleY = 1f, pivot = center) {
        // The glow's whole circle, so stretching it never shows an edge.
        drawRect(
            Brush.radialGradient(
                0f to color,
                fade to color.copy(alpha = 0f),
                center = center,
                radius = radius
            ),
            topLeft = center - Offset(radius, radius),
            size = Size(radius * 2, radius * 2)
        )
    }
}
