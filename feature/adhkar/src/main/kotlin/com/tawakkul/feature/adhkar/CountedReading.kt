package com.tawakkul.feature.adhkar

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.DhikrCounter
import com.tawakkul.core.designsystem.component.StarMark
import com.tawakkul.core.designsystem.component.countOf
import com.tawakkul.core.designsystem.component.isArabicUi
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.designsystem.theme.ReadingTypography
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.quran.surahName
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun CountedReading(
    state: ReadingUi,
    actions: AdhkarSetActions,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val end = state.dhikr.size
    val pager = rememberPagerState(if (state.isFinished) end else state.place) {
        if (state.hasEnd) state.dhikr.size + 1 else state.dhikr.size
    }
    val scope = rememberCoroutineScope()
    val turning = remember(pager) { Turning(pager) }
    val turnTo = { page: Int -> scope.launch { turning.to(page) } }
    ReportPages(pager, actions.onMoveTo, onPageChange)
    AnswerTaps(state, pager, onTurnTo = { turnTo(it) })
    ShowTheStarWhenMarked(state, onTurnTo = { turnTo(it) })
    val current by rememberUpdatedState(state)
    val count by rememberUpdatedState(actions.onCount)
    CountingLayout(
        onTap = {
            val page = pager.currentPage
            if (page < current.dhikr.size) count(page)
        },
        text = { Pages(state, turning, actions, it) },
        counter = { size -> Counter(state, pager, size, actions, onTurnTo = { turnTo(it) }) },
        bottom = { Bottom(state, pager, actions, onTurnTo = { turnTo(it) }) },
        modifier = modifier,
    )
}

private class Turning(val pager: PagerState) {
    private var turns by mutableIntStateOf(0)

    val isTurning: Boolean get() = turns > 0

    suspend fun to(page: Int) {
        turns++
        try {
            withFrameNanos {}
            pager.animateScrollToPage(page)
        } finally {
            turns--
        }
    }
}

@Composable
private fun ReportPages(pager: PagerState, onMoveTo: (Int) -> Unit, onPageChange: (Int) -> Unit) {
    val moveTo by rememberUpdatedState(onMoveTo)
    val change by rememberUpdatedState(onPageChange)
    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.collect { change(it) } }
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.collect { moveTo(it) } }
}

@Composable
private fun AnswerTaps(state: ReadingUi, pager: PagerState, onTurnTo: (Int) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val page = pager.currentPage
    val dhikr = state.dhikr.getOrNull(page)
    val current by rememberUpdatedState(state)
    val turnTo by rememberUpdatedState(onTurnTo)
    var shown by remember { mutableStateOf(dhikr) }
    LaunchedEffect(dhikr?.dhikr?.id, dhikr?.times) {
        val before = shown
        shown = dhikr
        if (dhikr == null || before?.dhikr?.id != dhikr.dhikr.id || dhikr.times <= before.times) return@LaunchedEffect
        if (dhikr.times < dhikr.target) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        } else {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            delay(STAR_MILLIS)
            turnTo(current.after(page))
        }
    }
}

@Composable
private fun ShowTheStarWhenMarked(state: ReadingUi, onTurnTo: (Int) -> Unit) {
    val isMarked = state.isMarkedDone
    val turnTo by rememberUpdatedState(onTurnTo)
    var wasMarked by remember { mutableStateOf(isMarked) }
    LaunchedEffect(isMarked) {
        val justMarked = isMarked && !wasMarked
        wasMarked = isMarked
        if (justMarked) turnTo(state.dhikr.size)
    }
}

@Composable
private fun Pages(state: ReadingUi, turning: Turning, actions: AdhkarSetActions, modifier: Modifier = Modifier) {
    HorizontalPager(state = turning.pager, userScrollEnabled = !turning.isTurning, modifier = modifier) { page ->
        val dhikr = state.dhikr.getOrNull(page)
        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(dimensionResource(R.dimen.adhkar_card_padding)),
        ) {
            if (dhikr == null) {
                EndText(state)
                if (state.offersAlMulk) {
                    MulkOffer(
                        recited = state.recited,
                        actions = actions.passages,
                        modifier = Modifier.padding(top = dimensionResource(R.dimen.adhkar_card_padding)),
                    )
                }
            } else {
                DhikrText(
                    dhikr = dhikr,
                    settings = state.settings,
                    recited = state.recited,
                    passageActions = actions.passages,
                    chips = if (isArabicUi()) {
                        null
                    } else {
                        { MeaningChips(state.settings, actions.onSettingsChange) }
                    },
                )
            }
        }
    }
}

@Composable
private fun EndText(state: ReadingUi) {
    val missed = state.missed.size
    Text(
        text = if (state.isFinished) {
            stringResource(R.string.adhkar_end_finished)
        } else {
            pluralStringResource(R.plurals.adhkar_end_missed, missed, localizedNumber(missed))
        },
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Counter(
    state: ReadingUi,
    pager: PagerState,
    size: Dp,
    actions: AdhkarSetActions,
    onTurnTo: (Int) -> Unit,
) {
    val page = pager.currentPage
    val dhikr = state.dhikr.getOrNull(page)
    if (dhikr != null && dhikr.dhikr.count == null) return
    AnimatedContent(targetState = dhikr == null, contentAlignment = Alignment.Center) { isEnd ->
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            when {
                !isEnd -> DhikrCounter(
                    count = dhikr?.times ?: 0,
                    target = dhikr?.target ?: 0,
                    onCount = { actions.onCount(page) },
                    modifier = Modifier.fillMaxSize().turningActions(page, pager.pageCount, onTurnTo),
                )

                state.isFinished -> StarMark(
                    contentDescription = null,
                    size = dimensionResource(R.dimen.adhkar_end_star),
                )

                else -> Button(onClick = { onTurnTo(state.missed.first()) }) {
                    Text(stringResource(R.string.adhkar_say_missed), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun Modifier.turningActions(page: Int, pageCount: Int, onTurnTo: (Int) -> Unit): Modifier {
    val next = stringResource(R.string.adhkar_next)
    val previous = stringResource(R.string.adhkar_previous)
    return semantics {
        customActions = listOfNotNull(
            CustomAccessibilityAction(next) {
                onTurnTo(page + 1)
                true
            }.takeIf { page < pageCount - 1 },
            CustomAccessibilityAction(previous) {
                onTurnTo(page - 1)
                true
            }.takeIf { page > 0 },
        )
    }
}

@Composable
private fun Bottom(state: ReadingUi, pager: PagerState, actions: AdhkarSetActions, onTurnTo: (Int) -> Unit) {
    val page = pager.currentPage
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(dimensionResource(R.dimen.adhkar_margin))
            .heightIn(min = dimensionResource(R.dimen.adhkar_next_height)),
    ) {
        if (page >= state.dhikr.size) {
            Button(onClick = actions.onBack) {
                Text(stringResource(if (state.isFinished) R.string.adhkar_done else R.string.adhkar_close))
            }
        } else if (page < pager.pageCount - 1) {
            NextRow(state, page + 1, onClick = { onTurnTo(page + 1) })
        }
    }
}

@Composable
private fun NextRow(state: ReadingUi, page: Int, onClick: () -> Unit) {
    val next = state.dhikr.getOrNull(page)
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().heightIn(min = dimensionResource(R.dimen.adhkar_next_height)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(
                horizontal = dimensionResource(R.dimen.adhkar_margin),
                vertical = dimensionResource(R.dimen.adhkar_gap),
            ),
        ) {
            Column(Modifier.weight(1f)) {
                if (next == null) {
                    Text(stringResource(R.string.adhkar_end), style = MaterialTheme.typography.bodyLarge)
                } else {
                    Text(
                        text = stringResource(R.string.adhkar_next_of, countOf(page + 1, state.dhikr.size)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = opening(next.dhikr, next.passages.map(Passage::surah)),
                        style = if (isArabicUi()) ReadingTypography.longArabic else MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                painter = painterResource(DesignR.drawable.designsystem_ic_chevron_right),
                contentDescription = null,
            )
        }
    }
}

private const val STAR_MILLIS = 700L
