package com.tawakkul.feature.player

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.audio.ListeningOptions
import com.tawakkul.core.audio.Playback
import com.tawakkul.core.audio.Repeats
import com.tawakkul.core.audio.Repetition
import com.tawakkul.core.audio.Sleep
import com.tawakkul.core.audio.download.DownloadStatus
import com.tawakkul.core.designsystem.component.localizedDecimal
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.PlaybackSpeed
import com.tawakkul.core.model.VersePause

@Composable
internal fun ListeningChips(
    state: PlayerUiState.Ready,
    actions: PlayerActions,
    modifier: Modifier = Modifier,
    alignment: Alignment.Horizontal = Alignment.CenterHorizontally,
) {
    val gap = dimensionResource(R.dimen.player_small_gap)
    val options = state.options
    val first = localizedNumber(state.range.first)
    val last = localizedNumber(state.range.last)
    val rangeDescription = stringResource(R.string.player_range_description, first, last)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(gap, alignment),
        modifier = modifier.fillMaxWidth(),
    ) {
        PlayerChip(
            icon = R.drawable.player_ic_repeat,
            label = repeatLabel(options),
            active = options.verseTimes > 1 || options.rangeTimes > 1 || options.pause != VersePause.None,
            onClick = { actions.onOpenListening(ListeningSection.Repeat) },
        )
        PlayerChip(
            icon = R.drawable.player_ic_range,
            label = stringResource(R.string.player_range, first, last),
            active = !state.endsWithSurah,
            onClick = { actions.onOpenListening(ListeningSection.Range) },
            modifier = Modifier.semantics { contentDescription = rangeDescription },
        )
        PlayerChip(
            icon = R.drawable.player_ic_speed,
            label = stringResource(R.string.player_speed_value, localizedDecimal(options.speed)),
            active = options.speed != PlaybackSpeed.NORMAL,
            onClick = { actions.onOpenListening(ListeningSection.Speed) },
        )
        PlayerChip(
            icon = R.drawable.player_ic_sleep,
            label = sleepLabel(state.sleep, state.endsWithSurah),
            active = state.sleep != null,
            onClick = { actions.onOpenListening(ListeningSection.Sleep) },
        )
        DownloadChip(state.download, state.downloadSize, actions)
        if (state.download?.status == DownloadStatus.WaitingForWifi) DownloadNowChip(actions.onDownloadNow)
    }
}

@Composable
internal fun PlayerChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    active: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val content = if (active) colors.onSecondaryContainer else colors.onSurface
    AssistChip(
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = icon?.let {
            {
                Icon(
                    painter = painterResource(it),
                    contentDescription = null,
                    modifier = Modifier.size(AssistChipDefaults.IconSize),
                )
            }
        },
        shape = CircleShape,
        colors = AssistChipDefaults.assistChipColors(
            containerColor = if (active) colors.secondaryContainer else colors.surfaceContainerHigh,
            labelColor = content,
            leadingIconContentColor = content,
        ),
        border = null,
        modifier = modifier,
    )
}

@Composable
internal fun Rounds(playback: Playback, modifier: Modifier = Modifier) {
    val verse = playback.verseRepeat.takeIf { it.isRepeating && !playback.part.basmala }
        ?.let { roundLabel(it, R.string.player_verse_round, R.string.player_verse_round_endless) }
    val range = playback.rangeRepeat.takeIf(Repetition::isRepeating)
        ?.let { roundLabel(it, R.string.player_range_round, R.string.player_range_round_endless) }
    val label = when {
        verse != null && range != null -> stringResource(R.string.player_rounds, verse, range)
        else -> verse ?: range ?: return
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.player_small_gap)),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Icon(
            painter = painterResource(R.drawable.player_ic_repeat),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(dimensionResource(R.dimen.player_round_icon)),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun roundLabel(repeat: Repetition, counted: Int, endless: Int): String {
    val round = localizedNumber(repeat.round)
    return if (repeat.times == Repeats.ENDLESS) {
        stringResource(endless, round)
    } else {
        stringResource(counted, round, localizedNumber(repeat.times))
    }
}

@Composable
private fun repeatLabel(options: ListeningOptions): String = when {
    options.verseTimes > 1 -> stringResource(R.string.player_repeat_verse, timesSign(options.verseTimes))
    options.rangeTimes > 1 -> stringResource(R.string.player_repeat_range, timesSign(options.rangeTimes))
    else -> stringResource(R.string.player_repeat)
}

@Composable
private fun timesSign(times: Int): String = if (times == Repeats.ENDLESS) "∞" else localizedNumber(times)

@Composable
private fun sleepLabel(sleep: Sleep?, endsWithSurah: Boolean): String {
    val minutes = sleep?.minutesLeft
    return when {
        sleep == null -> stringResource(R.string.player_sleep_timer)
        minutes != null -> stringResource(R.string.player_minutes_left, localizedNumber(minutes))
        endsWithSurah -> stringResource(R.string.player_end_of_surah)
        else -> stringResource(R.string.player_end_of_range)
    }
}
