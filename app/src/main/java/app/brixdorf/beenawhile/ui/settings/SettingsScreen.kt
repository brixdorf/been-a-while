// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.settings

import android.app.UiModeManager
import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.data.Appearance
import app.brixdorf.beenawhile.reminders.NotificationKind
import app.brixdorf.beenawhile.reminders.QuietHours
import app.brixdorf.beenawhile.reminders.ReminderSettings
import app.brixdorf.beenawhile.reminders.ReminderStyle
import app.brixdorf.beenawhile.reminders.TimeOfDay
import app.brixdorf.beenawhile.ui.appVersion
import app.brixdorf.beenawhile.ui.components.AppSheet
import app.brixdorf.beenawhile.ui.components.InkButton
import app.brixdorf.beenawhile.ui.components.ListCard
import app.brixdorf.beenawhile.ui.isDebuggable
import app.brixdorf.beenawhile.ui.rememberShareApp
import app.brixdorf.beenawhile.ui.setup.ClockDialog
import app.brixdorf.beenawhile.ui.setup.TimesAWeek
import app.brixdorf.beenawhile.ui.setup.TimesOfDay
import app.brixdorf.beenawhile.ui.setup.field
import app.brixdorf.beenawhile.ui.setup.label
import app.brixdorf.beenawhile.ui.setup.rememberClockTime
import app.brixdorf.beenawhile.ui.setup.rememberTimeFormat
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import app.brixdorf.beenawhile.ui.today.UndoSnackbar
import java.time.LocalTime
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What Settings' rows open on screens of their own. */
class SettingsLinks(
    /** Your times; true when switching to I choose, false to change them. */
    val yourTimes: (switching: Boolean) -> Unit = {},
    val batteryHelp: () -> Unit = {},
    val backup: () -> Unit = {},
    val feedback: () -> Unit = {},
    val privacy: () -> Unit = {},
    val about: () -> Unit = {}
)

/** Spec screens 42 to 53. */
@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    links: SettingsLinks,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbars = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // Set while Your times is open to switch to I choose, for the word about it on the way back.
    var switching by rememberSaveable { mutableStateOf(false) }
    val nowChoose = stringResource(R.string.settings_now_choose)
    val nowSurprise = stringResource(R.string.settings_now_surprise)

    LaunchedEffect(state?.reminders?.style) {
        if (switching && state?.reminders?.style == ReminderStyle.CHOOSE) {
            switching = false
            snackbars.showSnackbar(nowChoose)
        }
    }

    val container = (context.applicationContext as BeenAWhileApplication).container
    val notifications = rememberNotificationSwitches()
    val share = rememberShareApp()
    val haptics = LocalHapticFeedback.current
    val debuggable = remember(context) { context.isDebuggable() }

    Box {
        state?.let { current ->
            SettingsScreen(
                state = current,
                version = remember(context) { context.appVersion() },
                onBack = onBack,
                onReminders = viewModel::save,
                onStyle = { style ->
                    when (style) {
                        current.reminders.style -> Unit

                        ReminderStyle.CHOOSE -> {
                            switching = true
                            links.yourTimes(true)
                        }

                        ReminderStyle.SURPRISE -> {
                            viewModel.save(current.reminders.asSurprise())
                            scope.launch { snackbars.showSnackbar(nowSurprise) }
                        }
                    }
                },
                onAnalytics = viewModel::saveAnalytics,
                onAppearance = {
                    viewModel.save(it)
                    it.apply(context.getSystemService(UiModeManager::class.java))
                },
                onShare = share,
                notifications = notifications.on,
                onNotification = notifications.set,
                // Debug app only: the real notification in 10 seconds, to test on the phone.
                onNotificationLongPress = if (debuggable) {
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        container.appScope.launch {
                            delay(10.seconds)
                            context.showSample(it)
                        }
                    }
                } else {
                    null
                },
                links = links
            )
        }
        SnackbarHost(snackbars, Modifier.align(Alignment.BottomCenter).safeDrawingPadding()) {
            UndoSnackbar(it)
        }
    }
}

/** The sheets and dialogs over Settings. */
private enum class Open { STYLE, HOW_OFTEN, TIMES_OF_DAY, QUIET_HOURS, APPEARANCE }

@Composable
fun SettingsScreen(
    state: SettingsState,
    version: String,
    onBack: () -> Unit,
    onReminders: (ReminderSettings) -> Unit,
    onStyle: (ReminderStyle) -> Unit,
    onAppearance: (Appearance) -> Unit,
    onShare: () -> Unit,
    links: SettingsLinks,
    onAnalytics: (Boolean) -> Unit = {},
    /** The kinds that are on, and turning one on or off. */
    notifications: Set<NotificationKind> = NotificationKind.entries.toSet(),
    onNotification: (NotificationKind, on: Boolean) -> Unit = { _, _ -> },
    onNotificationLongPress: ((NotificationKind) -> Unit)? = null
) {
    val reminders = state.reminders
    val surprise = reminders.style == ReminderStyle.SURPRISE
    val extra = BeenAWhileTheme.extraColors
    var open by rememberSaveable { mutableStateOf<Open?>(null) }

    SettingsFrame(stringResource(R.string.settings_title), onBack) {
        SettingsGroup(stringResource(R.string.settings_reminders)) {
            LinkRow(
                R.drawable.ic_arrows_shuffle,
                extra.sky,
                stringResource(R.string.settings_style),
                onClick = { open = Open.STYLE },
                value = stringResource(
                    if (surprise) R.string.reminders_surprise else R.string.reminders_choose
                )
            )
            RowDivider()
            val count = if (surprise) reminders.timesAWeek else reminders.chosenAWeek
            val aWeek = pluralStringResource(R.plurals.settings_a_week, count, count)
            if (surprise) {
                LinkRow(
                    R.drawable.ic_calendar_repeat,
                    extra.mint,
                    stringResource(R.string.settings_how_often),
                    onClick = { open = Open.HOW_OFTEN },
                    value = aWeek
                )
                RowDivider()
                LinkRow(
                    R.drawable.ic_sun,
                    extra.sky,
                    stringResource(R.string.settings_times_of_day),
                    onClick = { open = Open.TIMES_OF_DAY },
                    value = reminders.timesOfDay.sorted().map { stringResource(it.label) }
                        .joinToString(stringResource(R.string.stats_list_separator))
                )
            } else {
                LinkRow(
                    R.drawable.ic_clock,
                    extra.mint,
                    stringResource(R.string.settings_times),
                    onClick = { links.yourTimes(false) },
                    value = aWeek
                )
            }
            RowDivider()
            LinkRow(
                R.drawable.ic_moon_stars,
                extra.butter,
                stringResource(R.string.settings_quiet_hours),
                onClick = { open = Open.QUIET_HOURS },
                value = reminders.quietHours.shown()
            )
            RowDivider()
            LinkRow(
                R.drawable.ic_battery_2,
                extra.peach,
                stringResource(R.string.settings_battery),
                onClick = links.batteryHelp
            )
        }
        SettingsGroup(stringResource(R.string.settings_notifications)) {
            NotificationKind.entries.forEach { kind ->
                if (kind.ordinal > 0) RowDivider()
                val on = kind in notifications
                val (icon, color) = when (kind) {
                    NotificationKind.REACH_OUT -> R.drawable.ic_bell_ringing to extra.sky
                    NotificationKind.WEEKLY -> R.drawable.ic_users to extra.mint
                    NotificationKind.SHARE -> R.drawable.ic_share to extra.peach
                    NotificationKind.NUDGES -> R.drawable.ic_trending_up to extra.butter
                }
                SwitchRow(
                    icon,
                    color,
                    stringResource(kind.channelName),
                    on,
                    onClick = { onNotification(kind, !on) },
                    onLongClick = onNotificationLongPress?.let { { it(kind) } }
                )
            }
        }
        SettingsGroup(stringResource(R.string.settings_look)) {
            LinkRow(
                R.drawable.ic_sun_moon,
                extra.butter,
                stringResource(R.string.settings_appearance),
                onClick = { open = Open.APPEARANCE },
                value = stringResource(
                    when (state.appearance) {
                        Appearance.SYSTEM -> R.string.settings_appearance_system
                        Appearance.LIGHT -> R.string.settings_appearance_light
                        Appearance.DARK -> R.string.settings_appearance_dark
                    }
                )
            )
        }
        SettingsGroup(stringResource(R.string.settings_spread)) {
            LinkRow(
                R.drawable.ic_heart_handshake,
                extra.peach,
                stringResource(R.string.settings_share),
                onClick = onShare
            )
        }
        SettingsGroup(stringResource(R.string.settings_data)) {
            LinkRow(
                R.drawable.ic_cloud_upload,
                extra.mint,
                stringResource(R.string.backup_title),
                onClick = links.backup
            )
            RowDivider()
            SwitchRow(
                R.drawable.ic_chart_line,
                extra.butter,
                stringResource(R.string.settings_analytics),
                state.analytics,
                onClick = { onAnalytics(!state.analytics) },
                detail = stringResource(R.string.settings_analytics_body)
            )
        }
        SettingsGroup(stringResource(R.string.settings_about)) {
            LinkRow(
                R.drawable.ic_message,
                extra.mint,
                stringResource(R.string.feedback_title),
                onClick = links.feedback
            )
            RowDivider()
            LinkRow(
                R.drawable.ic_shield_lock,
                extra.sky,
                stringResource(R.string.privacy_title),
                onClick = links.privacy
            )
            RowDivider()
            LinkRow(
                R.drawable.ic_license,
                extra.butter,
                stringResource(R.string.about_title),
                onClick = links.about
            )
        }
        Text(
            stringResource(R.string.settings_version, version),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        )
    }

    val close = { open = null }
    when (open) {
        Open.STYLE -> StyleSheet(reminders.style, onDone = onStyle, onClose = close)

        Open.HOW_OFTEN -> HowOftenSheet(
            reminders.timesAWeek,
            onDone = { onReminders(reminders.copy(timesAWeek = it)) },
            onClose = close
        )

        Open.TIMES_OF_DAY -> TimesOfDaySheet(
            reminders,
            onDone = { onReminders(reminders.copy(timesOfDay = it)) },
            onClose = close
        )

        Open.QUIET_HOURS -> QuietHoursSheet(reminders, onSave = onReminders, onClose = close)

        Open.APPEARANCE -> AppearanceDialog(state.appearance, onAppearance, onClose = close)

        null -> Unit
    }
}

/** "10 PM-8 AM"; minutes only where there are any, and always on 24 hours. */
@Composable
private fun QuietHours.shown(): String {
    val hour = rememberTimeFormat("h", "Hm")
    val clock = rememberClockTime()
    val twentyFour = DateFormat.is24HourFormat(LocalContext.current)
    fun LocalTime.shown() = (if (minute == 0 && !twentyFour) hour else clock).format(this)
    return stringResource(R.string.settings_quiet_hours_value, start.shown(), end.shown())
}

/**
 * A settings sheet: [title], then [content], which gets what closes the sheet and then runs
 * its argument.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSheet(
    @StringRes title: Int,
    onClose: () -> Unit,
    content: @Composable ColumnScope.(close: (then: () -> Unit) -> Unit) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    AppSheet(sheetState, onDismiss = onClose) {
        Text(stringResource(title), style = MaterialTheme.typography.headlineSmall)
        content { then ->
            scope.launch { sheetState.hide() }.invokeOnCompletion {
                onClose()
                then()
            }
        }
    }
}

@Composable
private fun SheetNote(@StringRes text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** Spec screen 43. */
@Composable
private fun StyleSheet(style: ReminderStyle, onDone: (ReminderStyle) -> Unit, onClose: () -> Unit) {
    var chosen by rememberSaveable { mutableStateOf(style) }
    SettingsSheet(R.string.settings_style_title, onClose) { close ->
        ListCard {
            Column(Modifier.selectableGroup()) {
                StyleOption(
                    R.string.reminders_surprise,
                    R.string.settings_surprise_body,
                    selected = chosen == ReminderStyle.SURPRISE,
                    onClick = { chosen = ReminderStyle.SURPRISE }
                )
                RowDivider()
                StyleOption(
                    R.string.reminders_choose,
                    R.string.settings_choose_body,
                    selected = chosen == ReminderStyle.CHOOSE,
                    onClick = { chosen = ReminderStyle.CHOOSE }
                )
            }
        }
        InkButton(
            stringResource(R.string.settings_done),
            onClick = { close { onDone(chosen) } },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun StyleOption(
    @StringRes name: Int,
    @StringRes body: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(name), style = MaterialTheme.typography.titleMedium)
            SheetNote(body)
        }
        Radio(selected)
    }
}

@Composable
private fun Radio(selected: Boolean) {
    RadioButton(
        selected,
        onClick = null,
        colors = RadioButtonDefaults.colors(
            selectedColor = MaterialTheme.colorScheme.onSurface,
            unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    )
}

/** Spec screen 48. */
@Composable
private fun HowOftenSheet(times: Int, onDone: (Int) -> Unit, onClose: () -> Unit) {
    var chosen by rememberSaveable { mutableIntStateOf(times) }
    SettingsSheet(R.string.settings_how_often, onClose) { close ->
        TimesAWeek(chosen, onChange = { chosen += it })
        SheetNote(R.string.settings_how_often_body)
        InkButton(
            stringResource(R.string.settings_done),
            onClick = { close { onDone(chosen) } },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Spec screen 49. The last one ticked stays ticked, as in setup. */
@Composable
private fun TimesOfDaySheet(
    settings: ReminderSettings,
    onDone: (Set<TimeOfDay>) -> Unit,
    onClose: () -> Unit
) {
    var chosen by rememberSaveable { mutableStateOf(settings.timesOfDay) }
    val hasRoom = settings.withRoom(chosen).isNotEmpty()
    SettingsSheet(R.string.settings_times_of_day, onClose) { close ->
        SheetNote(R.string.settings_times_of_day_body)
        TimesOfDay(chosen, onToggle = {
            chosen = if (it in chosen) (chosen - it).ifEmpty { chosen } else chosen + it
        })
        if (!hasRoom) SheetNote(R.string.settings_no_room)
        InkButton(
            stringResource(R.string.settings_done),
            onClick = { close { onDone(chosen) } },
            enabled = hasRoom,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Spec screen 50. With Surprise me, quiet hours must leave some time for reminders. */
@Composable
private fun QuietHoursSheet(
    settings: ReminderSettings,
    onSave: (ReminderSettings) -> Unit,
    onClose: () -> Unit
) {
    var from by rememberSaveable { mutableStateOf(settings.quietHours.start) }
    var to by rememberSaveable { mutableStateOf(settings.quietHours.end) }
    // Which time the clock is open for: null, true for From, false for To.
    var picking by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val changed = settings.copy(quietHours = QuietHours(from, to))
    val hasRoom =
        settings.style == ReminderStyle.CHOOSE || changed.withRoom().isNotEmpty()
    SettingsSheet(R.string.settings_quiet_hours, onClose) { close ->
        SheetNote(R.string.settings_quiet_body)
        TimeField(R.string.settings_quiet_from, from) { picking = true }
        TimeField(R.string.settings_quiet_to, to) { picking = false }
        if (!hasRoom) SheetNote(R.string.settings_no_room)
        InkButton(
            stringResource(R.string.time_sheet_save),
            onClick = { close { onSave(changed) } },
            enabled = hasRoom && from != to,
            modifier = Modifier.fillMaxWidth()
        )
    }
    picking?.let { isFrom ->
        ClockDialog(
            if (isFrom) from else to,
            onPicked = { if (isFrom) from = it else to = it },
            onClose = { picking = null }
        )
    }
}

@Composable
private fun TimeField(@StringRes name: Int, time: LocalTime, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .field(colors.background, colors.outlineVariant)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(name),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondary,
            modifier = Modifier.weight(1f)
        )
        Text(
            rememberClockTime().format(time),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

/** Spec screen 52: a choice applies straight away. */
@Composable
private fun AppearanceDialog(
    appearance: Appearance,
    onChoose: (Appearance) -> Unit,
    onClose: () -> Unit
) {
    AppDialog(onDismiss = onClose, horizontalAlignment = Alignment.Start) {
        Text(
            stringResource(R.string.settings_appearance),
            style = MaterialTheme.typography.headlineSmall
        )
        Column(Modifier.selectableGroup()) {
            listOf(
                Appearance.SYSTEM to R.string.settings_appearance_system_default,
                Appearance.LIGHT to R.string.settings_appearance_light,
                Appearance.DARK to R.string.settings_appearance_dark
            ).forEach { (option, name) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(option == appearance, role = Role.RadioButton) {
                            onClose()
                            onChoose(option)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(15.dp)
                ) {
                    Radio(option == appearance)
                    Text(stringResource(name), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) {
            Text(
                stringResource(android.R.string.cancel),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
