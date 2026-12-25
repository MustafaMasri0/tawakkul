package com.tawakkul.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.designsystem.R

@Composable
fun QuestionCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    color: Color = MaterialTheme.colorScheme.secondaryContainer,
    buttons: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.largeIncreased,
        color = color,
        modifier = modifier.fillMaxWidth(),
    ) {
        val gap = Arrangement.spacedBy(dimensionResource(R.dimen.designsystem_card_gap))
        Column(
            verticalArrangement = gap,
            modifier = Modifier.padding(dimensionResource(R.dimen.designsystem_card_padding)),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.designsystem_card_icon_gap))) {
                if (icon != null) Icon(painterResource(icon), contentDescription = null)
                Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            }
            Text(body, style = MaterialTheme.typography.bodyMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(
                    dimensionResource(R.dimen.designsystem_card_gap),
                    Alignment.End,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) { buttons() }
        }
    }
}

@Composable
fun LateAlertsCard(modifier: Modifier = Modifier) {
    val openSettings = rememberPhoneSettings()
    QuestionCard(
        title = stringResource(R.string.designsystem_late_alerts_title),
        body = stringResource(R.string.designsystem_late_alerts_body),
        modifier = modifier,
    ) {
        Button(onClick = { openSettings(PhoneSetting.ExactAlarms) }) {
            Text(stringResource(R.string.designsystem_allow))
        }
    }
}
