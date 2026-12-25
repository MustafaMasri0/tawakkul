package com.tawakkul.core.designsystem.component

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.core.net.toUri
import com.tawakkul.core.designsystem.R

@Composable
fun QuestionCard(title: String, body: String, modifier: Modifier = Modifier, buttons: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.largeIncreased,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        val gap = Arrangement.spacedBy(dimensionResource(R.dimen.designsystem_card_gap))
        Column(
            verticalArrangement = gap,
            modifier = Modifier.padding(dimensionResource(R.dimen.designsystem_card_padding)),
        ) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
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
    val allow = rememberExactAlarmRequest()
    QuestionCard(
        title = stringResource(R.string.designsystem_late_alerts_title),
        body = stringResource(R.string.designsystem_late_alerts_body),
        modifier = modifier,
    ) {
        Button(onClick = allow) { Text(stringResource(R.string.designsystem_allow)) }
    }
}

@Composable
private fun rememberExactAlarmRequest(): () -> Unit {
    val context = LocalContext.current
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return {}
    return {
        try {
            val page = "package:${context.packageName}".toUri()
            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, page))
        } catch (error: ActivityNotFoundException) {
            Log.w("LateAlertsCard", "This phone has no page for alarms", error)
        }
    }
}
