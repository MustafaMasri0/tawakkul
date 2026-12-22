package com.tawakkul.feature.reader

import android.content.res.Configuration
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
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
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.core.navigation.SearchRoute
import com.tawakkul.core.quran.PageInteraction

fun EntryProviderScope<NavKey>.readerEntry(navigator: Navigator) {
    entry<ReaderRoute> { route ->
        val language = LocalConfiguration.current.locales[0].language
        val viewModel = hiltViewModel<ReaderViewModel, ReaderViewModel.Factory> { it.create(route, language) }
        LaunchedEffect(viewModel, language) { viewModel.onLanguageChange(language) }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        ReaderScreen(
            state = state,
            actions = ReaderActions(
                onPageSettled = viewModel::onPageSettled,
                onVerseSettled = viewModel::onVerseSettled,
                onPageNeeded = viewModel::onPageNeeded,
                onVerseNeeded = viewModel::onVerseNeeded,
                onBackShown = viewModel::onBackShown,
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
                onOpenContents = { shown, position -> navigator.navigate(ContentsRoute(shown, position)) },
                onOpenSearch = { navigator.navigate(SearchRoute()) },
                onOpenHub = { navigator.navigate(HubRoute) },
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
    val onPageSettled: (Int) -> Unit = {},
    val onVerseSettled: (VerseKey) -> Unit = {},
    val onPageNeeded: (Int) -> Unit = {},
    val onVerseNeeded: (VerseKey) -> Unit = {},
    val onBackShown: () -> Unit = {},
    val reading: ReadingActions = ReadingActions(),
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
internal fun ReaderScreen(state: ReaderUiState, actions: ReaderActions, modifier: Modifier = Modifier) {
    val ready = state as? ReaderUiState.Ready
    val readingMode = readingModeFor(ready?.settings?.pageColour ?: PageColour.Automatic)
    TawakkulTheme(readingMode = readingMode) {
        Box(modifier.fillMaxSize()) {
            if (ready != null) ReadyReader(ready, actions, readingMode.isDarkPage())
        }
    }
}

@Composable
private fun ReadyReader(state: ReaderUiState.Ready, actions: ReaderActions, darkPage: Boolean) {
    var barsVisible by rememberSaveable { mutableStateOf(true) }
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val scroller = rememberReaderScroller(state, landscape)
    val snackbars = remember { SnackbarHostState() }
    val sharing = rememberVerseSharing(state.surahs, snackbars)
    val selection = state.selection
    val extending = selection?.extending == true
    val interaction = pageInteraction(state, actions, sharing, extending) { barsVisible = !barsVisible }
    ReaderWindowEffects(
        barsVisible = barsVisible || extending,
        darkPage = darkPage,
        keepScreenOn = state.settings.keepScreenOn,
    )
    BackHandler(enabled = extending, onBack = actions.onClearSelection)
    Box(
        Modifier
            .fillMaxSize()
            .readerInput(
                volumeKeysTurnPages = state.settings.volumeKeysTurnPages,
                onTurn = scroller::turn,
                onToggleBars = { barsVisible = !barsVisible },
                onOpenSearch = actions.onOpenSearch,
            ),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(TawakkulTheme.pageColors.paper)
                .windowInsetsPadding(readerSideInsets),
        ) {
            ReaderContent(state, scroller, interaction, actions)
        }
        ReaderBars(
            state = state,
            visible = barsVisible || extending,
            actions = actions,
            sharing = sharing,
            onOpenSettings = { sheetOpen = true },
            onTogglePageBookmark = { actions.onTogglePageBookmark(scroller.shownPage ?: state.page) },
            onBack = { verse ->
                actions.onBackShown()
                scroller.backTo(verse)
                if (state.settings.view != ReadingView.Mushaf) actions.onVerseSettled(verse.key)
            },
        )
        SnackbarHost(snackbars, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
    if (selection != null && !extending) {
        SelectionSheet(selection, selection.single?.key in state.bookmarkedVerses, actions, sharing)
    }
    if (sheetOpen) {
        ReadingSheet(settings = state.settings, actions = actions.reading, onDismiss = { sheetOpen = false })
    }
}

@Composable
private fun ReaderContent(
    state: ReaderUiState.Ready,
    scroller: ReaderScroller,
    interaction: PageInteraction,
    actions: ReaderActions,
) {
    val status = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()
    val navigation = WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding()
    val padding = PaddingValues(
        top = status + readerBarHeight(),
        bottom = navigation + dimensionResource(R.dimen.reader_scroll_bottom),
    )
    val pinch = Modifier.pinchTextSize(state.settings.textSize, actions.reading.onTextSizeChange)
    when (scroller) {
        is PagerScroller -> MushafPager(state, interaction, scroller.pagerState, actions.onPageSettled)
        is ColumnScroller -> MushafColumn(state, interaction, scroller.listState, actions.onPageSettled)
        is FlowingScroller -> FlowingView(state, scroller.place, interaction, actions, padding, pinch)
        is VerseScroller -> VerseByVerseView(state, scroller, interaction, actions, padding, pinch)
    }
}

@Composable
private fun BoxScope.ReaderBars(
    state: ReaderUiState.Ready,
    visible: Boolean,
    actions: ReaderActions,
    sharing: VerseSharing,
    onOpenSettings: () -> Unit,
    onTogglePageBookmark: () -> Unit,
    onBack: (Verse) -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = Modifier.align(Alignment.TopCenter),
    ) {
        ReaderTopBar(
            progress = state.progress,
            juz = state.juz,
            page = state.page,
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
                liveState = state.liveState,
                backTo = state.backTo,
                pageBookmarked = state.pageBookmarked,
                onTogglePageBookmark = onTogglePageBookmark,
                onBack = onBack,
                onOpenHub = actions.onOpenHub,
                onOpenLive = actions.onOpen,
            )
        }
    }
}

@Composable
private fun Modifier.readerInput(
    volumeKeysTurnPages: Boolean,
    onTurn: (Int) -> Unit,
    onToggleBars: () -> Unit,
    onOpenSearch: () -> Unit,
): Modifier {
    val focus = remember { FocusRequester() }
    val toggleLabel = stringResource(R.string.reader_toggle_bars)
    val toggle by rememberUpdatedState(onToggleBars)
    LaunchedEffect(focus) { focus.requestFocus() }
    return focusRequester(focus)
        .focusable()
        .onPreviewKeyEvent { event -> readerKey(event.nativeKeyEvent, volumeKeysTurnPages, onTurn, onOpenSearch) }
        .pointerInput(Unit) { detectTapGestures { toggle() } }
        .semantics {
            customActions = listOf(
                CustomAccessibilityAction(toggleLabel) {
                    toggle()
                    true
                },
            )
        }
}

private fun readerKey(
    event: KeyEvent,
    volumeKeysTurnPages: Boolean,
    turnPage: (Int) -> Unit,
    openSearch: () -> Unit,
): Boolean {
    val down = event.action == KeyEvent.ACTION_DOWN
    val pageDelta = when (event.keyCode) {
        KeyEvent.KEYCODE_VOLUME_DOWN -> 1
        KeyEvent.KEYCODE_VOLUME_UP -> -1
        else -> null
    }?.takeIf { volumeKeysTurnPages }
    val search = event.keyCode == KeyEvent.KEYCODE_F && event.isCtrlPressed
    if (down && pageDelta != null) turnPage(pageDelta)
    if (down && search && event.repeatCount == 0) openSearch()
    return pageDelta != null || search
}

@Composable
private fun readingModeFor(colour: PageColour) = when (colour) {
    PageColour.Automatic -> if (isSystemInDarkTheme()) ReadingMode.Night else ReadingMode.Light
    PageColour.Light -> ReadingMode.Light
    PageColour.Sepia -> ReadingMode.Sepia
    PageColour.Night -> ReadingMode.Night
}

private fun ReadingMode.isDarkPage() = this == ReadingMode.Night || this == ReadingMode.Dark
