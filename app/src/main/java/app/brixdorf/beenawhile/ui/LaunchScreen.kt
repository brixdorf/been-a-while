// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.ui.components.AppIcon
import app.brixdorf.beenawhile.ui.theme.PenNote
import kotlinx.coroutines.delay

/**
 * Spec screen 1, after Android's own launch screen: the same icon in the same place (the middle
 * of the whole screen, as drawn by ic_splash.xml), with the app's name fading in beneath it for
 * half a second before [onDone].
 */
@Composable
fun LaunchScreen(onDone: () -> Unit) {
    val name = remember { Animatable(0f) }
    val fade = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val currentOnDone by rememberUpdatedState(onDone)
    LaunchedEffect(Unit) {
        name.animateTo(1f, fade)
        delay(500)
        currentOnDone()
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(1f))
        AppIcon(size = 160.dp, corner = 80.dp)
        Box(Modifier.weight(1f)) {
            // Part of the picture, so it keeps its size at every font size, as the icon does.
            val size = with(LocalDensity.current) { 41.dp.toSp() }
            Text(
                stringResource(R.string.app_name),
                style = PenNote.copy(fontSize = size, lineHeight = size * 1.2f),
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier
                    .padding(top = 14.dp)
                    .graphicsLayer { alpha = name.value }
                    .rotate(-2f)
                    // Caveat's letters reach past the text's edges.
                    .padding(horizontal = 8.dp)
            )
        }
    }
}
