// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.brixdorf.beenawhile.ui.BeenAWhileApp
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BeenAWhileTheme {
                BeenAWhileApp((application as BeenAWhileApplication).container.setupRepository)
            }
        }
    }
}
