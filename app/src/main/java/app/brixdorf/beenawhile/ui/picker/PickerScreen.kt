// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.picker

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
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
import app.brixdorf.beenawhile.ui.components.CountText
import app.brixdorf.beenawhile.ui.components.InkButton
import app.brixdorf.beenawhile.ui.components.ListCard
import app.brixdorf.beenawhile.ui.components.NumberSheet
import app.brixdorf.beenawhile.ui.components.PenNoteText
import app.brixdorf.beenawhile.ui.components.SetupTop
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme

/**
 * Spec screens 7 and 8. [inSetup]: in first-time setup, rather than from Your people. [items] is
 * null while contacts load.
 */
@Composable
fun PickerScreen(
    inSetup: Boolean,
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
        SetupTop(step = if (inSetup) 1 else null, onBack)
        Text(stringResource(R.string.picker_title), style = MaterialTheme.typography.headlineSmall)
        PenNoteText(stringResource(R.string.picker_hint))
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
        val contact = choice.contact
        val shortName = contact.name?.trim()?.substringBefore(' ')?.takeIf { it.isNotEmpty() }
            ?: contact.numbers.first().number
        NumberSheet(
            title = stringResource(R.string.number_title, shortName),
            numbers = contact.numbers,
            preselected = choice.preselected,
            note = stringResource(R.string.number_body),
            use = stringResource(R.string.number_use),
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
    ListCard(modifier) {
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

            else -> {
                val searching = query.isNotBlank()
                val letters = remember(items, searching) {
                    if (searching) emptyList() else railLetters(items)
                }
                LettersAndRail(items, letters, picked, onToggle)
            }
        }
    }
}

/** The contacts under headings that stay at the top, with the rail of [letters], if any. */
@Composable
private fun LettersAndRail(
    items: List<PickerItem>,
    letters: List<RailLetter>,
    picked: Map<String, String>,
    onToggle: (Contact) -> Unit
) {
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    // The last letter touched is kept, so the bubble still shows it while fading.
    var touched by remember { mutableStateOf<TouchedLetter?>(null) }
    var touching by remember { mutableStateOf(false) }
    Box {
        Row {
            LazyColumn(Modifier.weight(1f), listState) { contacts(items, picked, onToggle) }
            AnimatedContent(
                letters,
                transitionSpec = { fadeIn(effects) togetherWith fadeOut(effects) },
                contentKey = { it.isEmpty() },
                label = "letter rail"
            ) {
                if (it.isEmpty()) {
                    Spacer(Modifier.fillMaxHeight())
                } else {
                    LetterRail(
                        it,
                        onTouch = { touch ->
                            if (touch != null) {
                                if (!touching || touch.letter != touched?.letter) {
                                    haptics.performHapticFeedback(
                                        HapticFeedbackType.SegmentFrequentTick
                                    )
                                    listState.requestScrollToItem(touch.letter.position!!)
                                }
                                touched = touch
                            }
                            touching = touch != null
                        }
                    )
                }
            }
        }
        LetterBubble(touched, touching, Modifier.align(Alignment.TopEnd).padding(end = 28.dp))
    }
}

private fun LazyListScope.contacts(
    items: List<PickerItem>,
    picked: Map<String, String>,
    onToggle: (Contact) -> Unit
) {
    val headings = items.indices.filter { items[it] is PickerItem.Heading }
    headings.forEachIndexed { i, at ->
        val heading = items[at] as PickerItem.Heading
        stickyHeader(key = heading.key, contentType = "heading") { Heading(heading.title) }
        val rows = items.subList(at + 1, headings.getOrElse(i + 1) { items.size })
            .filterIsInstance<PickerItem.Row>()
        itemsIndexed(rows, key = { _, row -> row.key }, contentType = { _, _ -> "row" }) { j, row ->
            // A hairline between contacts, not under a heading (as in the spec).
            if (j > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ContactRow(row, row.contact.lookupKey in picked, onToggle)
        }
    }
}

@Composable
private fun Heading(title: String) {
    Text(
        title,
        modifier = Modifier
            .fillMaxWidth()
            // Rows pass behind it while it stays at the top.
            .background(BeenAWhileTheme.extraColors.card)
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
        Spacer(Modifier.width(12.dp))
        Tick(checked)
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
                inSetup = true,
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
    ticked: Map<String, String>,
    onBack: () -> Unit,
    onDone: () -> Unit,
    viewModel: PickerViewModel = viewModel(factory = PickerViewModel.factory(ticked))
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val picked by viewModel.picked.collectAsStateWithLifecycle()
    val numberChoice by viewModel.numberChoice.collectAsStateWithLifecycle()
    val saved by viewModel.saved.collectAsStateWithLifecycle()
    LaunchedEffect(saved) {
        if (saved) {
            // Handled once: coming back here from the next setup step mustn't move on again.
            viewModel.onSavedHandled()
            onDone()
        }
    }

    PickerScreen(
        inSetup = inSetup,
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
