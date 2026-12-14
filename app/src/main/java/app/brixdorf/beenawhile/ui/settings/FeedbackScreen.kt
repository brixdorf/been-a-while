// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.data.FEEDBACK_LIMIT
import app.brixdorf.beenawhile.ui.components.InkButton
import app.brixdorf.beenawhile.ui.components.foldIn
import app.brixdorf.beenawhile.ui.components.foldOut
import app.brixdorf.beenawhile.ui.setup.field
import app.brixdorf.beenawhile.ui.theme.BeenAWhileTheme
import java.text.NumberFormat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

enum class FeedbackStatus { WRITING, SENDING, SENT, NOT_SENT }

class FeedbackViewModel(private val send: suspend (message: String, email: String) -> Boolean) :
    ViewModel() {
    private val _status = MutableStateFlow(FeedbackStatus.WRITING)
    val status: StateFlow<FeedbackStatus> = _status

    fun send(message: String, email: String) {
        if (_status.value == FeedbackStatus.SENDING) return
        _status.value = FeedbackStatus.SENDING
        viewModelScope.launch {
            _status.value =
                if (send.invoke(message, email)) FeedbackStatus.SENT else FeedbackStatus.NOT_SENT
        }
    }

    /** What came of the last one goes as the next is written. */
    fun onWriting() {
        _status.value = FeedbackStatus.WRITING
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as BeenAWhileApplication
                FeedbackViewModel(app.container.feedback::send)
            }
        }
    }
}

@Composable
fun FeedbackRoute(
    onBack: () -> Unit,
    viewModel: FeedbackViewModel = viewModel(factory = FeedbackViewModel.Factory)
) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    var message by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(status) {
        if (status == FeedbackStatus.SENT) {
            message = ""
            email = ""
        }
    }
    FeedbackScreen(
        message,
        email,
        status,
        onBack,
        onMessage = {
            message = it
            viewModel.onWriting()
        },
        onEmail = {
            email = it
            viewModel.onWriting()
        },
        onSend = { viewModel.send(message, email) }
    )
}

@Composable
fun FeedbackScreen(
    message: String,
    email: String,
    status: FeedbackStatus,
    onBack: () -> Unit,
    onMessage: (String) -> Unit,
    onEmail: (String) -> Unit,
    onSend: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val sending = status == FeedbackStatus.SENDING
    SettingsFrame(stringResource(R.string.feedback_title), onBack) {
        Text(
            stringResource(R.string.feedback_body),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondary
        )
        Column {
            Field(
                stringResource(R.string.feedback_message),
                message,
                onChange = { onMessage(it.take(FEEDBACK_LIMIT)) },
                readOnly = sending,
                minHeight = 160.dp,
                keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
            AnimatedVisibility(
                message.length >= FEEDBACK_LIMIT * 9 / 10,
                Modifier,
                foldIn(),
                foldOut()
            ) {
                val number = NumberFormat.getIntegerInstance()
                Text(
                    stringResource(
                        R.string.feedback_length,
                        number.format(message.length),
                        number.format(FEEDBACK_LIMIT)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
            }
        }
        Field(
            stringResource(R.string.feedback_email),
            email,
            onChange = onEmail,
            readOnly = sending,
            singleLine = true,
            keyboard = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done
            )
        )
        Text(
            stringResource(R.string.feedback_note),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
        // Above the button, where it is seen however long the message. Keeps its words while it
        // folds away.
        var outcome by rememberSaveable { mutableStateOf(R.string.feedback_sent) }
        when (status) {
            FeedbackStatus.SENT -> outcome = R.string.feedback_sent
            FeedbackStatus.NOT_SENT -> outcome = R.string.feedback_not_sent
            else -> Unit
        }
        Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            AnimatedVisibility(
                status == FeedbackStatus.SENT || status == FeedbackStatus.NOT_SENT,
                Modifier,
                foldIn(),
                foldOut()
            ) {
                Text(
                    stringResource(outcome),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        InkButton(
            stringResource(R.string.feedback_send),
            onClick = onSend,
            enabled = message.isNotBlank() && !sending,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    readOnly: Boolean,
    keyboard: KeyboardOptions,
    singleLine: Boolean = false,
    minHeight: Dp = 48.dp
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            // Read as the field's own name.
            modifier = Modifier.clearAndSetSemantics {}
        )
        BasicTextField(
            value = value,
            onValueChange = onChange,
            readOnly = readOnly,
            singleLine = singleLine,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.tertiary),
            keyboardOptions = keyboard,
            modifier = Modifier
                .field(BeenAWhileTheme.extraColors.card, colors.outlineVariant)
                .heightIn(min = minHeight)
                .semantics { contentDescription = label },
            decorationBox = { field ->
                Box(
                    Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    contentAlignment = Alignment.TopStart
                ) { field() }
            }
        )
    }
}
