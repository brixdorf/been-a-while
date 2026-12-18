// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.ui.components.BackButton
import app.brixdorf.beenawhile.ui.components.ListCard
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme

/**
 * The frame of Settings and every screen it opens: back and [title] at the top, then content
 * that scrolls, with [bottom] kept in view below it. [fill]: content shorter than the screen can
 * share out the space left with weights.
 */
@Composable
fun SettingsFrame(
    title: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    bottom: (@Composable ColumnScope.() -> Unit)? = null,
    fill: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(start = 24.dp, end = 24.dp, top = 16.dp)
    ) {
        Row(
            modifier = Modifier.padding(bottom = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BackButton(onClick = onBack)
            if (title != null) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() }
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .then(if (fill) Modifier.height(IntrinsicSize.Min) else Modifier)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp),
            content = content
        )
        if (bottom != null) {
            Column(
                modifier = Modifier.padding(top = 12.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = bottom
            )
        }
    }
}

/** A small uppercase label (the spec's "lab"). */
@Composable
fun GroupLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(LocalConfiguration.current.locales[0]),
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.08.em),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

/** Rows on one card, under their [label]. */
@Composable
fun SettingsGroup(label: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GroupLabel(label, Modifier.padding(start = 8.dp).semantics { heading() })
        ListCard { Column(content = content) }
    }
}

/** The line between two rows of a card. */
@Composable
fun RowDivider() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

/** An icon on a small pastel square (the spec's "sico"). */
@Composable
fun IconTile(@DrawableRes icon: Int, color: Color) {
    Box(
        modifier = Modifier.size(41.dp).background(color, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = BeenAWhileTheme.extraColors.onTile,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * A row: its icon, its [name] with [value] beside it (under it at large font sizes, where both
 * don't fit on a line) or [detail] under it, and [end].
 */
@Composable
fun SettingsRow(
    @DrawableRes icon: Int,
    color: Color,
    name: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    detail: String? = null,
    end: @Composable RowScope.() -> Unit
) {
    val valueUnder = LocalDensity.current.fontScale >= 1.5f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        IconTile(icon, color)
        if (detail != null) {
            Column(Modifier.weight(1f)) {
                RowName(name)
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (valueUnder) {
            Column(Modifier.weight(1f)) {
                RowName(name)
                if (value != null) RowValue(value)
            }
        } else {
            RowName(name)
            if (value == null) Spacer(Modifier.weight(1f)) else RowValue(value, Modifier.weight(1f))
        }
        end()
    }
}

@Composable
private fun RowName(name: String) {
    Text(name, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun RowValue(value: String, modifier: Modifier = Modifier) {
    Text(
        value,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.secondary,
        textAlign = TextAlign.End,
        modifier = modifier
    )
}

/** A row that opens something, with what is set now, if anything. */
@Composable
fun LinkRow(
    @DrawableRes icon: Int,
    color: Color,
    name: String,
    onClick: () -> Unit,
    value: String? = null
) {
    SettingsRow(
        icon,
        color,
        name,
        Modifier.clickable(role = Role.Button, onClick = onClick),
        value
    ) {
        Chevron()
    }
}

@Composable
fun Chevron() {
    Icon(
        painterResource(R.drawable.ic_chevron_right),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp)
    )
}

/** A row that is a switch, with [detail] under its name. [onLongClick]: for testing, on the debug app. */
@Composable
fun SwitchRow(
    @DrawableRes icon: Int,
    color: Color,
    name: String,
    on: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    detail: String? = null
) {
    SettingsRow(
        icon,
        color,
        name,
        Modifier
            .combinedClickable(role = Role.Switch, onLongClick = onLongClick, onClick = onClick)
            .semantics { toggleableState = ToggleableState(on) },
        detail = detail
    ) {
        RowSwitch(on)
    }
}

/** The spec's switch, drawn by Material's. The row around it takes the taps. */
@Composable
fun RowSwitch(on: Boolean) {
    val colors = MaterialTheme.colorScheme
    Switch(
        checked = on,
        onCheckedChange = null,
        colors = SwitchDefaults.colors(
            checkedTrackColor = colors.primary,
            checkedThumbColor = colors.onPrimary,
            uncheckedTrackColor = BeenAWhileTheme.extraColors.track,
            uncheckedThumbColor = colors.onSurfaceVariant,
            uncheckedBorderColor = colors.outlineVariant
        )
    )
}

/** A dialog on paper (raised in dark mode), as in the spec. */
@Composable
fun AppDialog(
    onDismiss: () -> Unit,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.padding(20.dp).fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(15.dp),
                horizontalAlignment = horizontalAlignment,
                content = content
            )
        }
    }
}
