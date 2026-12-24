package com.tawakkul.feature.contentssearch.contents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.tawakkul.core.designsystem.component.NumberCookie
import com.tawakkul.core.designsystem.component.isArabicUi
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.feature.contentssearch.R

@Composable
internal fun SurahList(
    surahs: List<Surah>,
    reading: ReadingPlace,
    onOpen: (Surah) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = reading.surah - 1)
    LazyColumn(
        modifier = modifier,
        state = listState,
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        itemsIndexed(surahs, key = { _, surah -> surah.number }) { index, surah ->
            SurahRow(
                surah = surah,
                reading = reading.takeIf { it.surah == surah.number },
                index = index,
                count = surahs.size,
                onClick = { onOpen(surah) },
            )
        }
    }
}

@Composable
private fun SurahRow(
    surah: Surah,
    reading: ReadingPlace?,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val arabic = isArabicUi()
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        modifier = modifier,
        colors = currentColors(reading != null),
        leadingContent = { NumberCookie(number = surah.number, highlighted = reading != null) },
        trailingContent = if (arabic) {
            null
        } else {
            { SurahNameGlyph(surah, Modifier.clearAndSetSemantics { }) }
        },
        supportingContent = {
            if (reading != null) ReadingNow(reading) else SurahFacts(surah, withMeaning = !arabic)
        },
    ) {
        if (arabic) SurahNameGlyph(surah) else Text(surah.nameEnglish)
    }
}

@Composable
private fun SurahFacts(surah: Surah, withMeaning: Boolean, modifier: Modifier = Modifier) {
    val separator = stringResource(R.string.contentssearch_separator)
    val facts = listOf(
        stringResource(
            when (surah.revelation) {
                Revelation.Meccan -> R.string.contentssearch_meccan
                Revelation.Medinan -> R.string.contentssearch_medinan
            },
        ),
        pluralStringResource(R.plurals.contentssearch_verses, surah.verseCount, localizedNumber(surah.verseCount)),
        stringResource(R.string.contentssearch_page_number, localizedNumber(surah.firstPage)),
    ).joinToString(separator)
    Column(modifier) {
        if (withMeaning) Text(surah.meaning)
        Text(facts)
    }
}

@Composable
private fun ReadingNow(reading: ReadingPlace, modifier: Modifier = Modifier) {
    val left = if (reading.pagesLeft == 0) {
        stringResource(R.string.contentssearch_last_page)
    } else {
        pluralStringResource(R.plurals.contentssearch_pages_left, reading.pagesLeft, localizedNumber(reading.pagesLeft))
    }
    Column(modifier) {
        Text(
            stringResource(R.string.contentssearch_reading_now) + stringResource(R.string.contentssearch_separator) +
                left,
        )
        LinearProgressIndicator(
            progress = { reading.progress },
            modifier = Modifier
                .padding(vertical = dimensionResource(R.dimen.contentssearch_progress_spacing))
                .width(dimensionResource(R.dimen.contentssearch_progress_width)),
        )
    }
}

@Composable
internal fun currentColors(current: Boolean) = if (current) {
    val colors = MaterialTheme.colorScheme
    ListItemDefaults.segmentedColors(
        containerColor = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
        leadingContentColor = colors.onPrimaryContainer,
        trailingContentColor = colors.onPrimaryContainer,
        supportingContentColor = colors.onPrimaryContainer,
    )
} else {
    ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
}
