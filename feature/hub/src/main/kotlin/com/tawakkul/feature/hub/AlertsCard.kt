package com.tawakkul.feature.hub

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.designsystem.component.QuestionCard
import com.tawakkul.core.model.AlertProblem

@Composable
internal fun AlertsCard(alerts: AlertsState, actions: HubActions, modifier: Modifier = Modifier) {
    val spaced = modifier.padding(bottom = dimensionResource(R.dimen.hub_question_gap))
    if (alerts.asksAboutTheAdhan) {
        QuestionCard(
            title = stringResource(R.string.hub_adhan_question),
            body = stringResource(R.string.hub_adhan_question_body),
            modifier = spaced,
        ) {
            TextButton(onClick = { actions.onAnswerAdhan(false) }) { Text(stringResource(R.string.hub_adhan_no)) }
            Button(onClick = { actions.onAnswerAdhan(true) }) { Text(stringResource(R.string.hub_adhan_yes)) }
        }
    } else if (alerts.problem != null) {
        ProblemCard(alerts.problem, actions, spaced)
    }
}

@Composable
private fun ProblemCard(problem: AlertProblem, actions: HubActions, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val text = problem.text ?: return
    QuestionCard(
        title = stringResource(text.title),
        body = stringResource(text.body),
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        icon = R.drawable.hub_ic_alert_off,
        color = colors.tertiaryContainer,
    ) {
        TextButton(
            onClick = { actions.onHideProblem(problem) },
            colors = ButtonDefaults.textButtonColors(contentColor = colors.onTertiaryContainer),
        ) { Text(stringResource(R.string.hub_not_now)) }
        Button(
            onClick = { actions.onFixProblem(problem) },
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.onTertiaryContainer,
                contentColor = colors.tertiaryContainer,
            ),
        ) { Text(stringResource(text.fix)) }
    }
}

private class ProblemText(
    @StringRes val title: Int,
    @StringRes val body: Int,
    @StringRes val fix: Int = R.string.hub_open_settings,
)

private val AlertProblem.text: ProblemText?
    get() = when (this) {
        AlertProblem.Notifications ->
            ProblemText(R.string.hub_notifications_off, R.string.hub_notifications_off_body)

        AlertProblem.SomeNotifications ->
            ProblemText(R.string.hub_some_notifications_off, R.string.hub_some_notifications_off_body)

        AlertProblem.Battery -> ProblemText(R.string.hub_restricted, R.string.hub_restricted_body)

        AlertProblem.ExactAlarms -> ProblemText(R.string.hub_late, R.string.hub_late_body)

        AlertProblem.Clock -> ProblemText(R.string.hub_clock, R.string.hub_clock_body, R.string.hub_choose_city)

        AlertProblem.AlarmVolume -> ProblemText(R.string.hub_volume_off, R.string.hub_volume_off_body)

        AlertProblem.Missed -> ProblemText(R.string.hub_missed, R.string.hub_missed_body, R.string.hub_see_why)

        AlertProblem.NoneOn, AlertProblem.City -> null
    }
