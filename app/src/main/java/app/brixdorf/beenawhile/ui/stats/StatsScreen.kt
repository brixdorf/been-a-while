// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.stats

import android.content.pm.ApplicationInfo
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.ui.components.Avatar
import app.brixdorf.beenawhile.ui.components.ListCard
import app.brixdorf.beenawhile.ui.components.PenLinkButton
import app.brixdorf.beenawhile.ui.components.PenWriting
import app.brixdorf.beenawhile.ui.people.PersonRow
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import app.brixdorf.beenawhile.ui.theme.Pen
import app.brixdorf.beenawhile.ui.theme.PenNote
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * Spec screens 37 to 40. [onCallOne] switches to Today. [onMilestone]: debug app only, a long
 * press on the title shows the 50 milestone.
 */
@Composable
fun StatsRoute(onCallOne: () -> Unit, onMilestone: () -> Unit) {
    val viewModel: StatsViewModel = viewModel(factory = StatsViewModel.Factory)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val debuggable = remember(context) {
        context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    }
    state?.let {
        StatsScreen(
            state = it,
            onShowMonth = viewModel::showMonth,
            onCallOne = onCallOne,
            onTitleLongPress = if (debuggable) {
                {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onMilestone()
                }
            } else {
                null
            }
        )
    }
}

private enum class StatsTab(val label: Int) {
    Month(R.string.stats_tab_month),
    Circle(R.string.stats_tab_circle),
    Year(R.string.stats_tab_year)
}

/** What one tab shows, kept with its own state so a tab fading out keeps its numbers. */
private data class TabPage(val tab: StatsTab, val state: StatsState.Ready)

@Composable
fun StatsScreen(
    state: StatsState,
    onShowMonth: (YearMonth) -> Unit,
    onCallOne: () -> Unit,
    modifier: Modifier = Modifier,
    onTitleLongPress: (() -> Unit)? = null,
    startTab: Int = 0
) {
    var tabIndex by rememberSaveable { mutableIntStateOf(startTab) }
    val tab = StatsTab.entries[tabIndex]
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp, top = 16.dp)
    ) {
        when (state) {
            StatsState.DayOne -> DayOne(onTitleLongPress)

            is StatsState.Ready -> {
                val month = state.month
                Header(
                    title = when (tab) {
                        StatsTab.Month -> monthName(month.month, state.year.year)
                        StatsTab.Circle -> stringResource(R.string.stats_tab_circle)
                        StatsTab.Year -> "${state.year.year}"
                    },
                    onLongPress = onTitleLongPress
                ) {
                    if (tab == StatsTab.Month) MonthSwitch(month, onShowMonth)
                }
                Tabs(tab, onSelect = { tabIndex = it.ordinal })
                val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                AnimatedContent(
                    targetState = TabPage(tab, state),
                    transitionSpec = { fadeIn(effects) togetherWith fadeOut(effects) },
                    contentKey = { it.tab to it.state.month.month },
                    modifier = Modifier.weight(1f),
                    label = "stats tab"
                ) { page ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 13.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        when (page.tab) {
                            StatsTab.Month -> MonthTab(page.state.month, onCallOne)
                            StatsTab.Circle -> CircleTab(page.state.circle)
                            StatsTab.Year -> YearTab(page.state.year)
                        }
                    }
                }
            }
        }
    }
}

/** The tab's title, with a long press in the debug app, and [end] on the right. */
@Composable
private fun Header(
    title: String,
    onLongPress: (() -> Unit)?,
    end: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(bottom = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Crossfade(
            title,
            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            modifier = Modifier.weight(1f),
            label = "title"
        ) {
            Text(
                it,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier
                    .semantics { heading() }
                    .then(
                        if (onLongPress == null) {
                            Modifier
                        } else {
                            Modifier.pointerInput(onLongPress) {
                                detectTapGestures(onLongPress = { onLongPress() })
                            }
                        }
                    )
            )
        }
        end()
    }
}

/** ‹ to the month before, back to the first; › forward, up to this month. */
@Composable
private fun MonthSwitch(month: MonthStats, onShowMonth: (YearMonth) -> Unit) {
    listOfNotNull(
        month.previous?.let { it to R.string.stats_previous },
        month.next?.let { it to R.string.stats_next }
    ).forEach { (target, label) ->
        val full = target.month.getDisplayName(TextStyle.FULL_STANDALONE, locale())
        TextButton(
            onClick = { onShowMonth(target) },
            modifier = Modifier.semantics { contentDescription = full }
        ) {
            Text(
                stringResource(
                    label,
                    target.month.getDisplayName(TextStyle.SHORT_STANDALONE, locale())
                ),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/** The month's name, with its year when it isn't [thisYear]'s. */
@Composable
private fun monthName(month: YearMonth, thisYear: Int): String {
    val name = month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale())
    return if (month.year == thisYear) name else "$name ${month.year}"
}

/** The three tabs, on the track, the chosen one raised like the setup's switch. */
@Composable
private fun Tabs(current: StatsTab, onSelect: (StatsTab) -> Unit) {
    val extra = BeenAWhileTheme.extraColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(extra.track, RoundedCornerShape(18.dp))
            .padding(5.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        StatsTab.entries.forEach { tab ->
            val selected = tab == current
            val fill by animateFloatAsState(
                if (selected) 1f else 0f,
                MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "tab"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .background(extra.switchOn.copy(alpha = fill), RoundedCornerShape(13.dp))
                    .selectable(selected, role = Role.Tab, onClick = { onSelect(tab) })
                    .padding(horizontal = 4.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(tab.label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (selected) extra.onSwitchOn else MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** Spec screen 40, until the first reach-out. */
@Composable
private fun ColumnScope.DayOne(onTitleLongPress: (() -> Unit)?) {
    Header(stringResource(R.string.stats_title), onTitleLongPress)
    Column(
        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painterResource(R.drawable.illustration_empty_stats),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().height(166.dp).padding(bottom = 8.dp)
        )
        Text(
            stringResource(R.string.stats_day_one_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Text(
            stringResource(R.string.stats_day_one_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center
        )
        // Keeps the words a little above the middle, as in the spec.
        Spacer(Modifier.height(48.dp))
    }
}

// Spec screen 37

@Composable
private fun MonthTab(month: MonthStats, onCallOne: () -> Unit) {
    HeroTile(
        note = if (month.best) {
            {
                PenWriting(
                    stringResource(R.string.stats_best_month),
                    style = PenNote.copy(fontSize = 24.sp, lineHeight = 28.sp),
                    // Pen blue on the pastel in both modes, as in the spec.
                    color = Pen,
                    // Where the spec puts it, less the writing's own 12dp room at each side.
                    modifier = Modifier.padding(start = 111.dp, top = 13.dp).rotate(-5f)
                )
            }
        } else {
            null
        }
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                BigNumber(month.count)
                Caption(
                    if (month.upFrom != null) {
                        pluralStringResource(
                            R.plurals.stats_reach_outs_up_from,
                            month.count,
                            month.upFrom
                        )
                    } else {
                        pluralStringResource(R.plurals.stats_reach_outs, month.count)
                    }
                )
            }
            MonthBars(
                month.bars.map { BarData(it.month, it.count, current = it.month == month.month) },
                maxHeight = 77.dp,
                spacing = 6.dp
            )
        }
    }
    val everyone = month.reached + month.notReached
    if (everyone.isNotEmpty()) {
        LineTile {
            Text(
                boldFromTo(
                    pluralStringResource(
                        R.plurals.stats_reached,
                        everyone.size,
                        month.reached.size,
                        everyone.size
                    ),
                    "${month.reached.size}",
                    "${everyone.size}"
                ),
                style = MaterialTheme.typography.labelLarge
            )
            FlowRow(
                // Nine fit one row on a 411dp wide phone, as in the spec.
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 5.dp).clearAndSetSemantics {}
            ) {
                month.reached.forEach { SmallAvatar(it) }
                month.notReached.forEach { GhostAvatar(it) }
            }
            if (month.showNotYet && month.notReached.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(
                            R.string.stats_not_yet,
                            names(month.notReached.map { it.shortName })
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    PenLinkButton(
                        stringResource(R.string.stats_call_one),
                        onClick = onCallOne,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
    val extra = BeenAWhileTheme.extraColors
    Duo(
        first = month.usual?.let { usual ->
            {
                PastelTile(extra.butter) {
                    Icon(
                        painterResource(usual.part.icon),
                        contentDescription = null,
                        tint = extra.onTile,
                        modifier = Modifier.size(33.dp)
                    )
                    Caption(
                        stringResource(R.string.stats_usually_on) + "\n" +
                            stringResource(usual.label),
                        color = extra.onTile
                    )
                }
            }
        },
        second = {
            PastelTile(extra.mint) {
                val calls = pluralStringResource(R.plurals.stats_calls, month.calls, month.calls)
                val whatsApp = pluralStringResource(
                    R.plurals.stats_on_whatsapp,
                    month.whatsApp,
                    month.whatsApp
                )
                Caption("$calls\n$whatsApp", color = extra.onTile)
                CallsBar(
                    month.calls,
                    month.whatsApp,
                    stringResource(R.string.stats_calls_and_whatsapp, calls, whatsApp)
                )
            }
        }
    )
}

private val DayPart.icon: Int
    @DrawableRes get() = when (this) {
        DayPart.MORNINGS -> R.drawable.ic_sun
        DayPart.AFTERNOONS -> R.drawable.ic_coffee
        DayPart.EVENINGS -> R.drawable.ic_moon_stars
    }

private val UsualTime.label: Int
    get() = if (weekends) {
        when (part) {
            DayPart.MORNINGS -> R.string.stats_usual_weekend_mornings
            DayPart.AFTERNOONS -> R.string.stats_usual_weekend_afternoons
            DayPart.EVENINGS -> R.string.stats_usual_weekend_evenings
        }
    } else {
        when (part) {
            DayPart.MORNINGS -> R.string.stats_usual_weekday_mornings
            DayPart.AFTERNOONS -> R.string.stats_usual_weekday_afternoons
            DayPart.EVENINGS -> R.string.stats_usual_weekday_evenings
        }
    }

/** Calls in ink and WhatsApp in mint, side by side in one rounded bar. */
@Composable
private fun CallsBar(calls: Int, whatsApp: Int, description: String) {
    val extra = BeenAWhileTheme.extraColors
    Row(
        modifier = Modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .height(13.dp)
            .background(extra.onTile.copy(alpha = 0.18f), CircleShape)
            .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        val shape = CircleShape
        if (calls > 0) {
            Box(Modifier.weight(calls.toFloat()).fillMaxHeight().background(extra.onTile, shape))
        }
        if (whatsApp > 0) {
            Box(
                Modifier.weight(
                    whatsApp.toFloat()
                ).fillMaxHeight().background(extra.mintDeep, shape)
            )
        }
    }
}

// Spec screen 38

@Composable
private fun CircleTab(circle: CircleStats) {
    LineTile(spacing = 13.dp) {
        Text(
            stringResource(R.string.stats_since_you_started).uppercase(locale()),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.08.em),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val most = circle.bars.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            circle.bars.forEach { CircleBarRow(it, it.count.toFloat() / most) }
        }
    }
    val extra = BeenAWhileTheme.extraColors
    Duo(
        first = circle.drifting.takeIf { it.isNotEmpty() }?.let { drifting ->
            {
                PastelTile(extra.peach) {
                    val label = stringResource(R.string.stats_drifting_label)
                    val rest = stringResource(
                        R.string.stats_drifting,
                        names(drifting.map { it.shortName })
                    )
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) {
                                append(label)
                            }
                            append(" ")
                            append(rest)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = extra.onTile
                    )
                }
            }
        },
        second = circle.longestGap?.let { gap ->
            {
                PastelTile(extra.sky) {
                    NumberWithUnit(gap, pluralStringResource(R.plurals.stats_days, gap))
                    Caption(stringResource(R.string.stats_longest_gap))
                }
            }
        }
    )
}

/** One person: their picture, first name, and a bar as long as their share of the most. */
@Composable
private fun CircleBarRow(bar: CircleBar, share: Float) {
    val extra = BeenAWhileTheme.extraColors
    val colors = MaterialTheme.colorScheme
    val drifting = bar.driftingDays != null
    val since = bar.driftingDays?.let { pluralStringResource(R.plurals.stats_days_since, it, it) }
    val description = listOfNotNull(
        bar.person.displayName,
        "${bar.count}",
        since
    ).joinToString(", ")
    Row(
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = description
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SmallAvatar(bar.person)
        Text(
            bar.person.shortName,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = if (drifting) colors.onSurfaceVariant else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(79.dp)
        )
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // The bar takes its share of the room the number and tag leave.
            if (share > 0f) {
                Box(
                    Modifier
                        .weight(share)
                        .height(15.dp)
                        .background(
                            if (drifting) {
                                colors.onSurfaceVariant.copy(
                                    alpha = 0.45f
                                )
                            } else {
                                extra.circleBar
                            },
                            RoundedCornerShape(topEnd = 5.dp, bottomEnd = 5.dp)
                        )
                )
            }
            Text(
                "${bar.count}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondary
            )
            since?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.onTile,
                    maxLines = 1,
                    modifier = Modifier
                        .background(extra.peach, CircleShape)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
            if (share < 1f) Spacer(Modifier.weight(1f - share))
        }
    }
}

// Spec screen 39

@Composable
private fun YearTab(year: YearStats) {
    HeroTile {
        BigNumber(year.total)
        Caption(
            if (year.startedIn != null) {
                pluralStringResource(
                    R.plurals.stats_this_year_since,
                    year.total,
                    year.startedIn.month.getDisplayName(
                        TextStyle.FULL_STANDALONE,
                        locale()
                    )
                )
            } else {
                pluralStringResource(R.plurals.stats_this_year, year.total)
            }
        )
        val thisMonth = year.bars.lastOrNull { !it.faint }?.month
        MonthBars(
            year.bars.map { BarData(it.month, it.count, it.month == thisMonth, it.faint) },
            maxHeight = 77.dp,
            spacing = 0.dp,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
        )
    }
    val extra = BeenAWhileTheme.extraColors
    Duo(
        first = year.best?.let { best ->
            {
                PastelTile(extra.butter) {
                    BigNumber(best.count, small = true)
                    Caption(
                        stringResource(
                            R.string.stats_best_month_in,
                            best.month.month.getDisplayName(
                                TextStyle.FULL_STANDALONE,
                                locale()
                            )
                        ),
                        color = extra.onTile
                    )
                }
            }
        },
        second = {
            PastelTile(extra.mint) {
                NumberWithUnit(year.reached, stringResource(R.string.stats_of, year.onList))
                Caption(stringResource(R.string.stats_reached_once), color = extra.onTile)
            }
        }
    )
}

// Shared parts

/**
 * The big tile in the spec's sky to mint to butter, with dark text in both modes, and a pen
 * [note] over its top left.
 */
@Composable
private fun HeroTile(
    note: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val extra = BeenAWhileTheme.extraColors
    val brush = Brush.linearGradient(
        0f to extra.sky,
        0.55f to extra.mint,
        1f to extra.butter,
        // The spec's 140 degrees: from the top left, a little steeper than the diagonal.
        start = Offset(0f, 0f),
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = extra.sky,
        contentColor = extra.onTile,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(Modifier.background(brush).semantics(mergeDescendants = true) {}) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 17.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                content = content
            )
            note?.invoke()
        }
    }
}

/** Paper with a hairline, as the spec's "tile line". */
@Composable
private fun LineTile(spacing: Dp = 5.dp, content: @Composable ColumnScope.() -> Unit) {
    ListCard {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 17.dp),
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = content
        )
    }
}

/** A pastel tile with dark text; its content is read out as one. */
@Composable
private fun PastelTile(color: Color, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = color,
        contentColor = BeenAWhileTheme.extraColors.onTile,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 18.dp, vertical = 17.dp)
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(5.dp),
            content = content
        )
    }
}

/** Two tiles side by side, as tall as each other; one alone takes the whole width. */
@Composable
private fun Duo(first: (@Composable () -> Unit)?, second: (@Composable () -> Unit)?) {
    val tiles = listOfNotNull(first, second)
    if (tiles.isEmpty()) return
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        tiles.forEach { Box(Modifier.weight(1f)) { it() } }
    }
}

@Composable
private fun BigNumber(number: Int, small: Boolean = false) {
    Text(
        "$number",
        style = if (small) {
            MaterialTheme.typography.headlineMedium
        } else {
            MaterialTheme.typography.displayMedium
        }
    )
}

/** A number, then [unit] in small after it, as in "61 days". */
@Composable
private fun NumberWithUnit(number: Int, unit: String) {
    val big = MaterialTheme.typography.headlineMedium
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Text("$number", style = big, modifier = Modifier.alignByBaseline())
        Text(
            unit,
            style = big.copy(fontSize = 14.sp, lineHeight = 20.sp),
            modifier = Modifier.alignByBaseline()
        )
    }
}

/** The small bold line on a tile; quieter unless [color] says otherwise. */
@Composable
private fun Caption(text: String, color: Color = BeenAWhileTheme.extraColors.onTileVariant) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Bold,
        color = color
    )
}

/** [text] with the part from [first] to the [last] after it in bold, as "7 of your 9". */
private fun boldFromTo(text: String, first: String, last: String) = buildAnnotatedString {
    val start = text.indexOf(first)
    val end = text.indexOf(last, start + first.length).let { if (it < 0) -1 else it + last.length }
    if (start < 0 || end < 0) {
        append(text)
    } else {
        append(text.substring(0, start))
        withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) {
            append(text.substring(start, end))
        }
        append(text.substring(end))
    }
}

/** The app's language, read so the screen follows a change of it. */
@Composable
@ReadOnlyComposable
private fun locale(): Locale = LocalConfiguration.current.locales[0]

/** First names joined as "Rohan and Neha", or "Sara, Rohan and Neha". */
@Composable
private fun names(names: List<String>): String {
    if (names.size == 1) return names.single()
    return stringResource(
        R.string.stats_and,
        names.dropLast(1).joinToString(stringResource(R.string.stats_list_separator)),
        names.last()
    )
}

/** One month's bar: [faint] before the start and after this month, [current] in ink. */
private data class BarData(
    val month: YearMonth,
    val count: Int,
    val current: Boolean,
    val faint: Boolean = false
)

/** Bars of reach-outs per month, the highest [maxHeight] tall, each over its month's letter. */
@Composable
private fun MonthBars(
    bars: List<BarData>,
    maxHeight: Dp,
    spacing: Dp,
    modifier: Modifier = Modifier
) {
    val extra = BeenAWhileTheme.extraColors
    val most = bars.filterNot { it.faint }.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    val locale = locale()
    val description = bars.filterNot { it.faint }.map {
        stringResource(
            R.string.stats_month_count,
            it.month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale),
            it.count
        )
    }.joinToString(", ")
    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = if (spacing > 0.dp) {
            Arrangement.spacedBy(spacing)
        } else {
            Arrangement.SpaceBetween
        },
        verticalAlignment = Alignment.Bottom
    ) {
        bars.forEach { bar ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val height = if (bar.faint) 4.dp else maxHeight * (bar.count.toFloat() / most)
                Box(
                    Modifier
                        .width(17.dp)
                        .height(height.coerceAtLeast(4.dp))
                        .background(
                            when {
                                bar.current -> extra.onTile
                                bar.faint -> extra.onTile.copy(alpha = 0.18f * 0.35f)
                                else -> extra.onTile.copy(alpha = 0.18f)
                            },
                            RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)
                        )
                )
                Text(
                    bar.month.month.getDisplayName(TextStyle.NARROW_STANDALONE, locale),
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.onTileVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun SmallAvatar(person: PersonRow) {
    Avatar(person.initial, person.colorIndex, size = 32.dp, letterSize = 13.sp, iconSize = 17.dp)
}

/** Someone not reached yet: their letter in a dashed circle. */
@Composable
private fun GhostAvatar(person: PersonRow) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier.size(32.dp).drawBehind {
            val width = 1.5.dp.toPx()
            drawCircle(
                color,
                radius = (size.minDimension - width) / 2,
                style = Stroke(
                    width = width,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()))
                )
            )
        },
        contentAlignment = Alignment.Center
    ) {
        if (person.initial != null) {
            Text(
                person.initial,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 13.sp,
                    lineHeight = 16.sp
                ),
                color = color
            )
        } else {
            Icon(
                painterResource(R.drawable.ic_user),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}
