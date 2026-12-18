// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.data.AnalyticsRepository
import app.brixdorf.beenawhile.data.Appearance
import app.brixdorf.beenawhile.data.AppearanceRepository
import app.brixdorf.beenawhile.data.ReminderRepository
import app.brixdorf.beenawhile.reminders.ReminderSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsState(
    val reminders: ReminderSettings,
    val appearance: Appearance,
    /** "Help improve the app" is on. */
    val analytics: Boolean
)

/** Spec screens 42 to 52. [saveReminders] saves reminder settings and sets their alarms. */
class SettingsViewModel(
    private val reminderRepository: ReminderRepository,
    private val appearanceRepository: AppearanceRepository,
    private val analyticsRepository: AnalyticsRepository,
    private val saveReminders: suspend (ReminderSettings) -> Unit
) : ViewModel() {
    /** Null until the saved settings have loaded. */
    val state: StateFlow<SettingsState?> = combine(
        reminderRepository.settings,
        appearanceRepository.appearance,
        analyticsRepository.on,
        ::SettingsState
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Saves [settings]; unchanged ones leave this week's surprise reminders as they are. */
    fun save(settings: ReminderSettings) {
        if (settings == state.value?.reminders) return
        viewModelScope.launch { saveReminders(settings) }
    }

    fun save(appearance: Appearance) {
        viewModelScope.launch { appearanceRepository.save(appearance) }
    }

    fun saveAnalytics(on: Boolean) {
        viewModelScope.launch { analyticsRepository.save(on) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BeenAWhileApplication).container
                SettingsViewModel(
                    container.reminderRepository,
                    container.appearanceRepository,
                    container.analyticsRepository,
                    container::saveReminders
                )
            }
        }
    }
}
