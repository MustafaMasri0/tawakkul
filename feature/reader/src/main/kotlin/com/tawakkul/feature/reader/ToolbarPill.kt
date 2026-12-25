package com.tawakkul.feature.reader

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.clockTime
import com.tawakkul.core.designsystem.component.countdownTo
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.designsystem.component.prayerName
import com.tawakkul.core.model.Surah
import com.tawakkul.core.navigation.LiveState
import com.tawakkul.core.navigation.PlayerRoute
import com.tawakkul.core.quran.surahName
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RecitationPill(recitation: ReaderRecitation, surah: Surah, hubOpen: Boolean, actions: ToolbarActions) {
    val waiting = recitation.status == PlaybackStatus.Waiting
    val waitingText = stringResource(R.string.reader_waiting_for_internet)
    val name = surahName(surah)
    val ayah = localizedNumber(recitation.spot.verse.key.ayah)
    val shown = if (waiting) waitingText else stringResource(R.string.reader_verse_title, name, ayah)
    val description = stringResource(R.string.reader_open_player, shown)
    val progress by remember(recitation.progress) { recitation.progress.map { it.fraction } }.collectAsState(0f)
    PillLayout(hubOpen, actions.onOpenHub) {
        SplitButtonDefaults.TonalLeadingButton(
            onClick = { actions.onOpen(PlayerRoute) },
            modifier = Modifier
                .widthIn(max = pillWidth())
                .progressRing(MaterialTheme.colorScheme.primary) { progress }
                .semantics { contentDescription = description },
        ) {
            Icon(
                painter = painterResource(
                    if (waiting) {
                        DesignR.drawable.designsystem_ic_cloud_off
                    } else {
                        DesignR.drawable.designsystem_ic_graphic_eq
                    },
                ),
                contentDescription = null,
                modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize),
            )
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            if (waiting) {
                PillLabel(waitingText)
            } else {
                PillLabel(name, Modifier.weight(1f, fill = false))
                Text(text = " $ayah", maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LivePill(liveState: LiveState, hubOpen: Boolean, actions: ToolbarActions) {
    PillLayout(hubOpen, actions.onOpenHub) {
        SplitButtonDefaults.TonalLeadingButton(
            onClick = { actions.onOpen(liveState.destination) },
            modifier = Modifier.widthIn(max = pillWidth()),
        ) {
            Icon(
                painter = painterResource(DesignR.drawable.designsystem_ic_schedule),
                contentDescription = null,
                modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize),
            )
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            PillLabel(liveState.label)
        }
    }
}

private val LiveState.label: String
    @Composable
    get() = when (this) {
        LiveState.SetPrayerTimes -> stringResource(R.string.reader_set_prayer_times)

        is LiveState.NextPrayer -> {
            val name = prayerName(prayer, isJumuah)
            countdown?.let { countdownTo(name, it) }
                ?: stringResource(R.string.reader_next_prayer, name, clockTime(time))
        }
    }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PillLayout(hubOpen: Boolean, onOpenHub: () -> Unit, leadingButton: @Composable () -> Unit) {
    SplitButtonLayout(
        leadingButton = leadingButton,
        trailingButton = {
            SplitButtonDefaults.TonalTrailingButton(checked = hubOpen, onCheckedChange = { onOpenHub() }) {
                HubIcon(hubOpen)
            }
        },
    )
}

@Composable
private fun PillLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier)
}

@Composable
private fun pillWidth(): Dp = min(
    dimensionResource(R.dimen.reader_pill_width),
    LocalWindowInfo.current.containerDpSize.width - dimensionResource(R.dimen.reader_pill_surroundings),
)
