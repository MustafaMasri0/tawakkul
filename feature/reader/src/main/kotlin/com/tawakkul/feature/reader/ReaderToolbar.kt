package com.tawakkul.feature.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.Verse
import com.tawakkul.core.navigation.LiveState
import com.tawakkul.core.navigation.PlayerRoute
import com.tawakkul.core.quran.surahName
import kotlinx.coroutines.flow.map

internal data class ToolbarActions(
    val onTogglePlay: () -> Unit = {},
    val onTogglePageBookmark: () -> Unit = {},
    val onBack: (Verse) -> Unit = {},
    val onBackToRecitation: () -> Unit = {},
    val onOpenHub: () -> Unit = {},
    val onOpen: (NavKey) -> Unit = {},
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ReaderBottomControls(
    state: ReaderUiState.Ready,
    pageBookmarked: Boolean,
    actions: ToolbarActions,
    modifier: Modifier = Modifier,
    hubOpen: Boolean = false,
) {
    val recitation = state.recitation
    val liveState = state.liveState
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.reader_chip_gap)),
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = dimensionResource(R.dimen.reader_toolbar_bottom)),
    ) {
        WaysBack(state.backTo, state.canReturnToRecitation, actions)
        HorizontalFloatingToolbar(
            expanded = true,
            colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            expandedShadowElevation = 0.dp,
        ) {
            PlayButton(playing = recitation?.status?.isActive == true, onClick = actions.onTogglePlay)
            PageBookmarkButton(pageBookmarked, actions.onTogglePageBookmark)
            when {
                recitation != null -> {
                    val surah = state.surahs.first { it.number == recitation.spot.verse.key.surah }
                    RecitationPill(recitation, surah, hubOpen, actions)
                }

                liveState != null -> LivePill(liveState, hubOpen, actions)

                else -> HubButton(hubOpen, actions.onOpenHub)
            }
        }
    }
}

@Composable
private fun WaysBack(backTo: Verse?, toRecitation: Boolean, actions: ToolbarActions) {
    if (backTo == null && !toRecitation) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(
            dimensionResource(R.dimen.reader_chip_gap),
            Alignment.CenterHorizontally,
        ),
    ) {
        if (toRecitation) {
            BackChip(stringResource(R.string.reader_back_to_recitation), actions.onBackToRecitation)
        }
        if (backTo != null) {
            BackChip(stringResource(R.string.reader_back_to_page, localizedNumber(backTo.page))) {
                actions.onBack(backTo)
            }
        }
    }
}

@Composable
private fun BackChip(label: String, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(label) },
        shape = MaterialTheme.shapes.extraLarge,
        border = null,
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    )
}

internal fun playIcon(playing: Boolean) =
    if (playing) DesignR.drawable.designsystem_ic_pause else DesignR.drawable.designsystem_ic_play

@Composable
private fun PlayButton(playing: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(playIcon(playing)),
            contentDescription = stringResource(if (playing) R.string.reader_pause else R.string.reader_play),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RecitationPill(
    recitation: ReaderRecitation,
    surah: Surah,
    hubOpen: Boolean,
    actions: ToolbarActions,
) {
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
private fun LivePill(liveState: LiveState, hubOpen: Boolean, actions: ToolbarActions) {
    PillLayout(hubOpen, actions.onOpenHub) {
        SplitButtonDefaults.TonalLeadingButton(
            onClick = { actions.onOpen(liveState.destination) },
            modifier = Modifier.widthIn(max = pillWidth()),
        ) {
            PillLabel(liveState.label)
        }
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

@Composable
private fun HubButton(open: Boolean, onClick: () -> Unit) {
    val colors = if (open) {
        IconButtonDefaults.filledIconButtonColors()
    } else {
        IconButtonDefaults.filledTonalIconButtonColors()
    }
    FilledTonalIconButton(onClick = onClick, colors = colors) { HubIcon(open) }
}

@Composable
private fun PageBookmarkButton(bookmarked: Boolean, onToggle: () -> Unit) {
    IconToggleButton(checked = bookmarked, onCheckedChange = { onToggle() }) {
        Icon(
            painter = painterResource(
                if (bookmarked) R.drawable.reader_ic_bookmark_filled else R.drawable.reader_ic_bookmark,
            ),
            contentDescription = stringResource(R.string.reader_bookmark_page),
        )
    }
}

@Composable
private fun HubIcon(open: Boolean) {
    Icon(
        painter = painterResource(DesignR.drawable.designsystem_ic_apps),
        contentDescription = stringResource(if (open) R.string.reader_close_hub else R.string.reader_open_hub),
    )
}
