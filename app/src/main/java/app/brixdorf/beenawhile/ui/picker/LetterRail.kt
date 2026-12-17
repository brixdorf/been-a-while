// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.picker

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import kotlin.math.ceil

private val RAIL_PADDING = 12.dp

/** The letter under the finger, and the middle of it on the rail, in pixels from its top. */
class TouchedLetter(val letter: RailLetter, val y: Float)

/**
 * The letters down the list's right edge, to tap or drag along. [onTouch] gets the letter under
 * the finger, never one with nobody under it, then null once the finger is lifted. Screen
 * readers skip it, as they move by the list's headings.
 */
@Composable
internal fun LetterRail(
    letters: List<RailLetter>,
    onTouch: (TouchedLetter?) -> Unit,
    modifier: Modifier = Modifier
) {
    val current by rememberUpdatedState(letters)
    val currentOnTouch by rememberUpdatedState(onTouch)
    val measurer = rememberTextMeasurer(cacheSize = 64)
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    val style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
    Box(
        modifier = modifier
            .width(28.dp)
            .fillMaxHeight()
            // Clear of the card's round corners, which also cut off touches.
            .padding(vertical = RAIL_PADDING)
            .clearAndSetSemantics { testTag = "letter rail" }
            .pointerInput(Unit) {
                fun touch(y: Float) {
                    val slot = size.height.toFloat() / current.size
                    val index = (y / slot).toInt().coerceIn(current.indices)
                    val letter = current[index]
                    if (letter.position != null) {
                        currentOnTouch(TouchedLetter(letter, (index + 0.5f) * slot))
                    }
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    try {
                        touch(down.position.y)
                        drag(down.id) {
                            it.consume()
                            touch(it.position.y)
                        }
                    } finally {
                        currentOnTouch(null)
                    }
                }
            }
            .drawBehind {
                val slot = size.height / letters.size
                // The rail can't grow, so its letters keep their size at every font size; on a
                // rail too short for them all (with the keyboard open), only some are drawn.
                val textSize = minOf(11.dp.toPx(), slot * 0.8f).coerceAtLeast(8.dp.toPx())
                val step = ceil(textSize / slot).toInt()
                for (index in letters.indices step step) {
                    val text = measurer.measure(
                        letters[index].letter,
                        style.copy(fontSize = textSize.toSp(), lineHeight = textSize.toSp())
                    )
                    drawText(
                        text,
                        color,
                        Offset(
                            (size.width - text.size.width) / 2,
                            (index + 0.5f) * slot - text.size.height / 2f
                        ),
                        alpha = if (letters[index].position == null) 0.35f else 1f
                    )
                }
            }
    )
}

/** The letter a finger is on, large, beside it: [touched], or the last one while it fades. */
@Composable
internal fun LetterBubble(touched: TouchedLetter?, shown: Boolean, modifier: Modifier = Modifier) {
    val extra = BeenAWhileTheme.extraColors
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    AnimatedVisibility(
        visible = shown,
        enter = fadeIn(effects),
        exit = fadeOut(effects),
        modifier = modifier.layout { measurable, constraints ->
            val bubble = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
            layout(bubble.width, constraints.maxHeight) {
                val top = RAIL_PADDING.roundToPx() + (touched?.y ?: 0f).toInt() - bubble.height / 2
                bubble.place(0, top.coerceIn(0, constraints.maxHeight - bubble.height))
            }
        }
    ) {
        Box(
            modifier = Modifier
                .padding(8.dp)
                .size(64.dp)
                .background(extra.sky, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                touched?.letter?.letter.orEmpty(),
                style = MaterialTheme.typography.headlineSmall.copy(
                    // Fits the bubble at every font size.
                    fontSize = with(LocalDensity.current) { 28.dp.toSp() }
                ),
                color = extra.onTile,
                modifier = Modifier.testTag("letter bubble")
            )
        }
    }
}
