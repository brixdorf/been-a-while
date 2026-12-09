// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.today

import android.animation.ValueAnimator
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Ease
import androidx.compose.animation.core.EaseOut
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.ui.components.Avatar
import app.brixdorf.beenawhile.ui.components.InkButton
import app.brixdorf.beenawhile.ui.components.ListCard
import app.brixdorf.beenawhile.ui.components.NameCircle
import app.brixdorf.beenawhile.ui.components.PenLinkButton
import app.brixdorf.beenawhile.ui.components.drawPenStroke
import app.brixdorf.beenawhile.ui.components.foldIn
import app.brixdorf.beenawhile.ui.components.foldOut
import app.brixdorf.beenawhile.ui.people.PersonRow
import app.brixdorf.beenawhile.ui.people.TimeAgo
import app.brixdorf.beenawhile.ui.people.keepHyphensTogether
import app.brixdorf.beenawhile.ui.people.timeAgoText
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Spec screens 22 (Today), 24 (the reveal) and 28 (nobody left). */
@Composable
fun TodayRoute(viewModel: TodayViewModel, onAdd: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val hasWhatsApp = remember(context) { context.hasWhatsApp() }
    state?.let {
        TodayScreen(
            state = it,
            evening = viewModel.isEvening(),
            hasWhatsApp = hasWhatsApp,
            onReveal = viewModel::reveal,
            onAdd = onAdd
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
    onReveal: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val question = stringResource(
        if (evening) R.string.today_question_evening else R.string.today_question
    )
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp)
    ) {
        AppMark(Modifier.padding(bottom = 18.dp))
        if (state.people.isEmpty()) {
            Question(question)
            NobodyLeft(onAdd, Modifier.weight(1f))
        } else {
            Reveal(state, question, hasWhatsApp, onReveal, Modifier.weight(1f))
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
private fun Question(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp)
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

/** The steps of the reveal, in order, as the spec's script names them. */
private enum class Phase { Idle, Spinning, Picked, Linked, Merged }

/** The spec's easings: the ring's spin, the line and dot, the avatar's pop and the text's rise. */
private val SpinEasing = CubicBezierEasing(0.1f, 0.62f, 0.16f, 1f)
private val LinkEasing = CubicBezierEasing(0.3f, 0.7f, 0.2f, 1f)
private val PopEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1.35f)
private val RiseEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

/** Pick someone else plays the steps after the spin at this pace. */
private const val AGAIN_PACE = 0.6f

/** Lets a fade play when Android's animations are off, where Compose would skip it. */
private object FullSpeed : MotionDurationScale {
    override val scaleFactor = 1f
}

/** Where the reveal is, and the parts that don't follow a step on their own. */
@Stable
private class RevealMotion(picked: Boolean, landing: Float) {
    var phase by mutableStateOf(if (picked) Phase.Merged else Phase.Idle)
    var pace by mutableFloatStateOf(1f)

    /** The ring's turn in degrees, clockwise. */
    val turn = Animatable(landing)
    val resultAlpha = Animatable(if (picked) 1f else 0f)

    /** Whether the result pops and rises in (after a spin) rather than just showing. */
    var entrance by mutableStateOf(false)

    suspend fun reset() {
        phase = Phase.Idle
        pace = 1f
        entrance = false
        resultAlpha.snapTo(0f)
    }

    /** Spins to [landing] (the turn that brings the picked person to the top). */
    suspend fun play(landing: Float, animationsOn: Boolean) {
        val again = phase != Phase.Idle
        entrance = false
        resultAlpha.snapTo(0f)
        if (!animationsOn) {
            // No spin: the result fades in.
            turn.snapTo(landing)
            phase = Phase.Merged
            withContext(FullSpeed) { resultAlpha.animateTo(1f, tween(200, delayMillis = 150)) }
            return
        }
        pace = if (again) AGAIN_PACE else 1f
        phase = Phase.Spinning
        // At least one full turn (three the first time), then on to the landing.
        val least = turn.value + if (again) 360f else 1080f
        turn.animateTo(
            least + (landing - least).mod(360f),
            tween(if (again) 1400 else 3000, easing = SpinEasing)
        )
        phase = Phase.Picked
        delay((550 * pace).toLong())
        phase = Phase.Linked
        delay((700 * pace).toLong())
        entrance = true
        phase = Phase.Merged
        resultAlpha.animateTo(1f, tween(200, delayMillis = 150, easing = Ease))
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
    hasWhatsApp: Boolean,
    onReveal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val people = state.people
    val picked = state.picked
    val single = people.size == 1
    val pickedIndex = people.indexOfFirst { it.id == picked?.id }
    // A person picked before this screen showed (after a tab switch or rotating) shows at once.
    val motion = remember { RevealMotion(picked != null, landingTurn(pickedIndex, people.size)) }
    var played by remember { mutableIntStateOf(state.reveals) }
    LaunchedEffect(state.reveals) {
        if (state.reveals != played) {
            played = state.reveals
            motion.play(
                landingTurn(pickedIndex, people.size),
                animationsOn = ValueAnimator.getDurationScale() != 0f
            )
        }
    }
    LaunchedEffect(picked == null) { if (picked == null) motion.reset() }
    val phase = when {
        picked == null -> Phase.Idle
        single -> Phase.Merged
        else -> motion.phase
    }
    val merged = phase == Phase.Merged

    Column(modifier) {
        AnimatedVisibility(visible = phase == Phase.Idle, enter = foldIn(), exit = foldOut()) {
            Question(question)
        }
        TodayCard(Modifier.weight(1f)) {
            RevealStage(
                people = people,
                picked = picked,
                phase = phase,
                motion = motion,
                resultAlpha = { if (single) 1f else motion.resultAlpha.value },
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
                    Actions(merged, single, hasWhatsApp, onAgain = onReveal)
                }
            }
        }
    }
}

/** Call, WhatsApp and Pick someone else: faded until the result shows. */
@Composable
private fun Actions(merged: Boolean, single: Boolean, hasWhatsApp: Boolean, onAgain: () -> Unit) {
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
            // Calls and WhatsApp messages come in a later part.
            InkButton(
                stringResource(R.string.today_call),
                onClick = {},
                modifier = Modifier.weight(1f),
                icon = R.drawable.ic_phone
            )
            if (hasWhatsApp) WhatsAppButton()
        }
        if (!single) {
            PenLinkButton(stringResource(R.string.today_again), onClick = onAgain, enabled = merged)
        }
    }
}

@Composable
private fun WhatsAppButton() {
    val colors = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = {},
        modifier = Modifier.heightIn(min = 48.dp),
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

/** The picked face grows to 1.4 times a full-size pip. */
private const val CHOSEN_SCALE = 1.4f

/**
 * The ring of avatars, the line and the dot, and the result over them. Screen readers hear
 * "Picking someone" while it spins and who was picked once the result shows.
 */
@Composable
private fun RevealStage(
    people: List<PersonRow>,
    picked: PersonRow?,
    phase: Phase,
    motion: RevealMotion,
    resultAlpha: () -> Float,
    reveals: Int
) {
    val transition = updateTransition(phase, "reveal")
    val pace = motion.pace
    fun ms(millis: Int) = (millis * pace).roundToInt()
    val pickedProgress = transition.animateFloat({ tween(ms(3000), easing = SpinEasing) }) {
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
    val dotMove = transition.animateFloat({ tween(ms(800), easing = LinkEasing) }) {
        if (it >= Phase.Picked) 1f else 0f
    }
    val dotAlpha = transition.animateFloat({
        tween(if (targetState == Phase.Merged) 350 else 300, easing = Ease)
    }) { if (it == Phase.Picked || it == Phase.Linked) 1f else 0f }
    val lineGrow = transition.animateFloat({ tween(ms(700), easing = LinkEasing) }) {
        if (it >= Phase.Linked) 1f else 0f
    }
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
                people = people,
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
                    size = Size(line, LineLength.toPx() * lineGrow.value),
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
                circleDelay = ms(500),
                alpha = resultAlpha,
                key = reveals
            )
        }
    }
}

/** The avatars round the ring's middle, turned by [turn] degrees, staying upright. */
@Composable
private fun Ring(
    people: List<PersonRow>,
    pickedId: Long?,
    turn: () -> Float,
    pickedProgress: () -> Float,
    othersAlpha: () -> Float,
    haloAlpha: () -> Float,
    ringAlpha: () -> Float
) {
    val density = LocalDensity.current
    // Smaller pips when many would overlap: room round the ring, less a small gap each.
    val size = ((6.2832f * RingRadius.value / people.size) - 4f).coerceIn(24f, PipSize.value).dp
    val letterSize = with(density) { (17 * size.value / PipSize.value).dp.toSp() }
    val chosenScale = CHOSEN_SCALE * PipSize.value / size.value
    val background = MaterialTheme.colorScheme.background
    val hair = MaterialTheme.colorScheme.outlineVariant
    val step = 360f / people.size

    // Fading each avatar rather than the whole ring, which would need an offscreen buffer.
    Box(
        Modifier.fillMaxSize().graphicsLayer {
            alpha = ringAlpha()
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }
    ) {
        people.forEachIndexed { index, person ->
            val chosen = person.id == pickedId
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset {
                        val angle = Math.toRadians((index * step + turn()).toDouble())
                        val radius = RingRadius.toPx()
                        IntOffset(
                            (radius * sin(angle)).roundToInt(),
                            (RingCentreY.toPx() - size.toPx() / 2 - radius * cos(angle))
                                .roundToInt()
                        )
                    }
                    .graphicsLayer {
                        val progress = pickedProgress()
                        val scale = if (chosen) {
                            1f + (chosenScale - 1f) * progress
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
                            val unit = this.size.width / PipSize.toPx()
                            val r = this.size.width / 2
                            val gap = 7.7.dp.toPx() * unit
                            drawCircle(hair, r + gap + 1.9.dp.toPx() * unit, alpha = haloAlpha())
                            drawCircle(background, r + gap, alpha = haloAlpha())
                        }
                    }
            ) {
                Avatar(person.initial, person.colorIndex, size = size, letterSize = letterSize)
            }
        }
    }
}

/**
 * Who was picked: the label, a big avatar, the name with a pen circle drawing itself in, and
 * when they were last reached. After a spin the avatar pops and the text rises in.
 */
@Composable
private fun RevealResult(
    person: PersonRow,
    shown: Boolean,
    entrance: Boolean,
    circleDelay: Int,
    alpha: () -> Float,
    key: Int
) {
    // Milliseconds into the entrance: the avatar pops from 100, the name rises from 300 and
    // the last line from 450.
    val time = remember { Animatable(ENTRANCE_MILLIS) }
    val circle = remember { Animatable(0f) }
    LaunchedEffect(shown, key) {
        if (!shown) {
            circle.snapTo(0f)
            return@LaunchedEffect
        }
        if (entrance) {
            time.snapTo(0f)
            time.animateTo(ENTRANCE_MILLIS, tween(ENTRANCE_MILLIS.toInt(), easing = LinearEasing))
        }
    }
    LaunchedEffect(shown, key) {
        if (shown) {
            circle.snapTo(0f)
            val wait = if (entrance) circleDelay else 250
            circle.animateTo(1f, tween(700, delayMillis = wait, easing = EaseOut))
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
                val (scale, popAlpha) = pop(((time.value - 100f) / 650f).coerceIn(0f, 1f))
                scaleX = scale
                scaleY = scale
                this.alpha = popAlpha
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
            progress = { circle.value },
            modifier = Modifier.graphicsLayer { rise(time.value, 300f, rise) }
        )
        Text(
            lastTimeText(person.lastReachOut),
            style = MaterialTheme.typography.bodySmall,
            color = faint,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer { rise(time.value, 450f, rise) }
        )
    }
}

private const val ENTRANCE_MILLIS = 1150f

/** The spec's pop: from 30% and see-through to 108% by 60% of the way, then to full size. */
private fun pop(progress: Float): Pair<Float, Float> = if (progress < 0.6f) {
    val eased = PopEasing.transform(progress / 0.6f)
    (0.3f + 0.78f * eased) to eased.coerceIn(0f, 1f)
} else {
    (1.08f - 0.08f * PopEasing.transform((progress - 0.6f) / 0.4f)) to 1f
}

/** The spec's rise: up [distance] pixels and in, over 500 ms from [startMillis]. */
private fun GraphicsLayerScope.rise(time: Float, startMillis: Float, distance: Float) {
    val eased = RiseEasing.transform(((time - startMillis) / 500f).coerceIn(0f, 1f))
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

/** The name in up to two lines, with the spec's pen circle round it, [progress] drawn. */
@Composable
private fun CircledName(name: String, progress: () -> Float, modifier: Modifier = Modifier) {
    val pen = MaterialTheme.colorScheme.tertiary
    var words by remember { mutableStateOf<Rect?>(null) }
    var lineHeight by remember { mutableFloatStateOf(0f) }
    Text(
        name.keepHyphensTogether(),
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        // Room for the circle, which reaches 8% past the name on each side.
        modifier = modifier
            .padding(horizontal = 24.dp)
            .drawBehind {
                val box = words ?: return@drawBehind
                val drawn = progress()
                if (drawn > 0f) {
                    val reachX = box.width * 0.08f
                    val reachY = lineHeight * 0.42f
                    val area = Rect(
                        box.left - reachX,
                        box.top - reachY,
                        box.right + reachX,
                        box.bottom + reachY
                    )
                    drawPenStroke(NameCircle, area, pen, drawn)
                }
            },
        onTextLayout = { layout ->
            val lines = 0 until layout.lineCount
            words = Rect(
                lines.minOf { layout.getLineLeft(it) },
                0f,
                lines.maxOf { layout.getLineRight(it) },
                layout.size.height.toFloat()
            )
            lineHeight = layout.size.height.toFloat() / layout.lineCount
        }
    )
}
