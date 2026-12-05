// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.setup

import android.Manifest.permission.READ_CONTACTS
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/** True when the app may read contacts. */
fun Context.mayReadContacts() =
    ContextCompat.checkSelfPermission(this, READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

/** Spec screen 3: asks Android for contacts when "Show my contacts" is tapped. */
@Composable
fun ContactsAskRoute(
    onBack: () -> Unit,
    onContactsAllowed: () -> Unit,
    onContactsRefused: () -> Unit,
    onOneByOne: () -> Unit
) {
    val askForContacts = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { allowed -> if (allowed) onContactsAllowed() else onContactsRefused() }
    ContactsAskScreen(
        onBack = onBack,
        onShowContacts = { askForContacts.launch(READ_CONTACTS) },
        onOneByOne = onOneByOne
    )
}

/** Android's own chooser for one phone number. It needs no permission. */
private class PickPhoneNumber : ActivityResultContract<Unit, Uri?>() {
    override fun createIntent(context: Context, input: Unit) =
        Intent(Intent.ACTION_PICK, Phone.CONTENT_URI)

    override fun parseResult(resultCode: Int, intent: Intent?) =
        intent?.data?.takeIf { resultCode == Activity.RESULT_OK }
}

/**
 * Spec screen 5. If contacts get allowed in Settings while it's open, [onContactsAllowed] hands
 * over to the picker.
 */
@Composable
fun OneByOneRoute(
    inSetup: Boolean,
    onBack: () -> Unit,
    onDone: () -> Unit,
    onContactsAllowed: () -> Unit,
    viewModel: OneByOneViewModel = viewModel(factory = OneByOneViewModel.factory(inSetup))
) {
    val context = LocalContext.current
    val added by viewModel.added.collectAsStateWithLifecycle()
    val chooserMissing by viewModel.chooserMissing.collectAsStateWithLifecycle()
    val done by viewModel.done.collectAsStateWithLifecycle()
    val pickNumber = rememberLauncherForActivityResult(PickPhoneNumber(), viewModel::onPicked)
    val allowedAtStart = rememberSaveable { context.mayReadContacts() }

    LifecycleResumeEffect(Unit) {
        if (!allowedAtStart && context.mayReadContacts()) viewModel.switchToPicker()
        onPauseOrDispose {}
    }
    LaunchedEffect(done) {
        when (done) {
            OneByOneViewModel.Done.Finished -> onDone()
            OneByOneViewModel.Done.ToPicker -> onContactsAllowed()
            null -> Unit
        }
    }

    OneByOneScreen(
        added = added,
        chooserMissing = chooserMissing,
        onBack = onBack,
        onAdd = {
            try {
                pickNumber.launch(Unit)
            } catch (_: ActivityNotFoundException) {
                viewModel.onChooserMissing()
            }
        },
        onRemove = viewModel::remove,
        onOpenSettings = {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
            )
        },
        onContinue = viewModel::finish
    )
}
