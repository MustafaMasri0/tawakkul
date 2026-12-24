package com.tawakkul.feature.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.tawakkul.core.audio.RecitationProgress
import com.tawakkul.core.designsystem.component.localizedDigits
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.Flow

@Composable
internal fun RecitationBar(
    progress: Flow<RecitationProgress>,
    seekingTo: Long?,
    onSeeking: (Long) -> Unit,
    onSeek: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val played by progress.collectAsState(RecitationProgress(0L, 0L))
    val duration = played.duration
    val position = seekingTo ?: played.elapsed
    val elapsed = localizedDigits(formatTime(position))
    val remaining = localizedDigits(formatTime(duration - position))
    val label = stringResource(R.string.player_position)
    val description = stringResource(R.string.player_position_description, elapsed, remaining)
    val slider = remember(duration) { SliderState(trackRange = 0f..duration.coerceAtLeast(1L).toFloat()) }
    SideEffect { slider.value = position.toFloat() }
    Column(modifier) {
        Slider(
            state = slider,
            onValueChange = { onSeeking(it.toLong()) },
            onValueChangeFinished = onSeek,
            modifier = Modifier.semantics {
                contentDescription = label
                stateDescription = description
            },
        )
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
        ) {
            TimeLabel(elapsed)
            TimeLabel(stringResource(R.string.player_remaining, remaining))
        }
    }
}

@Composable
private fun TimeLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

internal fun formatTime(millis: Long): String = millis.coerceAtLeast(0L).milliseconds.toComponents {
        hours,
        minutes,
        seconds,
        _,
    ->
    if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}
