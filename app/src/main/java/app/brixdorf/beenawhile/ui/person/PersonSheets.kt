// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.person

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.data.ReachOutMethod
import app.brixdorf.beenawhile.ui.components.AppSheet
import app.brixdorf.beenawhile.ui.components.Avatar
import app.brixdorf.beenawhile.ui.components.ListCard
import app.brixdorf.beenawhile.ui.components.NumberSheet
import app.brixdorf.beenawhile.ui.components.PenLinkButton
import app.brixdorf.beenawhile.ui.components.SoftButton
import app.brixdorf.beenawhile.ui.components.foldIn
import app.brixdorf.beenawhile.ui.components.foldOut
import app.brixdorf.beenawhile.ui.people.RemoveSheet
import app.brixdorf.beenawhile.ui.people.keepHyphensTogether
import app.brixdorf.beenawhile.ui.settings.IconTile
import app.brixdorf.beenawhile.ui.settings.RowDivider
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import kotlinx.coroutines.launch

/**
 * The [sheet] over someone's page. Each slides away before what it leads to opens; after a
 * number is chosen, Edit comes back, showing it.
 */
@Composable
fun PersonSheets(
    sheet: PersonSheet?,
    state: PersonState,
    onChangeNumber: (ReachOutMethod) -> Unit,
    onNumber: (ReachOutMethod, String) -> Unit,
    onNumberSet: () -> Unit,
    onOneNumber: () -> Unit,
    onRelink: () -> Unit,
    onAskRemove: () -> Unit,
    onRemove: () -> Unit,
    onClose: () -> Unit
) {
    val name = state.person.shortName
    when (sheet) {
        PersonSheet.Edit ->
            EditSheet(state, onChangeNumber, onOneNumber, onRelink, onAskRemove, onClose)

        is PersonSheet.Number -> {
            val calls = sheet.method == ReachOutMethod.CALL
            NumberSheet(
                title = stringResource(
                    if (calls) R.string.person_calls_title else R.string.person_whatsapp_title,
                    name
                ),
                numbers = sheet.numbers,
                preselected = sheet.preselected,
                note = stringResource(R.string.person_numbers_note, name),
                use = stringResource(
                    if (calls) R.string.person_use_for_calls else R.string.person_use_for_whatsapp
                ),
                onUse = { onNumber(sheet.method, it) },
                onHidden = onNumberSet,
                onDismiss = onClose
            )
        }

        PersonSheet.Remove -> {
            // Keeps the person, who leaves the list while the sheet slides away.
            val person = remember { state.person }
            RemoveSheet(person, onClose = onClose, onRemove = onRemove)
        }

        null -> Unit
    }
}

/** Spec screen 33, and 34 when WhatsApp has its own number. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditSheet(
    state: PersonState,
    onChangeNumber: (ReachOutMethod) -> Unit,
    onOneNumber: () -> Unit,
    onRelink: () -> Unit,
    onAskRemove: () -> Unit,
    onClose: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val extra = BeenAWhileTheme.extraColors
    val person = state.person
    val twoNumbers = state.whatsAppNumber != null

    fun hideThen(next: () -> Unit) {
        scope.launch {
            sheetState.hide()
            next()
        }
    }

    fun change(method: ReachOutMethod): (() -> Unit)? =
        { hideThen { onChangeNumber(method) } }.takeIf { state.canChangeNumbers }

    AppSheet(sheetState, onDismiss = onClose) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(person.initial, person.colorIndex)
            Text(
                stringResource(R.string.person_edit_title, person.shortName),
                style = MaterialTheme.typography.headlineSmall
            )
        }
        ListCard {
            Column {
                EditRow(
                    R.drawable.ic_phone,
                    extra.sky,
                    stringResource(
                        if (twoNumbers) R.string.person_calls else R.string.person_number
                    ),
                    state.phoneLabel?.let {
                        stringResource(R.string.person_number_and_type, state.phoneNumber, it)
                    } ?: state.phoneNumber,
                    stringResource(R.string.backup_change),
                    change(ReachOutMethod.CALL)
                )
                AnimatedVisibility(twoNumbers, enter = foldIn(), exit = foldOut()) {
                    // Keeps the number while the row folds away.
                    var number by remember { mutableStateOf("") }
                    state.whatsAppNumber?.let { number = it }
                    Column {
                        RowDivider()
                        EditRow(
                            R.drawable.ic_brand_whatsapp,
                            extra.peach,
                            stringResource(R.string.today_whatsapp),
                            number,
                            stringResource(R.string.backup_change),
                            change(ReachOutMethod.WHATSAPP)
                        )
                    }
                }
                RowDivider()
                EditRow(
                    R.drawable.ic_link,
                    extra.mint,
                    stringResource(R.string.person_contact),
                    person.displayName,
                    stringResource(R.string.restored_relink).keepHyphensTogether(),
                    onClick = { hideThen(onRelink) }
                )
            }
        }
        val link = Modifier.align(Alignment.CenterHorizontally)
        if (twoNumbers) {
            PenLinkButton(stringResource(R.string.person_one_number), onOneNumber, link)
        } else if (state.canChangeNumbers) {
            PenLinkButton(
                stringResource(R.string.person_two_numbers),
                onClick = { hideThen { onChangeNumber(ReachOutMethod.WHATSAPP) } },
                modifier = link
            )
        }
        SoftButton(
            stringResource(R.string.person_remove),
            onClick = { hideThen(onAskRemove) },
            modifier = Modifier.fillMaxWidth(),
            icon = R.drawable.ic_trash
        )
    }
}

/** A row that is a button, with what it does, [action], at its end; or plain without [onClick]. */
@Composable
private fun EditRow(
    @DrawableRes icon: Int,
    color: Color,
    name: String,
    value: String,
    action: String,
    onClick: (() -> Unit)?
) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick == null) {
                    Modifier
                } else {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                }
            )
            .heightIn(min = 64.dp)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(icon, color)
        Column(Modifier.weight(1f)) {
            Text(name, style = type.titleMedium)
            Text(value, style = type.bodySmall, color = colors.onSurfaceVariant)
        }
        if (onClick != null) {
            Text(
                action,
                style = type.bodySmall,
                fontWeight = FontWeight.Bold,
                color = colors.secondary
            )
        }
    }
}
