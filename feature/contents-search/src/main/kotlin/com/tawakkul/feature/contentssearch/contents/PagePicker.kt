package com.tawakkul.feature.contentssearch.contents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.PageSummary
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseRange
import com.tawakkul.core.quran.surahName
import com.tawakkul.feature.contentssearch.R
import kotlin.math.roundToInt

@Composable
internal fun PagePicker(
    page: Int,
    pageCount: Int,
    summary: PageSummary?,
    surahs: List<Surah>,
    onPick: (Int) -> Unit,
    onGo: (PageSummary) -> Unit,
    modifier: Modifier = Modifier,
) {
    val padding = dimensionResource(R.dimen.contentssearch_card_padding)
    val spacing = dimensionResource(R.dimen.contentssearch_section_spacing)
    val pageText = localizedNumber(page)
    val sliderState = rememberSliderState(value = page.toFloat(), trackRange = 1f..pageCount.toFloat())
    LaunchedEffect(page) { sliderState.value = page.toFloat() }
    Column(modifier.verticalScroll(rememberScrollState())) {
        Surface(
            shape = MaterialTheme.shapes.largeIncreased,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(Modifier.padding(padding), verticalArrangement = Arrangement.spacedBy(spacing)) {
                Text(
                    text = stringResource(R.string.contentssearch_page_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PageStepper(page = page, pageText = pageText, pageCount = pageCount, onPick = onPick)
                Slider(
                    state = sliderState,
                    onValueChange = {
                        sliderState.value = it
                        onPick(it.roundToInt())
                    },
                    modifier = Modifier.semantics { stateDescription = pageText },
                )
                PagePreview(summary = summary, surahs = surahs)
                Button(
                    onClick = { summary?.let(onGo) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = summary != null,
                ) {
                    Text(stringResource(R.string.contentssearch_go_to_page, localizedNumber(page)))
                }
            }
        }
    }
}

@Composable
private fun PageStepper(
    page: Int,
    pageText: String,
    pageCount: Int,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = dimensionResource(R.dimen.contentssearch_section_spacing)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
            Text(
                text = pageText,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.displayMedium,
            )
            Text(
                text = stringResource(R.string.contentssearch_page_of, localizedNumber(pageCount)),
                modifier = Modifier.padding(start = spacing),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FilledTonalIconButton(onClick = { onPick(page - 1) }, enabled = page > 1) {
            Icon(
                painter = painterResource(R.drawable.contentssearch_ic_remove),
                contentDescription = stringResource(R.string.contentssearch_previous_page),
            )
        }
        FilledTonalIconButton(onClick = { onPick(page + 1) }, enabled = page < pageCount) {
            Icon(
                painter = painterResource(R.drawable.contentssearch_ic_add),
                contentDescription = stringResource(R.string.contentssearch_next_page),
            )
        }
    }
}

@Composable
private fun PagePreview(summary: PageSummary?, surahs: List<Surah>, modifier: Modifier = Modifier) {
    ListItem(
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.contentssearch_ic_menu_book),
                contentDescription = null,
            )
        },
        supportingContent = summary?.let {
            { Text(stringResource(R.string.contentssearch_juz_number, localizedNumber(it.juz))) }
        },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(summary?.let { pageContents(it, surahs) }.orEmpty())
    }
}

@Composable
private fun pageContents(summary: PageSummary, surahs: List<Surah>): String {
    val separator = stringResource(R.string.contentssearch_separator)
    return summary.ranges.map { range -> verseRange(range, surahName(surahs[range.surah - 1])) }.joinToString(separator)
}

@Composable
@ReadOnlyComposable
private fun verseRange(range: VerseRange, surahName: String): String = if (range.firstAyah == range.lastAyah) {
    stringResource(R.string.contentssearch_verse, surahName, localizedNumber(range.firstAyah))
} else {
    stringResource(
        R.string.contentssearch_verse_range,
        surahName,
        localizedNumber(range.firstAyah),
        localizedNumber(range.lastAyah),
    )
}
