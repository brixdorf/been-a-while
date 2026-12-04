// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.app.Application
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

class BeenAWhileApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        MainScope().launch { addSampleData(container.database.personDao(), container.clock) }
    }
}
