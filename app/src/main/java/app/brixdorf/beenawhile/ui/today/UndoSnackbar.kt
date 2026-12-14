// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.today

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.ui.rememberShareApp
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import kotlinx.coroutines.launch

/**
 * Tells [viewModel] when the app is back on screen, and then, after a reach-out, shows "Counted
 * as a reach-out" with Undo in [host] for Material's short time. For Today it is kept by the
 * tabs, so switching tabs doesn't cut it short.
 *
 * Once that closes without Undo, the share pop-up shows if it's due: the only moment it does.
 * [mayInterrupt]: false when the user has moved on to something else meanwhile.
 */
@Composable
fun ReachOutUndo(
    viewModel: ReachOutViewModel,
    host: SnackbarHostState,
    mayInterrupt: () -> Boolean
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    val undo by viewModel.undo.collectAsStateWithLifecycle()
    val message = stringResource(R.string.today_counted)
    val action = stringResource(R.string.today_undo)
    val context = LocalContext.current
    val container = (context.applicationContext as BeenAWhileApplication).container
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var askToShare by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(undo) {
        if (undo != null) {
            val result = host.showSnackbar(message, action, duration = SnackbarDuration.Short)
            val undone = result == SnackbarResult.ActionPerformed
            val ask = !undone && viewModel.mayAskToShare() && context.shareAskDue() &&
                // Looked at last. Left again, the app would open on the pop-up next time.
                lifecycle.currentState == Lifecycle.State.RESUMED && mayInterrupt()
            viewModel.closeUndo(undone)
            if (ask) {
                askToShare = true
                container.appScope.launch { container.shareAsk.asked() }
            }
        }
    }
    if (askToShare) {
        val share = rememberShareApp()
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
}

/** The spec's snackbar: ink, rounded, its action with an icon. */
@Composable
fun UndoSnackbar(data: SnackbarData) {
    val colors = MaterialTheme.colorScheme
    val actionColor = BeenAWhileTheme.extraColors.snackbarAction
    Snackbar(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(20.dp),
        containerColor = colors.inverseSurface,
        contentColor = colors.inverseOnSurface,
        action = data.visuals.actionLabel?.let { label ->
            {
                TextButton(
                    onClick = data::performAction,
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_arrow_back_up),
                        contentDescription = null,
                        tint = actionColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        label,
                        color = actionColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
        }
    ) {
        Text(
            data.visuals.message,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}
