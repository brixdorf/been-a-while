// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.picker

import androidx.compose.runtime.Composable
import app.brixdorf.beenawhile.data.contacts.Contact

@Composable
fun PickerScreen(
    items: List<PickerItem>?,
    query: String,
    picked: Map<String, String>,
    numberChoice: NumberChoice?,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onToggle: (Contact) -> Unit,
    onChooseNumber: (String) -> Unit,
    onDismissNumberChoice: () -> Unit,
    onContinue: () -> Unit
) = Unit
