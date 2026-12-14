// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.today

import android.animation.ValueAnimator
import android.content.Context
import android.content.pm.PackageManager
import android.icu.text.MessageFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Ease
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.data.ReachOutMethod
import app.brixdorf.beenawhile.reminders.NotificationKind
import app.brixdorf.beenawhile.reminders.Notifications
import app.brixdorf.beenawhile.ui.components.AddMoreCard
import app.brixdorf.beenawhile.ui.components.Avatar
import app.brixdorf.beenawhile.ui.components.IconSquareButton
import app.brixdorf.beenawhile.ui.components.InkButton
import app.brixdorf.beenawhile.ui.components.ListCard
import app.brixdorf.beenawhile.ui.components.NameCircle
import app.brixdorf.beenawhile.ui.components.PenLinkButton
import app.brixdorf.beenawhile.ui.components.drawPenStroke
import app.brixdorf.beenawhile.ui.components.foldIn
import app.brixdorf.beenawhile.ui.components.foldOut
import app.brixdorf.beenawhile.ui.components.wideEnoughForACircle
import app.brixdorf.beenawhile.ui.isDebuggable
import app.brixdorf.beenawhile.ui.people.PersonRow
import app.brixdorf.beenawhile.ui.people.TimeAgo
import app.brixdorf.beenawhile.ui.people.keepHyphensTogether
import app.brixdorf.beenawhile.ui.people.timeAgoText
import app.brixdorf.beenawhile.ui.rememberShareApp
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Spec screens 22 (Today), 24 (the reveal) and 28 (nobody left). */
@Composable
fun TodayRoute(viewModel: TodayViewModel, onAdd: () -> Unit, onSettings: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val hasWhatsApp = remember(context) { context.hasWhatsApp() }
    val canCall = remember(context) { context.canMakeCalls() }
    val container = (context.applicationContext as BeenAWhileApplication).container
    val phoneNumbers = container.phoneNumbers
    val remindersOff = rememberRemindersOffBanner()
    // Today is what a reminder leads to, so the reminder has done its job.
    LifecycleResumeEffect(Unit) {
        Notifications.clear(context, NotificationKind.REACH_OUT)
        onPauseOrDispose {}
    }
    var askToShare by rememberSaveable { mutableStateOf(false) }
    val share = rememberShareApp()
    // Each time Today is back on screen, once its state has loaded.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val loaded = state != null
    LaunchedEffect(loaded) {
        if (!loaded) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val due = container.shareAsk.due() &&
                Notifications.channelOn(context, NotificationKind.SHARE)
            // Looked at last: a reveal may have started meanwhile.
            if (due && !context.inCall() && viewModel.mayAskToShare()) {
                askToShare = true
                container.shareAsk.asked()
            }
        }
    }
    if (askToShare) {
        SharePopUp(
            onShare = {
                askToShare = false
                share()
            },
            onLater = { askToShare = false },
            onNever = {
                askToShare = false
                container.appScope.launch { container.neverAskToShare(context) }
            }
        )
    }
    val haptics = LocalHapticFeedback.current
    val debuggable = remember(context) { context.isDebuggable() }
    state?.let {
        TodayScreen(
            state = it,
            evening = viewModel.isEvening(),
            hasWhatsApp = hasWhatsApp,
            canCall = canCall,
            remindersOff = remindersOff.shown,
            onTurnOnReminders = remindersOff.turnOn,
            onHideRemindersOff = remindersOff.hide,
            // Debug app only: a real reminder in 10 seconds, to test on the phone.
            onQuestionLongPress = if (debuggable) {
                {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    container.appScope.launch { container.reminders.remindSoon() }
                }
            } else {
                null
            },
            onReveal = viewModel::reveal,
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
            onAdd = onAdd,
            onSettings = onSettings
        )
    }
}

/** Whether WhatsApp or WhatsApp Business is installed (both listed in the manifest's queries). */
internal fun Context.hasWhatsApp(): Boolean = listOf("com.whatsapp", "com.whatsapp.w4b").any {
    try {
        packageManager.getPackageInfo(it, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
}

@Composable
fun TodayScreen(
    state: TodayState,
    evening: Boolean,
    hasWhatsApp: Boolean,
    canCall: Boolean,
    onReveal: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    remindersOff: Boolean = false,
    onTurnOnReminders: () -> Unit = {},
    onHideRemindersOff: () -> Unit = {},
    onQuestionLongPress: (() -> Unit)? = null,
    random: Random = Random.Default
) {
    val question = stringResource(
        if (evening) R.string.today_question_evening else R.string.today_question
    )
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp)
    ) {
        Row(Modifier.padding(bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            AppMark(Modifier.weight(1f))
            IconSquareButton(
                R.drawable.ic_settings,
                stringResource(R.string.settings_title),
                onSettings
            )
        }
        // Spec screen 23.
        AnimatedVisibility(visible = remindersOff, enter = foldIn(), exit = foldOut()) {
            RemindersOffCard(
                onTurnOnReminders,
                onHideRemindersOff,
                Modifier.padding(bottom = 18.dp)
            )
        }
        if (state.people.isEmpty()) {
            Question(question, onQuestionLongPress)
            NobodyLeft(onAdd, Modifier.weight(1f))
        } else {
            if (state.people.size == 1) {
                AddMoreCard(
                    stringResource(R.string.people_add),
                    onAdd,
                    Modifier.padding(bottom = 18.dp)
                ) {
                    Text(
                        stringResource(R.string.today_one_person),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
            AnimatedContent(
                targetState = state.reachedOut,
                transitionSpec = { fadeIn(effects) togetherWith fadeOut(effects) },
                contentKey = { it == null },
                modifier = Modifier.weight(1f),
                label = "reached out"
            ) { reachedOut ->
                if (reachedOut != null) {
                    ReachedOutCard(reachedOut)
                } else {
                    Reveal(
                        state = state,
                        question = question,
                        onQuestionLongPress = onQuestionLongPress,
                        actions = { merged ->
                            Actions(
                                merged = merged,
                                single = state.people.size == 1,
                                hasWhatsApp = hasWhatsApp,
                                canCall = canCall,
                                onCall = onCall,
                                onWhatsApp = onWhatsApp,
                                onAgain = onReveal
                            )
                        },
                        onReveal = onReveal,
                        random = random,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

/** The app icon and name, as at the top of the spec's Today screens. */
@Composable
private fun AppMark(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // The icon's layers are 108 units wide; the middle 72 show, as on the home screen.
        Box(Modifier.size(31.dp).clip(RoundedCornerShape(9.dp))) {
            listOf(R.drawable.ic_launcher_background, R.drawable.ic_launcher_foreground).forEach {
                Image(
                    painterResource(it),
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.Center).requiredSize(46.5.dp)
                )
            }
        }
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 16.sp,
                lineHeight = 24.sp
            )
        )
    }
}

@Composable
private fun Question(text: String, onLongPress: (() -> Unit)?) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onLongPress == null) {
                    Modifier
                } else {
                    Modifier.pointerInput(onLongPress) {
                        detectTapGestures(onLongPress = { onLongPress() })
                    }
                }
            )
            .padding(bottom = 18.dp)
    )
}

/** The paper card, filling the room left; its content is centred, and scrolls if too tall. */
@Composable
private fun TodayCard(
    modifier: Modifier = Modifier,
    spacing: Arrangement.Vertical = Arrangement.spacedBy(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    ListCard(modifier) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 20.dp),
                verticalArrangement = spacing,
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content
            )
        }
    }
}

/** Spec screen 28. */
@Composable
private fun NobodyLeft(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    TodayCard(modifier, Arrangement.spacedBy(20.dp)) {
        Image(
            painterResource(R.drawable.illustration_empty_circle),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().height(192.dp)
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(R.string.people_empty_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Text(
                stringResource(R.string.people_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center
            )
        }
        InkButton(
            stringResource(R.string.people_add),
            onClick = onAdd,
            icon = R.drawable.ic_user_plus
        )
    }
}

/**
 * Spec screen 25: who was reached out to today, for the rest of the day, and under them one
 * note (spec screen 26), fading in once the user is back in the app.
 */
@Composable
private fun ReachedOutCard(reachedOut: ReachedOut) {
    val person = reachedOut.person
    val note = reachedOut.note
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        ListCard {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 28.dp),
                verticalArrangement = Arrangement.spacedBy(15.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Avatar(
                    person.initial,
                    person.colorIndex,
                    size = 117.dp,
                    letterSize = 38.sp,
                    iconSize = 48.dp
                )
                Text(
                    person.displayName.keepHyphensTogether(),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                ReachedOutBadge()
            }
        }
        AnimatedVisibility(
            visible = reachedOut.noteShown && note != null,
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec())
        ) {
            if (note != null) NoteTile(note, person)
        }
    }
}

/** Spec screen 26: a note on a pastel tile, its number big; the thanks note on paper. */
@Composable
private fun NoteTile(note: Note, person: PersonRow) {
    val extra = BeenAWhileTheme.extraColors
    val name = person.shortName
    val (unit, caption) = when (note.kind) {
        NoteKind.GAP -> stringResource(R.string.note_gap_unit) to
            pluralStringResource(R.plurals.note_gap, note.number, name, note.number)

        NoteKind.PERSON_COUNT -> stringResource(R.string.note_count_unit) to
            stringResource(R.string.note_count, ordinal(note.number), name)

        NoteKind.MONTH -> stringResource(R.string.note_month_unit) to
            stringResource(R.string.note_month)

        NoteKind.PEOPLE -> stringResource(R.string.note_people_unit, note.of) to
            pluralStringResource(R.plurals.note_people, note.of, note.number, note.of)

        NoteKind.WEEK -> stringResource(R.string.note_week_unit) to
            stringResource(R.string.note_week)

        NoteKind.THANKS -> null to stringResource(R.string.note_thanks)
    }
    val thanks = note.kind == NoteKind.THANKS
    // The spec's colours for each note; a count of reach-outs takes the person's own colour.
    val color = when (note.kind) {
        NoteKind.GAP -> extra.sky

        NoteKind.PERSON_COUNT -> listOf(extra.sky, extra.mint, extra.butter, extra.peach)[
            person.colorIndex
        ]

        NoteKind.MONTH -> extra.mint

        NoteKind.PEOPLE -> extra.butter

        NoteKind.WEEK -> extra.peach

        NoteKind.THANKS -> extra.card
    }
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = color,
        contentColor = if (thanks) MaterialTheme.colorScheme.onSurface else extra.onTile,
        border = if (thanks) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 17.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (unit != null) {
                val big = MaterialTheme.typography.headlineMedium
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        "%d".format(note.number),
                        style = big,
                        modifier = Modifier.alignByBaseline()
                    )
                    Text(
                        unit,
                        style = big.copy(fontSize = 14.sp, lineHeight = 20.sp),
                        modifier = Modifier.alignByBaseline()
                    )
                }
            }
            Text(
                caption,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = if (thanks) MaterialTheme.colorScheme.secondary else extra.onTileVariant
            )
        }
    }
}

/** [number] as an ordinal in the phone's language, such as "25th". */
internal fun ordinal(number: Int): String =
    MessageFormat("{0,ordinal}", Locale.getDefault()).format(arrayOf(number))

/** Where Call and WhatsApp were: a green confirmation shaped like them, not a button. */
@Composable
private fun ReachedOutBadge() {
    val extra = BeenAWhileTheme.extraColors
    Surface(
        shape = ButtonDefaults.shape,
        color = extra.ok,
        contentColor = extra.onOk,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(R.drawable.ic_check),
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Text(
                stringResource(R.string.today_reached_out),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 10.dp)
            )
        }
    }
}

/** The steps of the reveal, in order, as the spec's script names them. */
private enum class Phase { Idle, Spinning, Picked, Linked, Merged }

/** The spec's easings: the ring's spin, the line and dot, and the result's smooth arrival. */
private val SpinEasing = CubicBezierEasing(0.1f, 0.62f, 0.16f, 1f)
private val LinkEasing = CubicBezierEasing(0.3f, 0.7f, 0.2f, 1f)
private val RiseEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

// Every reveal, first or again, takes 6.8 s from the tap to the pen circle finished: the spin,
// the picked face's pause, the line linking up, then the result and its circle.
private const val REVEAL_MILLIS = 6_800L
private const val SPIN_MILLIS = 2_550
private const val PICKED_MILLIS = 550L
private const val LINKED_MILLIS = 1_500L
private const val CIRCLE_MILLIS = 700

/** Lets a fade play when Android's animations are off, where Compose would skip it. */
private object FullSpeed : MotionDurationScale {
    override val scaleFactor = 1f
}

/** Where the reveal is, and the parts that don't follow a step on their own. */
@Stable
private class RevealMotion(picked: Boolean, landing: Float) {
    var phase by mutableStateOf(if (picked) Phase.Merged else Phase.Idle)

    /** The ring's turn in degrees, clockwise. */
    val turn = Animatable(landing)
    val resultAlpha = Animatable(if (picked) 1f else 0f)

    /** How much of the pen circle round the picked name is drawn, 0 to 1. */
    val circle = Animatable(0f)

    /**
     * How far the line from the picked face to the "you" dot has grown, 0 to 1. Its own
     * animation: in the steps' transition it would start while the face still grows, and
     * Compose then swaps its timing for a quick spring, so it shot out at once.
     */
    val line = Animatable(0f)

    /** Whether the result rises in (after a spin) rather than just showing. */
    var entrance by mutableStateOf(false)

    suspend fun reset() {
        phase = Phase.Idle
        entrance = false
        resultAlpha.snapTo(0f)
        circle.snapTo(0f)
        line.snapTo(0f)
    }

    /** The circle draws itself in, as when the result shows without a spin. */
    suspend fun drawCircle() {
        circle.snapTo(0f)
        circle.animateTo(1f, tween(CIRCLE_MILLIS, delayMillis = 250, easing = EaseOut))
    }

    /** Spins to [landing] (the turn that brings the picked person to the top). */
    suspend fun play(landing: Float, animationsOn: Boolean) = coroutineScope {
        entrance = false
        resultAlpha.snapTo(0f)
        circle.snapTo(0f)
        line.snapTo(0f)
        if (!animationsOn) {
            // No spin: the result fades in.
            turn.snapTo(landing)
            phase = Phase.Merged
            circle.snapTo(1f)
            withContext(FullSpeed) { resultAlpha.animateTo(1f, tween(200, delayMillis = 150)) }
            return@coroutineScope
        }
        phase = Phase.Spinning
        val start = withFrameMillis { it }
        // Three full turns, then on to the landing.
        val least = turn.value + 1080f
        turn.animateTo(least + (landing - least).mod(360f), tween(SPIN_MILLIS, easing = SpinEasing))
        phase = Phase.Picked
        delay(PICKED_MILLIS)
        phase = Phase.Linked
        // Even easing, so it visibly travels down.
        line.animateTo(1f, tween(LINKED_MILLIS.toInt(), easing = FastOutSlowInEasing))
        entrance = true
        phase = Phase.Merged
        launch { resultAlpha.animateTo(1f, tween(300, delayMillis = 150, easing = Ease)) }
        // Timed from the start, so slow frames on the way don't make it late.
        val wait = REVEAL_MILLIS - CIRCLE_MILLIS - (withFrameMillis { it } - start)
        circle.animateTo(
            1f,
            tween(CIRCLE_MILLIS, delayMillis = wait.toInt().coerceAtLeast(0), easing = EaseOut)
        )
    }
}

/** The turn that puts the person at [index] of [count] at the top of the ring. */
private fun landingTurn(index: Int, count: Int): Float =
    if (index < 0) 0f else (360f - index * 360f / count).mod(360f)

/** Spec screens 22 and 24: the ring and Reveal, then the reveal and its result. */
@Composable
private fun Reveal(
    state: TodayState,
    question: String,
    onQuestionLongPress: (() -> Unit)?,
    actions: @Composable (merged: Boolean) -> Unit,
    onReveal: () -> Unit,
    random: Random,
    modifier: Modifier = Modifier
) {
    val people = state.people
    val picked = state.picked
    val single = people.size == 1
    // Up to 7 round the ring; with more, a random 7 with who'll be picked. Chosen while Today
    // waits, and for Pick someone else at the tap, while the ring is hidden; then they stay.
    val target = picked ?: state.next
    val ring = remember(people, target?.id) { ringOf(people, target, random) }
    val pickedIndex = ring.indexOfFirst { it.id == picked?.id }
    // A person picked before this screen showed (after a tab switch or rotating) shows at once.
    val motion = remember { RevealMotion(picked != null, landingTurn(pickedIndex, ring.size)) }
    var played by remember { mutableIntStateOf(state.reveals) }
    LaunchedEffect(state.reveals) {
        if (state.reveals != played) {
            played = state.reveals
            motion.play(
                landingTurn(pickedIndex, ring.size),
                animationsOn = ValueAnimator.getDurationScale() != 0f
            )
        }
    }
    LaunchedEffect(picked == null) { if (picked == null) motion.reset() }
    LaunchedEffect(single) { if (single || motion.phase == Phase.Merged) motion.drawCircle() }
    // The frame between a tap and the spin starting already hides the new person.
    val starting = state.reveals != played
    val phase = when {
        picked == null -> Phase.Idle
        single -> Phase.Merged
        starting -> Phase.Spinning
        else -> motion.phase
    }
    val merged = phase == Phase.Merged

    Column(modifier) {
        AnimatedVisibility(visible = phase == Phase.Idle, enter = foldIn(), exit = foldOut()) {
            Question(question, onQuestionLongPress)
        }
        TodayCard(Modifier.weight(1f)) {
            RevealStage(
                people = people,
                ring = ring,
                picked = picked,
                phase = phase,
                motion = motion,
                resultAlpha = {
                    when {
                        single -> 1f
                        starting -> 0f
                        else -> motion.resultAlpha.value
                    }
                },
                reveals = state.reveals
            )
            val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
            AnimatedContent(
                targetState = phase == Phase.Idle,
                transitionSpec = {
                    fadeIn(effects) togetherWith fadeOut(effects) using SizeTransform(clip = false)
                },
                contentAlignment = Alignment.Center,
                label = "buttons"
            ) { idle ->
                if (idle) {
                    InkButton(stringResource(R.string.today_reveal), onClick = onReveal)
                } else {
                    actions(merged)
                }
            }
        }
    }
}

/**
 * Call, WhatsApp and Pick someone else: faded, and doing nothing, until the result shows. Call
 * stays faded when the phone can't make calls.
 */
@Composable
private fun Actions(
    merged: Boolean,
    single: Boolean,
    hasWhatsApp: Boolean,
    canCall: Boolean,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onAgain: () -> Unit
) {
    // Disabled by hand rather than with enabled, which would grey the buttons mid-reveal.
    val waiting = Modifier.semantics { if (!merged) disabled() }
    val transition = updateTransition(merged, "actions")
    val alpha = transition.animateFloat({ tween(300, easing = Ease) }) { if (it) 1f else 0.35f }
    Column(
        modifier = Modifier.graphicsLayer {
            this.alpha = alpha.value
            compositingStrategy = CompositingStrategy.ModulateAlpha
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InkButton(
                stringResource(R.string.today_call),
                onClick = { if (merged) onCall() },
                modifier = Modifier.weight(1f).then(waiting),
                icon = R.drawable.ic_phone,
                enabled = canCall
            )
            if (hasWhatsApp) WhatsAppButton(onClick = { if (merged) onWhatsApp() }, waiting)
        }
        if (!single) {
            PenLinkButton(stringResource(R.string.today_again), onClick = onAgain, enabled = merged)
        }
    }
}

@Composable
private fun WhatsAppButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.surfaceContainerHigh),
        border = BorderStroke(1.5.dp, colors.outlineVariant),
        contentPadding = PaddingValues(horizontal = 19.dp, vertical = 12.dp)
    ) {
        Icon(
            painterResource(R.drawable.ic_brand_whatsapp),
            contentDescription = stringResource(R.string.today_whatsapp),
            tint = BeenAWhileTheme.extraColors.whatsApp,
            modifier = Modifier.size(20.dp)
        )
    }
}

// The spec's stage, in dp (its 1px is 1.277dp): the ring's middle and size, the line and dot.
private val StageHeight = 296.dp
private val RingCentreY = 143.dp
private val RingRadius = 92.dp
private val PipSize = 48.dp
private val LineTop = 102.dp
private val LineLength = 102.dp
private val LineWidth = 6.4.dp
private val DotSize = 28.dp
private val DotTopStart = 296.dp
private val DotTopPicked = 217.dp

/** Idle, the centre dot that stands for you. */
private val YouSize = 72.dp

/** The picked face grows to 1.4 times its size. */
private const val CHOSEN_SCALE = 1.4f

/**
 * The ring of avatars, the line and the dot, and the result over them. Screen readers hear
 * "Picking someone" while it spins and who was picked once the result shows.
 */
@Composable
private fun RevealStage(
    people: List<PersonRow>,
    ring: List<PersonRow>,
    picked: PersonRow?,
    phase: Phase,
    motion: RevealMotion,
    resultAlpha: () -> Float,
    reveals: Int
) {
    val transition = updateTransition(phase, "reveal")
    val pickedProgress = transition.animateFloat({ tween(3000, easing = SpinEasing) }) {
        if (it >= Phase.Picked) 1f else 0f
    }
    val othersAlpha = transition.animateFloat({ tween(400, easing = Ease) }) {
        if (it >= Phase.Picked) 0f else 1f
    }
    val haloAlpha = transition.animateFloat({ tween(300, easing = Ease) }) {
        if (it >= Phase.Picked) 1f else 0f
    }
    val ringAlpha = transition.animateFloat({
        tween(if (targetState == Phase.Merged) 350 else 400, easing = Ease)
    }) { if (it == Phase.Merged) 0f else 1f }
    val youAlpha = transition.animateFloat({ tween(300) }) { if (it == Phase.Idle) 1f else 0f }
    val dotMove = transition.animateFloat({ tween(800, easing = LinkEasing) }) {
        if (it >= Phase.Picked) 1f else 0f
    }
    val dotAlpha = transition.animateFloat({
        tween(if (targetState == Phase.Merged) 350 else 300, easing = Ease)
    }) { if (it == Phase.Picked || it == Phase.Linked) 1f else 0f }

    val lineAlpha = transition.animateFloat({
        tween(if (targetState == Phase.Merged) 350 else 300, easing = Ease)
    }) { if (it == Phase.Linked) 1f else 0f }

    val ink = MaterialTheme.colorScheme.onSurface
    val announcement = when (phase) {
        Phase.Idle -> null
        Phase.Merged -> picked?.let { stringResource(R.string.today_picked, it.displayName) }
        else -> stringResource(R.string.today_picking)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = StageHeight)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                announcement?.let { contentDescription = it }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.matchParentSize().clearAndSetSemantics {}) {
            Ring(
                ring = ring,
                pickedId = picked?.id,
                turn = { motion.turn.value },
                pickedProgress = { pickedProgress.value },
                othersAlpha = { othersAlpha.value },
                haloAlpha = { haloAlpha.value },
                ringAlpha = { ringAlpha.value }
            )
            Canvas(Modifier.matchParentSize()) {
                val x = size.width / 2
                drawCircle(
                    ink,
                    radius = YouSize.toPx() / 2,
                    center = Offset(x, RingCentreY.toPx()),
                    alpha = youAlpha.value
                )
                val line = LineWidth.toPx()
                drawRoundRect(
                    ink,
                    topLeft = Offset(x - line / 2, LineTop.toPx()),
                    size = Size(line, LineLength.toPx() * motion.line.value),
                    cornerRadius = CornerRadius(line / 2),
                    alpha = lineAlpha.value
                )
                val dotTop = DotTopStart.toPx() +
                    (DotTopPicked.toPx() - DotTopStart.toPx()) * dotMove.value
                drawCircle(
                    ink,
                    radius = DotSize.toPx() / 2,
                    center = Offset(x, dotTop + DotSize.toPx() / 2),
                    alpha = dotAlpha.value
                )
            }
        }
        if (picked != null) {
            RevealResult(
                person = picked,
                shown = phase == Phase.Merged,
                entrance = motion.entrance,
                circle = { motion.circle.value },
                alpha = resultAlpha,
                key = reveals
            )
        }
    }
}

/** The avatars round the ring's middle, turned by [turn] degrees, staying upright. */
@Composable
private fun Ring(
    ring: List<PersonRow>,
    pickedId: Long?,
    turn: () -> Float,
    pickedProgress: () -> Float,
    othersAlpha: () -> Float,
    haloAlpha: () -> Float,
    ringAlpha: () -> Float
) {
    val letterSize = with(LocalDensity.current) { 17.dp.toSp() }
    val background = MaterialTheme.colorScheme.background
    val hair = MaterialTheme.colorScheme.outlineVariant
    val step = 360f / ring.size

    // Fading each avatar rather than the whole ring, which would need an offscreen buffer.
    Box(
        Modifier.fillMaxSize().graphicsLayer {
            alpha = ringAlpha()
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }
    ) {
        ring.forEachIndexed { index, person ->
            val chosen = person.id == pickedId
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset {
                        val angle = Math.toRadians((index * step + turn()).toDouble())
                        val radius = RingRadius.toPx()
                        IntOffset(
                            (radius * sin(angle)).roundToInt(),
                            (RingCentreY.toPx() - PipSize.toPx() / 2 - radius * cos(angle))
                                .roundToInt()
                        )
                    }
                    .graphicsLayer {
                        val progress = pickedProgress()
                        val scale = if (chosen) {
                            1f + (CHOSEN_SCALE - 1f) * progress
                        } else {
                            1f - 0.6f * progress
                        }
                        scaleX = scale
                        scaleY = scale
                        if (!chosen) alpha = othersAlpha()
                    }
                    .drawBehind {
                        // The spec's ring round the picked face: a gap, then a hairline.
                        if (chosen && haloAlpha() > 0f) {
                            val r = size.width / 2
                            val gap = 7.7.dp.toPx()
                            drawCircle(hair, r + gap + 1.9.dp.toPx(), alpha = haloAlpha())
                            drawCircle(background, r + gap, alpha = haloAlpha())
                        }
                    }
            ) {
                Avatar(person.initial, person.colorIndex, size = PipSize, letterSize = letterSize)
            }
        }
    }
}

/**
 * Who was picked: the label, a big avatar, the name with a pen circle drawing itself in
 * ([circle] of the way), and when they were last reached. After a spin the avatar grows in
 * and the text rises in, smoothly, never past full size.
 */
@Composable
private fun RevealResult(
    person: PersonRow,
    shown: Boolean,
    entrance: Boolean,
    circle: () -> Float,
    alpha: () -> Float,
    key: Int
) {
    // Milliseconds into the entrance, one after another: the avatar grows in from 100 to
    // 1000, the name rises from 550 to 1250 and the last line from 900 to 1600.
    val time = remember { Animatable(ENTRANCE_MILLIS) }
    LaunchedEffect(shown, key) {
        if (shown && entrance) {
            time.snapTo(0f)
            time.animateTo(ENTRANCE_MILLIS, tween(ENTRANCE_MILLIS.toInt(), easing = LinearEasing))
        }
    }
    val faint = MaterialTheme.colorScheme.onSurfaceVariant
    val rise = with(LocalDensity.current) { 12.8.dp.toPx() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                this.alpha = alpha()
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            // Nothing to hear until it shows.
            .then(if (shown) Modifier else Modifier.clearAndSetSemantics {}),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            stringResource(R.string.today_label).uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.08.em),
            color = faint,
            textAlign = TextAlign.Center
        )
        Box(
            Modifier.graphicsLayer {
                val grown = RiseEasing.transform(((time.value - 100f) / 900f).coerceIn(0f, 1f))
                val scale = 0.6f + 0.4f * grown
                scaleX = scale
                scaleY = scale
                this.alpha = grown
            }
        ) {
            Avatar(
                person.initial,
                person.colorIndex,
                size = 117.dp,
                letterSize = 38.sp,
                iconSize = 48.dp
            )
        }
        CircledName(
            person.displayName,
            progress = circle,
            modifier = Modifier.graphicsLayer { rise(time.value, 550f, rise) }
        )
        Text(
            lastTimeText(person.lastReachOut),
            style = MaterialTheme.typography.bodySmall,
            color = faint,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer { rise(time.value, 900f, rise) }
        )
    }
}

private const val ENTRANCE_MILLIS = 1600f

/** The spec's rise, slowed: up [distance] pixels and in, over 700 ms from [startMillis]. */
private fun GraphicsLayerScope.rise(time: Float, startMillis: Float, distance: Float) {
    val eased = RiseEasing.transform(((time - startMillis) / 700f).coerceIn(0f, 1f))
    translationY = distance * (1f - eased)
    alpha = eased
}

@Composable
private fun lastTimeText(timeAgo: TimeAgo?): String {
    if (timeAgo == null) return stringResource(R.string.people_no_reach_outs)
    val time = timeAgoText(timeAgo)
    val ago = if (timeAgo == TimeAgo.Today || timeAgo == TimeAgo.Yesterday) {
        time
    } else {
        "$time ${stringResource(R.string.time_ago)}"
    }
    return stringResource(R.string.today_last_time, ago)
}

/**
 * The name in up to two lines, with the spec's pen circle round it, [progress] drawn. The circle
 * is drawn inside the name's own area, with room kept above and below for it: drawn outside,
 * the phone repainted that part late while the name rose in.
 */
@Composable
private fun CircledName(name: String, progress: () -> Float, modifier: Modifier = Modifier) {
    val pen = MaterialTheme.colorScheme.tertiary
    val style = MaterialTheme.typography.headlineMedium
    // The circle reaches 42% of a line above and below the name, then 4dp of clear room.
    val room = with(LocalDensity.current) { style.lineHeight.toDp() * CIRCLE_REACH_Y + 4.dp }
    val side = 24.dp
    var words by remember { mutableStateOf<Rect?>(null) }
    Text(
        name.keepHyphensTogether(),
        style = style,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val box = words ?: return@drawBehind
                val drawn = progress()
                if (drawn > 0f) {
                    val reachX = box.width * 0.08f
                    val reachY = style.lineHeight.toPx() * CIRCLE_REACH_Y
                    val area = Rect(
                        box.left - reachX,
                        box.top - reachY,
                        box.right + reachX,
                        box.bottom + reachY
                    ).translate(side.toPx(), room.toPx()).wideEnoughForACircle()
                    drawPenStroke(NameCircle, area, pen, drawn)
                }
            }
            .padding(horizontal = side, vertical = room),
        onTextLayout = { layout ->
            val lines = 0 until layout.lineCount
            words = Rect(
                lines.minOf { layout.getLineLeft(it) },
                0f,
                lines.maxOf { layout.getLineRight(it) },
                layout.size.height.toFloat()
            )
        }
    )
}

private const val CIRCLE_REACH_Y = 0.42f
