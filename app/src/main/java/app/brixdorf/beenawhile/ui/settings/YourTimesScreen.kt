// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.reminders.ChosenTime
import app.brixdorf.beenawhile.ui.components.InkButton
import app.brixdorf.beenawhile.ui.setup.ChosenTimes
import app.brixdorf.beenawhile.ui.setup.ExactAskSheet
import app.brixdorf.beenawhile.ui.setup.RemindersState
import app.brixdorf.beenawhile.ui.setup.RemindersViewModel
import app.brixdorf.beenawhile.ui.setup.rememberExactAsk
import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.coroutines.launch

/**
 * Spec screens 44 and 45: the user's own times, saved only by Save. [switching]: opened by
 * picking I choose, which is what Save then turns on.
 */
@Composable
fun YourTimesRoute(
    switching: Boolean,
    onBack: () -> Unit,
    viewModel: RemindersViewModel = viewModel(factory = RemindersViewModel.factory(switching))
) {
    val container = (LocalContext.current.applicationContext as BeenAWhileApplication).container
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val exactAsk = rememberExactAsk(onNext = onBack)
    state?.let {
        YourTimesScreen(
            state = it,
            onBack = onBack,
            onSaveTimes = viewModel::saveTimes,
            onDelete = viewModel::delete,
            onSave = {
                scope.launch {
                    viewModel.save().join()
                    container.appScope.launch { container.reminders.update() }
                    exactAsk.askOrGoOn(it.settings.style)
                }
            }
        )
        if (exactAsk.shown) {
            ExactAskSheet(exactAsk::openSettings, exactAsk::skip, exactAsk::close)
        }
    }
}

@Composable
fun YourTimesScreen(
    state: RemindersState,
    onBack: () -> Unit,
    onSaveTimes: (ChosenTime?, Set<DayOfWeek>, LocalTime, String) -> Unit,
    onDelete: (ChosenTime) -> Unit,
    onSave: () -> Unit
) {
    SettingsFrame(
        stringResource(R.string.your_times_title),
        onBack,
        bottom = {
            InkButton(
                stringResource(R.string.your_times_save),
                onClick = onSave,
                enabled = state.settings.chosenTimes.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            )
        }
    ) {
        state.startedWith?.let { count ->
            Text(
                pluralStringResource(R.plurals.your_times_started, count, count),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        ChosenTimes(state.settings, onSaveTimes, onDelete)
    }
}
