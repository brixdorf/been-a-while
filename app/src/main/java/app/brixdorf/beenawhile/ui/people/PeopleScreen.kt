// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.people

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import kotlinx.coroutines.launch

/** Screens 29 to 31 of the spec: the list, edit mode, and the remove sheet. */
@Composable
fun PeopleRoute(viewModel: PeopleViewModel = viewModel(factory = PeopleViewModel.Factory)) {
    val people by viewModel.people.collectAsStateWithLifecycle()
    PeopleScreen(people = people, onRemove = viewModel::remove)
}

/** [people] is null while the list loads. */
@Composable
fun PeopleScreen(
    people: List<PersonRow>?,
    onRemove: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var pendingRemovalId by rememberSaveable { mutableStateOf<Long?>(null) }
    val inEditMode = editing && !people.isNullOrEmpty()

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
                SteadyTextButton(
                    labels = listOf(
                        stringResource(R.string.people_edit),
                        stringResource(R.string.people_done)
                    ),
                    shown = if (inEditMode) 1 else 0,
                    onClick = { editing = !inEditMode }
                )
            }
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

    people?.find { it.id == pendingRemovalId }?.let { person ->
        RemoveSheet(
            person = person,
            onClose = { pendingRemovalId = null },
            onRemove = { onRemove(person.id) }
        )
    }
}

/**
 * A text button as wide as its longest label, so swapping labels moves nothing.
 * The words line up on the right. Only the [shown] label is visible and read out.
 */
@Composable
internal fun SteadyTextButton(labels: List<String>, shown: Int, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Box(contentAlignment = Alignment.CenterEnd) {
            labels.forEachIndexed { index, label ->
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = if (index ==
                        shown
                    ) {
                        Modifier
                    } else {
                        Modifier.alpha(0f).clearAndSetSemantics {}
                    }
                )
            }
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
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = BeenAWhileTheme.extraColors.card,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        LazyColumn {
            itemsIndexed(people, key = { _, person -> person.id }) { index, person ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                PersonListRow(person, inEditMode, onRemoveClick = { onRemoveClick(person.id) })
            }
        }
    }
}

@Composable
private fun PersonListRow(person: PersonRow, inEditMode: Boolean, onRemoveClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (inEditMode) 6.dp else 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(if (inEditMode) 4.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (inEditMode) {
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
        }
        Avatar(person.initial, person.colorIndex)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = if (inEditMode) 12.dp else 0.dp)
        ) {
            Text(person.displayName, style = MaterialTheme.typography.titleMedium)
            Text(
                if (person.reachOutCount == 0) {
                    stringResource(R.string.people_no_reach_outs)
                } else {
                    pluralStringResource(
                        R.plurals.people_reach_outs,
                        person.reachOutCount,
                        person.reachOutCount
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!inEditMode && person.lastReachOut != null) LastReachOut(person.lastReachOut)
    }
}

@Composable
private fun LastReachOut(timeAgo: TimeAgo) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            when (timeAgo) {
                TimeAgo.Today -> stringResource(R.string.time_today)

                TimeAgo.Yesterday -> stringResource(R.string.time_yesterday)

                is TimeAgo.Days -> pluralStringResource(
                    R.plurals.time_days,
                    timeAgo.count,
                    timeAgo.count
                )

                is TimeAgo.Weeks -> pluralStringResource(
                    R.plurals.time_weeks,
                    timeAgo.count,
                    timeAgo.count
                )

                is TimeAgo.Months -> pluralStringResource(
                    R.plurals.time_months,
                    timeAgo.count,
                    timeAgo.count
                )
            },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
        if (timeAgo != TimeAgo.Today && timeAgo != TimeAgo.Yesterday) {
            Text(
                stringResource(R.string.time_ago),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Lets tests find the person icon, which has no text. */
internal const val AVATAR_ICON_TAG = "avatarIcon"

/** The person's first letter on their pastel, or a person icon when there is no letter. */
@Composable
private fun Avatar(initial: String?, colorIndex: Int) {
    val extra = BeenAWhileTheme.extraColors
    Box(
        modifier = Modifier
            .size(56.dp)
            .background(extra.avatars[colorIndex], CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (initial != null) {
            Text(
                initial,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 19.sp,
                    lineHeight = 24.sp
                ),
                color = extra.onTile
            )
        } else {
            Icon(
                painterResource(R.drawable.ic_user),
                contentDescription = null,
                tint = extra.onTile,
                modifier = Modifier.size(24.dp).testTag(AVATAR_ICON_TAG)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RemoveSheet(person: PersonRow, onClose: () -> Unit, onRemove: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    // Slides the sheet away first, then acts.
    fun hideThen(action: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onClose()
            action()
        }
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
                    onClick = { hideThen {} },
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
                    onClick = { hideThen(onRemove) },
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
                onRemove = {}
            )
        }
    }
}
