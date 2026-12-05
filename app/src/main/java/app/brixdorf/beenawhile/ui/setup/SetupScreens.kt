// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.setup

import androidx.compose.runtime.Composable
import app.brixdorf.beenawhile.data.PickedContact

@Composable
fun WelcomeScreen(onNext: () -> Unit) = Unit

@Composable
fun ContactsAskScreen(onBack: () -> Unit, onShowContacts: () -> Unit, onOneByOne: () -> Unit) = Unit

@Composable
fun OneByOneScreen(
    added: List<PickedContact>,
    chooserMissing: Boolean,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onContinue: () -> Unit
) = Unit
