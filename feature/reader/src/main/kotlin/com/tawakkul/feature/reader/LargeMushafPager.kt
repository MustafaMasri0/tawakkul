package com.tawakkul.feature.reader

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.tawakkul.core.quran.PageFit
import com.tawakkul.core.quran.PageInset
import com.tawakkul.core.quran.PageInteraction
import com.tawakkul.core.quran.pageFrame
import kotlinx.coroutines.flow.collectIndexed

@Composable
internal fun LargeMushafPager(
    state: ReaderUiState.Ready,
    interaction: PageInteraction,
    scroller: PagerScroller,
    actions: ReaderActions,
    chrome: PageChrome,
) {
    ReportShownPages(state.page, scroller, actions)
    val layout = scroller.layout
    val barsShown by animateFloatAsState(
        targetValue = if (chrome.barsVisible) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
    )
    val covered = with(LocalDensity.current) { chrome.covered.toDp() }
    val top = topUnderBars()
    val bottom by animateDpAsState(
        targetValue =
            bottomOverToolbar() + if (state.backTo != null || state.canReturnToRecitation) backChipSpace() else 0.dp,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    )
    val margin = max(
        dimensionResource(R.dimen.reader_large_page_margin),
        WindowInsets.displayCutout.asPaddingValues().calculateTopPadding(),
    )
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val frame = pageFrame(settledWidth(panelOpen = false) / layout.pagesPerView, maxHeight, margin)
        val widthShown by animateFloatAsState(
            targetValue = (settledWidth(chrome.panelOpen) / layout.pagesPerView / frame.width).coerceAtMost(1f),
            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            HorizontalPager(
                state = scroller.pagerState,
                beyondViewportPageCount = 1,
                key = { it },
                modifier = Modifier.fillMaxSize(),
            ) { view ->
                Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize().wrapContentWidth(unbounded = true),
                ) {
                    layout.pagesIn(view).forEach { page ->
                        ReaderPage(
                            state = state,
                            interaction = interaction,
                            number = page,
                            top = frame.top,
                            bottom = frame.bottom,
                            fit = PageFit.FillHeight,
                            inset = PageInset(
                                top = top,
                                bottom = { bottom },
                                pivot = layout.pivotOf(page),
                                amount = { barsShown },
                                widthShown = { widthShown },
                            ),
                            covered = covered,
                            modifier = Modifier.requiredWidth(frame.width).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportShownPages(page: Int, scroller: PagerScroller, actions: ReaderActions) {
    val current by rememberUpdatedState(page)
    val report by rememberUpdatedState(actions)
    LaunchedEffect(scroller) {
        snapshotFlow { scroller.pagerState.settledPage }.collectIndexed { index, view ->
            val settled = scroller.settledPage(current)
            if (index == 0) report.onPageShown(settled) else report.onPageSettled(settled)
            scroller.layout.pagesIn(view).forEach { report.onPageNeeded(it) }
        }
    }
}

@Composable
private fun topUnderBars(): Dp = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding() +
    readerBarHeight() + dimensionResource(R.dimen.reader_lines_gap)

@Composable
private fun bottomOverToolbar(): Dp =
    WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding() +
        dimensionResource(R.dimen.reader_toolbar_bottom) +
        dimensionResource(R.dimen.reader_toolbar_height) +
        dimensionResource(R.dimen.reader_toolbar_gap)

@Composable
private fun backChipSpace(): Dp =
    LocalMinimumInteractiveComponentSize.current + dimensionResource(R.dimen.reader_chip_gap)

@Composable
private fun settledWidth(panelOpen: Boolean): Dp {
    val sides = readerSideInsets.asPaddingValues()
    val direction = LocalLayoutDirection.current
    val panel = if (panelOpen) panelSpace() else 0.dp
    return LocalWindowInfo.current.containerDpSize.width -
        sides.calculateStartPadding(direction) - max(sides.calculateEndPadding(direction), panel)
}

private fun MushafLayout.pivotOf(page: Int): Float = when {
    this != MushafLayout.Spread -> CENTRE
    page % 2 == 0 -> 1f
    else -> 0f
}

private const val CENTRE = 0.5f
