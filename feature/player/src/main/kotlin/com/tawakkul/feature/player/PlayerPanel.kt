package com.tawakkul.feature.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.designsystem.component.LocalPanelBar
import com.tawakkul.core.designsystem.component.PanelBar
import com.tawakkul.core.designsystem.component.ScreenTopBar

@Composable
internal fun PlayerPanel(
    state: PlayerUiState,
    actions: PlayerActions,
    listening: ListeningActions,
    section: ListeningSection?,
    onCloseSection: () -> Unit,
    bar: PanelBar,
    modifier: Modifier = Modifier,
) {
    val ready = state as? PlayerUiState.Ready
    BackHandler(enabled = section != null, onBack = onCloseSection)
    AnimatedContent(
        targetState = section,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        modifier = modifier,
    ) { opened ->
        if (opened == null || ready == null) {
            NowPlayingPanel(ready, actions)
        } else {
            CompositionLocalProvider(LocalPanelBar provides bar.copy(showsBack = true)) {
                ListeningPanel(ready, opened, listening, onCloseSection)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NowPlayingPanel(state: PlayerUiState.Ready?, actions: PlayerActions) {
    val gap = dimensionResource(R.dimen.player_gap)
    Scaffold(
        topBar = { ScreenTopBar(title = stringResource(R.string.player_title), onBack = actions.onBack) },
    ) { padding ->
        if (state == null) return@Scaffold
        Column(
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = gap)
                .padding(bottom = gap),
        ) {
            PanelCard(index = 0) { NowPlaying(state, actions, Modifier.padding(gap), Alignment.Start) }
            PanelCard(index = 1) { ListeningChips(state, actions, Modifier.padding(gap), Alignment.Start) }
            Text(
                text = stringResource(R.string.player_page_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(dimensionResource(R.dimen.player_small_gap)),
            )
        }
    }
}

@Composable
private fun ListeningPanel(
    state: PlayerUiState.Ready,
    opened: ListeningSection,
    listening: ListeningActions,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = { ScreenTopBar(title = stringResource(R.string.player_repeat_and_timing), onBack = onBack) },
    ) { padding ->
        ListeningOptionsList(state, opened, listening, Modifier.padding(padding))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PanelCard(index: Int, content: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = ListItemDefaults.segmentedShapes(index = index, count = PANEL_CARDS).shape,
        modifier = Modifier.fillMaxWidth(),
        content = content,
    )
}

private const val PANEL_CARDS = 2
