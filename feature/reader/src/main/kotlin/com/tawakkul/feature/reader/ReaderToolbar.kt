package com.tawakkul.feature.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.Verse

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
internal fun HubIcon(open: Boolean) {
    Icon(
        painter = painterResource(DesignR.drawable.designsystem_ic_apps),
        contentDescription = stringResource(if (open) R.string.reader_close_hub else R.string.reader_open_hub),
    )
}
