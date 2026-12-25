package com.tawakkul.feature.hub

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.designsystem.component.LateAlertsCard
import com.tawakkul.core.designsystem.component.QuestionCard

@Composable
internal fun AlertsCard(alerts: AlertsState, onAnswer: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val spaced = modifier.padding(bottom = dimensionResource(R.dimen.hub_question_gap))
    if (alerts.asksAboutTheAdhan) {
        QuestionCard(
            title = stringResource(R.string.hub_adhan_question),
            body = stringResource(R.string.hub_adhan_question_body),
            modifier = spaced,
        ) {
            TextButton(onClick = { onAnswer(false) }) { Text(stringResource(R.string.hub_adhan_no)) }
            Button(onClick = { onAnswer(true) }) { Text(stringResource(R.string.hub_adhan_yes)) }
        }
    } else if (alerts.mayBeLate) {
        LateAlertsCard(spaced)
    }
}
