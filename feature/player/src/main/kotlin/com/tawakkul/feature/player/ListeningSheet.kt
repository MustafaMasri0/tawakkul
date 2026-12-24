package com.tawakkul.feature.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.RangeSliderState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import com.tawakkul.core.audio.Repeats
import com.tawakkul.core.audio.SleepChoice
import com.tawakkul.core.designsystem.R.drawable as Drawables
import com.tawakkul.core.designsystem.component.QuickCloseSheet
import com.tawakkul.core.designsystem.component.localizedDecimal
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.PlaybackSpeed
import com.tawakkul.core.model.VersePause
import kotlin.math.roundToInt

internal enum class ListeningSection { Repeat, Range, Speed, Sleep }

internal data class ListeningActions(
    val onRepeatVerse: (Int) -> Unit = {},
    val onRepeatRange: (Int) -> Unit = {},
    val onRangeChange: (IntRange) -> Unit = {},
    val onPauseChange: (VersePause) -> Unit = {},
    val onSpeedChange: (Float) -> Unit = {},
    val onSleepChange: (SleepChoice?) -> Unit = {},
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ListeningSheet(
    state: PlayerUiState.Ready,
    opened: ListeningSection,
    actions: ListeningActions,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheet = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    QuickCloseSheet(sheet, onDismiss, modifier) {
        SheetTitle(onDismiss)
        ListeningOptionsList(state, opened, actions)
    }
}

@Composable
internal fun ListeningOptionsList(
    state: PlayerUiState.Ready,
    opened: ListeningSection,
    actions: ListeningActions,
    modifier: Modifier = Modifier,
) {
    val padding = dimensionResource(R.dimen.player_large_gap)
    Column(
        verticalArrangement = Arrangement.spacedBy(padding),
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = padding)
            .padding(bottom = padding),
    ) {
        Section(R.string.player_repeat, opened == ListeningSection.Repeat) {
            TimesStepper(R.string.player_each_verse, state.options.verseTimes, actions.onRepeatVerse)
            TimesStepper(R.string.player_whole_range, state.options.rangeTimes, actions.onRepeatRange)
        }
        Section(R.string.player_verses, opened == ListeningSection.Range) {
            RangeControl(state.range, state.surah.verseCount, !state.finished, actions.onRangeChange)
        }
        Section(R.string.player_pause_after) {
            Choices(VersePause.entries, state.options.pause, actions.onPauseChange) { pauseLabel(it) }
        }
        Section(R.string.player_speed, opened == ListeningSection.Speed) {
            SpeedControl(state.options.speed, actions.onSpeedChange)
        }
        Section(R.string.player_sleep_timer, opened == ListeningSection.Sleep) {
            Choices(listOf(null) + SleepChoice.entries, state.sleep?.choice, actions.onSleepChange) {
                sleepLabel(it, state.endsWithSurah)
            }
        }
    }
}

@Composable
private fun SheetTitle(onDismiss: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(
            start = dimensionResource(R.dimen.player_large_gap),
            end = dimensionResource(R.dimen.player_gap),
            bottom = dimensionResource(R.dimen.player_small_gap),
        ),
    ) {
        Text(
            text = stringResource(R.string.player_repeat_and_timing),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        IconButton(onClick = onDismiss) {
            Icon(
                painter = painterResource(Drawables.designsystem_ic_close),
                contentDescription = stringResource(R.string.player_close_sheet),
            )
        }
    }
}

@Composable
private fun Section(title: Int, opened: Boolean = false, content: @Composable () -> Unit) {
    val requester = remember { BringIntoViewRequester() }
    if (opened) LaunchedEffect(requester) { requester.bringIntoView() }
    Column(
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.player_small_gap)),
        modifier = Modifier.bringIntoViewRequester(requester),
    ) {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

@Composable
private fun TimesStepper(label: Int, times: Int, onChange: (Int) -> Unit) {
    Stepper(
        label = label,
        value = if (times == Repeats.ENDLESS) {
            stringResource(R.string.player_times_endless)
        } else {
            pluralStringResource(R.plurals.player_times, times, localizedNumber(times))
        },
        onLess = { onChange(if (times == Repeats.ENDLESS) Repeats.MAX else times - 1) }.takeIf { times > 1 },
        onMore = { onChange(if (times == Repeats.MAX) Repeats.ENDLESS else times + 1) }
            .takeIf { times != Repeats.ENDLESS },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RangeControl(range: IntRange, verseCount: Int, enabled: Boolean, onChange: (IntRange) -> Unit) {
    var chosen by remember(range) { mutableStateOf(range) }
    val choose = { next: IntRange ->
        chosen = next
        onChange(next)
    }
    val slider = remember(range, verseCount) {
        RangeSliderState(range.first.toFloat(), range.last.toFloat(), trackRange = 1f..verseCount.toFloat())
    }
    Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.player_small_gap))) {
        RangeSlider(
            state = slider,
            onValueChange = {
                slider.startValue = it.start
                slider.endValue = it.endInclusive
                chosen = it.start.roundToInt()..it.endInclusive.roundToInt()
            },
            onValueChangeFinished = { if (chosen != range) onChange(chosen) },
            enabled = enabled,
        )
        Stepper(
            label = R.string.player_from_verse,
            value = localizedNumber(chosen.first),
            onLess = { choose(chosen.first - 1..chosen.last) }.takeIf { enabled && chosen.first > 1 },
            onMore = { choose(chosen.first + 1..chosen.last) }.takeIf { enabled && chosen.first < chosen.last },
        )
        Stepper(
            label = R.string.player_to_verse,
            value = localizedNumber(chosen.last),
            onLess = { choose(chosen.first..chosen.last - 1) }.takeIf { enabled && chosen.last > chosen.first },
            onMore = { choose(chosen.first..chosen.last + 1) }.takeIf { enabled && chosen.last < verseCount },
        )
    }
}

@Composable
private fun Stepper(label: Int, value: String, onLess: (() -> Unit)?, onMore: (() -> Unit)?) {
    val name = stringResource(label)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        FilledTonalIconButton(onClick = { onLess?.invoke() }, enabled = onLess != null) {
            Icon(painterResource(R.drawable.player_ic_fewer), stringResource(R.string.player_less, name))
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(min = dimensionResource(R.dimen.player_stepper_value_width))
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        FilledTonalIconButton(onClick = { onMore?.invoke() }, enabled = onMore != null) {
            Icon(painterResource(R.drawable.player_ic_more), stringResource(R.string.player_more, name))
        }
    }
}

@Composable
private fun SpeedControl(speed: Float, onChange: (Float) -> Unit) {
    val name = stringResource(R.string.player_speed)
    val value = stringResource(R.string.player_speed_value, localizedDecimal(speed))
    val slider = rememberSliderState(
        value = speed,
        steps = ((PlaybackSpeed.MAX - PlaybackSpeed.MIN) / PlaybackSpeed.STEP).roundToInt() - 1,
        trackRange = PlaybackSpeed.MIN..PlaybackSpeed.MAX,
    )
    SideEffect { slider.value = speed }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Slider(
            state = slider,
            onValueChange = {
                val next = PlaybackSpeed.nearest(it)
                if (next != speed) onChange(next)
            },
            modifier = Modifier.weight(1f).semantics {
                contentDescription = name
                stateDescription = value
            },
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = dimensionResource(R.dimen.player_step_size)),
        )
    }
}

@Composable
private fun <T> Choices(options: List<T>, selected: T, onSelect: (T) -> Unit, label: @Composable (T) -> String) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.player_small_gap))) {
        options.forEach { option ->
            val chosen = option == selected
            FilterChip(
                selected = chosen,
                onClick = { onSelect(option) },
                label = { Text(label(option)) },
                leadingIcon = if (chosen) {
                    { Icon(painterResource(R.drawable.player_ic_check), contentDescription = null) }
                } else {
                    null
                },
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                ),
                border = null,
            )
        }
    }
}

@Composable
private fun pauseLabel(pause: VersePause): String = when (pause) {
    VersePause.None -> stringResource(R.string.player_pause_none)
    VersePause.VerseLength -> stringResource(R.string.player_pause_verse_length)
    else -> stringResource(R.string.player_pause_seconds, localizedNumber(checkNotNull(pause.seconds)))
}

@Composable
private fun sleepLabel(choice: SleepChoice?, endsWithSurah: Boolean): String {
    val minutes = choice?.minutes
    return when {
        choice == null -> stringResource(R.string.player_sleep_off)
        minutes != null -> stringResource(R.string.player_minutes, localizedNumber(minutes))
        endsWithSurah -> stringResource(R.string.player_end_of_surah)
        else -> stringResource(R.string.player_end_of_range)
    }
}
