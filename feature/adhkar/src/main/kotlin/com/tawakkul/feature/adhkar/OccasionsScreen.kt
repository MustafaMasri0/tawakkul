package com.tawakkul.feature.adhkar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.model.AdhkarChapter
import com.tawakkul.core.model.AdhkarMatches
import com.tawakkul.core.model.Surah
import com.tawakkul.core.navigation.ChapterRoute

@Composable
internal fun OccasionsScreen(
    state: OccasionsUiState,
    onQueryChange: (String) -> Unit,
    onOpen: (ChapterRoute) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    opensSearch: Boolean = false,
    query: TextFieldState = rememberTextFieldState(),
) {
    var isSearching by rememberSaveable { mutableStateOf(opensSearch) }
    val changeQuery by rememberUpdatedState(onQueryChange)
    LaunchedEffect(query) { snapshotFlow { query.text.toString() }.collect { changeQuery(it) } }
    Scaffold(
        modifier = modifier,
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.adhkar_occasions),
                onBack = onBack,
                field = if (isSearching) {
                    { SearchField(query) }
                } else {
                    null
                },
                actions = {
                    if (!isSearching) {
                        SearchButton { isSearching = true }
                    } else if (query.text.isNotEmpty()) {
                        IconButton(onClick = query::clearText) {
                            Icon(
                                painter = painterResource(DesignR.drawable.designsystem_ic_close),
                                contentDescription = stringResource(R.string.adhkar_clear),
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        key(state.matches) {
            LazyColumn(
                state = rememberLazyListState(),
                contentPadding = PaddingValues(dimensionResource(R.dimen.adhkar_margin)),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding(),
            ) {
                val matches = state.matches
                if (matches == null) {
                    chapters(state.chapters, onOpen)
                } else {
                    matches(matches, state.surahs, onOpen)
                }
            }
        }
    }
}

private fun LazyListScope.matches(matches: AdhkarMatches, surahs: List<Surah>, onOpen: (ChapterRoute) -> Unit) {
    if (matches.isEmpty) {
        item {
            EmptyMessage(
                icon = R.drawable.adhkar_ic_search_off,
                title = stringResource(R.string.adhkar_no_matches),
                body = stringResource(R.string.adhkar_no_matches_hint),
            )
        }
    }
    if (matches.chapters.isNotEmpty()) {
        item { SectionTitle(stringResource(R.string.adhkar_matching_occasions)) }
        chapters(matches.chapters, onOpen)
    }
    if (matches.dhikr.isNotEmpty()) {
        item { SectionTitle(stringResource(R.string.adhkar_matching_dhikr)) }
        itemsIndexed(matches.dhikr, key = { _, match -> "dhikr-${match.dhikr.id}" }) { index, match ->
            DhikrRow(
                text = match.text?.highlighted() ?: plain(opening(match.dhikr, surahs)),
                detail = match.chapter.title.inUiLanguage(),
                index = index,
                count = matches.dhikr.size,
                onClick = { onOpen(ChapterRoute(match.dhikr.chapter, match.dhikr.id)) },
            )
        }
    }
}

private fun LazyListScope.chapters(chapters: List<AdhkarChapter>, onOpen: (ChapterRoute) -> Unit) {
    itemsIndexed(chapters, key = { _, chapter -> chapter.number }) { index, chapter ->
        ChapterRow(chapter, index, chapters.size, onClick = { onOpen(ChapterRoute(chapter.number)) })
    }
}

@Composable
internal fun SearchButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(DesignR.drawable.designsystem_ic_search),
            contentDescription = stringResource(R.string.adhkar_search),
        )
    }
}

@Composable
private fun SearchField(query: TextFieldState) {
    val focus = remember { FocusRequester() }
    val label = stringResource(R.string.adhkar_search)
    var hasAsked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(focus) {
        if (!hasAsked) focus.requestFocus()
        hasAsked = true
    }
    TextField(
        state = query,
        placeholder = { Text(label) },
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = MaterialTheme.typography.bodyLarge,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = label },
    )
}
