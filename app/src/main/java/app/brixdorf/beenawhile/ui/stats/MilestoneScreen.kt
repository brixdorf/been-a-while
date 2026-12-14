// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.stats

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.ui.components.InkButton
import app.brixdorf.beenawhile.ui.components.PenStroke
import app.brixdorf.beenawhile.ui.components.SoftButton
import app.brixdorf.beenawhile.ui.components.drawGlow
import app.brixdorf.beenawhile.ui.components.drawPenStroke
import app.brixdorf.beenawhile.ui.components.rememberDrawIn
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme

/** [MilestoneScreen] over what is behind it while [milestone] isn't null, fading in and out. */
@Composable
fun MilestoneOverlay(milestone: Int?, onKeepGoing: () -> Unit, onShare: () -> Unit) {
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    AnimatedVisibility(milestone != null, enter = fadeIn(effects), exit = fadeOut(effects)) {
        // Keeps the number while it fades out.
        var shown by remember { mutableIntStateOf(0) }
        milestone?.let { shown = it }
        MilestoneScreen(shown, onKeepGoing, onShare)
    }
}

/**
 * Spec screen 41: [milestone] reach-outs, over the whole screen. Keep going and Back both
 * close it; Share leaves it open.
 */
@Composable
fun MilestoneScreen(
    milestone: Int,
    onKeepGoing: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onKeepGoing)
    val extra = BeenAWhileTheme.extraColors
    Column(
        modifier = modifier
            .fillMaxSize()
            .milestoneBackground()
            .safeDrawingPadding()
            .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Centred in the room above the button, and scrolls if too tall.
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.fillMaxWidth()) {
                    Image(
                        painterResource(R.drawable.illustration_milestone),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(294.dp)
                    )
                    Box(
                        modifier = Modifier
                            .padding(9.dp)
                            .size(87.dp)
                            .border(9.dp, extra.badgeHalo, CircleShape)
                            .padding(9.dp)
                            .background(extra.badge, CircleShape)
                            .clearAndSetSemantics {},
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "$milestone",
                            style = MaterialTheme.typography.headlineMedium,
                            color = extra.onTile
                        )
                    }
                }
                Title(
                    whole = pluralStringResource(R.plurals.milestone_title, milestone, milestone),
                    underlined = stringResource(R.string.milestone_title_underlined),
                    modifier = Modifier.padding(top = 13.dp)
                )
                Text(
                    pluralStringResource(R.plurals.milestone_body, milestone, milestone),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 18.dp)
                )
            }
        }
        InkButton(
            stringResource(R.string.milestone_keep_going),
            onClick = onKeepGoing,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        )
        SoftButton(
            stringResource(R.string.milestone_share),
            onClick = onShare,
            icon = R.drawable.ic_share,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
    }
}

/** The spec's wavy pen line under "reached out". */
private val Underline = PenStroke("M2 6 C 30 2, 60 9, 98 4", 100f, 10f)

/** [whole], with a pen line drawing itself under the [underlined] words in it. */
@Composable
private fun Title(whole: String, underlined: String, modifier: Modifier = Modifier) {
    val pen = MaterialTheme.colorScheme.tertiary
    val progress = rememberDrawIn()
    var box by remember { mutableStateOf<Rect?>(null) }
    // No-break spaces keep the underlined words on one line.
    val kept = underlined.replace(' ', '\u00A0')
    val start = whole.indexOf(underlined)
    val text = if (start < 0) whole else whole.replaceRange(start, start + underlined.length, kept)
    Text(
        text,
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center,
        modifier = modifier
            .semantics { heading() }
            .drawBehind {
                box?.let { words ->
                    val height = 13.dp.toPx()
                    val area = Rect(
                        words.left,
                        words.bottom - height / 2,
                        words.right,
                        words.bottom + height / 2
                    )
                    drawPenStroke(Underline, area, pen, progress.value)
                }
            }
            // Room for the line under the last line of text.
            .padding(bottom = 6.dp),
        onTextLayout = { layout ->
            box =
                if (start <
                    0
                ) {
                    null
                } else {
                    layout.getPathForRange(start, start + kept.length).getBounds()
                }
        }
    )
}

/** The spec's --g-mile: butter with a peach glow top left and a sky glow bottom right. */
@Composable
private fun Modifier.milestoneBackground(): Modifier {
    val (base, peach, sky, butter) = BeenAWhileTheme.extraColors.milestone
    return background(base).drawBehind {
        drawGlow(peach, Offset(size.width * 0.25f, size.height * 0.15f), 0.8f, 0.5f, 0.7f)
        drawGlow(sky, Offset(size.width * 0.85f, size.height * 0.85f), 0.8f, 0.6f, 0.7f)
        drawGlow(butter, Offset(size.width * 0.6f, size.height * 0.45f), 0.9f, 0.7f, 0.75f)
    }
}
