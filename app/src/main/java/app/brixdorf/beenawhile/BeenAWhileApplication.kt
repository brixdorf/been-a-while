// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.app.Application

class BeenAWhileApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
