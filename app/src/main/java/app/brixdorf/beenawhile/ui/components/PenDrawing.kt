// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.brixdorf.beenawhile.ui.theme.PenNote

/** A hand-drawn pen stroke from the spec: SVG path data in a box of [width] by [height]. */
class PenStroke(pathData: String, val width: Float, val height: Float) {
    val path: Path = PathParser().parsePathString(pathData).toPath()
}

/** The circle around "your people" (spec screen 3). */
val PeopleCircle = PenStroke(
    "M60 4 C 98 2, 118 12, 116 22 C 113 34, 80 38, 52 37 C 22 36, 3 30, 5 19 C 7 9, 28 4, 56 5",
    120f,
    40f
)

/** The circle around the picked person's name (spec screen 24). */
val NameCircle = PenStroke(
    "M28 4 C 60 0, 94 3, 97 19 C 99 33, 62 39, 44 38 C 20 37, 2 31, 3 19 C 4 8, 22 3, 40 3",
    100f,
    40f
)

/** The ring around a round badge (spec screen 3): a true circle with a small gap at the top. */
val BadgeRing = PenStroke(
    "M41 3 A 38 38 0 1 1 33.1 3.83",
    82f,
    82f
)

/** An arrow to the left, beside a pen note (spec screen 19): the line, then its head. */
val ArrowLeft = PenStroke(
    "M41 7 C 31 2, 16 3, 4 11 C 8 9, 11 6, 13 2 C 11 6, 8 9, 4 11 C 8 11, 13 13, 16 17",
    44f,
    20f
)

/** A pen circle round words is always a wide ellipse: at least this many times its height. */
private const val CIRCLE_MIN_WIDTH = 1.6f

/** [this] area for a pen circle, widened about its middle if it would be rounder than that. */
fun Rect.wideEnoughForACircle(): Rect {
    val least = height * CIRCLE_MIN_WIDTH
    return if (width >=
        least
    ) {
        this
    } else {
        Rect(center.x - least / 2, top, center.x + least / 2, bottom)
    }
}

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
 * Goes from 0 to 1 once it shows, so a pen mark draws itself in each time its screen appears.
 * It starts a moment late, once the screen has mostly slid in. While [shown] is false the mark
 * is gone, and it draws in again when [shown] turns true.
 */
@Composable
fun rememberDrawIn(
    durationMillis: Int = 700,
    shown: Boolean = true
): Animatable<Float, AnimationVector1D> {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(shown) {
        if (shown) {
            progress.animateTo(1f, tween(durationMillis, delayMillis = 250, easing = EaseOut))
        } else {
            progress.snapTo(0f)
        }
    }
    return progress
}

/**
 * A heading whose words [circled], after [start] and before [end], have a pen circle around
 * them, as in the spec.
 */
@Composable
fun CircledHeading(
    start: String,
    circled: String,
    stroke: PenStroke,
    style: TextStyle,
    modifier: Modifier = Modifier,
    end: String = ""
) {
    val pen = MaterialTheme.colorScheme.tertiary
    // The spaces around the circled words grow by the circle's reach, so the words beside keep
    // their distance; no-break spaces keep the circled words on one line.
    val wideSpace = SpanStyle(letterSpacing = CIRCLE_REACH_X.em)
    val circledStart = start.length + 1
    val text = buildAnnotatedString {
        append(start)
        withStyle(wideSpace) { append(' ') }
        append(circled.replace(' ', '\u00A0'))
        if (end.isNotEmpty()) {
            withStyle(wideSpace) { append(' ') }
            append(end)
        }
    }
    var wordBox by remember { mutableStateOf<Rect?>(null) }
    val progress = rememberDrawIn()
    Text(
        text,
        // Taller lines, so a circle on a new line keeps clear of the line above.
        style = style.copy(lineHeight = 1.9.em),
        modifier = modifier.drawBehind {
            wordBox?.let { word ->
                val reachX = style.fontSize.toPx() * CIRCLE_REACH_X
                val reachY = style.fontSize.toPx() * CIRCLE_REACH_Y
                val area = Rect(
                    left = word.left - reachX,
                    top = word.top - reachY,
                    right = word.right + reachX,
                    bottom = word.bottom + reachY
                ).wideEnoughForACircle()
                drawPenStroke(stroke, area, pen, progress.value)
            }
        },
        onTextLayout = { layout ->
            wordBox =
                layout.getPathForRange(circledStart, circledStart + circled.length).getBounds()
        }
    )
}

/** How far the circle reaches past the circled words' letters, in parts of the font size. */
private const val CIRCLE_REACH_X = 0.55f
private const val CIRCLE_REACH_Y = 0.6f

/**
 * Text in pen blue (or [color]) that writes itself in from left to right, like a pen writing.
 */
@Composable
fun PenWriting(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.tertiary
) {
    val progress = rememberDrawIn(durationMillis = 1000)
    val edge = with(LocalDensity.current) { 24.dp.toPx() }
    Text(
        text,
        style = style,
        color = color,
        textAlign = TextAlign.Center,
        modifier = modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                // Hides what the pen hasn't reached yet, softly where it is writing.
                val reached = (size.width + edge) * progress.value
                drawRect(
                    Brush.horizontalGradient(
                        0f to Color.Black,
                        1f to Color.Transparent,
                        startX = reached - edge,
                        endX = reached
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
            // Room inside the layer for letters that reach past the text's edges, like Caveat's ?.
            .padding(horizontal = 12.dp)
    )
}

/** A handwritten note in pen blue, slightly tilted, as in the spec. */
@Composable
fun PenNoteText(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = PenNote.copy(fontSize = 20.sp, lineHeight = 24.sp),
        color = MaterialTheme.colorScheme.tertiary,
        modifier = modifier.rotate(-1.5f)
    )
}
