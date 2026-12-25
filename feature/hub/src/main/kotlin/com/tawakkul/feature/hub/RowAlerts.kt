package com.tawakkul.feature.hub

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription

internal class RowAlerts(val isOn: Boolean, val onOpen: () -> Unit)

@Composable
internal fun Modifier.rowSemantics(spoken: String, alerts: RowAlerts?): Modifier {
    val state = stringResource(if (alerts?.isOn == true) R.string.hub_alerts_on else R.string.hub_alerts_off)
    val label = stringResource(R.string.hub_open_alerts)
    return clearAndSetSemantics {
        contentDescription = spoken
        if (alerts != null) {
            role = Role.Button
            stateDescription = state
            onClick(label) {
                alerts.onOpen()
                true
            }
        }
    }
}

@Composable
internal fun Bell(isOn: Boolean, isNext: Boolean) {
    val colors = MaterialTheme.colorScheme
    Icon(
        painter = painterResource(if (isOn) R.drawable.hub_ic_alert_on else R.drawable.hub_ic_alert_off),
        contentDescription = null,
        tint = when {
            isNext -> LocalContentColor.current
            isOn -> colors.primary
            else -> colors.onSurfaceVariant
        },
        modifier = Modifier
            .padding(start = dimensionResource(R.dimen.hub_bell_gap))
            .size(dimensionResource(R.dimen.hub_bell)),
    )
}

@Composable
internal fun BellSpace() {
    Spacer(Modifier.width(dimensionResource(R.dimen.hub_bell_gap) + dimensionResource(R.dimen.hub_bell)))
}
