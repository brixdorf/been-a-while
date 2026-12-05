// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

/** A hand-drawn pen stroke from the spec: SVG path data in a box of [width] by [height]. */
class PenStroke(pathData: String, val width: Float, val height: Float) {
    val path: Path = PathParser().parsePathString(pathData).toPath()
}

/** The circle around "while?" on the welcome screen (spec screen 2). */
val WelcomeCircle = PenStroke(
    "M28 4 C 60 0, 94 3, 97 19 C 99 33, 62 39, 44 38 C 20 37, 2 31, 3 19 C 4 8, 22 3, 40 3",
    100f,
    40f
)

/** The circle around "your people" (spec screen 3). */
val PeopleCircle = PenStroke(
    "M60 4 C 98 2, 118 12, 116 22 C 113 34, 80 38, 52 37 C 22 36, 3 30, 5 19 C 7 9, 28 4, 56 5",
    120f,
    40f
)

/** The ring around a round badge (spec screen 3). */
val BadgeRing = PenStroke(
    "M41 3 C 64 2, 80 18, 79 41 C 78 64, 62 80, 40 79 C 18 78, 3 62, 4 40 C 5 22, 16 8, 33 4",
    82f,
    82f
)

/**
 * Draws [stroke] stretched over [area] in pen blue, [progress] of the way along (0 to 1),
 * 2.4px wide in the spec's drawings (3dp here).
 */
fun DrawScope.drawPenStroke(stroke: PenStroke, area: Rect, color: Color, progress: Float = 1f) {
    val matrix = Matrix().apply {
        translate(area.left, area.top)
        scale(area.width / stroke.width, area.height / stroke.height)
    }
    val full = Path().apply {
        addPath(stroke.path)
        transform(matrix)
    }
    val shown = if (progress >= 1f) {
        full
    } else {
        val measure = PathMeasure().apply { setPath(full, false) }
        Path().also { measure.getSegment(0f, measure.length * progress, it, true) }
    }
    drawPath(
        shown,
        color,
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/**
 * A heading whose last words, [circled], have a pen circle around them, as in the spec.
 * With [drawIn] the circle draws itself in over 0.7 s, as on the welcome screen.
 */
@Composable
fun CircledHeading(
    start: String,
    circled: String,
    stroke: PenStroke,
    style: TextStyle,
    modifier: Modifier = Modifier,
    drawIn: Boolean = false
) {
    val pen = MaterialTheme.colorScheme.tertiary
    // A no-break space keeps the circled words on one line.
    val text = "$start ${circled.replace(' ', ' ')}"
    var wordBox by remember { mutableStateOf<Rect?>(null) }
    val progress = remember { Animatable(if (drawIn) 0f else 1f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = 700, easing = EaseOut))
    }
    Text(
        text,
        style = style,
        modifier = modifier.drawBehind {
            // The spec's circle reaches 8% past each side and 42% above and below the word.
            wordBox?.let { word ->
                val area = Rect(
                    left = word.left - word.width * 0.08f,
                    top = word.top - word.height * 0.42f,
                    right = word.right + word.width * 0.08f,
                    bottom = word.bottom + word.height * 0.42f
                )
                drawPenStroke(stroke, area, pen, progress.value)
            }
        },
        onTextLayout = { layout ->
            wordBox = layout.getPathForRange(text.length - circled.length, text.length).getBounds()
        }
    )
}
