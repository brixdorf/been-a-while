// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.ui.EMAIL
import app.brixdorf.beenawhile.ui.SOURCE_CODE_URL
import app.brixdorf.beenawhile.ui.WEBSITE_URL
import app.brixdorf.beenawhile.ui.appVersion
import app.brixdorf.beenawhile.ui.components.AppIcon
import app.brixdorf.beenawhile.ui.components.ListCard
import app.brixdorf.beenawhile.ui.openPage
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import app.brixdorf.beenawhile.ui.writeEmail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** [onLicence]: opens the licence of what has this name, or the app's own for null. */
@Composable
fun AboutRoute(onBack: () -> Unit, onLicence: (name: String?) -> Unit) {
    val context = LocalContext.current
    val credits by produceState(emptyList<Credit>(), context) {
        value = withContext(Dispatchers.IO) { allCredits(context) }
    }
    AboutScreen(
        version = remember(context) { context.appVersion() },
        credits = credits,
        onBack = onBack,
        onEmail = { context.writeEmail() },
        onWebsite = { context.openPage(WEBSITE_URL) },
        onSource = { context.openPage(SOURCE_CODE_URL) },
        onLicence = onLicence
    )
}

/** Spec screen 59, with a note from Romit. */
@Composable
fun AboutScreen(
    version: String,
    credits: List<Credit>,
    onBack: () -> Unit,
    onEmail: () -> Unit,
    onWebsite: () -> Unit,
    onSource: () -> Unit,
    onLicence: (name: String?) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val extra = BeenAWhileTheme.extraColors
    SettingsFrame(title = null, onBack = onBack) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            AppIcon(size = 72.dp, corner = 20.dp)
            Column {
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    stringResource(R.string.about_version, version),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
        Text(
            AnnotatedString.fromHtml(
                stringResource(R.string.about_note, "mailto:$EMAIL", WEBSITE_URL),
                linkStyles = TextLinkStyles(
                    SpanStyle(color = colors.tertiary, textDecoration = TextDecoration.Underline)
                ),
                linkInteractionListener = { link ->
                    if ((link as LinkAnnotation.Url).url == WEBSITE_URL) onWebsite() else onEmail()
                }
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondary
        )
        Text(
            stringResource(R.string.about_body),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondary
        )
        ListCard {
            Column {
                LinkRow(
                    R.drawable.ic_brand_github,
                    extra.sky,
                    stringResource(R.string.about_source),
                    onClick = onSource
                )
                RowDivider()
                LinkRow(
                    R.drawable.ic_license,
                    extra.butter,
                    stringResource(R.string.about_licence),
                    onClick = { onLicence(null) },
                    value = "GPL 3.0"
                )
            }
        }
        if (credits.isNotEmpty()) {
            SettingsGroup(stringResource(R.string.about_made_with)) {
                credits.forEachIndexed { index, credit ->
                    if (index > 0) RowDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onLicence(credit.name) }
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 18.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            credit.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        LicenceChip(credit.licence)
                    }
                }
            }
        }
    }
}

@Composable
private fun LicenceChip(text: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = colors.background,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = colors.secondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun LicenceRoute(name: String?, onBack: () -> Unit) {
    val context = LocalContext.current
    val credit by produceState<Credit?>(null, context, name) {
        value = withContext(Dispatchers.IO) {
            if (name == null) {
                appLicence(context)
            } else {
                allCredits(context).first { it.name == name }
            }
        }
    }
    LicenceScreen(credit, onBack)
}

/** Spec screen 60: a licence in the app's own fonts. Null while it loads. */
@Composable
fun LicenceScreen(credit: Credit?, onBack: () -> Unit) {
    SettingsFrame(title = null, onBack = onBack) {
        if (credit == null) return@SettingsFrame
        // Who made it goes with its name, not with the licence, which they didn't write.
        Column {
            Text(
                credit.name,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                stringResource(R.string.about_by, credit.by),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LicenceChip(credit.licenceName)
        val paragraphs = remember(credit) { licenceParagraphs(credit.text) }
        SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                paragraphs.forEach {
                    Text(
                        it.text,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (it.heading) FontWeight.Bold else null,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}
