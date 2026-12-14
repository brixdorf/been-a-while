// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.person

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.data.ReachOutMethod
import app.brixdorf.beenawhile.ui.components.Avatar
import app.brixdorf.beenawhile.ui.components.BackButton
import app.brixdorf.beenawhile.ui.components.InkButton
import app.brixdorf.beenawhile.ui.components.ListCard
import app.brixdorf.beenawhile.ui.components.foldIn
import app.brixdorf.beenawhile.ui.components.foldOut
import app.brixdorf.beenawhile.ui.people.keepHyphensTogether
import app.brixdorf.beenawhile.ui.people.timeSinceText
import app.brixdorf.beenawhile.ui.rememberShareApp
import app.brixdorf.beenawhile.ui.settings.GroupLabel
import app.brixdorf.beenawhile.ui.setup.PickPhoneNumber
import app.brixdorf.beenawhile.ui.stats.MilestoneOverlay
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import app.brixdorf.beenawhile.ui.theme.Paper
import app.brixdorf.beenawhile.ui.today.NoteTile
import app.brixdorf.beenawhile.ui.today.ReachOutUndo
import app.brixdorf.beenawhile.ui.today.UndoSnackbar
import app.brixdorf.beenawhile.ui.today.WhatsAppButton
import app.brixdorf.beenawhile.ui.today.canMakeCalls
import app.brixdorf.beenawhile.ui.today.dialIntent
import app.brixdorf.beenawhile.ui.today.hasWhatsApp
import app.brixdorf.beenawhile.ui.today.tryToOpen
import app.brixdorf.beenawhile.ui.today.whatsAppIntent
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Spec screens 32 to 36: the page of the person with [id]. */
@Composable
fun PersonRoute(
    id: Long,
    onBack: () -> Unit,
    viewModel: PersonViewModel = viewModel(factory = PersonViewModel.factory(id))
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val gone by viewModel.gone.collectAsStateWithLifecycle()
    val sheet by viewModel.sheet.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val milestone by viewModel.milestone.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val hasWhatsApp = remember(context) { context.hasWhatsApp() }
    val canCall = remember(context) { context.canMakeCalls() }
    val phoneNumbers =
        (context.applicationContext as BeenAWhileApplication).container.phoneNumbers
    val snackbars = remember { SnackbarHostState() }
    ReachOutUndo(viewModel, snackbars, mayInterrupt = { viewModel.sheet.value == null })

    // After Remove, once its sheet has slid away.
    LaunchedEffect(gone, sheet) { if (gone && sheet == null) onBack() }
    val messageText = message?.let { stringResource(it) }
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbars.showSnackbar(messageText)
            viewModel.onMessageShown()
        }
    }

    // What Android's chooser is open for, kept in case Android closes the app meanwhile: a
    // number for this, or a new contact when null.
    var pickingFor by rememberSaveable { mutableStateOf<ReachOutMethod?>(null) }
    val pick = rememberLauncherForActivityResult(PickPhoneNumber()) { uri ->
        val method = pickingFor
        when {
            uri == null -> Unit
            method == null -> viewModel.onRelinked(uri)
            else -> viewModel.onNumberPicked(method, uri)
        }
    }

    fun openChooser(method: ReachOutMethod?) {
        pickingFor = method
        try {
            pick.launch(Unit)
        } catch (_: ActivityNotFoundException) {
            viewModel.onChooserMissing()
        }
    }

    Box {
        // Keeps the person while the page closes after Remove.
        var shown by remember { mutableStateOf<PersonState?>(null) }
        state?.let { shown = it }
        shown?.let { person ->
            PersonScreen(
                state = person,
                hasWhatsApp = hasWhatsApp,
                canCall = canCall,
                onBack = onBack,
                onEdit = viewModel::openEdit,
                onCall = {
                    viewModel.reachOut(ReachOutMethod.CALL) { number ->
                        context.tryToOpen(dialIntent(number))
                    }
                },
                onWhatsApp = {
                    viewModel.reachOut(ReachOutMethod.WHATSAPP) { number ->
                        context.tryToOpen(whatsAppIntent(phoneNumbers.international(number)))
                    }
                },
                onRelink = { openChooser(null) },
                onRemove = viewModel::openRemove,
                snackbarHost = { SnackbarHost(snackbars) { UndoSnackbar(it) } }
            )
            PersonSheets(
                sheet = sheet,
                state = person,
                onChangeNumber = { method ->
                    if (person.numbers == null) {
                        viewModel.closeSheet()
                        openChooser(method)
                    } else {
                        viewModel.openNumbers(method)
                    }
                },
                onNumber = viewModel::setNumber,
                onNumberSet = viewModel::openEdit,
                onOneNumber = viewModel::useOneNumber,
                onRelink = {
                    viewModel.closeSheet()
                    openChooser(null)
                },
                onAskRemove = viewModel::openRemove,
                onRemove = viewModel::remove,
                onClose = viewModel::closeSheet
            )
        }
        MilestoneOverlay(milestone, viewModel::closeMilestone, rememberShareApp())
    }
}

@Composable
fun PersonScreen(
    state: PersonState,
    hasWhatsApp: Boolean,
    canCall: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onRelink: () -> Unit,
    onRemove: () -> Unit,
    snackbarHost: @Composable () -> Unit = {}
) {
    val person = state.person
    Scaffold(
        snackbarHost = snackbarHost,
        bottomBar = {
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InkButton(
                    stringResource(R.string.person_call, person.shortName),
                    onClick = onCall,
                    modifier = Modifier.weight(1f),
                    icon = R.drawable.ic_phone,
                    enabled = canCall && !state.missing
                )
                if (hasWhatsApp) WhatsAppButton(onWhatsApp, enabled = !state.missing)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(start = 24.dp, end = 24.dp, top = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BackButton(onClick = onBack)
                TextButton(
                    onClick = onEdit,
                    // The word, not its touch area, ends where the card does.
                    modifier = Modifier.offset(x = 12.dp).widthIn(min = 48.dp)
                ) {
                    Text(
                        stringResource(R.string.people_edit),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = 12.dp)
            ) {
                ProfileCard(state, onRelink, onRemove)
                // Keeps the note while it fades out.
                var note by remember { mutableStateOf(state.note) }
                state.note?.let { note = it }
                AnimatedVisibility(
                    visible = state.note != null,
                    enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                    exit = foldOut()
                ) {
                    Box(Modifier.padding(top = 18.dp)) { note?.let { NoteTile(it, person) } }
                }
            }
        }
    }
}

@Composable
private fun ProfileCard(state: PersonState, onRelink: () -> Unit, onRemove: () -> Unit) {
    val person = state.person
    ListCard {
        Column(Modifier.padding(20.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Avatar(
                    person.initial,
                    person.colorIndex,
                    size = 97.dp,
                    letterSize = 32.sp,
                    iconSize = 40.dp
                )
                Column {
                    Text(
                        person.displayName.keepHyphensTogether(),
                        style = MaterialTheme.typography.headlineSmall,
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 3,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        stringResource(R.string.person_added, dateText(state.addedOn, state.today)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            AnimatedVisibility(visible = state.missing, enter = foldIn(), exit = foldOut()) {
                MissingCard(onRelink, onRemove, Modifier.padding(top = 18.dp))
            }
            Column(
                modifier = Modifier.padding(top = 18.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Facts(state)
            }
        }
    }
}

/** A day such as "29 Nov", with the year only when it isn't [today]'s. */
@Composable
private fun dateText(day: LocalDate, today: LocalDate): String {
    val pattern = if (day.year == today.year) "d MMM" else "d MMM yyyy"
    return DateTimeFormatter.ofPattern(pattern, LocalConfiguration.current.locales[0]).format(day)
}

@Composable
private fun Facts(state: PersonState) {
    val person = state.person
    val count = person.reachOutCount
    Fact(
        stringResource(R.string.person_reached_out),
        if (count == 0) {
            stringResource(R.string.people_no_reach_outs)
        } else {
            pluralStringResource(R.plurals.person_times, count, count)
        }
    )
    if (person.lastReachOut != null && state.lastMethod != null) {
        val text = when (state.lastMethod) {
            ReachOutMethod.CALL -> R.string.person_by_call
            ReachOutMethod.WHATSAPP -> R.string.person_on_whatsapp
        }
        Fact(
            stringResource(R.string.person_last_time),
            stringResource(text, timeSinceText(person.lastReachOut))
        )
    }
    if (state.longestGap != null) {
        Fact(
            stringResource(R.string.person_longest_gap),
            pluralStringResource(R.plurals.time_days, state.longestGap, state.longestGap)
        )
    }
}

@Composable
private fun Fact(label: String, value: String) {
    val text = @Composable { modifier: Modifier ->
        Text(
            value.keepHyphensTogether(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = modifier
        )
    }
    val merged = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}
    if (largeFont()) {
        Column(merged) {
            GroupLabel(label)
            text(Modifier)
        }
    } else {
        Row(merged, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            GroupLabel(label, Modifier.weight(0.36f).alignByBaseline())
            text(Modifier.weight(0.64f).alignByBaseline())
        }
    }
}

/** Whether things beside each other go under each other, so words don't break. */
@Composable
private fun largeFont() = LocalDensity.current.fontScale >= 1.5f

/** Spec screen 36's warning. It keeps light mode's ink and paper in dark mode, as in the spec. */
@Composable
private fun MissingCard(onRelink: () -> Unit, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    val extra = BeenAWhileTheme.extraColors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(extra.butter, RoundedCornerShape(23.dp))
            .padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Row(
            modifier = Modifier.semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_alert_circle),
                contentDescription = null,
                tint = extra.onTile,
                modifier = Modifier.size(24.dp)
            )
            Column {
                Text(
                    stringResource(R.string.person_missing_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = extra.onTile
                )
                Text(
                    stringResource(R.string.person_missing_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.onTileVariant
                )
            }
        }
        val colors = ButtonDefaults.buttonColors(
            containerColor = Paper,
            contentColor = extra.onTile
        )
        val relink = @Composable { modifier: Modifier ->
            Button(onRelink, modifier.heightIn(min = 48.dp), colors = colors) {
                Icon(
                    painterResource(R.drawable.ic_link),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    stringResource(R.string.restored_relink).keepHyphensTogether(),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 10.dp)
                )
            }
        }
        val remove = @Composable { modifier: Modifier ->
            Button(onRemove, modifier.heightIn(min = 48.dp), colors = colors) {
                Text(stringResource(R.string.remove_confirm), fontWeight = FontWeight.SemiBold)
            }
        }
        if (largeFont()) {
            relink(Modifier.fillMaxWidth())
            remove(Modifier.fillMaxWidth())
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                relink(Modifier.weight(1f))
                remove(Modifier.weight(1f))
            }
        }
    }
}
