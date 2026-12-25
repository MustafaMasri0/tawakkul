package com.tawakkul.feature.prayer

import androidx.annotation.StringRes
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.alarms.R as AlarmsR
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.model.Muezzin

@Composable
internal fun SampleButton(
    muezzin: Muezzin,
    isPlaying: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = if (isPlaying) {
        stringResource(R.string.prayer_alerts_stop_sample)
    } else {
        stringResource(R.string.prayer_alerts_play_sample, stringResource(muezzin.label))
    }
    FilledIconToggleButton(
        checked = isPlaying,
        onCheckedChange = { onToggle() },
        enabled = enabled,
        colors = IconButtonDefaults.filledIconToggleButtonColors(
            containerColor = Color.Transparent,
            checkedContentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = Color.Transparent,
        ),
        modifier = modifier.semantics { contentDescription = label },
    ) {
        Icon(
            painter = painterResource(
                if (isPlaying) DesignR.drawable.designsystem_ic_pause else DesignR.drawable.designsystem_ic_play,
            ),
            contentDescription = null,
        )
    }
}

@get:StringRes
internal val Muezzin.label: Int
    get() = when (this) {
        Muezzin.Alafasy -> AlarmsR.string.alarms_muezzin_alafasy
        Muezzin.AliMulla -> AlarmsR.string.alarms_muezzin_ali_mulla
    }
