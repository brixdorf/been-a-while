// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.setup

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.data.PickedContact
import app.brixdorf.beenawhile.ui.components.Avatar
import app.brixdorf.beenawhile.ui.components.BackButton
import app.brixdorf.beenawhile.ui.components.BadgeRing
import app.brixdorf.beenawhile.ui.components.CircledHeading
import app.brixdorf.beenawhile.ui.components.CountText
import app.brixdorf.beenawhile.ui.components.InkButton
import app.brixdorf.beenawhile.ui.components.ListCard
import app.brixdorf.beenawhile.ui.components.PenLinkButton
import app.brixdorf.beenawhile.ui.components.PenNoteText
import app.brixdorf.beenawhile.ui.components.PenWriting
import app.brixdorf.beenawhile.ui.components.PeopleCircle
import app.brixdorf.beenawhile.ui.components.SoftButton
import app.brixdorf.beenawhile.ui.components.colorIndexOf
import app.brixdorf.beenawhile.ui.components.drawPenStroke
import app.brixdorf.beenawhile.ui.components.foldIn
import app.brixdorf.beenawhile.ui.components.foldOut
import app.brixdorf.beenawhile.ui.components.initialOf
import app.brixdorf.beenawhile.ui.components.rememberDrawIn
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import app.brixdorf.beenawhile.ui.theme.PenNote

/**
 * The frame every setup screen shares: content that scrolls when it doesn't fit (at large
 * font sizes), with [bottom] kept in view below it.
 */
@Composable
internal fun SetupFrame(
    modifier: Modifier = Modifier,
    bottom: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            content = content
        )
        Column(
            modifier = Modifier.padding(top = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = bottom
        )
    }
}

/** The welcome screens' soft glows of sky, peach and butter on chalk (the spec's --g-welcome). */
@Composable
private fun Modifier.welcomeBackground(): Modifier {
    val glows = BeenAWhileTheme.extraColors.welcomeGlows
    return background(MaterialTheme.colorScheme.background).drawBehind {
        // Each glow: its centre, its width and height as parts of the screen, and where it fades out.
        fun glow(color: Color, center: Offset, width: Float, height: Float, fade: Float) {
            val radius = size.height * height
            scale(scaleX = size.width * width / radius, scaleY = 1f, pivot = center) {
                // The glow's whole circle, so stretching it never shows an edge.
                drawRect(
                    Brush.radialGradient(
                        0f to color,
                        fade to color.copy(alpha = 0f),
                        center = center,
                        radius = radius
                    ),
                    topLeft = center - Offset(radius, radius),
                    size = Size(radius * 2, radius * 2)
                )
            }
        }
        glow(glows[0], Offset(0f, 0f), 1.2f, 0.7f, 0.62f)
        glow(glows[1], Offset(size.width * 1.05f, size.height * 0.35f), 1f, 0.6f, 0.58f)
        glow(glows[2], Offset(size.width * 0.4f, size.height * 1.05f), 1.1f, 0.6f, 0.62f)
    }
}

/** Spec screen 2. */
@Composable
fun WelcomeScreen(onNext: () -> Unit) {
    SetupFrame(
        modifier = Modifier.welcomeBackground(),
        bottom = {
            InkButton(
                stringResource(R.string.welcome_next),
                onClick = onNext,
                modifier = Modifier.fillMaxWidth()
            )
        }
    ) {
        AppMark()
        Image(
            painterResource(R.drawable.illustration_welcome),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .height(243.dp)
                // Below the feet the plants run on, so they fade out instead of ending in a line.
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.verticalGradient(0.9f to Color.Black, 1f to Color.Transparent),
                        blendMode = BlendMode.DstIn
                    )
                }
        )
        PenWriting(
            stringResource(R.string.welcome_title),
            style = PenNote.copy(fontSize = 44.sp, lineHeight = 48.sp),
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Text(
            stringResource(R.string.welcome_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center
        )
    }
}

/** The app icon, small, in a rounded square (the spec's "mark"). */
@Composable
private fun AppMark() {
    Box(
        modifier = Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)),
        contentAlignment = Alignment.Center
    ) {
        // The icon's layers are 108 units with the visible part in the middle 72.
        listOf(R.drawable.ic_launcher_background, R.drawable.ic_launcher_foreground).forEach {
            Image(painterResource(it), contentDescription = null, Modifier.requiredSize(45.dp))
        }
    }
}

/** Spec screen 3, shown before Android asks for contacts. */
@Composable
fun ContactsAskScreen(onBack: () -> Unit, onShowContacts: () -> Unit, onOneByOne: () -> Unit) {
    SetupFrame(
        modifier = Modifier.welcomeBackground(),
        bottom = {
            InkButton(
                stringResource(R.string.contacts_ask_show),
                onClick = onShowContacts,
                icon = R.drawable.ic_users,
                modifier = Modifier.fillMaxWidth()
            )
            PenLinkButton(stringResource(R.string.contacts_ask_one_by_one), onClick = onOneByOne)
        }
    ) {
        BackButton(onClick = onBack)
        PeopleAroundABadge(Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp))
        CircledHeading(
            start = stringResource(R.string.contacts_ask_title_start),
            circled = stringResource(R.string.contacts_ask_title_circled),
            stroke = PeopleCircle,
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            stringResource(R.string.contacts_ask_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary
        )
    }
}

/** Four people around the contacts badge, as drawn on spec screen 3. */
@Composable
private fun PeopleAroundABadge(modifier: Modifier = Modifier) {
    val extra = BeenAWhileTheme.extraColors
    val pen = MaterialTheme.colorScheme.tertiary
    val ringDrawn = rememberDrawIn()
    Box(modifier.size(width = 255.dp, height = 192.dp)) {
        // Letter, pastel, and where the avatar sits.
        listOf(
            Triple("M", 0, Pair(8, 38)),
            Triple("A", 2, Pair(191, 38)),
            Triple("P", 1, Pair(56, 107)),
            Triple("R", 3, Pair(143, 107))
        ).forEach { (letter, color, at) ->
            Box(Modifier.offset(at.first.dp, at.second.dp)) { Avatar(letter, color) }
        }
        Box(
            modifier = Modifier
                .offset(87.dp, 8.dp)
                .size(82.dp)
                .drawBehind {
                    val reach = 11.dp.toPx()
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
                painterResource(R.drawable.ic_address_book),
                contentDescription = null,
                tint = extra.onTile,
                modifier = Modifier.size(38.dp)
            )
        }
    }
}

/**
 * Spec screen 5: adding people one at a time with Android's own chooser, when the app may not
 * read contacts.
 */
@Composable
fun OneByOneScreen(
    added: List<PickedContact>,
    chooserMissing: Boolean,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onContinue: () -> Unit
) {
    SetupFrame(
        bottom = {
            PenLinkButton(stringResource(R.string.one_by_one_settings), onClick = onOpenSettings)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CountText(
                    pluralStringResource(R.plurals.one_by_one_added, added.size, added.size),
                    added.size,
                    Modifier.weight(1f)
                )
                InkButton(
                    stringResource(R.string.continue_button),
                    onClick = onContinue,
                    enabled = added.isNotEmpty()
                )
            }
        }
    ) {
        BackButton(onClick = onBack)
        Text(
            stringResource(R.string.one_by_one_title),
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            stringResource(R.string.one_by_one_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary
        )
        // The gap above the list folds with it, so what's below moves up once.
        Column {
            PenNoteText(stringResource(R.string.one_by_one_note))
            AnimatedVisibility(visible = added.isNotEmpty(), enter = foldIn(), exit = foldOut()) {
                Box(Modifier.padding(top = 18.dp)) { AddedList(added, onRemove) }
            }
        }
        SoftButton(
            stringResource(R.string.one_by_one_add),
            onClick = onAdd,
            icon = R.drawable.ic_user_plus,
            modifier = Modifier.fillMaxWidth()
        )
        AnimatedVisibility(visible = chooserMissing, enter = foldIn(), exit = foldOut()) {
            Text(
                stringResource(R.string.one_by_one_no_chooser),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun AddedList(added: List<PickedContact>, onRemove: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    // Someone removed leaves [added] at once, but their row stays here until it has folded away.
    val rows = remember { mutableStateListOf(*added.toTypedArray()) }
    val currentAdded by rememberUpdatedState(added)
    LaunchedEffect(added) {
        added.forEach { person ->
            val at = rows.indexOfFirst { it.lookupKey == person.lookupKey }
            if (at < 0) rows += person else rows[at] = person
        }
    }
    ListCard {
        Column {
            rows.forEachIndexed { index, person ->
                key(person.lookupKey) {
                    AnimatedVisibility(
                        visible = added.any { it.lookupKey == person.lookupKey },
                        exit = fadeOut(motion.fastEffectsSpec()) +
                            shrinkVertically(motion.fastSpatialSpec())
                    ) {
                        DisposableEffect(Unit) {
                            onDispose {
                                if (currentAdded.none { it.lookupKey == person.lookupKey }) {
                                    rows.remove(person)
                                }
                            }
                        }
                        // Drawn rather than laid out, so a divider going (when the first
                        // row is removed) moves nothing.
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
                            AddedRow(person, onRemove)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddedRow(person: PickedContact, onRemove: (String) -> Unit) {
    val name = person.name?.trim()?.takeIf { it.isNotEmpty() }
    val shown = name ?: person.phoneNumber
    Row(
        modifier = Modifier.padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(
            initialOf(name),
            colorIndex = person.id?.let(::colorIndexOf) ?: 0,
            size = 46.dp,
            letterSize = 17.sp
        )
        Spacer(Modifier.width(16.dp))
        Text(shown, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        IconButton(onClick = { onRemove(person.lookupKey) }) {
            Icon(
                painterResource(R.drawable.ic_x),
                contentDescription = stringResource(R.string.people_remove_button, shown),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WelcomePreview() {
    BeenAWhileTheme { Surface { WelcomeScreen(onNext = {}) } }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ContactsAskPreview() {
    BeenAWhileTheme {
        Surface { ContactsAskScreen(onBack = {}, onShowContacts = {}, onOneByOne = {}) }
    }
}

@Preview(name = "Light")
@Composable
private fun OneByOnePreview() {
    BeenAWhileTheme {
        Surface {
            OneByOneScreen(
                added = listOf(
                    PickedContact("1", "Mom", "+44 7700 900001", id = 1),
                    PickedContact("2", "Priya Sharma", "+44 7700 900002", id = 2)
                ),
                chooserMissing = false,
                onBack = {},
                onAdd = {},
                onRemove = {},
                onOpenSettings = {},
                onContinue = {}
            )
        }
    }
}
