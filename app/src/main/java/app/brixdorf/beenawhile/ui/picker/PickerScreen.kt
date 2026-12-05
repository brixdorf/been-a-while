// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.picker

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.data.contacts.Contact
import app.brixdorf.beenawhile.data.contacts.ContactNumber
import app.brixdorf.beenawhile.ui.components.Avatar
import app.brixdorf.beenawhile.ui.components.BackButton
import app.brixdorf.beenawhile.ui.components.CountText
import app.brixdorf.beenawhile.ui.components.InkButton
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import app.brixdorf.beenawhile.ui.theme.PenNote
import kotlinx.coroutines.launch

/** Spec screens 7 and 8. [items] is null while contacts load. */
@Composable
fun PickerScreen(
    items: List<PickerItem>?,
    query: String,
    picked: Map<String, String>,
    numberChoice: NumberChoice?,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onToggle: (Contact) -> Unit,
    onChooseNumber: (String) -> Unit,
    onDismissNumberChoice: () -> Unit,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        BackButton(onClick = onBack)
        Text(stringResource(R.string.picker_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(R.string.picker_hint),
            style = PenNote.copy(fontSize = 20.sp, lineHeight = 24.sp),
            color = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.rotate(-1.5f)
        )
        SearchField(query, onQueryChange)
        ContactList(items, query, picked, onToggle, Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            CountText(
                pluralStringResource(R.plurals.picker_selected, picked.size, picked.size),
                picked.size,
                Modifier.weight(1f)
            )
            InkButton(
                stringResource(R.string.continue_button),
                onClick = onContinue,
                enabled = picked.isNotEmpty()
            )
        }
    }

    // Choosing a number ticks the contact at once, so the sheet keeps its contact while it
    // slides away.
    var closing by remember { mutableStateOf<NumberChoice?>(null) }
    (numberChoice ?: closing)?.let { choice ->
        NumberSheet(
            choice = choice,
            onUse = { number ->
                closing = choice
                onChooseNumber(number)
            },
            onHidden = { closing = null },
            onDismiss = onDismissNumberChoice
        )
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
    val style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = style.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.tertiary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { field ->
            Row(
                modifier = Modifier
                    .background(BeenAWhileTheme.extraColors.card, RoundedCornerShape(20.dp))
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(20.dp))
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 15.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            stringResource(R.string.picker_search),
                            style = style,
                            color = colors.onSurfaceVariant
                        )
                    }
                    field()
                }
            }
        }
    )
}

@Composable
private fun ContactList(
    items: List<PickerItem>?,
    query: String,
    picked: Map<String, String>,
    onToggle: (Contact) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = BeenAWhileTheme.extraColors.card,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        when {
            items == null -> Unit

            items.isEmpty() -> Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) {
                val message = when {
                    query.isBlank() -> R.string.picker_no_contacts
                    else -> R.string.picker_no_match
                }
                Text(
                    stringResource(message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondary,
                    textAlign = TextAlign.Center
                )
            }

            else -> LazyColumn {
                itemsIndexed(
                    items,
                    key = { _, item -> item.key },
                    contentType = { _, item -> item is PickerItem.Heading }
                ) { index, item ->
                    when (item) {
                        is PickerItem.Heading -> Heading(item.title)

                        is PickerItem.Row -> {
                            // A hairline between contacts, not under a heading (as in the spec).
                            if (index > 0 && items[index - 1] is PickerItem.Row) {
                                HorizontalDivider(color = colors.outlineVariant)
                            }
                            ContactRow(item, item.contact.lookupKey in picked, onToggle)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Heading(title: String) {
    Text(
        title,
        modifier = Modifier
            .semantics { heading() }
            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 2.dp),
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.1.em),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun ContactRow(row: PickerItem.Row, checked: Boolean, onToggle: (Contact) -> Unit) {
    val contact = row.contact
    val hasNumber = contact.numbers.isNotEmpty()
    val detail = when (contact.numbers.size) {
        0 -> stringResource(R.string.picker_no_number)

        1 -> null

        else -> pluralStringResource(
            R.plurals.picker_numbers,
            contact.numbers.size,
            contact.numbers.size
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                enabled = hasNumber,
                role = Role.Checkbox,
                onValueChange = { onToggle(contact) }
            )
            .alpha(if (hasNumber) 1f else 0.45f)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(row.initial, row.colorIndex, size = 46.dp, letterSize = 17.sp)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                contact.name ?: contact.numbers.firstOrNull()?.number.orEmpty(),
                style = MaterialTheme.typography.titleMedium
            )
            if (detail != null) {
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (hasNumber) {
            Spacer(Modifier.width(12.dp))
            Tick(checked)
        }
    }
}

/** The spec's square tick box: an outline, or ink with a white tick. */
@Composable
private fun Tick(checked: Boolean) {
    val colors = MaterialTheme.colorScheme
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val fill by animateColorAsState(
        if (checked) colors.onSurface else colors.onSurface.copy(alpha = 0f),
        effects,
        label = "tick fill"
    )
    val border by animateColorAsState(
        if (checked) colors.onSurface else colors.onSurfaceVariant,
        effects,
        label = "tick border"
    )
    val tickShown by animateFloatAsState(
        if (checked) 1f else 0f,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "tick"
    )
    Box(
        modifier = Modifier
            .size(28.dp)
            .background(fill, RoundedCornerShape(9.dp))
            .border(2.5.dp, border, RoundedCornerShape(9.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(R.drawable.ic_check),
            contentDescription = null,
            tint = colors.surface,
            modifier = Modifier.size(18.dp).alpha(tickShown)
        )
    }
}

/** Spec screen 8: which of the contact's numbers to use. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NumberSheet(
    choice: NumberChoice,
    onUse: (String) -> Unit,
    onHidden: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    var selected by remember(choice) { mutableStateOf(choice.preselected) }
    val contact = choice.contact
    val shortName = contact.name?.trim()?.substringBefore(' ')?.takeIf { it.isNotEmpty() }
        ?: contact.numbers.first().number

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceContainerHigh,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.outlineVariant) }
    ) {
        Column(
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                stringResource(R.string.number_title, shortName),
                style = MaterialTheme.typography.headlineSmall
            )
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = BeenAWhileTheme.extraColors.card,
                border = BorderStroke(1.dp, colors.outlineVariant)
            ) {
                Column(Modifier.selectableGroup()) {
                    contact.numbers.forEachIndexed { index, number ->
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
                stringResource(R.string.number_body),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            InkButton(
                stringResource(R.string.number_use),
                onClick = {
                    onUse(selected)
                    scope.launch { sheetState.hide() }.invokeOnCompletion { onHidden() }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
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

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PickerPreview() {
    val contacts = listOf(
        Contact(
            "1",
            "Arjun Kapoor",
            "A",
            listOf(
                ContactNumber("+91 98765 43210", "Mobile"),
                ContactNumber("+91 80 4123 9876", "Work")
            )
        ),
        Contact("2", "Meera Khanna", "M", emptyList()),
        Contact(
            "3",
            "Mom",
            "M",
            listOf(ContactNumber("+44 7700 900001", "Mobile"))
        )
    )
    BeenAWhileTheme {
        Surface {
            PickerScreen(
                items = pickerItems(pickerEntries(contacts), ""),
                query = "",
                picked = mapOf("3" to "+44 7700 900001"),
                numberChoice = null,
                onBack = {},
                onQueryChange = {},
                onToggle = {},
                onChooseNumber = {},
                onDismissNumberChoice = {},
                onContinue = {}
            )
        }
    }
}

@Composable
fun PickerRoute(
    inSetup: Boolean,
    onBack: () -> Unit,
    onDone: () -> Unit,
    viewModel: PickerViewModel = viewModel(factory = PickerViewModel.factory(inSetup))
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val picked by viewModel.picked.collectAsStateWithLifecycle()
    val numberChoice by viewModel.numberChoice.collectAsStateWithLifecycle()
    val saved by viewModel.saved.collectAsStateWithLifecycle()
    LaunchedEffect(saved) { if (saved) onDone() }

    PickerScreen(
        items = items,
        query = query,
        picked = picked,
        numberChoice = numberChoice,
        onBack = onBack,
        onQueryChange = viewModel::onQueryChange,
        onToggle = viewModel::toggle,
        onChooseNumber = viewModel::chooseNumber,
        onDismissNumberChoice = viewModel::dismissNumberChoice,
        onContinue = viewModel::save
    )
}
