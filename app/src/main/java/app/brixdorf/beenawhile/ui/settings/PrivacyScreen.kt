// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.ui.components.PenLinkButton
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme

/** Spec screen 54. */
@Composable
fun PrivacyScreen(onBack: () -> Unit, onFullPolicy: () -> Unit) {
    val extra = BeenAWhileTheme.extraColors
    SettingsFrame(stringResource(R.string.privacy_title), onBack) {
        SettingsGroup(stringResource(R.string.privacy_in_short)) {
            Line(R.drawable.ic_lock, extra.sky, stringResource(R.string.privacy_on_phone))
            RowDivider()
            Line(R.drawable.ic_eye_off, extra.mint, stringResource(R.string.privacy_never_shared))
            RowDivider()
            Line(R.drawable.ic_chart_line, extra.butter, stringResource(R.string.privacy_analytics))
            RowDivider()
            Line(R.drawable.ic_cloud_upload, extra.peach, stringResource(R.string.privacy_backups))
        }
        PenLinkButton(
            stringResource(R.string.privacy_full),
            onClick = onFullPolicy,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
private fun Line(@DrawableRes icon: Int, color: Color, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        IconTile(icon, color)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
