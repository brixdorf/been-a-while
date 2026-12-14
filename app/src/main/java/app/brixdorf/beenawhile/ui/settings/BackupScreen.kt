// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.settings

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.data.backup.BACKUP_MIME
import app.brixdorf.beenawhile.data.backup.DailyBackup
import app.brixdorf.beenawhile.data.backup.backupFileName
import app.brixdorf.beenawhile.ui.components.Avatar
import app.brixdorf.beenawhile.ui.components.InkButton
import app.brixdorf.beenawhile.ui.components.ListCard
import app.brixdorf.beenawhile.ui.components.PenLinkButton
import app.brixdorf.beenawhile.ui.components.SoftButton
import app.brixdorf.beenawhile.ui.components.foldIn
import app.brixdorf.beenawhile.ui.components.foldOut
import app.brixdorf.beenawhile.ui.setup.PickPhoneNumber
import app.brixdorf.beenawhile.ui.setup.RingedBadge
import app.brixdorf.beenawhile.ui.setup.rememberClockTime
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import app.brixdorf.beenawhile.ui.today.UndoSnackbar
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

/** Spec screens 55 to 58. */
@Composable
fun BackupRoute(
    onBack: () -> Unit,
    viewModel: BackupViewModel = viewModel(factory = BackupViewModel.Factory)
) {
    val clock =
        (LocalContext.current.applicationContext as BeenAWhileApplication).container.clock
    val daily by viewModel.daily.collectAsStateWithLifecycle()
    val step by viewModel.step.collectAsStateWithLifecycle()
    val saved by viewModel.saved.collectAsStateWithLifecycle()
    val snackbars = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val pickFolder = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { it?.let(viewModel::onFolder) }
    val createFile = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(BACKUP_MIME)
    ) { it?.let(viewModel::save) }
    val pickFile = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { it?.let(viewModel::open) }
    // Who Android's chooser is open for, kept in case Android closes the app meanwhile.
    var relinking by rememberSaveable { mutableLongStateOf(0) }
    val pickNumber = rememberLauncherForActivityResult(PickPhoneNumber()) { uri ->
        val missing = (step as? RestoreStep.Restored)?.missing
            ?.find { it.person.id == relinking }?.person
        if (uri != null && missing != null) viewModel.relink(missing, uri)
    }

    val noApp = stringResource(R.string.backup_no_app)
    fun <T> ActivityResultLauncher<T>.open(input: T) = try {
        launch(input)
    } catch (_: ActivityNotFoundException) {
        scope.launch { snackbars.showSnackbar(noApp) }
    }

    val savedText = stringResource(R.string.backup_saved)
    val notSavedText = stringResource(R.string.backup_not_saved)
    LaunchedEffect(saved) {
        val worked = saved ?: return@LaunchedEffect
        snackbars.showSnackbar(if (worked) savedText else notSavedText)
        viewModel.onSavedSaid()
    }

    Box {
        daily?.let { current ->
            BackupScreen(
                daily = current,
                today = LocalDate.now(clock),
                zone = clock.zone,
                onBack = onBack,
                onDaily = { on ->
                    if (on && current.folder == null) {
                        pickFolder.open(null)
                    } else {
                        viewModel.setDaily(on)
                    }
                },
                onChangeFolder = { pickFolder.open(current.folder) },
                onSave = { createFile.open(backupFileName(LocalDate.now(clock))) },
                onRestore = { pickFile.open(arrayOf("*/*")) }
            )
        }
        SnackbarHost(snackbars, Modifier.align(Alignment.BottomCenter).safeDrawingPadding()) {
            UndoSnackbar(it)
        }
    }
    when (val current = step) {
        is RestoreStep.Confirm -> ConfirmRestoreDialog(
            current.fileName,
            onRestore = { viewModel.restore(current.backup) },
            onCancel = viewModel::closeStep
        )

        is RestoreStep.BadFile -> BadFileDialog(
            current.fileName,
            onChooseAnother = {
                viewModel.closeStep()
                pickFile.open(arrayOf("*/*"))
            },
            onCancel = viewModel::closeStep
        )

        is RestoreStep.Restored -> RestoredDialog(
            current,
            onRelink = {
                relinking = it.person.id
                pickNumber.open(Unit)
            },
            onDone = viewModel::closeStep
        )

        null -> Unit
    }
}

@Composable
fun BackupScreen(
    daily: DailyBackup,
    today: LocalDate,
    zone: ZoneId,
    onBack: () -> Unit,
    onDaily: (on: Boolean) -> Unit,
    onChangeFolder: () -> Unit,
    onSave: () -> Unit,
    onRestore: () -> Unit
) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    SettingsFrame(stringResource(R.string.backup_title), onBack) {
        AndroidBackupCard()
        ListCard {
            Column {
                Row(
                    modifier = Modifier
                        .combinedClickable(role = Role.Switch) { onDaily(!daily.on) }
                        .semantics { toggleableState = ToggleableState(daily.on) }
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.backup_daily), style = type.titleMedium)
                        Text(
                            stringResource(R.string.backup_daily_body),
                            style = type.bodySmall,
                            color = colors.secondary
                        )
                    }
                    RowSwitch(daily.on)
                }
                AnimatedVisibility(daily.on, enter = foldIn(), exit = foldOut()) {
                    Column {
                        RowDivider()
                        FolderRow(daily, today, zone, onChangeFolder)
                    }
                }
            }
        }
        ListCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Text(stringResource(R.string.backup_file), style = type.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InkButton(
                        stringResource(R.string.backup_save),
                        onClick = onSave,
                        icon = R.drawable.ic_file_export,
                        modifier = Modifier.weight(1f)
                    )
                    SoftButton(
                        stringResource(R.string.backup_restore),
                        onClick = onRestore,
                        icon = R.drawable.ic_file_import,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * What Android's own backup does. An app can't see whether it is on, so this doesn't say it is,
 * as the spec's card did.
 */
@Composable
private fun AndroidBackupCard() {
    val extra = BeenAWhileTheme.extraColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(extra.mint, RoundedCornerShape(23.dp))
            .padding(18.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Icon(
            painterResource(R.drawable.ic_cloud_upload),
            contentDescription = null,
            tint = extra.onTile,
            modifier = Modifier.size(24.dp)
        )
        Column {
            Text(
                stringResource(R.string.backup_android_title),
                style = MaterialTheme.typography.titleMedium,
                color = extra.onTile
            )
            Text(
                stringResource(R.string.backup_android_body),
                style = MaterialTheme.typography.bodySmall,
                color = extra.onTileVariant
            )
        }
    }
}

@Composable
private fun FolderRow(daily: DailyBackup, today: LocalDate, zone: ZoneId, onChange: () -> Unit) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.padding(start = 18.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.backup_folder),
                style = type.bodySmall,
                color = colors.onSurfaceVariant
            )
            Text(daily.folderName, style = type.bodyMedium, fontWeight = FontWeight.SemiBold)
            when {
                daily.failed -> Text(
                    stringResource(R.string.backup_failed),
                    style = type.bodySmall,
                    color = colors.error
                )

                daily.lastSaved != null -> Text(
                    lastSavedText(daily.lastSaved, today, zone),
                    style = type.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
        PenLinkButton(stringResource(R.string.backup_change), onClick = onChange)
    }
}

@Composable
private fun lastSavedText(at: Instant, today: LocalDate, zone: ZoneId): String {
    val local = at.atZone(zone)
    val time = rememberClockTime().format(local)
    val locale = LocalConfiguration.current.locales[0]
    return when (local.toLocalDate()) {
        today -> stringResource(R.string.backup_last_today, time)

        today.minusDays(1) -> stringResource(R.string.backup_last_yesterday, time)

        else -> stringResource(
            R.string.backup_last_on,
            DateTimeFormatter.ofPattern("d MMM", locale).format(local),
            time
        )
    }
}

/** A centred dialog: a badge, a title, a line, the file's name, and two buttons. */
@Composable
private fun FileDialog(
    icon: Int,
    title: Int,
    body: Int,
    fileName: String,
    action: Int,
    onAction: () -> Unit,
    onCancel: () -> Unit
) {
    AppDialog(onDismiss = onCancel) {
        RingedBadge(icon)
        Text(
            stringResource(title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Text(
            stringResource(body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center
        )
        if (fileName.isNotEmpty()) {
            Text(
                fileName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SoftButton(
                stringResource(android.R.string.cancel),
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            )
            InkButton(stringResource(action), onClick = onAction, modifier = Modifier.weight(1f))
        }
    }
}

/** Spec screen 56. */
@Composable
fun ConfirmRestoreDialog(fileName: String, onRestore: () -> Unit, onCancel: () -> Unit) =
    FileDialog(
        R.drawable.ic_file_import,
        R.string.restore_title,
        R.string.restore_body,
        fileName,
        R.string.backup_restore,
        onRestore,
        onCancel
    )

/** Spec screen 57. */
@Composable
fun BadFileDialog(fileName: String, onChooseAnother: () -> Unit, onCancel: () -> Unit) = FileDialog(
    R.drawable.ic_alert_circle,
    R.string.restore_bad_title,
    R.string.restore_bad_body,
    fileName,
    R.string.restore_another,
    onChooseAnother,
    onCancel
)

/** Spec screen 58. */
@Composable
fun RestoredDialog(
    restored: RestoreStep.Restored,
    onRelink: (MissingPerson) -> Unit,
    onDone: () -> Unit
) {
    AppDialog(onDismiss = onDone) {
        Image(
            painterResource(R.drawable.illustration_welcome_back),
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(153.dp)
        )
        Text(
            stringResource(R.string.restored_title),
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            stringResource(
                R.string.restored_body,
                pluralStringResource(R.plurals.restored_people, restored.people, restored.people),
                pluralStringResource(
                    R.plurals.restored_reach_outs,
                    restored.reachOuts,
                    restored.reachOuts
                )
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center
        )
        if (restored.missing.isNotEmpty()) {
            ListCard {
                Column {
                    restored.missing.forEachIndexed { index, missing ->
                        if (index > 0) RowDivider()
                        MissingRow(missing, onRelink = { onRelink(missing) })
                    }
                }
            }
        }
        InkButton(
            stringResource(R.string.settings_done),
            onClick = onDone,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun MissingRow(missing: MissingPerson, onRelink: () -> Unit) {
    Row(
        modifier = Modifier.padding(start = 15.dp, end = 4.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(missing.initial, missing.colorIndex)
        Column(Modifier.weight(1f).padding(start = 13.dp)) {
            Text(missing.displayName, style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(
                    if (missing.taken) R.string.restored_taken else R.string.restored_missing
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        PenLinkButton(stringResource(R.string.restored_relink), onClick = onRelink)
    }
}
