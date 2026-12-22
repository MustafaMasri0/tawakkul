package com.tawakkul.feature.contentssearch.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseMatch
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.core.navigation.SearchRoute
import com.tawakkul.feature.contentssearch.R
import com.tawakkul.feature.contentssearch.contents.surahName
import com.tawakkul.feature.contentssearch.recents.RecentPlaceCard
import com.tawakkul.feature.contentssearch.recents.jump
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

fun EntryProviderScope<NavKey>.searchEntry(navigator: Navigator, onBack: () -> Unit) {
    entry<SearchRoute> {
        val viewModel = hiltViewModel<SearchViewModel>()
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        SearchScreen(
            uiState = uiState,
            onQueryChange = viewModel::onQueryChange,
            onLoadMore = viewModel::loadMore,
            onSearch = { viewModel.onSearch(navigator::navigate) },
            onBack = onBack,
            onJump = { viewModel.onOpen(it, navigator::navigate) },
            onOpenPlace = { navigator.navigate(it.jump()) },
            onRemoveRecent = viewModel::removeRecentSearch,
            onClearRecents = viewModel::clearRecentSearches,
        )
    }
}

@Composable
internal fun SearchScreen(
    uiState: SearchUiState,
    onQueryChange: (String) -> Unit,
    onLoadMore: () -> Unit,
    onSearch: () -> Unit,
    onBack: () -> Unit,
    onJump: (ReaderRoute) -> Unit,
    onOpenPlace: (RecentPlaceCard) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecents: () -> Unit,
    modifier: Modifier = Modifier,
    fieldState: TextFieldState = rememberTextFieldState(uiState.query),
) {
    val currentQueryChange by rememberUpdatedState(onQueryChange)
    LaunchedEffect(fieldState) {
        snapshotFlow { fieldState.text.toString() }.collect { currentQueryChange(it) }
    }
    val margin = dimensionResource(R.dimen.contentssearch_screen_margin)
    Scaffold(
        modifier = modifier,
        topBar = {
            SearchField(
                state = fieldState,
                onSearch = onSearch,
                onBack = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = margin)
                    .padding(top = dimensionResource(R.dimen.contentssearch_field_top)),
            )
        },
    ) { padding ->
        val contentPadding = PaddingValues(
            top = padding.calculateTopPadding(),
            bottom = padding.calculateBottomPadding() + margin,
        )
        val contentModifier = Modifier.fillMaxSize().imePadding()
        if (uiState.showsRecents) {
            RecentsList(
                searches = uiState.recentSearches,
                places = uiState.recentPlaces,
                onSearch = fieldState::setTextAndPlaceCursorAtEnd,
                onRemove = onRemoveRecent,
                onClear = onClearRecents,
                onOpenPlace = onOpenPlace,
                contentPadding = contentPadding,
                modifier = contentModifier,
            )
        } else {
            ResultsList(
                uiState = uiState,
                onLoadMore = onLoadMore,
                onJump = onJump,
                contentPadding = contentPadding,
                modifier = contentModifier.padding(horizontal = margin),
            )
        }
    }
}

@Composable
private fun ResultsList(
    uiState: SearchUiState,
    onLoadMore: () -> Unit,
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
        uiState.results?.let { results -> results(results, uiState.surahs, onJump) }
        if (uiState.noMatches) {
            item(key = NO_MATCHES_KEY) {
                StateMessage(
                    icon = R.drawable.contentssearch_ic_search_off,
                    title = stringResource(R.string.contentssearch_no_matches),
                    body = stringResource(R.string.contentssearch_no_matches_hint),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchField(
    state: TextFieldState,
    onSearch: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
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
                .semantics { contentDescription = label },
            placeholder = { Text(stringResource(R.string.contentssearch_search_hint)) },
            leadingIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(DesignR.drawable.designsystem_ic_arrow_back),
                        contentDescription = stringResource(DesignR.string.designsystem_back),
                    )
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
private fun LoadMoreWhenAtEnd(listState: LazyListState, results: VerseResults?, onLoadMore: () -> Unit) {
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
                missing.surah.verseCount,
            ),
            body = stringResource(R.string.contentssearch_no_such_verse, missing.ayah),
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

private fun LazyListScope.results(results: VerseResults, surahs: List<Surah>, onJump: (ReaderRoute) -> Unit) {
    if (results.count == 0) return
    item(key = RESULTS_KEY) {
        SectionHeader(pluralStringResource(R.plurals.contentssearch_verses, results.count, results.count))
    }
    itemsIndexed(results.matches, key = { _, match -> match.verse.key.toString() }) { index, match ->
        ResultItem(
            match = match,
            surah = surahs[match.verse.key.surah - 1],
            index = index,
            count = results.count,
            onClick = { onJump(match.jump()) },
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

@Composable
private fun StateMessage(icon: Int, title: String, body: String, modifier: Modifier = Modifier) {
    val spacing = dimensionResource(R.dimen.contentssearch_state_spacing)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = dimensionResource(R.dimen.contentssearch_state_top), bottom = spacing * 2),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(dimensionResource(R.dimen.contentssearch_state_icon)),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ResultItem(match: VerseMatch, surah: Surah, index: Int, count: Int, onClick: () -> Unit) {
    val verse = match.verse
    val label = stringResource(R.string.contentssearch_result_label, surahName(surah), verse.key.ayah, verse.page)
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "$label. ${verse.textUthmani}"
        },
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        supportingContent = {
            MatchedVerse(
                match = match,
                modifier = Modifier.padding(top = dimensionResource(R.dimen.contentssearch_verse_spacing)),
            )
        },
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.contentssearch_verse, surahName(surah), verse.key.ayah))
            Text(
                text = stringResource(R.string.contentssearch_page_title, verse.page),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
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
private const val RESULTS_KEY = "results"
private const val NO_MATCHES_KEY = "no-matches"
