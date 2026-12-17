// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.settings

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.ui.components.ArrowLeft
import app.brixdorf.beenawhile.ui.components.InkButton
import app.brixdorf.beenawhile.ui.components.PenWriting
import app.brixdorf.beenawhile.ui.components.drawPenStroke
import app.brixdorf.beenawhile.ui.components.rememberDrawIn
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import app.brixdorf.beenawhile.ui.theme.PenNote

/**
 * Whether Today may point to the battery help: on every phone but Google's own, as most brands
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
 * Whether the app's battery use is "Unrestricted". Android's battery page shows that for an app
 * on the power allowlist that may also run in the background, so both are asked.
 */
private fun Context.batteryUnrestricted(): Boolean =
    getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName) &&
        !getSystemService(ActivityManager::class.java).isBackgroundRestricted

/** Sent by Android when an app joins or leaves the power allowlist. */
private const val ALLOWLIST_CHANGED = "android.os.action.POWER_SAVE_WHITELIST_CHANGED"

/**
 * [batteryUnrestricted], kept up to date. Asking on each return isn't enough: Android 13 saves
 * the choice only as its page closes, which can be just after the app is back.
 */
@Composable
fun rememberBatteryUnrestricted(): Boolean {
    val context = LocalContext.current
    var unrestricted by remember { mutableStateOf(context.batteryUnrestricted()) }
    LifecycleStartEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                unrestricted = context.batteryUnrestricted()
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(ALLOWLIST_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        unrestricted = context.batteryUnrestricted()
        onStopOrDispose { context.unregisterReceiver(receiver) }
    }
    return unrestricted
}

/** Spec screen 19, opened from Today's banner or Settings. */
@Composable
fun BatteryHelpRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val batteryPage = remember(context) { context.batteryPage() }
    BatteryHelpScreen(
        unrestricted = rememberBatteryUnrestricted(),
        direct = batteryPage != null,
        onBack = onBack,
        onOpen = {
            context.startActivity(
                batteryPage ?: Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
            )
        }
    )
}

/**
 * How to make battery use [unrestricted], or that it already is. [direct]: the button opens the
 * battery page itself, not the page before it.
 */
@Composable
fun BatteryHelpScreen(
    unrestricted: Boolean,
    direct: Boolean,
    onBack: () -> Unit,
    onOpen: () -> Unit
) {
    SettingsFrame(
        title = null,
        onBack = onBack,
        fill = true,
        bottom = {
            InkButton(
                stringResource(R.string.battery_open),
                onClick = onOpen,
                icon = R.drawable.ic_battery_2,
                modifier = Modifier.fillMaxWidth()
            )
        }
    ) {
        Text(
            stringResource(R.string.battery_title),
            style = MaterialTheme.typography.headlineSmall
        )
        val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        AnimatedContent(
            unrestricted,
            modifier = Modifier.weight(1f),
            transitionSpec = { fadeIn(effects) togetherWith fadeOut(effects) },
            label = "battery use"
        ) {
            if (it) AllSet() else HowTo(direct)
        }
    }
}

@Composable
private fun AllSet() {
    Column(
        // The frame leaves 15dp more below than above, so this puts it exactly in the middle.
        modifier = Modifier.fillMaxWidth().padding(top = 15.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(
                112.dp
            ).background(BeenAWhileTheme.extraColors.ok, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(64.dp)
            )
        }
        Text(
            stringResource(R.string.battery_all_set),
            // Lines of about the same length, so no word is left alone on the last one.
            style = MaterialTheme.typography.bodyLarge.copy(lineBreak = LineBreak.Heading),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun HowTo(direct: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Text(
            stringResource(R.string.battery_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary
        )
        PhoneSettings()
        listOfNotNull(
            R.string.battery_step_open,
            R.string.battery_step_battery.takeIf { !direct },
            R.string.battery_step_choose,
            R.string.battery_step_back
        ).forEachIndexed { index, text -> Step(index + 1, stringResource(text)) }
    }
}

/** A drawing of the options on Android's page, with the one to choose pointed out. */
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
                Option(R.string.battery_unrestricted, true)
                val arrow = rememberDrawIn()
                Canvas(Modifier.padding(start = 10.dp).size(width = 38.dp, height = 18.dp)) {
                    drawPenStroke(ArrowLeft, size.toRect(), colors.tertiary, arrow.value)
                }
                PenWriting(
                    stringResource(R.string.battery_this_one),
                    style = PenNote.copy(fontSize = 22.sp),
                    modifier = Modifier.rotate(-4f)
                )
            }
            Option(R.string.battery_optimized, false, Modifier.heightIn(min = 44.dp))
            Option(R.string.battery_restricted, false, Modifier.heightIn(min = 44.dp))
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
