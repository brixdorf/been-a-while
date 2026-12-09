// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.people

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.ui.components.AppSheet
import app.brixdorf.beenawhile.ui.components.Avatar
import app.brixdorf.beenawhile.ui.components.IconSquareButton
import app.brixdorf.beenawhile.ui.components.InkButton
import app.brixdorf.beenawhile.ui.components.ListCard
import app.brixdorf.beenawhile.ui.components.SoftButton
import app.brixdorf.beenawhile.ui.components.foldIn
import app.brixdorf.beenawhile.ui.components.foldOut
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import kotlinx.coroutines.launch

/** Screens 29 to 31 of the spec: the list, edit mode, and the remove sheet. */
@Composable
fun PeopleRoute(
    onAdd: () -> Unit,
    viewModel: PeopleViewModel = viewModel(factory = PeopleViewModel.Factory)
) {
    val people by viewModel.people.collectAsStateWithLifecycle()
    PeopleScreen(people = people, onRemove = viewModel::remove, onAdd = onAdd)
}

/** [people] is null while the list loads. */
@Composable
fun PeopleScreen(
    people: List<PersonRow>?,
    onRemove: (Long) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var pendingRemovalId by rememberSaveable { mutableStateOf<Long?>(null) }
    val inEditMode = editing && !people.isNullOrEmpty()
    val motion = MaterialTheme.motionScheme

    // Edit mode ends with the last person, so whoever is added next shows as a normal row.
    LaunchedEffect(people?.isEmpty()) {
        if (people?.isEmpty() == true) editing = false
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.people_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            if (!people.isNullOrEmpty()) {
                // Lower than Material's 58dp minimum, so the button fits its word and the
                // word's right edge stays put when Edit becomes Done.
                TextButton(
                    onClick = { editing = !inEditMode },
                    modifier = Modifier.widthIn(min = 48.dp)
                ) {
                    Text(
                        stringResource(
                            if (inEditMode) R.string.people_done else R.string.people_edit
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            AddButton(visible = people != null && !inEditMode, onAdd = onAdd)
        }
        AnimatedVisibility(
            visible = people != null && !inEditMode,
            enter = foldIn(),
            exit = foldOut()
        ) {
            RoomForMore(onAdd)
        }
        when {
            people == null -> Unit

            people.isEmpty() -> EmptyCircle(Modifier.weight(1f))

            else -> PeopleList(
                people = people,
                inEditMode = inEditMode,
                onRemoveClick = { pendingRemovalId = it },
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }

    // Removing starts while the sheet slides away, so it keeps the person it was opened for.
    val sheetPerson = remember(pendingRemovalId, people != null) {
        people?.find { it.id == pendingRemovalId }
    }
    sheetPerson?.let { person ->
        RemoveSheet(
            person = person,
            onClose = { pendingRemovalId = null },
            onRemove = { onRemove(person.id) }
        )
    }
}

/** The + by Edit. It keeps its space while hidden, so Edit and Done stay in the same place. */
@Composable
private fun AddButton(visible: Boolean, onAdd: () -> Unit) {
    val motion = MaterialTheme.motionScheme
    Box(Modifier.padding(start = 7.dp).size(48.dp)) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(motion.defaultEffectsSpec()),
            exit = fadeOut(motion.defaultEffectsSpec())
        ) {
            IconSquareButton(R.drawable.ic_plus, stringResource(R.string.people_add), onAdd)
        }
    }
}

/** Spec screen 29's butter card: another way to add people. */
@Composable
private fun RoomForMore(onAdd: () -> Unit) {
    val extra = BeenAWhileTheme.extraColors
    Surface(
        onClick = onAdd,
        shape = RoundedCornerShape(26.dp),
        color = extra.butter,
        contentColor = extra.onTile,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.spacedBy(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(46.dp).background(extra.card, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_sparkles),
                    contentDescription = null,
                    tint = extra.butterDeep,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.people_room_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(R.string.people_room_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.onTileVariant
                )
            }
            Text(
                stringResource(R.string.people_room_add),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun EmptyCircle(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            stringResource(R.string.people_empty_title),
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            stringResource(R.string.people_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PeopleList(
    people: List<PersonRow>,
    inEditMode: Boolean,
    onRemoveClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    // One for the whole list, so every row's circle and time move together.
    val editTransition = updateTransition(inEditMode, label = "edit mode")
    val motion = MaterialTheme.motionScheme
    // Shrinks with the rows sliding up, so a removed row folds away.
    ListCard(modifier.animateContentSize(motion.defaultSpatialSpec())) {
        LazyColumn {
            itemsIndexed(people, key = { _, person -> person.id }) { index, person ->
                Column(
                    Modifier.animateItem(
                        fadeInSpec = motion.defaultEffectsSpec(),
                        placementSpec = motion.defaultSpatialSpec(),
                        fadeOutSpec = motion.defaultEffectsSpec()
                    )
                ) {
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    PersonListRow(person, editTransition, onRemoveClick = {
                        onRemoveClick(person.id)
                    })
                }
            }
        }
    }
}

@Composable
private fun PersonListRow(
    person: PersonRow,
    editTransition: Transition<Boolean>,
    onRemoveClick: () -> Unit
) {
    val motion = MaterialTheme.motionScheme
    // In edit mode the remove button's 48dp touch area reaches 10dp into the padding,
    // so its circle is drawn 18dp in, where avatars start (spec screen 30).
    val startPadding by editTransition.animateDp(
        transitionSpec = { motion.defaultSpatialSpec() },
        label = "start padding"
    ) { editing -> if (editing) 8.dp else 18.dp }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startPadding, end = 18.dp)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Revealed from its right side, so the circle slides in from the left.
        editTransition.AnimatedVisibility(
            visible = { editing -> editing },
            enter = fadeIn(motion.defaultEffectsSpec()) +
                expandHorizontally(motion.defaultSpatialSpec(), expandFrom = Alignment.End),
            exit = fadeOut(motion.defaultEffectsSpec()) +
                shrinkHorizontally(motion.defaultSpatialSpec(), shrinkTowards = Alignment.End)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onRemoveClick) {
                    Icon(
                        painterResource(R.drawable.ic_circle_minus),
                        contentDescription = stringResource(
                            R.string.people_remove_button,
                            person.displayName
                        ),
                        tint = BeenAWhileTheme.extraColors.peachDeep,
                        modifier = Modifier.size(28.dp)
                    )
                }
                // 16dp after the circle, less the 10dp of touch area around it.
                Spacer(Modifier.width(6.dp))
            }
        }
        Avatar(person.initial, person.colorIndex)
        Spacer(Modifier.width(16.dp))
        PersonText(person, editTransition, Modifier.weight(1f))
    }
}

/** From this font size up, how long ago goes under the count, so names keep their room. */
private const val TIME_UNDER_FONT_SCALE = 1.5f

/** Adds a word joiner after each hyphen, so lines never break there (Mary-Jane, reach-outs). */
private fun String.keepHyphensTogether() = replace("-", "-\u2060")

/**
 * The name and reach-out count, in up to two lines each, with how long ago beside them, or
 * under the count at large font sizes. The time fades out in edit mode.
 */
@Composable
private fun PersonText(
    person: PersonRow,
    editTransition: Transition<Boolean>,
    modifier: Modifier = Modifier
) {
    val typography = MaterialTheme.typography
    val faint = MaterialTheme.colorScheme.onSurfaceVariant
    val timeStyle = typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
    val count = if (person.reachOutCount == 0) {
        stringResource(R.string.people_no_reach_outs)
    } else {
        pluralStringResource(
            R.plurals.people_reach_outs,
            person.reachOutCount,
            person.reachOutCount
        )
    }
    val timeAgo = person.lastReachOut
    val time = timeAgo?.let { timeAgoText(it) }
    val ago = stringResource(R.string.time_ago)
        .takeIf { timeAgo != null && timeAgo != TimeAgo.Today && timeAgo != TimeAgo.Yesterday }
    val timeUnder = LocalDensity.current.fontScale >= TIME_UNDER_FONT_SCALE

    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                person.displayName.keepHyphensTogether(),
                style = typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                count.keepHyphensTogether(),
                style = typography.bodySmall,
                color = faint,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (time != null && timeUnder) {
                editTransition.AnimatedVisibility(
                    visible = { editing -> !editing },
                    enter = foldIn(),
                    exit = foldOut()
                ) {
                    Text(
                        buildAnnotatedString {
                            withStyle(
                                timeStyle.toSpanStyle().copy(color = LocalContentColor.current)
                            ) {
                                append(time)
                            }
                            if (ago != null) append(" $ago")
                        },
                        style = typography.bodySmall,
                        color = faint
                    )
                }
            }
        }
        if (time != null && !timeUnder) {
            Spacer(Modifier.width(16.dp))
            val motion = MaterialTheme.motionScheme
            editTransition.AnimatedVisibility(
                visible = { editing -> !editing },
                enter = fadeIn(motion.defaultEffectsSpec()),
                exit = fadeOut(motion.defaultEffectsSpec())
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(time, style = timeStyle)
                    if (ago != null) Text(ago, style = typography.bodySmall, color = faint)
                }
            }
        }
    }
}

@Composable
private fun timeAgoText(timeAgo: TimeAgo): String = when (timeAgo) {
    TimeAgo.Today -> stringResource(R.string.time_today)
    TimeAgo.Yesterday -> stringResource(R.string.time_yesterday)
    is TimeAgo.Days -> pluralStringResource(R.plurals.time_days, timeAgo.count, timeAgo.count)
    is TimeAgo.Weeks -> pluralStringResource(R.plurals.time_weeks, timeAgo.count, timeAgo.count)
    is TimeAgo.Months -> pluralStringResource(R.plurals.time_months, timeAgo.count, timeAgo.count)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RemoveSheet(person: PersonRow, onClose: () -> Unit, onRemove: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    fun hide() {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onClose() }
    }

    AppSheet(sheetState, onDismiss = onClose) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(person.initial, person.colorIndex)
            Text(
                stringResource(R.string.remove_title, person.shortName),
                style = MaterialTheme.typography.headlineSmall
            )
        }
        Text(
            if (person.reachOutCount == 0) {
                stringResource(R.string.remove_add_back)
            } else {
                pluralStringResource(
                    R.plurals.remove_reach_outs_stay,
                    person.reachOutCount,
                    person.reachOutCount
                )
            },
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SoftButton(
                stringResource(R.string.remove_keep),
                onClick = { hide() },
                modifier = Modifier.weight(1f)
            )
            InkButton(
                stringResource(R.string.remove_confirm),
                onClick = {
                    onRemove()
                    hide()
                },
                modifier = Modifier.weight(1f),
                icon = R.drawable.ic_trash
            )
        }
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PeopleScreenPreview() {
    BeenAWhileTheme {
        Surface {
            PeopleScreen(
                people = listOf(
                    PersonRow(1, "Mom", "Mom", "M", 1, 12, TimeAgo.Days(2)),
                    PersonRow(2, "Priya Sharma", "Priya", "P", 2, 6, TimeAgo.Today),
                    PersonRow(3, "+44 7700 900003", "+44 7700 900003", null, 3, 0, null)
                ),
                onRemove = {},
                onAdd = {}
            )
        }
    }
}
