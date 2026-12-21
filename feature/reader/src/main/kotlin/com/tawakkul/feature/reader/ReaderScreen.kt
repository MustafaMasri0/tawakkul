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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.navigation.ContentsRoute
import com.tawakkul.core.navigation.HubRoute
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.core.navigation.SearchRoute
import com.tawakkul.core.quran.MushafPage
import com.tawakkul.core.quran.PageFit
import com.tawakkul.core.quran.PageInteraction
import kotlinx.coroutines.flow.filter

fun EntryProviderScope<NavKey>.readerEntry(navigator: Navigator) {
    entry<ReaderRoute> { route ->
        val viewModel = hiltViewModel<ReaderViewModel, ReaderViewModel.Factory> { it.create(route) }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        ReaderScreen(
            state = state,
            actions = ReaderActions(
                onPageSettled = viewModel::onPageSettled,
                onBackToPageShown = viewModel::onBackToPageShown,
                onPageColourChange = viewModel::onPageColourChange,
                onTogglePageBookmark = viewModel::onTogglePageBookmark,
                onToggleVerseBookmark = viewModel::onToggleVerseBookmark,
                onSelectVerse = viewModel::onSelectVerse,
                onExtendSelection = viewModel::onExtendSelection,
                onClearSelection = viewModel::onClearSelection,
                onOpenContents = { shown, position -> navigator.navigate(ContentsRoute(shown, position)) },
                onOpenSearch = { navigator.navigate(SearchRoute) },
                onOpenHub = { navigator.navigate(HubRoute) },
                onOpen = navigator::navigate,
            ),
        )
    }
}

internal data class ReaderActions(
    val onPageSettled: (Int) -> Unit = {},
    val onBackToPageShown: () -> Unit = {},
    val onPageColourChange: (PageColour) -> Unit = {},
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
    val pagerState =
        key(landscape) { rememberPagerState(initialPage = state.page - 1) { MushafEdition.MadaniV1.pageCount } }
    val listState = key(landscape) { rememberLazyListState(initialFirstVisibleItemIndex = state.page - 1) }
    val turner = rememberPageTurner(landscape, pagerState, listState)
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
                onTurn = turner::turn,
                onToggleBars = { barsVisible = !barsVisible },
                onOpenSearch = actions.onOpenSearch,
            ),
    ) {
        if (landscape) {
            MushafColumn(state, interaction, listState, actions.onPageSettled)
        } else {
            MushafPager(state, interaction, pagerState, actions.onPageSettled)
        }
        ReaderBars(
            state = state,
            visible = barsVisible || extending,
            actions = actions,
            sharing = sharing,
            onOpenSettings = { sheetOpen = true },
            onTogglePageBookmark = { actions.onTogglePageBookmark(turner.shownPage()) },
            onBackToPage = { page ->
                actions.onBackToPageShown()
                turner.goTo(page)
            },
        )
        SnackbarHost(snackbars, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
    if (selection != null && !extending) {
        SelectionSheet(selection, selection.single?.key in state.bookmarkedVerses, actions, sharing)
    }
    if (sheetOpen) {
        PageColourSheet(
            selected = state.settings.pageColour,
            onSelect = actions.onPageColourChange,
            onDismiss = { sheetOpen = false },
        )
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
    onBackToPage: (Int) -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = Modifier.align(Alignment.TopCenter),
    ) {
        ReaderTopBar(
            surah = state.surah,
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
                backToPage = state.backToPage,
                pageBookmarked = state.pageBookmarked,
                onTogglePageBookmark = onTogglePageBookmark,
                onBackToPage = onBackToPage,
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

@Composable
private fun MushafPager(
    state: ReaderUiState.Ready,
    interaction: PageInteraction,
    pagerState: PagerState,
    onPageSettle: (Int) -> Unit,
) {
    val settle by rememberUpdatedState(onPageSettle)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { settle(it + 1) }
    }
    val status = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()
    val navigation = WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding()
    val top = status + dimensionResource(R.dimen.reader_bar_height) + dimensionResource(R.dimen.reader_lines_gap)
    val bottom = navigation + dimensionResource(R.dimen.reader_page_bottom)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            key = { it },
            modifier = Modifier.fillMaxSize(),
        ) { index ->
            ReaderPage(state, interaction, index + 1, top, bottom, PageFit.FillHeight, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun MushafColumn(
    state: ReaderUiState.Ready,
    interaction: PageInteraction,
    listState: LazyListState,
    onPageSettle: (Int) -> Unit,
) {
    val settle by rememberUpdatedState(onPageSettle)
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress to listState.firstVisibleItemIndex }
            .filter { (scrolling, _) -> !scrolling }
            .collect { (_, index) -> settle(index + 1) }
    }
    val top = dimensionResource(R.dimen.reader_landscape_page_top)
    val bottom = dimensionResource(R.dimen.reader_landscape_page_bottom)
    val status = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()
    val navigation = WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(
            top = status + dimensionResource(R.dimen.reader_bar_height),
            bottom = navigation,
        ),
        modifier = Modifier.fillMaxSize().background(TawakkulTheme.pageColors.paper),
    ) {
        items(count = MushafEdition.MadaniV1.pageCount, key = { it }) { index ->
            ReaderPage(state, interaction, index + 1, top, bottom, PageFit.FitWidth, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ReaderPage(
    state: ReaderUiState.Ready,
    interaction: PageInteraction,
    number: Int,
    top: Dp,
    bottom: Dp,
    fit: PageFit,
    modifier: Modifier = Modifier,
) {
    val content = state.pages[number]
    if (content == null) {
        val size = if (fit == PageFit.FillHeight) Modifier.fillMaxSize() else Modifier.aspectRatio(PLACEHOLDER_ASPECT)
        Box(modifier.then(size).background(TawakkulTheme.pageColors.paper))
    } else {
        MushafPage(
            content = content,
            top = top,
            bottom = bottom,
            fit = fit,
            highlights = state.highlights,
            interaction = interaction,
            modifier = modifier,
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

private const val PLACEHOLDER_ASPECT = 0.62f
