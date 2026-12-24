package com.tawakkul.feature.reader

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.dimensionResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.layout.WindowLayout
import com.tawakkul.core.designsystem.layout.windowLayout
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.LineSpacing
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.ReadingView
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.navigation.ContentsRoute
import com.tawakkul.core.navigation.HubRoute
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.SearchRoute
import com.tawakkul.core.navigation.SidePanel
import com.tawakkul.core.navigation.readerPaneEntry
import com.tawakkul.core.quran.PageInteraction

fun EntryProviderScope<NavKey>.readerEntry(navigator: Navigator, panel: SidePanel) {
    readerPaneEntry { route ->
        val language = LocalConfiguration.current.locales[0].language
        val viewModel = hiltViewModel<ReaderViewModel, ReaderViewModel.Factory> { it.create(route, language) }
        LaunchedEffect(viewModel, language) { viewModel.onLanguageChange(language) }
        LaunchedEffect(viewModel, route) { viewModel.onRouteChange(route) }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val compact = windowLayout() == WindowLayout.Compact
        val openOverActions = { feature: NavKey ->
            navigator.navigate(feature)
            if ((state as? ReaderUiState.Ready)?.selection?.extending != true) viewModel.onClearSelection()
        }
        ReaderScreen(
            state = state,
            panel = panel,
            actions = ReaderActions(
                onPageShown = viewModel::onPageShown,
                onPageSettled = viewModel::onPageSettled,
                onVerseSettled = viewModel::onVerseSettled,
                onPageNeeded = viewModel::onPageNeeded,
                onVerseNeeded = viewModel::onVerseNeeded,
                onBackShown = viewModel::onBackShown,
                onJumpShown = viewModel::onJumpShown,
                reading = ReadingActions(
                    onViewChange = viewModel::onViewChange,
                    onTextSizeChange = viewModel::onTextSizeChange,
                    onLineSpacingChange = viewModel::onLineSpacingChange,
                    onPageColourChange = viewModel::onPageColourChange,
                    onPageNumbersChange = viewModel::onPageNumbersChange,
                ),
                onTogglePageBookmark = viewModel::onTogglePageBookmark,
                onToggleVerseBookmark = viewModel::onToggleVerseBookmark,
                onSelectVerse = viewModel::onSelectVerse,
                onExtendSelection = viewModel::onExtendSelection,
                onClearSelection = viewModel::onClearSelection,
                listening = ListeningActions(
                    onPlay = viewModel::onPlay,
                    onPlayVerses = viewModel::onPlayVerses,
                    onPause = viewModel::onPause,
                    onResume = viewModel::onResume,
                    onBackToRecitation = viewModel::onBackToRecitation,
                    onShown = viewModel::onShown,
                    onHidden = viewModel::onHidden,
                ),
                onOpenContents = { shown, position -> openOverActions(ContentsRoute(shown, position)) },
                onOpenSearch = { openOverActions(SearchRoute()) },
                onOpenHub = { if (compact) navigator.navigate(HubRoute) else panel.toggleHub() },
                onOpen = navigator::navigate,
            ),
        )
    }
}

internal data class ReadingActions(
    val onViewChange: (ReadingView) -> Unit = {},
    val onTextSizeChange: (Int) -> Unit = {},
    val onLineSpacingChange: (LineSpacing) -> Unit = {},
    val onPageColourChange: (PageColour) -> Unit = {},
    val onPageNumbersChange: (Boolean) -> Unit = {},
)

internal data class ReaderActions(
    val onPageShown: (Int) -> Unit = {},
    val onPageSettled: (Int) -> Unit = {},
    val onVerseSettled: (VerseKey) -> Unit = {},
    val onPageNeeded: (Int) -> Unit = {},
    val onVerseNeeded: (VerseKey) -> Unit = {},
    val onBackShown: () -> Unit = {},
    val onJumpShown: () -> Unit = {},
    val reading: ReadingActions = ReadingActions(),
    val listening: ListeningActions = ListeningActions(),
    val onTogglePageBookmark: (page: Int) -> Unit = {},
    val onToggleVerseBookmark: (VerseKey) -> Unit = {},
    val onSelectVerse: (VerseKey) -> Unit = {},
    val onExtendSelection: () -> Unit = {},
    val onClearSelection: () -> Unit = {},
    val onOpenContents: (shown: VerseKey, readingPosition: VerseKey) -> Unit = { _, _ -> },
    val onOpenSearch: () -> Unit = {},
    val onOpenHub: () -> Unit = {},
    val onOpen: (NavKey) -> Unit = {},
)

@Composable
internal fun ReaderScreen(
    state: ReaderUiState,
    actions: ReaderActions,
    modifier: Modifier = Modifier,
    panel: SidePanel? = null,
) {
    val ready = state as? ReaderUiState.Ready
    val readingMode = readingModeFor(ready?.settings?.pageColour ?: PageColour.Automatic)
    if (panel != null) {
        SideEffect { panel.readingMode = readingMode }
        LaunchedEffect(panel, ready?.shown, ready?.readingPosition) {
            if (ready != null) panel.follow(ready.shown, ready.readingPosition)
        }
    }
    TawakkulTheme(readingMode = readingMode) {
        Box(modifier.fillMaxSize()) {
            if (ready != null) ReadyReader(ready, actions, readingMode.isDarkPage(), panel)
        }
    }
}

@Composable
private fun ReadyReader(state: ReaderUiState.Ready, actions: ReaderActions, darkPage: Boolean, panel: SidePanel?) {
    var barsVisible by rememberSaveable { mutableStateOf(true) }
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    var sheetHeight by remember { mutableIntStateOf(0) }
    val sidePanel = panel?.takeIf { windowLayout() == WindowLayout.SidePanel }
    val panelOpen = sidePanel?.isOpen == true
    val layout = mushafLayout(panelOpen)
    val scroller = rememberReaderScroller(state, layout, besidePanel = panelOpen)
    val shownPages = state.pagesIn(layout)
    val followScroll = rememberFollowScroll(state, scroller, shownPages, actions)
    val snackbars = remember { SnackbarHostState() }
    val sharing = rememberVerseSharing(state.surahs, snackbars)
    val extending = state.selection?.extending == true
    val showBars = barsVisible || extending
    val focus = remember { FocusRequester() }
    val toggleBars = {
        focus.requestFocus()
        barsVisible = !barsVisible
    }
    val interaction = pageInteraction(state, actions, sharing, extending, toggleBars)
    KeepReaderFocused(focus, panel)
    ShowJump(state.jump, scroller, focus, actions.onJumpShown)
    ReaderWindowEffects(barsVisible = showBars, darkPage = darkPage, keepScreenOn = state.settings.keepScreenOn)
    BackHandler(enabled = extending, onBack = actions.onClearSelection)
    Box(
        Modifier
            .fillMaxSize()
            .readerInput(
                focus = focus,
                volumeKeysTurnPages = state.settings.volumeKeysTurnPages,
                onTurn = scroller::turn,
                onToggleBars = toggleBars,
                onOpenSearch = actions.onOpenSearch,
            ),
    ) {
        ReaderContent(
            state = state,
            scroller = scroller,
            interaction = interaction,
            actions = actions.unlessFollowing(state.recitation, followScroll),
            chrome = PageChrome(panelOpen, showBars, covered = sheetHeight),
        )
        Box(Modifier.fillMaxSize().besidePanel(panelOpen)) {
            ReaderBars(
                state = state,
                shownPages = shownPages,
                visible = showBars,
                hubOpen = panel?.showsHub == true,
                actions = actions,
                sharing = sharing,
                onOpenSettings = { sheetOpen = true },
                toolbar = ToolbarActions(
                    onTogglePlay = { actions.listening.toggle(state.recitation, shownPages.first, scroller) },
                    onTogglePageBookmark = {
                        actions.onTogglePageBookmark(state.pageToBookmark(scroller.shownPages))
                    },
                    onBack = { verse -> scroller.goBack(verse, state.settings.view, actions) },
                    onBackToRecitation = actions.listening.onBackToRecitation,
                    onOpenHub = {
                        actions.onOpenHub()
                        actions.onClearSelection()
                    },
                    onOpen = { route ->
                        actions.onOpen(route)
                        actions.onClearSelection()
                    },
                ),
            )
            SnackbarHost(snackbars, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
        }
    }
    SelectedVerse(state, actions, sharing, sidePanel, onSheetHeight = { sheetHeight = it })
    if (sheetOpen) {
        ReadingSheet(settings = state.settings, actions = actions.reading, onDismiss = { sheetOpen = false })
    }
}

@Composable
private fun SelectedVerse(
    state: ReaderUiState.Ready,
    actions: ReaderActions,
    sharing: VerseSharing,
    sidePanel: SidePanel?,
    onSheetHeight: (Int) -> Unit,
) {
    val selection = state.selection?.takeUnless { it.extending } ?: return
    val bookmarked = selection.single?.key in state.bookmarkedVerses
    val verseActions = verseActions(selection, actions, sharing)
    if (sidePanel != null) {
        BackHandler(onBack = actions.onClearSelection)
        VerseActionsBeside(sidePanel) { VerseActionsContent(selection, bookmarked, verseActions) }
    } else {
        val reportHeight by rememberUpdatedState(onSheetHeight)
        DisposableEffect(Unit) { onDispose { reportHeight(0) } }
        VerseActionsSheet(selection, bookmarked, verseActions, onHeight = onSheetHeight)
    }
}

private fun ReaderScroller.goBack(verse: Verse, view: ReadingView, actions: ReaderActions) {
    actions.onBackShown()
    backTo(verse)
    if (view != ReadingView.Mushaf) actions.onVerseSettled(verse.key)
}

private fun ReaderUiState.Ready.pageToBookmark(shown: IntRange?): Int {
    val pages = shown ?: page..page
    return pages.firstOrNull(::isBookmarked) ?: if (page in pages) page else pages.first
}

@Composable
private fun ReaderContent(
    state: ReaderUiState.Ready,
    scroller: ReaderScroller,
    interaction: PageInteraction,
    actions: ReaderActions,
    chrome: PageChrome,
) {
    val status = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()
    val navigation = WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding()
    val padding = PaddingValues(
        top = status + readerBarHeight(),
        bottom = navigation + dimensionResource(R.dimen.reader_scroll_bottom),
    )
    val pinch = Modifier.pinchTextSize(state.settings.textSize, actions.reading.onTextSizeChange)
    Box(
        Modifier
            .fillMaxSize()
            .background(TawakkulTheme.pageColors.paper)
            .besidePanel(chrome.panelOpen)
            .windowInsetsPadding(readerSideInsets),
    ) {
        when (scroller) {
            is PagerScroller -> if (scroller.layout.isLarge) {
                LargeMushafPager(state, interaction, scroller, actions, chrome)
            } else {
                MushafPager(state, interaction, scroller.pagerState, actions.onPageSettled)
            }

            is ColumnScroller -> MushafColumn(state, interaction, scroller.listState, actions.onPageSettled)

            is FlowingScroller -> ReadableWidth(padding) {
                FlowingView(state, scroller.place, interaction, actions, it, pinch)
            }

            is VerseScroller -> ReadableWidth(padding) {
                VerseByVerseView(state, scroller, interaction, actions, it, pinch)
            }
        }
    }
}

@Composable
private fun BoxScope.ReaderBars(
    state: ReaderUiState.Ready,
    shownPages: IntRange,
    visible: Boolean,
    hubOpen: Boolean,
    actions: ReaderActions,
    sharing: VerseSharing,
    onOpenSettings: () -> Unit,
    toolbar: ToolbarActions,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = Modifier.align(Alignment.TopCenter),
    ) {
        ReaderTopBar(
            progress = state.progress.ahead(state.page, shownPages.last),
            place = ReaderPlace(juz = state.juzOn(shownPages), pages = shownPages),
            onOpenContents = { actions.onOpenContents(state.shown, state.readingPosition) },
            onOpenSettings = onOpenSettings,
            onOpenSearch = actions.onOpenSearch,
        )
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it },
        exit = fadeOut() + slideOutVertically { it },
        modifier = Modifier.align(Alignment.BottomCenter),
    ) {
        val selection = state.selection
        if (selection?.extending == true) {
            SelectionToolbar(
                count = selection.verses.size,
                onPlay = {
                    actions.listening.play(selection)
                    actions.onClearSelection()
                },
                onCopy = {
                    sharing.copy(selection)
                    actions.onClearSelection()
                },
                onShare = {
                    sharing.share(selection)
                    actions.onClearSelection()
                },
                onDone = actions.onClearSelection,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = dimensionResource(R.dimen.reader_toolbar_bottom)),
            )
        } else {
            ReaderBottomControls(
                state = state,
                pageBookmarked = shownPages.any(state::isBookmarked),
                actions = toolbar,
                hubOpen = hubOpen,
            )
        }
    }
}

@Composable
private fun readingModeFor(colour: PageColour) = when (colour) {
    PageColour.Automatic -> if (isSystemInDarkTheme()) ReadingMode.Night else ReadingMode.Light
    PageColour.Light -> ReadingMode.Light
    PageColour.Sepia -> ReadingMode.Sepia
    PageColour.Night -> ReadingMode.Night
}

private fun ReadingMode.isDarkPage() = this == ReadingMode.Night || this == ReadingMode.Dark
