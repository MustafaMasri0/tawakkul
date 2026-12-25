package com.tawakkul.feature.prayer

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.tawakkul.core.alarms.R as AlarmsR
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.model.Muezzin

@Composable
internal fun SampleButton(muezzin: Muezzin, sample: SampleState, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val label = if (sample.isPlaying) {
        stringResource(R.string.prayer_alerts_stop_sample)
    } else {
        stringResource(R.string.prayer_alerts_play_sample, stringResource(muezzin.label))
    }
    val loading = stringResource(R.string.prayer_alerts_loading_sample)
    FilledIconToggleButton(
        checked = sample.isPlaying,
        onCheckedChange = { onToggle() },
        enabled = sample.isEnabled,
        colors = IconButtonDefaults.filledIconToggleButtonColors(
            containerColor = Color.Transparent,
            checkedContentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = Color.Transparent,
        ),
        modifier = modifier.semantics {
            contentDescription = label
            if (sample.isLoading) stateDescription = loading
        },
    ) {
        if (sample.isLoading) {
            CircularProgressIndicator(
                color = LocalContentColor.current,
                strokeWidth = dimensionResource(R.dimen.prayer_loading_stroke),
                modifier = Modifier.size(dimensionResource(R.dimen.prayer_loading)).clearAndSetSemantics {},
            )
        } else {
            Icon(
                painter = painterResource(
                    if (sample.isPlaying) {
                        DesignR.drawable.designsystem_ic_pause
                    } else {
                        DesignR.drawable.designsystem_ic_play
                    },
                ),
                contentDescription = null,
            )
        }
    }
}

@Composable
internal fun VoiceDetail(text: String, sampleFailed: Boolean, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(text)
        if (sampleFailed) {
            Text(
                text = stringResource(R.string.prayer_alerts_sample_failed),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@get:StringRes
internal val Muezzin.label: Int
    get() = when (this) {
        Muezzin.Alafasy -> AlarmsR.string.alarms_muezzin_alafasy
        Muezzin.AliMulla -> AlarmsR.string.alarms_muezzin_ali_mulla
    }
