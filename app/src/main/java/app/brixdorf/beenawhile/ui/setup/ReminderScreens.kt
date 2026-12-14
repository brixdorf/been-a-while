// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.setup

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimeInputDefaults
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.TimePickerDialogDefaults
import androidx.compose.material3.TimePickerDisplayMode
import androidx.compose.material3.isInputValid
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.reminders.ChosenTime
import app.brixdorf.beenawhile.reminders.ReminderSettings
import app.brixdorf.beenawhile.reminders.ReminderStyle
import app.brixdorf.beenawhile.reminders.TimeOfDay
import app.brixdorf.beenawhile.reminders.chosenTimeOrder
import app.brixdorf.beenawhile.ui.components.AppSheet
import app.brixdorf.beenawhile.ui.components.BackButton
import app.brixdorf.beenawhile.ui.components.BadgeRing
import app.brixdorf.beenawhile.ui.components.CircledHeading
import app.brixdorf.beenawhile.ui.components.InkButton
import app.brixdorf.beenawhile.ui.components.ListCard
import app.brixdorf.beenawhile.ui.components.PenLinkButton
import app.brixdorf.beenawhile.ui.components.PenNoteText
import app.brixdorf.beenawhile.ui.components.PeopleCircle
import app.brixdorf.beenawhile.ui.components.SoftButton
import app.brixdorf.beenawhile.ui.components.drawPenStroke
import app.brixdorf.beenawhile.ui.components.foldIn
import app.brixdorf.beenawhile.ui.components.foldOut
import app.brixdorf.beenawhile.ui.components.rememberDrawIn
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import app.brixdorf.beenawhile.ui.theme.Pen
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch

/** The week as the app shows it: Monday to Sunday. */
private val week = DayOfWeek.entries

/** A clock time in the phone's style, from a skeleton for 12 hours and one for 24. */
@Composable
internal fun rememberTimeFormat(twelve: String, twentyFour: String): DateTimeFormatter {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val skeleton = if (DateFormat.is24HourFormat(context)) twentyFour else twelve
    return remember(locale, skeleton) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
    }
}

/** "7:30 PM", or "19:30" on phones set to 24 hours. */
@Composable
internal fun rememberClockTime() = rememberTimeFormat("hm", "Hm")

@Composable
private fun locale(): Locale = LocalConfiguration.current.locales[0]

/** Spec screens 10 to 15: setup step 2, how reminders are timed. */
@Composable
fun RemindersScreen(
    state: RemindersState,
    exactAsk: Boolean,
    onBack: () -> Unit,
    onStyle: (ReminderStyle) -> Unit,
    onChangeTimesAWeek: (Int) -> Unit,
    onToggle: (TimeOfDay) -> Unit,
    onSaveTimes: (ChosenTime?, List<ChosenTime>) -> Unit,
    onDelete: (ChosenTime) -> Unit,
    onContinue: () -> Unit,
    onOpenExactSettings: () -> Unit,
    onSkipExact: () -> Unit,
    onCloseExact: () -> Unit
) {
    val settings = state.settings
    val choose = settings.style == ReminderStyle.CHOOSE
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    SetupFrame(
        bottom = {
            AnimatedVisibility(visible = choose, enter = foldIn(), exit = foldOut()) {
                val count = settings.chosenTimes.size
                Text(
                    pluralStringResource(R.plurals.reminders_a_week, count, count),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            InkButton(
                stringResource(R.string.continue_button),
                onClick = onContinue,
                enabled = !choose || settings.chosenTimes.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            )
        }
    ) {
        BackButton(onClick = onBack)
        Text(
            stringResource(R.string.reminders_title),
            style = MaterialTheme.typography.headlineSmall
        )
        StyleSwitch(settings.style, onStyle)
        AnimatedContent(
            targetState = settings.style,
            transitionSpec = {
                fadeIn(effects) togetherWith fadeOut(effects) using SizeTransform(clip = false)
            },
            label = "reminder style"
        ) { style ->
            Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                when (style) {
                    ReminderStyle.SURPRISE -> SurpriseMe(
                        state,
                        onChangeTimesAWeek,
                        onToggle
                    )

                    ReminderStyle.CHOOSE -> {
                        ChosenTimes(settings, onSaveTimes, onDelete)
                        Box(
                            Modifier.fillMaxWidth().padding(top = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            PenNoteText(stringResource(R.string.reminders_choose_note))
                        }
                    }
                }
            }
        }
    }

    if (exactAsk) ExactAskSheet(onOpenExactSettings, onSkipExact, onCloseExact)
}

/** The add or edit sheet, for [original], or for a new time when it is null. */
private class TimeSheet(val original: ChosenTime?)

/** Surprise me or I choose, as two halves of a rounded track (the spec's "seg"). */
@Composable
private fun StyleSwitch(style: ReminderStyle, onStyle: (ReminderStyle) -> Unit) {
    val extra = BeenAWhileTheme.extraColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(extra.track, RoundedCornerShape(20.dp))
            .padding(5.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        listOf(
            Triple(
                ReminderStyle.SURPRISE,
                R.string.reminders_surprise,
                R.drawable.ic_arrows_shuffle
            ),
            Triple(ReminderStyle.CHOOSE, R.string.reminders_choose, R.drawable.ic_calendar_event)
        ).forEach { (option, label, icon) ->
            val selected = option == style
            val fill by animateFloatAsState(
                if (selected) 1f else 0f,
                MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "segment"
            )
            val colors = MaterialTheme.colorScheme
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(extra.switchOn.copy(alpha = fill))
                    .selectable(selected, role = Role.Tab, onClick = { onStyle(option) })
                    .padding(horizontal = 8.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val color = if (selected) extra.onSwitchOn else colors.secondary
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    stringResource(label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
        }
    }
}

/** Spec screen 10. */
@Composable
private fun SurpriseMe(
    state: RemindersState,
    onChangeTimesAWeek: (Int) -> Unit,
    onToggle: (TimeOfDay) -> Unit
) {
    val settings = state.settings
    TimesAWeek(settings.timesAWeek, onChangeTimesAWeek)
    TimesOfDay(settings.timesOfDay, onToggle)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            painterResource(R.drawable.ic_moon_stars),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            stringResource(R.string.reminders_quiet),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary
        )
    }
}

/** The times of day Surprise me picks from, as chips. */
@Composable
internal fun TimesOfDay(chosen: Set<TimeOfDay>, onToggle: (TimeOfDay) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        TimeOfDay.entries.forEach { TimeOfDayChip(it, it in chosen, onToggle) }
    }
}

@get:StringRes
internal val TimeOfDay.label: Int
    get() = when (this) {
        TimeOfDay.MORNINGS -> R.string.reminders_mornings
        TimeOfDay.AFTERNOON -> R.string.reminders_afternoon
        TimeOfDay.EVENINGS -> R.string.reminders_evenings
    }

@get:DrawableRes
internal val TimeOfDay.icon: Int
    get() = when (this) {
        TimeOfDay.MORNINGS -> R.drawable.ic_sun
        TimeOfDay.AFTERNOON -> R.drawable.ic_coffee
        TimeOfDay.EVENINGS -> R.drawable.ic_sunset_2
    }

/** "8 to 11 AM", or "08:00 to 11:00" on phones set to 24 hours. Both ends share AM or PM. */
@Composable
private fun TimeOfDay.hours(): String {
    val clock = rememberClockTime()
    if (DateFormat.is24HourFormat(LocalContext.current)) {
        return stringResource(R.string.reminders_slot_hours, clock.format(start), clock.format(end))
    }
    val hour = rememberTimeFormat("h", "H")
    return stringResource(
        R.string.reminders_slot_hours,
        DateTimeFormatter.ofPattern("h", locale()).format(start),
        (if (end.minute == 0) hour else clock).format(end)
    )
}

/** A paper card with a hairline (the spec's freq, week and slots). */
@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = BeenAWhileTheme.extraColors.card,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content
    )
}

@Composable
internal fun TimesAWeek(times: Int, onChange: (Int) -> Unit) {
    Card {
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 13.dp, top = 13.dp, bottom = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(Modifier.weight(1f)) {
                Text(
                    "$times",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.alignByBaseline()
                )
                Text(
                    pluralStringResource(R.plurals.reminders_times_a_week, times),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.alignByBaseline().padding(start = 5.dp)
                )
            }
            RoundButton(R.drawable.ic_minus, R.string.reminders_fewer, times > 1) { onChange(-1) }
            Spacer(Modifier.width(8.dp))
            RoundButton(R.drawable.ic_plus, R.string.reminders_more, times < 7) { onChange(1) }
        }
    }
}

@Composable
private fun RoundButton(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = colors.background,
        border = BorderStroke(1.5.dp, colors.outlineVariant),
        modifier = Modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painterResource(icon),
                contentDescription = stringResource(label),
                tint = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.38f),
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun TimeOfDayChip(timeOfDay: TimeOfDay, selected: Boolean, onToggle: (TimeOfDay) -> Unit) {
    val extra = BeenAWhileTheme.extraColors
    val colors = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = { onToggle(timeOfDay) },
        label = {
            Text(
                stringResource(timeOfDay.label),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold
            )
        },
        leadingIcon = {
            Icon(
                painterResource(timeOfDay.icon),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = extra.card,
            labelColor = colors.onSurface,
            iconColor = colors.onSurface,
            selectedContainerColor = extra.avatars[0],
            selectedLabelColor = extra.onTile,
            selectedLeadingIconColor = extra.onTile
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = colors.outlineVariant,
            selectedBorderColor = extra.skyDeep,
            borderWidth = 1.5.dp,
            selectedBorderWidth = 1.5.dp
        )
    )
}

/** Spec screens 11 and 44: the user's own times, with the sheet that adds or changes one. */
@Composable
internal fun ChosenTimes(
    settings: ReminderSettings,
    onSaveTimes: (ChosenTime?, List<ChosenTime>) -> Unit,
    onDelete: (ChosenTime) -> Unit
) {
    // Null: no sheet. A sheet with no time in it adds one.
    var editing by remember { mutableStateOf<TimeSheet?>(null) }
    ListCard {
        Column {
            Slots(
                settings.chosenTimes,
                settings::isQuiet,
                onEdit = { editing = TimeSheet(it) }
            )
            AddTimeRow(
                onAdd = { editing = TimeSheet(null) },
                divider = settings.chosenTimes.isNotEmpty()
            )
        }
    }
    editing?.let { sheet ->
        TimeSheet(
            original = sheet.original,
            onClose = { editing = null },
            onSave = { added -> onSaveTimes(sheet.original, added) },
            onDelete = { sheet.original?.let(onDelete) }
        )
    }
}

/**
 * The times, in week order. One taken away stays until it has folded away; a new one folds
 * in at its place.
 */
@Composable
private fun Slots(
    times: List<ChosenTime>,
    isQuiet: (ChosenTime) -> Boolean,
    onEdit: (ChosenTime) -> Unit
) {
    val rows = remember { mutableStateListOf(*times.toTypedArray()) }
    val current by rememberUpdatedState(times)
    LaunchedEffect(times) {
        val merged = (rows + times).distinct().sortedWith(chosenTimeOrder)
        rows.clear()
        rows.addAll(merged)
    }
    val colors = MaterialTheme.colorScheme
    rows.forEachIndexed { index, time ->
        key(time) {
            val visible = remember { MutableTransitionState(time in times) }
            visible.targetState = time in times
            AnimatedVisibility(visibleState = visible, enter = foldIn(), exit = foldOut()) {
                DisposableEffect(Unit) {
                    onDispose { if (time !in current) rows.remove(time) }
                }
                Box(
                    Modifier.drawBehind {
                        if (index > 0) {
                            drawLine(
                                colors.outlineVariant,
                                Offset.Zero,
                                Offset(size.width, 0f),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                    }
                ) {
                    SlotRow(
                        time,
                        colorIndex = times.indexOf(time).coerceAtLeast(0),
                        quiet = isQuiet(time),
                        onEdit
                    )
                }
            }
        }
    }
}

@Composable
private fun SlotRow(
    time: ChosenTime,
    colorIndex: Int,
    quiet: Boolean,
    onEdit: (ChosenTime) -> Unit
) {
    val extra = BeenAWhileTheme.extraColors
    val locale = locale()
    val shownTime = time.slot?.let { stringResource(it.label) }
        ?: rememberClockTime().format(time.time)
    Row(
        modifier = Modifier.padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        Box(
            modifier = Modifier
                .size(51.dp)
                .background(
                    extra.avatars[colorIndex % extra.avatars.size],
                    RoundedCornerShape(18.dp)
                )
                .semantics { contentDescription = time.day.getDisplayName(TextStyle.FULL, locale) },
            contentAlignment = Alignment.Center
        ) {
            Text(
                time.day.getDisplayName(TextStyle.SHORT, locale),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = MaterialTheme.typography.headlineSmall.fontFamily
                ),
                fontWeight = FontWeight.Bold,
                color = extra.onTile
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                shownTime,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MaterialTheme.typography.headlineSmall.fontFamily
                ),
                fontWeight = FontWeight.Bold
            )
            time.slot?.let {
                Text(
                    it.hours(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (time.note.isNotBlank()) {
                Text(
                    time.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (quiet) {
                Text(
                    stringResource(R.string.reminders_in_quiet_hours),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(onClick = { onEdit(time) }) {
            Icon(
                painterResource(R.drawable.ic_pencil),
                contentDescription = stringResource(
                    R.string.reminders_edit,
                    "${time.day.getDisplayName(TextStyle.FULL, locale)} $shownTime"
                ),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun AddTimeRow(onAdd: () -> Unit, divider: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                if (divider) {
                    drawLine(
                        colors.outlineVariant,
                        Offset.Zero,
                        Offset(size.width, 0f),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
            .clickable(role = Role.Button, onClick = onAdd)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        Box(
            modifier = Modifier.size(51.dp).drawBehind {
                val width = 1.5.dp.toPx()
                drawRoundRect(
                    colors.onSurfaceVariant,
                    topLeft = Offset(width / 2, width / 2),
                    size = Size(size.width - width, size.height - width),
                    cornerRadius = CornerRadius(18.dp.toPx()),
                    style = Stroke(
                        width,
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(5.dp.toPx(), 4.dp.toPx())
                        )
                    )
                )
            },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(R.drawable.ic_plus),
                contentDescription = null,
                tint = colors.secondary,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            stringResource(R.string.reminders_add_time),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = colors.secondary
        )
    }
}

/** An uppercase label above a field (the spec's "lab"). */
@Composable
internal fun FieldLabel(@StringRes text: Int) {
    Text(
        stringResource(text).uppercase(locale()),
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.1.em),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** A field on chalk with a hairline (the spec's "field"). */
internal fun Modifier.field(color: Color, hair: Color) = this
    .fillMaxWidth()
    .heightIn(min = 48.dp)
    .clip(RoundedCornerShape(18.dp))
    .background(color)
    .border(1.dp, hair, RoundedCornerShape(18.dp))

/** Spec screens 12 and 14: a time to add, or [original] to change or delete. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeSheet(
    original: ChosenTime?,
    onClose: () -> Unit,
    onSave: (List<ChosenTime>) -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val clock = rememberClockTime()
    var days by rememberSaveable { mutableStateOf(listOfNotNull(original?.day)) }
    var time by rememberSaveable {
        mutableStateOf(original?.takeIf { it.slot == null }?.time ?: LocalTime.of(19, 0))
    }
    // Null: the exact time.
    var slot by rememberSaveable { mutableStateOf(original?.slot) }
    var note by rememberSaveable { mutableStateOf(original?.note.orEmpty()) }
    var picking by rememberSaveable { mutableStateOf(false) }

    fun close(then: () -> Unit = {}) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            then()
            onClose()
        }
    }

    AppSheet(sheetState, onDismiss = onClose) {
        Text(
            stringResource(
                if (original ==
                    null
                ) {
                    R.string.time_sheet_add_title
                } else {
                    R.string.time_sheet_edit_title
                }
            ),
            style = MaterialTheme.typography.headlineSmall
        )
        FieldLabel(R.string.time_sheet_days)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            week.forEach { day ->
                DayToggle(day, day in days) { on ->
                    days = if (on) days + day else days - day
                }
            }
        }
        FieldLabel(R.string.time_sheet_time)
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TimeOption(
                selected = slot == null,
                onClick = { picking = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        clock.format(time),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        painterResource(R.drawable.ic_clock),
                        contentDescription = null,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
            val slots: @Composable (Modifier) -> Unit = { modifier ->
                TimeOfDay.entries.forEach {
                    TimeOption(slot == it, onClick = { slot = it }, modifier) { SlotOption(it) }
                }
            }
            if (LocalDensity.current.fontScale >= 1.5f) {
                // Side by side, the names wouldn't fit on a line.
                slots(Modifier.fillMaxWidth())
            } else {
                Row(
                    modifier = Modifier.height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) { slots(Modifier.weight(1f).fillMaxHeight()) }
            }
        }
        FieldLabel(R.string.time_sheet_note)
        BasicTextField(
            value = note,
            onValueChange = { note = it },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.tertiary),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done
            ),
            modifier = Modifier.field(colors.background, colors.outlineVariant),
            decorationBox = { field ->
                Box(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (note.isEmpty()) {
                        Text(
                            stringResource(R.string.time_sheet_note_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.secondary
                        )
                    }
                    field()
                }
            }
        )
        val save = {
            close { onSave(days.map { ChosenTime(it, slot?.start ?: time, note.trim(), slot) }) }
        }
        if (original == null) {
            InkButton(
                stringResource(R.string.time_sheet_add),
                onClick = save,
                enabled = days.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )
        } else {
            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SoftButton(
                    stringResource(R.string.time_sheet_delete),
                    onClick = { close(onDelete) },
                    icon = R.drawable.ic_trash,
                    modifier = Modifier.weight(1f)
                )
                InkButton(
                    stringResource(R.string.time_sheet_save),
                    onClick = save,
                    enabled = days.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (picking) {
        ClockDialog(
            time,
            onPicked = {
                time = it
                slot = null
            },
            onClose = { picking = false }
        )
    }
}

/** A way to set the time in the sheet: filled with sky when it is the one used, as the chips. */
@Composable
private fun TimeOption(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val extra = BeenAWhileTheme.extraColors
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) extra.avatars[0] else colors.background,
        contentColor = if (selected) extra.onTile else colors.onSurface,
        border = BorderStroke(1.5.dp, if (selected) extra.skyDeep else colors.outlineVariant),
        modifier = modifier.heightIn(min = 48.dp).semantics { role = Role.RadioButton },
        content = content
    )
}

/** A time slot's icon, name and hours. */
@Composable
private fun SlotOption(slot: TimeOfDay) {
    Column(
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
    ) {
        Icon(
            painterResource(slot.icon),
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Text(
            stringResource(slot.label),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            slot.hours(),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
    }
}

/** One day in the sheet's row: a circle, filled with ink when ticked. */
@Composable
private fun DayToggle(day: DayOfWeek, on: Boolean, onChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val locale = locale()
    val fill by animateFloatAsState(
        if (on) 1f else 0f,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "day"
    )
    Box(
        modifier = Modifier
            .size(48.dp)
            .toggleable(on, role = Role.Checkbox, onValueChange = onChange)
            .semantics { contentDescription = day.getDisplayName(TextStyle.FULL, locale) },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(41.dp)
                .border(1.5.dp, if (on) colors.onSurface else colors.outlineVariant, CircleShape)
                .background(colors.onSurface.copy(alpha = fill), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                day.getDisplayName(TextStyle.NARROW, locale),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (on) colors.background else colors.secondary
            )
        }
    }
}

/** Spec screen 13: Material's own time picker, in the app's colours. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClockDialog(time: LocalTime, onPicked: (LocalTime) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val extra = BeenAWhileTheme.extraColors
    val colors = MaterialTheme.colorScheme
    val state = rememberTimePickerState(
        initialHour = time.hour,
        initialMinute = time.minute,
        is24Hour = DateFormat.is24HourFormat(context)
    )
    // Kept as true or false: Android can't store Material's mode type when saving state.
    var typing by rememberSaveable { mutableStateOf(false) }
    val mode = if (typing) TimePickerDisplayMode.Input else TimePickerDisplayMode.Picker
    TimePickerDialog(
        onDismissRequest = onClose,
        title = { TimePickerDialogDefaults.Title(displayMode = mode) },
        confirmButton = {
            TextButton(
                enabled = state.isInputValid,
                onClick = {
                    onPicked(LocalTime.of(state.hour, state.minute))
                    onClose()
                }
            ) {
                Text(stringResource(android.R.string.ok), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onClose) {
                Text(stringResource(android.R.string.cancel), fontWeight = FontWeight.Bold)
            }
        },
        modeToggleButton = {
            TimePickerDialogDefaults.DisplayModeToggle(
                onDisplayModeChange = { typing = !typing },
                displayMode = mode
            )
        },
        containerColor = colors.surfaceContainerHigh
    ) {
        val pickerColors = TimePickerDefaults.colors(
            clockDialColor = extra.track,
            clockDialSelectedContentColor = colors.background,
            clockDialContentColor = colors.onSurface,
            selectorColor = colors.onSurface,
            containerColor = colors.surfaceContainerHigh,
            periodSelectorBorderColor = colors.outlineVariant,
            periodSelectorSelectedContainerColor = extra.avatars[3],
            periodSelectorContainerColor = Color.Transparent,
            periodSelectorSelectedContentColor = extra.onTile,
            periodSelectorContentColor = colors.secondary,
            timeSelectorSelectedContainerColor = extra.avatars[0],
            timeSelectorContainerColor = extra.track,
            timeSelectorSelectedContentColor = extra.onTile,
            timeSelectorContentColor = colors.onSurface
        )
        if (mode == TimePickerDisplayMode.Picker) {
            TimePicker(state, colors = pickerColors)
        } else {
            TimeInput(
                state,
                colors = TimeInputDefaults.colors(
                    containerColor = colors.surfaceContainerHigh,
                    periodSelectorBorderColor = colors.outlineVariant,
                    periodSelectorSelectedContainerColor = extra.avatars[3],
                    periodSelectorContainerColor = Color.Transparent,
                    periodSelectorSelectedContentColor = extra.onTile,
                    periodSelectorContentColor = colors.secondary
                )
            )
        }
    }
}

/** Spec screen 15: asks for exact alarms, on Android 14 and newer when they're off. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExactAskSheet(onOpenSettings: () -> Unit, onSkip: () -> Unit, onClose: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    fun close(then: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion { then() }
    }

    AppSheet(sheetState, onDismiss = onClose) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            RingedBadge(R.drawable.ic_alarm)
            Text(
                stringResource(R.string.exact_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Text(
                stringResource(R.string.exact_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center
            )
            InkButton(
                stringResource(R.string.exact_open_settings),
                onClick = { close(onOpenSettings) },
                modifier = Modifier.fillMaxWidth()
            )
            PenLinkButton(stringResource(R.string.not_now), onClick = { close(onSkip) })
        }
    }
}

/** A butter circle with [icon], and a pen ring drawn around it (the spec's "badge2"). */
@Composable
internal fun RingedBadge(@DrawableRes icon: Int) {
    val extra = BeenAWhileTheme.extraColors
    val pen = MaterialTheme.colorScheme.tertiary
    val ringDrawn = rememberDrawIn()
    Box(
        modifier = Modifier
            .padding(12.dp)
            .size(82.dp)
            .drawBehind {
                val reach = 11.5.dp.toPx()
                drawPenStroke(
                    BadgeRing,
                    Rect(-reach, -reach, size.width + reach, size.height + reach),
                    pen,
                    ringDrawn.value
                )
            }
            .background(extra.butter, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = extra.onTile,
            modifier = Modifier.size(38.dp)
        )
    }
}

/** Spec screen 17: setup step 3, before Android asks to allow notifications. */
@Composable
fun NotificationsAskScreen(onBack: () -> Unit, onAllow: () -> Unit, onNotNow: () -> Unit) {
    SetupFrame(
        bottom = {
            InkButton(
                stringResource(R.string.notifications_allow),
                onClick = onAllow,
                icon = R.drawable.ic_bell_ringing,
                modifier = Modifier.fillMaxWidth()
            )
            PenLinkButton(stringResource(R.string.not_now), onClick = onNotNow)
        }
    ) {
        BackButton(onClick = onBack)
        CircledHeading(
            start = stringResource(R.string.notifications_title_start),
            circled = stringResource(R.string.notifications_title_circled),
            end = stringResource(R.string.notifications_title_end),
            stroke = PeopleCircle,
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            stringResource(R.string.notifications_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary
        )
        Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
            SampleNotification(stringResource(R.string.reminder_text))
            SampleNotification(
                stringResource(R.string.notifications_sample),
                Modifier.alpha(0.75f).scale(0.96f)
            )
        }
    }
}

/** A made-up reminder, drawn as Android shows it: the app's icon on pen blue, name, text. */
@Composable
private fun SampleNotification(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = BeenAWhileTheme.extraColors.card,
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            Box(
                modifier = Modifier.size(38.dp).background(Pen, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_notification),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column {
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun RemindersPreview() {
    BeenAWhileTheme {
        Surface {
            RemindersScreen(
                state = RemindersState(ReminderSettings()),
                exactAsk = false,
                onBack = {},
                onStyle = {},
                onChangeTimesAWeek = {},
                onToggle = {},
                onSaveTimes = { _, _ -> },
                onDelete = {},
                onContinue = {},
                onOpenExactSettings = {},
                onSkipExact = {},
                onCloseExact = {}
            )
        }
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NotificationsAskPreview() {
    BeenAWhileTheme { Surface { NotificationsAskScreen(onBack = {}, onAllow = {}, onNotNow = {}) } }
}
