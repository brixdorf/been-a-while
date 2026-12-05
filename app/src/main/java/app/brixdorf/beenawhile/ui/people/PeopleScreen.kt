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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.ui.components.Avatar
import app.brixdorf.beenawhile.ui.components.IconSquareButton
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
            enter =
                fadeIn(motion.defaultEffectsSpec()) + expandVertically(motion.defaultSpatialSpec()),
            exit =
                fadeOut(motion.defaultEffectsSpec()) + shrinkVertically(motion.defaultSpatialSpec())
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
    val sheetPerson = rememberLastNonNull(people?.find { it.id == pendingRemovalId })
    sheetPerson?.takeIf { it.id == pendingRemovalId }?.let { person ->
        RemoveSheet(
            person = person,
            onClose = { pendingRemovalId = null },
            onRemove = { onRemove(person.id) }
        )
    }
}

/** [value], or the last value that wasn't null. */
@Composable
private fun <T : Any> rememberLastNonNull(value: T?): T? {
    val last = remember { arrayOfNulls<Any>(1) }
    if (value != null) last[0] = value
    @Suppress("UNCHECKED_CAST")
    return last[0] as T?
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
    // One for the whole list, so rows scrolling back into view don't measure their text again.
    val measurer = rememberTextMeasurer()
    val lineWrapper = remember(measurer) {
        LineWrapper { text, style -> measurer.measure(text, style, softWrap = false).size.width }
    }
    val motion = MaterialTheme.motionScheme
    Surface(
        // Shrinks with the rows sliding up, so a removed row folds away.
        modifier = modifier.fillMaxWidth().animateContentSize(motion.defaultSpatialSpec()),
        shape = RoundedCornerShape(28.dp),
        color = BeenAWhileTheme.extraColors.card,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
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
                    PersonListRow(
                        person,
                        editTransition,
                        lineWrapper,
                        onRemoveClick = { onRemoveClick(person.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonListRow(
    person: PersonRow,
    editTransition: Transition<Boolean>,
    lineWrapper: LineWrapper,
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
        PersonText(
            person = person,
            editTransition = editTransition,
            lineWrapper = lineWrapper,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * The name and reach-out count, each wrapped between words in up to two lines, with how
 * long ago beside them. When the time would leave too little room, so that a word would
 * have to be cut, it moves under the count instead, on one line. The time fades out in
 * edit mode, keeping its room until it has gone.
 */
@Composable
private fun PersonText(
    person: PersonRow,
    editTransition: Transition<Boolean>,
    lineWrapper: LineWrapper,
    modifier: Modifier = Modifier
) {
    val typography = MaterialTheme.typography
    val nameStyle = typography.titleMedium
    val countStyle = typography.bodySmall
    val timeStyle = typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
    val agoStyle = typography.bodySmall
    val count = if (person.reachOutCount == 0) {
        stringResource(R.string.people_no_reach_outs)
    } else {
        pluralStringResource(
            R.plurals.people_reach_outs,
            person.reachOutCount,
            person.reachOutCount
        )
    }
    val motion = MaterialTheme.motionScheme
    val timeShown = !(editTransition.currentState && editTransition.targetState)
    val timeAgo = person.lastReachOut?.takeIf { timeShown }
    val time = timeAgo?.let { timeAgoText(it) }
    val ago = stringResource(R.string.time_ago)
        .takeIf { timeAgo != null && timeAgo != TimeAgo.Today && timeAgo != TimeAgo.Yesterday }
    val gap = 16.dp

    BoxWithConstraints(modifier) {
        val width = lineWrapper::width
        val wrap = lineWrapper::wrap

        val fullSpace = constraints.maxWidth
        val besideSpace = if (time == null) {
            fullSpace
        } else {
            val timeWidth = maxOf(width(time, timeStyle), ago?.let { width(it, agoStyle) } ?: 0)
            fullSpace - timeWidth - with(LocalDensity.current) { gap.roundToPx() }
        }
        val timeBeside = time != null &&
            !wrap(person.displayName, nameStyle, besideSpace).cut &&
            !wrap(count, countStyle, besideSpace).cut
        val space = if (timeBeside || time == null) besideSpace else fullSpace

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                WrappedLines(
                    wrap(person.displayName, nameStyle, space),
                    person.displayName,
                    nameStyle
                )
                WrappedLines(
                    wrap(count, countStyle, space),
                    count,
                    countStyle,
                    MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (time != null && !timeBeside) {
                    editTransition.AnimatedVisibility(
                        visible = { editing -> !editing },
                        enter = fadeIn(motion.defaultEffectsSpec()) +
                            expandVertically(motion.defaultSpatialSpec()),
                        exit = fadeOut(motion.defaultEffectsSpec()) +
                            shrinkVertically(motion.defaultSpatialSpec())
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
                            style = agoStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (time != null && timeBeside) {
                Spacer(Modifier.width(gap))
                editTransition.AnimatedVisibility(
                    visible = { editing -> !editing },
                    enter = fadeIn(motion.defaultEffectsSpec()),
                    exit = fadeOut(motion.defaultEffectsSpec())
                ) {
                    LastReachOut(time, ago, timeStyle, agoStyle)
                }
            }
        }
    }
}

/** Lines from [LineWrapper.wrap], shown as they are. Screen readers read the [full] text. */
@Composable
private fun WrappedLines(
    wrapped: WrappedText,
    full: String,
    style: TextStyle,
    color: Color = Color.Unspecified
) {
    Text(
        wrapped.text,
        style = style,
        color = color,
        softWrap = false,
        modifier = Modifier.semantics { contentDescription = full }
    )
}

@Composable
private fun timeAgoText(timeAgo: TimeAgo): String = when (timeAgo) {
    TimeAgo.Today -> stringResource(R.string.time_today)
    TimeAgo.Yesterday -> stringResource(R.string.time_yesterday)
    is TimeAgo.Days -> pluralStringResource(R.plurals.time_days, timeAgo.count, timeAgo.count)
    is TimeAgo.Weeks -> pluralStringResource(R.plurals.time_weeks, timeAgo.count, timeAgo.count)
    is TimeAgo.Months -> pluralStringResource(R.plurals.time_months, timeAgo.count, timeAgo.count)
}

@Composable
private fun LastReachOut(time: String, ago: String?, timeStyle: TextStyle, agoStyle: TextStyle) {
    Column(horizontalAlignment = Alignment.End) {
        Text(time, style = timeStyle)
        if (ago != null) {
            Text(ago, style = agoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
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

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        containerColor = colors.surfaceContainerHigh,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.outlineVariant) }
    ) {
        Column(
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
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
                OutlinedButton(
                    onClick = { hide() },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colors.surfaceContainerHigh,
                        contentColor = colors.onSurface
                    ),
                    border = BorderStroke(1.5.dp, colors.outlineVariant)
                ) {
                    Text(stringResource(R.string.remove_keep), fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        onRemove()
                        hide()
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_trash),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        stringResource(R.string.remove_confirm),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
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
