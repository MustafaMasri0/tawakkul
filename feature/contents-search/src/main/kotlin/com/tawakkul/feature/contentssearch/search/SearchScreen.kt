package com.tawakkul.feature.contentssearch.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.ChoiceChips
import com.tawakkul.core.designsystem.component.ClosePanelButton
import com.tawakkul.core.designsystem.component.LocalPanelBar
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.Surah
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.core.navigation.SearchRoute
import com.tawakkul.core.navigation.panelEntry
import com.tawakkul.core.quran.surahName
import com.tawakkul.feature.contentssearch.R
import com.tawakkul.feature.contentssearch.recents.RecentPlaceCard
import com.tawakkul.feature.contentssearch.recents.jump
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

fun EntryProviderScope<NavKey>.searchEntry(navigator: Navigator, onBack: () -> Unit) {
    panelEntry<SearchRoute>(contentKey = { "search-${it.opening}" }) { route ->
        val language = LocalConfiguration.current.locales[0].language
        val viewModel = hiltViewModel<SearchViewModel, SearchViewModel.Factory> { it.create(language) }
        LaunchedEffect(viewModel, language) { viewModel.onLanguageChange(language) }
        SearchDestination(viewModel, navigator, onBack, asked = route.asked)
    }
}

@Composable
internal fun SearchDestination(
    viewModel: SearchViewModel,
    navigator: Navigator,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    asked: String = "",
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SearchScreen(
        uiState = uiState,
        onQueryChange = viewModel::onQueryChange,
        onScopeChange = viewModel::onScopeChange,
        onLoadMore = viewModel::loadMore,
        onSearch = viewModel::onSearch,
        onBack = onBack,
        onJump = {
            viewModel.onResultOpened()
            navigator.navigate(it)
        },
        onOpenPlace = { navigator.navigate(it.jump()) },
        onRemoveRecent = viewModel::removeRecentSearch,
        onClearRecents = viewModel::clearRecentSearches,
        modifier = modifier,
        asked = asked,
    )
}

@Composable
internal fun SearchScreen(
    uiState: SearchUiState,
    onQueryChange: (String) -> Unit,
    onScopeChange: (SearchScope) -> Unit,
    onLoadMore: () -> Unit,
    onSearch: () -> Unit,
    onBack: () -> Unit,
    onJump: (ReaderRoute) -> Unit,
    onOpenPlace: (RecentPlaceCard) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecents: () -> Unit,
    modifier: Modifier = Modifier,
    asked: String = "",
    fieldState: TextFieldState = rememberTextFieldState(uiState.query),
) {
    val currentQueryChange by rememberUpdatedState(onQueryChange)
    LaunchedEffect(fieldState) {
        snapshotFlow { fieldState.text.toString() }.collect { currentQueryChange(it) }
    }
    val currentJump by rememberUpdatedState(onJump)
    LaunchedEffect(uiState.resultToOpen) { uiState.resultToOpen?.let(currentJump) }
    var takesFocus by rememberSaveable(asked) { mutableStateOf(true) }
    fun <T> leaving(open: (T) -> Unit): (T) -> Unit = {
        takesFocus = false
        open(it)
    }
    val margin = dimensionResource(R.dimen.contentssearch_screen_margin)
    val insets = ScaffoldDefaults.contentWindowInsets.union(WindowInsets.displayCutout)
    val sideInsets = insets.only(WindowInsetsSides.Horizontal)
    Scaffold(
        modifier = modifier,
        contentWindowInsets = insets,
        topBar = {
            SearchBar(
                state = fieldState,
                asked = asked,
                takesFocus = takesFocus,
                onFocusChange = { takesFocus = it },
                onSearch = {
                    takesFocus = false
                    onSearch()
                },
                onBack = onBack,
                modifier = Modifier
                    .windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
                    .padding(horizontal = margin)
                    .padding(top = dimensionResource(R.dimen.contentssearch_field_top)),
            )
        },
    ) { padding ->
        val bottomPadding = padding.calculateBottomPadding() + margin
        if (uiState.showsRecents) {
            RecentsList(
                searches = uiState.recentSearches,
                places = uiState.recentPlaces,
                onSearch = fieldState::setTextAndPlaceCursorAtEnd,
                onRemove = onRemoveRecent,
                onClear = onClearRecents,
                onOpenPlace = leaving(onOpenPlace),
                contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = bottomPadding),
                modifier = Modifier.fillMaxSize().windowInsetsPadding(sideInsets).imePadding(),
            )
        } else {
            ResultsPane(
                uiState = uiState,
                onScopeChange = onScopeChange,
                onLoadMore = onLoadMore,
                onJump = leaving(onJump),
                contentPadding = PaddingValues(bottom = bottomPadding),
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(sideInsets)
                    .padding(top = padding.calculateTopPadding())
                    .imePadding(),
            )
        }
    }
}

@Composable
private fun ResultsPane(
    uiState: SearchUiState,
    onScopeChange: (SearchScope) -> Unit,
    onLoadMore: () -> Unit,
    onJump: (ReaderRoute) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val margin = dimensionResource(R.dimen.contentssearch_screen_margin)
    Column(modifier) {
        ChoiceChips(
            choices = SearchScope.entries,
            selected = uiState.scope,
            label = SearchScope::label,
            onSelect = onScopeChange,
            modifier = Modifier
                .padding(horizontal = margin)
                .padding(top = dimensionResource(R.dimen.contentssearch_field_top)),
        )
        key(uiState.scope) {
            ResultsList(
                uiState = uiState,
                onLoadMore = onLoadMore,
                onScopeChange = onScopeChange,
                onJump = onJump,
                contentPadding = contentPadding,
                modifier = Modifier.fillMaxSize().padding(horizontal = margin),
            )
        }
    }
}

@Composable
private fun ResultsList(
    uiState: SearchUiState,
    onLoadMore: () -> Unit,
    onScopeChange: (SearchScope) -> Unit,
    onJump: (ReaderRoute) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    LoadMoreWhenAtEnd(listState, uiState.results, onLoadMore)
    LazyColumn(
        modifier = modifier,
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        val missing = uiState.missingVerse
        if (missing != null) {
            missingVerse(missing, uiState.surahs, onJump)
        } else {
            goTo(uiState.goTo, uiState.surahs, onJump)
        }
        uiState.results?.let { results -> results(results, uiState.surahs, uiState.translationName, onJump) }
        if (uiState.noMatches) {
            item(key = NO_MATCHES_KEY) {
                NoMatches(
                    translationName = uiState.translationName.takeIf { uiState.results?.offersTranslation == true },
                    onSearchTranslation = { onScopeChange(SearchScope.Translation) },
                )
            }
        }
    }
}

@Composable
private fun SearchBar(
    state: TextFieldState,
    asked: String,
    takesFocus: Boolean,
    onFocusChange: (Boolean) -> Unit,
    onSearch: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val panel = LocalPanelBar.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        SearchField(
            state = state,
            asked = asked,
            takesFocus = takesFocus,
            onFocusChange = onFocusChange,
            onSearch = onSearch,
            onBack = onBack.takeIf { panel?.showsBack != false },
            modifier = Modifier.weight(1f),
        )
        if (panel != null) ClosePanelButton(panel)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchField(
    state: TextFieldState,
    asked: String,
    takesFocus: Boolean,
    onFocusChange: (Boolean) -> Unit,
    onSearch: () -> Unit,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(focusRequester, asked) { if (takesFocus) focusRequester.requestFocus() }
    val label = stringResource(R.string.contentssearch_search_label)
    Surface(
        modifier = modifier,
        shape = SearchBarDefaults.inputFieldShape,
        color = SearchBarDefaults.colors().containerColor,
    ) {
        SearchBarDefaults.InputField(
            textFieldState = state,
            searchBarState = rememberSearchBarState(initialValue = SearchBarValue.Expanded),
            onSearch = { onSearch() },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onFocusChanged {
                    if (it.isFocused != focused) {
                        focused = it.isFocused
                        onFocusChange(focused)
                    }
                }
                .semantics { contentDescription = label },
            placeholder = {
                Text(
                    text = stringResource(R.string.contentssearch_search_hint),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                if (onBack == null) {
                    Icon(painter = painterResource(DesignR.drawable.designsystem_ic_search), contentDescription = null)
                } else {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(DesignR.drawable.designsystem_ic_arrow_back),
                            contentDescription = stringResource(DesignR.string.designsystem_back),
                        )
                    }
                }
            },
            trailingIcon = if (state.text.isEmpty()) {
                null
            } else {
                {
                    IconButton(onClick = { state.clearText() }) {
                        Icon(
                            painter = painterResource(R.drawable.contentssearch_ic_close),
                            contentDescription = stringResource(R.string.contentssearch_clear),
                        )
                    }
                }
            },
        )
    }
}

@Composable
private fun LoadMoreWhenAtEnd(listState: LazyListState, results: SearchResults?, onLoadMore: () -> Unit) {
    val currentLoadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(listState, results) {
        if (results == null || results.complete) return@LaunchedEffect
        snapshotFlow {
            val info = listState.layoutInfo
            info.totalItemsCount > 0 && (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - 1
        }
            .distinctUntilChanged()
            .filter { it }
            .collect { currentLoadMore() }
    }
}

private fun LazyListScope.goTo(rows: List<GoToRow>, surahs: List<Surah>, onJump: (ReaderRoute) -> Unit) {
    if (rows.isEmpty()) return
    item(key = GO_TO_KEY) { SectionHeader(stringResource(R.string.contentssearch_go_to)) }
    itemsIndexed(rows, key = { index, _ -> "$GO_TO_KEY$index" }) { index, row ->
        GoToItem(
            row = row,
            surahs = surahs,
            icon = R.drawable.contentssearch_ic_north_east,
            index = index,
            count = rows.size,
            onClick = { onJump(row.jump()) },
        )
    }
}

private fun LazyListScope.missingVerse(missing: MissingVerse, surahs: List<Surah>, onJump: (ReaderRoute) -> Unit) {
    item(key = MISSING_KEY) {
        StateMessage(
            icon = R.drawable.contentssearch_ic_search_off,
            title = pluralStringResource(
                R.plurals.contentssearch_surah_has_verses,
                missing.surah.verseCount,
                surahName(missing.surah),
                localizedNumber(missing.surah.verseCount),
            ),
            body = stringResource(R.string.contentssearch_no_such_verse, localizedNumber(missing.ayah)),
        )
    }
    itemsIndexed(missing.suggestions, key = { index, _ -> "$MISSING_KEY$index" }) { index, row ->
        GoToItem(
            row = row,
            surahs = surahs,
            icon = row.suggestionIcon,
            index = index,
            count = missing.suggestions.size,
            onClick = { onJump(row.jump()) },
        )
    }
}

@Composable
internal fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier
            .padding(horizontal = dimensionResource(R.dimen.contentssearch_screen_margin))
            .padding(
                top = dimensionResource(R.dimen.contentssearch_header_top),
                bottom = dimensionResource(R.dimen.contentssearch_header_bottom),
            )
            .semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

internal val SearchScope.label: Int
    get() = when (this) {
        SearchScope.All -> R.string.contentssearch_scope_all
        SearchScope.Arabic -> R.string.contentssearch_scope_arabic
        SearchScope.Translation -> R.string.contentssearch_scope_translation
    }

private val GoToRow.suggestionIcon: Int
    get() = when (this) {
        is GoToRow.OpenPage -> R.drawable.contentssearch_ic_description

        is GoToRow.OpenVerse -> if (note == VerseNote.CountedFromStart) {
            R.drawable.contentssearch_ic_format_list_numbered
        } else {
            R.drawable.contentssearch_ic_menu_book
        }

        else -> R.drawable.contentssearch_ic_north_east
    }

private const val GO_TO_KEY = "go-to"
private const val MISSING_KEY = "missing"
private const val NO_MATCHES_KEY = "no-matches"
