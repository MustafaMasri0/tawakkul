package com.tawakkul.feature.adhkar

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.tawakkul.core.designsystem.component.QuestionCard
import com.tawakkul.core.designsystem.component.QuickCloseSheet
import com.tawakkul.core.designsystem.component.clockTime
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.AdhkarSet

@Composable
internal fun EndText(state: AdhkarSetUiState.Ready, actions: AdhkarSetActions, modifier: Modifier = Modifier) {
    val missed = state.missed.size
    Column(
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.adhkar_card_padding)),
        modifier = modifier,
    ) {
        Text(
            text = if (state.progress.isFinished) {
                stringResource(R.string.adhkar_end_finished)
            } else {
                pluralStringResource(R.plurals.adhkar_end_missed, missed, localizedNumber(missed))
            },
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.progress.isFinished && state.asks.toRemind) ReminderQuestion(actions)
    }
}

@Composable
internal fun EndButtons(state: AdhkarSetUiState.Ready, actions: AdhkarSetActions, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        val next = state.next
        when {
            !state.progress.isFinished -> Button(onClick = actions.onClose) {
                Text(stringResource(R.string.adhkar_close))
            }

            next == null -> Button(onClick = actions.onBack) { Text(stringResource(R.string.adhkar_done)) }

            else -> {
                Button(onClick = { actions.onContinue(next) }) {
                    Text(
                        text = stringResource(
                            if (next == AdhkarSet.Morning) {
                                R.string.adhkar_continue_morning
                            } else {
                                R.string.adhkar_continue_evening
                            },
                        ),
                        textAlign = TextAlign.Center,
                    )
                }
                TextButton(onClick = actions.onBack) { Text(stringResource(R.string.adhkar_done)) }
            }
        }
    }
}

@Composable
private fun ReminderQuestion(actions: AdhkarSetActions) {
    LaunchedEffect(Unit) { actions.onQuestionShown() }
    QuestionCard(
        title = stringResource(R.string.adhkar_question),
        body = stringResource(R.string.adhkar_question_body),
        modifier = Modifier.pointerInput(Unit) { detectTapGestures {} },
    ) {
        TextButton(onClick = { actions.onReminderAnswer(false) }) { Text(stringResource(R.string.adhkar_no_thanks)) }
        Button(onClick = { actions.onReminderAnswer(true) }) { Text(stringResource(R.string.adhkar_remind_me)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SleepOffer(asks: Asks, actions: AdhkarSetActions) {
    LaunchedEffect(Unit) { actions.onSleepOfferShown() }
    val sheet = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    QuickCloseSheet(sheet, onDismiss = actions.onSleepOfferClosed) {
        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.adhkar_text_gap)),
            modifier = Modifier
                .padding(horizontal = dimensionResource(R.dimen.adhkar_card_padding))
                .padding(bottom = dimensionResource(R.dimen.adhkar_card_padding)),
        ) {
            Text(
                text = stringResource(R.string.adhkar_sleep_offer, clockTime(asks.sleepTime)),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(R.string.adhkar_sleep_offer_body), style = MaterialTheme.typography.bodyMedium)
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { actions.onSleepAnswer(true) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.adhkar_remind_me))
                }
                TextButton(onClick = { actions.onSleepAnswer(false) }) {
                    Text(stringResource(R.string.adhkar_no_thanks))
                }
            }
        }
    }
}
