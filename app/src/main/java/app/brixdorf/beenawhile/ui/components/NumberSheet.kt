// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.brixdorf.beenawhile.data.contacts.ContactNumber
import kotlinx.coroutines.launch

/**
 * Spec screens 8 and 35: one of a contact's [numbers] to choose, starting with [preselected], if
 * any. [onUse] runs as the sheet starts to slide away, [onHidden] once it has.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NumberSheet(
    title: String,
    numbers: List<ContactNumber>,
    preselected: String?,
    note: String,
    use: String,
    onUse: (String) -> Unit,
    onHidden: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    var selected by remember(numbers) { mutableStateOf(preselected) }

    AppSheet(sheetState, onDismiss) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        ListCard {
            Column(Modifier.selectableGroup()) {
                numbers.forEachIndexed { index, number ->
                    if (index > 0) HorizontalDivider(color = colors.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = number.number == selected,
                                role = Role.RadioButton,
                                onClick = { selected = number.number }
                            )
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(number.number, style = MaterialTheme.typography.titleMedium)
                            Text(
                                number.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Radio(number.number == selected)
                    }
                }
            }
        }
        Text(
            note,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
        InkButton(
            use,
            onClick = {
                selected?.let(onUse)
                scope.launch { sheetState.hide() }.invokeOnCompletion { onHidden() }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = selected != null
        )
    }
}

/** The spec's round choice: an outline, or ink with a paper ring inside. */
@Composable
private fun Radio(selected: Boolean) {
    val colors = MaterialTheme.colorScheme
    val ring by animateColorAsState(
        if (selected) colors.onSurface else colors.onSurfaceVariant,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "radio"
    )
    val dot by animateFloatAsState(
        if (selected) 1f else 0f,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "radio dot"
    )
    Box(
        modifier = Modifier.size(28.dp).border(2.5.dp, ring, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(14.dp)
                .alpha(dot)
                .background(colors.onSurface, CircleShape)
        )
    }
}
