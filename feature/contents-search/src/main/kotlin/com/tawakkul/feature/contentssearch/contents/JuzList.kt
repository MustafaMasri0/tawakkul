package com.tawakkul.feature.contentssearch.contents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.NumberCookie
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.HizbQuarter
import com.tawakkul.core.model.Juz
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.quran.surahName
import com.tawakkul.feature.contentssearch.R

private sealed interface JuzListEntry {
    val key: String

    data class JuzEntry(val juz: Juz, val expanded: Boolean) : JuzListEntry {
        override val key: String get() = "juz-${juz.number}"
    }

    data class QuarterEntry(val quarter: HizbQuarter) : JuzListEntry {
        override val key: String get() = "quarter-${quarter.number}"
    }
}

@Composable
internal fun JuzList(
    juzs: List<Juz>,
    surahs: List<Surah>,
    currentJuz: Int,
    expanded: Set<Int>,
    onToggle: (Int) -> Unit,
    onOpenJuz: (Juz) -> Unit,
    onOpenQuarter: (HizbQuarter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = remember(juzs, expanded) {
        juzs.flatMap { juz ->
            val isExpanded = juz.number in expanded
            listOf(JuzListEntry.JuzEntry(juz, isExpanded)) +
                if (isExpanded) juz.quarters.map(JuzListEntry::QuarterEntry) else emptyList()
        }
    }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = entries.indexOfFirst {
            it is JuzListEntry.JuzEntry && it.juz.number == currentJuz
        },
    )
    LazyColumn(
        modifier = modifier,
        state = listState,
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        itemsIndexed(entries, key = { _, entry -> entry.key }) { index, entry ->
            val shapes = ListItemDefaults.segmentedShapes(index = index, count = entries.size)
            when (entry) {
                is JuzListEntry.JuzEntry -> JuzRow(
                    juz = entry.juz,
                    start = verseLabel(surahs, entry.juz.start, entry.juz.page),
                    current = entry.juz.number == currentJuz,
                    expanded = entry.expanded,
                    onClick = { onOpenJuz(entry.juz) },
                    onToggle = { onToggle(entry.juz.number) },
                    shapes = shapes,
                    modifier = Modifier.animateItem(),
                )

                is JuzListEntry.QuarterEntry -> SegmentedListItem(
                    onClick = { onOpenQuarter(entry.quarter) },
                    shapes = shapes,
                    modifier = Modifier.animateItem(),
                    colors = currentColors(false),
                    leadingContent = {
                        Spacer(Modifier.width(dimensionResource(DesignR.dimen.designsystem_number_size)))
                    },
                    supportingContent = {
                        Text(verseLabel(surahs, entry.quarter.start, entry.quarter.page))
                    },
                ) {
                    Text(quarterLabel(entry.quarter))
                }
            }
        }
    }
}

@Composable
private fun JuzRow(
    juz: Juz,
    start: String,
    current: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
) {
    val toggleLabel = stringResource(
        if (expanded) R.string.contentssearch_hide_quarters else R.string.contentssearch_show_quarters,
        localizedNumber(juz.number),
    )
    val state = stringResource(if (expanded) R.string.contentssearch_expanded else R.string.contentssearch_collapsed)
    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier.semantics {
            stateDescription = state
            customActions = listOf(
                CustomAccessibilityAction(toggleLabel) {
                    onToggle()
                    true
                },
            )
        },
        colors = currentColors(current),
        leadingContent = { NumberCookie(number = juz.number, highlighted = current) },
        trailingContent = {
            IconButton(onClick = onToggle) {
                Icon(
                    painter = painterResource(R.drawable.contentssearch_ic_expand_more),
                    contentDescription = toggleLabel,
                    modifier = if (expanded) Modifier.rotate(HALF_TURN) else Modifier,
                )
            }
        },
        supportingContent = { Text(start) },
    ) {
        Text(stringResource(R.string.contentssearch_juz_number, localizedNumber(juz.number)))
    }
}

@Composable
@ReadOnlyComposable
private fun verseLabel(surahs: List<Surah>, verse: VerseKey, page: Int): String {
    val surah = surahName(surahs[verse.surah - 1])
    return stringResource(R.string.contentssearch_from_verse, surah, localizedNumber(verse.ayah)) +
        stringResource(R.string.contentssearch_separator) +
        stringResource(R.string.contentssearch_page_number, localizedNumber(page))
}

@Composable
@ReadOnlyComposable
private fun quarterLabel(quarter: HizbQuarter): String = stringResource(
    when (quarter.quarter) {
        0 -> R.string.contentssearch_hizb
        1 -> R.string.contentssearch_hizb_quarter
        2 -> R.string.contentssearch_hizb_half
        else -> R.string.contentssearch_hizb_three_quarters
    },
    localizedNumber(quarter.hizb),
)

private const val HALF_TURN = 180f
