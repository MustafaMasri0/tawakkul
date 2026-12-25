package com.tawakkul.feature.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.quran.MushafPage
import com.tawakkul.core.quran.PageFit
import com.tawakkul.core.quran.PageInset
import com.tawakkul.core.quran.PageInteraction
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter

@Composable
internal fun MushafPager(
    state: ReaderUiState.Ready,
    interaction: PageInteraction,
    pagerState: PagerState,
    onPageSettle: (Int) -> Unit,
) {
    val settle by rememberUpdatedState(onPageSettle)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.drop(1).collect { settle(it + 1) }
    }
    val status = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()
    val navigation = WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding()
    val top = status + readerBarHeight() + dimensionResource(R.dimen.reader_lines_gap)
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
internal fun MushafColumn(
    state: ReaderUiState.Ready,
    interaction: PageInteraction,
    listState: LazyListState,
    onPageSettle: (Int) -> Unit,
) {
    val settle by rememberUpdatedState(onPageSettle)
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress to listState.firstVisibleItemIndex }
            .filter { (scrolling, _) -> !scrolling }
            .drop(1)
            .collect { (_, index) -> settle(index + 1) }
    }
    val top = dimensionResource(R.dimen.reader_landscape_page_top)
    val bottom = dimensionResource(R.dimen.reader_landscape_page_bottom)
    val status = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()
    val navigation = WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(
            top = status + readerBarHeight(),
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
internal fun ReaderPage(
    state: ReaderUiState.Ready,
    interaction: PageInteraction,
    number: Int,
    top: Dp,
    bottom: Dp,
    fit: PageFit,
    modifier: Modifier = Modifier,
    inset: PageInset? = null,
    covered: Dp = 0.dp,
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
            highlightedBasmala = state.highlightedBasmala,
            recitedWords = recitedWords(state) { it.page == number },
            interaction = interaction,
            inset = inset,
            covered = covered,
            modifier = modifier,
        )
    }
}

private const val PLACEHOLDER_ASPECT = 0.62f
