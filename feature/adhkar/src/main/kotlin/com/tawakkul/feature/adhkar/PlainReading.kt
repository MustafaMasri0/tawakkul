package com.tawakkul.feature.adhkar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.designsystem.component.isArabicUi
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.DhikrCount

@Composable
internal fun PlainReading(
    state: ReadingUi,
    actions: AdhkarSetActions,
    sharing: DhikrSharing,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val list = rememberLazyListState(initialFirstVisibleItemIndex = state.place)
    val moveTo by rememberUpdatedState(actions.onMoveTo)
    val change by rememberUpdatedState(onPageChange)
    LaunchedEffect(list) {
        snapshotFlow { list.firstVisibleItemIndex }.collect {
            change(it)
            moveTo(it)
        }
    }
    val showsMore = state.isFinished && state.endsWithMore
    var wasShowingMore by remember { mutableStateOf(showsMore) }
    LaunchedEffect(showsMore) {
        if (showsMore && !wasShowingMore) list.animateScrollToItem(state.dhikr.size)
        wasShowingMore = showsMore
    }
    LazyColumn(
        state = list,
        contentPadding = PaddingValues(dimensionResource(R.dimen.adhkar_card_padding)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.adhkar_card_padding)),
        modifier = modifier.fillMaxSize(),
    ) {
        itemsIndexed(state.dhikr, key = { _, dhikr -> dhikr.dhikr.id }) { index, dhikr ->
            Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.adhkar_text_gap))) {
                if (index > 0) HorizontalDivider()
                if (index == 0 && !isArabicUi()) MeaningChips(state.settings, actions.onSettingsChange)
                dhikr.dhikr.count?.let {
                    Text(
                        text = times(it),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                DhikrText(dhikr, state.settings, recited = state.recited, passageActions = actions.passages)
                DhikrTools(dhikr, sharing, onFavorite = { actions.onFavorite(dhikr.dhikr.id, it) })
            }
        }
        if (state.offersAlMulk) item { MulkOffer(state.recited, actions.passages) }
        if (state.hasEnd) {
            item { PlainEnd(state, actions, showsMore) }
        }
    }
}

@Composable
private fun PlainEnd(state: ReadingUi, actions: AdhkarSetActions, showsMore: Boolean) {
    if (showsMore) {
        Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.adhkar_card_padding))) {
            EndText(state, actions)
            EndButtons(state, actions, Modifier.fillMaxWidth())
        }
    } else {
        Button(
            onClick = {
                actions.onMarkDone(true)
                if (!state.endsWithMore) actions.onBack()
            },
            modifier = Modifier.fillMaxWidth().padding(bottom = dimensionResource(R.dimen.adhkar_margin)),
        ) { Text(stringResource(R.string.adhkar_done)) }
    }
}

@Composable
private fun times(count: DhikrCount): String {
    val full = pluralStringResource(R.plurals.adhkar_times, count.full, localizedNumber(count.full))
    if (count.enough == count.full) return full
    val enough = pluralStringResource(R.plurals.adhkar_times, count.enough, localizedNumber(count.enough))
    return stringResource(R.string.adhkar_times_or, full, enough)
}
