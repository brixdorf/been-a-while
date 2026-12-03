// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import app.brixdorf.beenawhile.ui.theme.PenNote

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BeenAWhileTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ThemeSample(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

/** Temporary: shows the theme until the first real screen replaces it. */
@Composable
fun ThemeSample(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val extra = BeenAWhileTheme.extraColors
    var showTimePicker by remember { mutableStateOf(false) }
    var switchOn by remember { mutableStateOf(true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Greeting(name = "Android")
        Text("Display medium", style = type.displayMedium)
        Text("Headline medium", style = type.headlineMedium)
        Text("Headline small", style = type.headlineSmall)
        Text("Title medium", style = type.titleMedium)
        Text("Body medium", style = type.bodyMedium)
        Text("Label large", style = type.labelLarge)
        Text("Body small", style = type.bodySmall, color = colors.onSurfaceVariant)
        Text("LABEL SMALL", style = type.labelSmall, color = colors.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "Sky" to extra.sky,
                "Mint" to extra.mint,
                "Butter" to extra.butter,
                "Peach" to extra.peach
            ).forEach { (name, tile) ->
                Box(
                    Modifier
                        .weight(1f)
                        .background(tile, RoundedCornerShape(22.dp))
                        .padding(12.dp)
                ) {
                    Text(name, style = type.titleMedium, color = extra.onTile)
                }
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = extra.card,
            border = BorderStroke(1.dp, colors.outlineVariant)
        ) {
            Text("Card", Modifier.padding(16.dp), style = type.titleMedium)
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(onClick = { showTimePicker = true }) {
                Text("Show time picker", fontWeight = FontWeight.Bold)
            }
            Switch(checked = switchOn, onCheckedChange = { switchOn = it })
        }
        Text("a pen note", style = PenNote, color = colors.tertiary)
    }

    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("OK") }
            },
            text = { TimePicker(state = rememberTimePickerState()) }
        )
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun ThemeSamplePreview() {
    BeenAWhileTheme {
        Surface { ThemeSample() }
    }
}
