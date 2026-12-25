package com.tawakkul.feature.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.R.drawable as Drawables
import com.tawakkul.core.designsystem.component.LocalPanelBar
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.designsystem.component.rememberNotificationRequest
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.PlayerRoute
import com.tawakkul.core.navigation.RecitersRoute
import com.tawakkul.core.navigation.SurahDownloadsRoute
import com.tawakkul.core.navigation.panelEntry
import com.tawakkul.core.quran.surahName

fun EntryProviderScope<NavKey>.playerEntry(navigator: Navigator, onBack: () -> Unit, onReadAlong: () -> Unit) {
    panelEntry<PlayerRoute> {
        val viewModel = hiltViewModel<PlayerViewModel>()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val askForNotifications = rememberNotificationRequest()
        PlayerScreen(
            state = state,
            actions = PlayerActions(
                onBack = onBack,
                onReadAlong = {
                    viewModel.onReadAlong()
                    onReadAlong()
                },
                onTogglePlay = viewModel::onTogglePlay,
                onNext = viewModel::onNext,
                onPrevious = viewModel::onPrevious,
                onSeek = viewModel::onSeek,
                onChangeReciter = { navigator.navigate(RecitersRoute) },
                onDownload = {
                    askForNotifications()
                    viewModel.onDownload()
                },
                onDownloadNow = viewModel::onDownloadNow,
                onOpenDownloads = {
                    (state as? PlayerUiState.Ready)?.playback?.passage?.recitation?.let {
                        navigator.navigate(SurahDownloadsRoute(it.name))
                    }
                },
            ),
            listening = viewModel.listening,
        )
    }
}

internal data class PlayerActions(
    val onBack: () -> Unit = {},
    val onReadAlong: () -> Unit = {},
    val onTogglePlay: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onSeek: (Long) -> Unit = {},
    val onChangeReciter: () -> Unit = {},
    val onDownload: () -> Unit = {},
    val onDownloadNow: () -> Unit = {},
    val onOpenDownloads: () -> Unit = {},
    val onOpenListening: (ListeningSection) -> Unit = {},
)

@Composable
internal fun PlayerScreen(
    state: PlayerUiState,
    actions: PlayerActions,
    listening: ListeningActions,
    modifier: Modifier = Modifier,
) {
    var section by rememberSaveable { mutableStateOf<ListeningSection?>(null) }
    val close by rememberUpdatedState(actions.onBack)
    LaunchedEffect(state) { if (state == PlayerUiState.NothingPlaying) close() }
    val panel = LocalPanelBar.current
    val opening = actions.copy(onOpenListening = { section = it })
    if (panel == null) {
        PlayerPage(state, opening, modifier)
        val opened = section
        if (state is PlayerUiState.Ready && opened != null) {
            ListeningSheet(state, opened, listening, onDismiss = { section = null })
        }
    } else {
        PlayerPanel(state, opening, listening, section, onCloseSection = { section = null }, panel, modifier)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerPage(state: PlayerUiState, actions: PlayerActions, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.player_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(
                            painter = painterResource(Drawables.designsystem_ic_expand_more),
                            contentDescription = stringResource(R.string.player_close),
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (state is PlayerUiState.Ready) Player(state, actions, padding)
    }
}

@Composable
private fun Player(state: PlayerUiState.Ready, actions: PlayerActions, padding: PaddingValues) {
    val short = LocalWindowInfo.current.containerDpSize.height < dimensionResource(R.dimen.player_short_height)
    val gap = dimensionResource(R.dimen.player_large_gap)
    val layout = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(padding)
        .padding(horizontal = gap)
        .padding(bottom = gap)
        .wrapContentWidth()
    val part = Modifier.widthIn(max = dimensionResource(R.dimen.player_max_width))
    if (short) {
        Row(horizontalArrangement = Arrangement.spacedBy(gap), modifier = layout) {
            ReadAlong(state, actions, part.weight(1f))
            NowPlayingWithChips(state, actions, part.weight(1f))
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(gap), modifier = layout) {
            ReadAlong(state, actions, part)
            NowPlayingWithChips(state, actions, part)
        }
    }
}

@Composable
private fun ReadAlong(state: PlayerUiState.Ready, actions: PlayerActions, modifier: Modifier = Modifier) {
    Column(modifier) {
        RecitedPage(state.content, state.playback, actions.onReadAlong)
        Text(
            text = stringResource(R.string.player_read_along_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = dimensionResource(R.dimen.player_small_gap)),
        )
    }
}

@Composable
private fun NowPlayingWithChips(state: PlayerUiState.Ready, actions: PlayerActions, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.player_gap)), modifier = modifier) {
        NowPlaying(state, actions)
        ListeningChips(state, actions)
    }
}

@Composable
internal fun NowPlaying(
    state: PlayerUiState.Ready,
    actions: PlayerActions,
    modifier: Modifier = Modifier,
    alignment: Alignment.Horizontal = Alignment.CenterHorizontally,
) {
    var seekingTo by remember { mutableStateOf<Long?>(null) }
    val passage = state.playback.passage
    val verse = seekingTo?.let { passage.parts[passage.nearestTo(it)].verse } ?: state.playback.verse
    Column(
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.player_gap)),
        modifier = modifier,
    ) {
        Titles(state, verse, alignment, actions.onChangeReciter)
        Rounds(state.playback)
        RecitationBar(
            progress = state.progress,
            seekingTo = seekingTo,
            onSeeking = { seekingTo = it },
            onSeek = {
                seekingTo?.let(actions.onSeek)
                seekingTo = null
            },
        )
        Controls(state, actions)
    }
}

@Composable
private fun Titles(
    state: PlayerUiState.Ready,
    verse: VerseKey,
    alignment: Alignment.Horizontal,
    onChangeReciter: () -> Unit,
) {
    val atStart = alignment == Alignment.Start
    val textAlign = if (atStart) TextAlign.Start else TextAlign.Center
    val gap = if (atStart) dimensionResource(R.dimen.player_gap) else 0.dp
    val buttonPadding = if (atStart) PaddingValues() else ButtonDefaults.TextButtonContentPadding
    Column(horizontalAlignment = alignment) {
        Text(
            text = stringResource(R.string.player_verse, surahName(state.surah), localizedNumber(verse.ayah)),
            style = MaterialTheme.typography.titleLarge,
            textAlign = textAlign,
            modifier = Modifier.semantics { heading() },
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(gap, alignment),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Reciter(state, textAlign)
            TextButton(onClick = onChangeReciter, contentPadding = buttonPadding) {
                Text(stringResource(R.string.player_change_reciter))
            }
        }
    }
}

@Composable
private fun Reciter(state: PlayerUiState.Ready, textAlign: TextAlign) {
    val recitation = state.playback.passage.recitation
    Text(
        text = if (state.waiting) {
            stringResource(R.string.player_waiting_for_internet)
        } else {
            stringResource(
                R.string.player_recitation,
                stringResource(recitation.reciter),
                stringResource(recitation.style.label),
            )
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = textAlign,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun Controls(state: PlayerUiState.Ready, actions: PlayerActions) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(
            dimensionResource(R.dimen.player_gap),
            Alignment.CenterHorizontally,
        ),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        StepButton(R.drawable.player_ic_previous, R.string.player_previous, actions.onPrevious)
        FilledIconButton(
            onClick = actions.onTogglePlay,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.size(
                width = dimensionResource(R.dimen.player_play_width),
                height = dimensionResource(R.dimen.player_play_height),
            ),
        ) {
            Icon(
                painter = painterResource(
                    if (state.playing) Drawables.designsystem_ic_pause else Drawables.designsystem_ic_play,
                ),
                contentDescription = stringResource(if (state.playing) R.string.player_pause else R.string.player_play),
                modifier = Modifier.size(dimensionResource(R.dimen.player_play_icon)),
            )
        }
        StepButton(
            icon = R.drawable.player_ic_next,
            label = R.string.player_next,
            onClick = actions.onNext,
            enabled = state.playback.hasNext,
        )
    }
}

@Composable
private fun StepButton(icon: Int, label: Int, onClick: () -> Unit, enabled: Boolean = true) {
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier.size(dimensionResource(R.dimen.player_step_size)),
    ) {
        Icon(painter = painterResource(icon), contentDescription = stringResource(label))
    }
}
