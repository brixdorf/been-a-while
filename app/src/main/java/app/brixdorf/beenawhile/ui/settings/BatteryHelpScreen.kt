// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.ui.components.InkButton
import app.brixdorf.beenawhile.ui.components.PenLinkButton
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import app.brixdorf.beenawhile.ui.theme.PenNote

/**
 * Whether setup ends with the battery help: on every phone but Google's own, as most brands
 * stop apps in the background.
 */
fun needsBatteryHelp(manufacturer: String = Build.MANUFACTURER): Boolean =
    !manufacturer.equals("Google", ignoreCase = true)

/**
 * The app's own battery page. Android doesn't document it, but most phones have it; null on
 * those that don't.
 */
private fun Context.batteryPage(): Intent? = Intent(
    "android.settings.VIEW_ADVANCED_POWER_USAGE_DETAIL",
    Uri.fromParts("package", packageName, null)
).takeIf { it.resolveActivity(packageManager) != null }

/**
 * Spec screen 19. [inSetup]: shown once, as setup ends. Once the phone lets the app run
 * unrestricted, coming back goes on to [onDone].
 */
@Composable
fun BatteryHelpRoute(inSetup: Boolean, onDone: () -> Unit) {
    val context = LocalContext.current
    val batteryPage = remember(context) { context.batteryPage() }
    // Checked on every return, as Samsung's page may open beside the app and answer at once.
    var opened by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        val power = context.getSystemService(PowerManager::class.java)
        if (opened && power.isIgnoringBatteryOptimizations(context.packageName)) onDone()
        onPauseOrDispose {}
    }
    BatteryHelpScreen(
        direct = batteryPage != null,
        inSetup = inSetup,
        onBack = onDone,
        onOpen = {
            opened = true
            context.startActivity(
                batteryPage ?: Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
            )
        }
    )
}

/** [direct]: the button opens the battery page itself, not the page before it. */
@Composable
fun BatteryHelpScreen(direct: Boolean, inSetup: Boolean, onBack: () -> Unit, onOpen: () -> Unit) {
    SettingsFrame(
        title = null,
        onBack = onBack,
        bottom = {
            InkButton(
                stringResource(R.string.battery_open),
                onClick = onOpen,
                icon = R.drawable.ic_battery_2,
                modifier = Modifier.fillMaxWidth()
            )
            if (inSetup) {
                PenLinkButton(stringResource(R.string.battery_later), onClick = onBack)
            }
        }
    ) {
        Text(
            stringResource(R.string.battery_title),
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            stringResource(R.string.battery_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary
        )
        PhoneSettings()
        Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
            listOfNotNull(
                R.string.battery_step_open,
                R.string.battery_step_battery.takeIf { !direct },
                R.string.battery_step_choose,
                R.string.battery_step_back
            ).forEachIndexed { index, text -> Step(index + 1, stringResource(text)) }
        }
    }
}

/** A drawing of the two options on Android's page, with the one to choose pointed out. */
@Composable
private fun PhoneSettings() {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = BeenAWhileTheme.extraColors.card,
        border = BorderStroke(1.dp, colors.outlineVariant),
        // The steps below say the same in words.
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {}
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 15.dp)) {
            GroupLabel(stringResource(R.string.battery_mock_label))
            Row(
                Modifier.heightIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Option(R.string.battery_unrestricted, true, Modifier.weight(1f))
                Text(
                    stringResource(R.string.battery_this_one),
                    style = PenNote.copy(fontSize = 22.sp),
                    color = colors.tertiary,
                    modifier = Modifier.rotate(-4f)
                )
            }
            Option(R.string.battery_optimized, false, Modifier.heightIn(min = 44.dp))
        }
    }
}

@Composable
private fun Option(name: Int, on: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        RadioButton(
            on,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = colors.onSurface,
                unselectedColor = colors.onSurfaceVariant
            )
        )
        Text(
            stringResource(name),
            style = MaterialTheme.typography.titleMedium,
            color = if (on) colors.onSurface else colors.secondary
        )
    }
}

@Composable
private fun Step(number: Int, html: String) {
    val extra = BeenAWhileTheme.extraColors
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Box(
            modifier = Modifier.size(31.dp).background(extra.butter, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "$number",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = extra.onTile
            )
        }
        Text(
            AnnotatedString.fromHtml(html),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
