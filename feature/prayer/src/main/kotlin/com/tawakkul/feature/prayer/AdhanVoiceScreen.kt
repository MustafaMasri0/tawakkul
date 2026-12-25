package com.tawakkul.feature.prayer

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.designsystem.component.localizedSize
import com.tawakkul.core.model.Muezzin
import com.tawakkul.core.model.Prayer
import kotlin.math.roundToInt

@Composable
internal fun AdhanVoiceScreen(
    state: AdhanVoiceUiState,
    onBack: () -> Unit,
    onChoose: (Muezzin) -> Unit,
    onToggleSample: (Muezzin) -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { ScreenTopBar(title = stringResource(voiceTitle(state.prayer)), onBack = onBack) },
    ) { padding ->
        if (state is AdhanVoiceUiState.Ready) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(padding)
                    .padding(horizontal = dimensionResource(R.dimen.prayer_margin))
                    .padding(bottom = dimensionResource(R.dimen.prayer_bottom)),
            ) {
                Voices(state.voices, onChoose, onToggleSample)
                val isFajr = state.prayer == Prayer.Fajr
                Note(if (isFajr) R.string.prayer_voice_fajr_note else R.string.prayer_voice_note)
                state.voices.firstOrNull { it.isChosen && !it.isSaved }?.let {
                    Note(if (it.downloadFailed) R.string.prayer_voice_failed else R.string.prayer_voice_waiting)
                }
                SectionTitle(R.string.prayer_voice_volume)
                VolumeSlider(state.volume, onVolumeChange)
            }
        }
    }
}

@Composable
private fun Voices(voices: List<VoiceRow>, onChoose: (Muezzin) -> Unit, onToggleSample: (Muezzin) -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        modifier = Modifier.selectableGroup(),
    ) {
        voices.forEachIndexed { index, voice ->
            SegmentedListItem(
                selected = voice.isChosen,
                onClick = { onChoose(voice.muezzin) },
                shapes = ListItemDefaults.segmentedShapes(index = index, count = voices.size),
                colors = ListItemDefaults.segmentedColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                ),
                leadingContent = { VoiceCircle(voice.isChosen) },
                trailingContent = {
                    SampleButton(voice.muezzin, voice.sample, { onToggleSample(voice.muezzin) })
                },
                supportingContent = {
                    VoiceDetail(
                        text = if (voice.isSaved) {
                            stringResource(R.string.prayer_voice_downloaded)
                        } else {
                            localizedSize(voice.bytes)
                        },
                        sampleFailed = voice.sample.hasFailed,
                    )
                },
            ) { Text(stringResource(voice.muezzin.label)) }
        }
    }
}

@Composable
private fun VoiceCircle(chosen: Boolean) {
    val colors = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(dimensionResource(R.dimen.prayer_circle))
            .background(
                color = if (chosen) colors.primary else LocalContentColor.current.copy(alpha = BLANK_ALPHA),
                shape = CircleShape,
            ),
    ) {
        if (chosen) {
            Icon(
                painter = painterResource(DesignR.drawable.designsystem_ic_check),
                contentDescription = null,
                tint = colors.onPrimary,
            )
        }
    }
}

@Composable
private fun Note(@StringRes text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(
            start = dimensionResource(R.dimen.prayer_margin),
            top = dimensionResource(R.dimen.prayer_section_bottom),
            end = dimensionResource(R.dimen.prayer_margin),
        ),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VolumeSlider(volume: Float, onVolumeChange: (Float) -> Unit) {
    var chosen by remember { mutableIntStateOf((volume * VOLUME_STEPS).roundToInt()) }
    val label = stringResource(R.string.prayer_voice_volume)
    val percent = stringResource(R.string.prayer_voice_volume_state, localizedNumber(chosen * VOLUME_STEPS))
    val slider = rememberSliderState(
        value = chosen.toFloat(),
        steps = VOLUME_STEPS - 2,
        trackRange = 1f..VOLUME_STEPS.toFloat(),
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.prayer_section_bottom)),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = dimensionResource(R.dimen.prayer_margin)),
    ) {
        Icon(painterResource(R.drawable.prayer_ic_volume_down), contentDescription = null)
        Slider(
            state = slider,
            onValueChange = { value ->
                slider.value = value
                val next = value.roundToInt()
                if (next != chosen) {
                    chosen = next
                    onVolumeChange(next / VOLUME_STEPS.toFloat())
                }
            },
            modifier = Modifier.weight(1f).semantics {
                contentDescription = label
                stateDescription = percent
            },
        )
        Icon(painterResource(R.drawable.prayer_ic_volume_up), contentDescription = null)
    }
}

private const val VOLUME_STEPS = 10
private const val BLANK_ALPHA = 0.12f
