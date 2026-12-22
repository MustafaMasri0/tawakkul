package com.tawakkul.feature.contentssearch.contents

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.tawakkul.core.designsystem.component.localizedDigits
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.BookmarkKind
import com.tawakkul.core.model.Surah
import com.tawakkul.core.quran.surahName
import com.tawakkul.feature.contentssearch.R

@Composable
internal fun SavedList(
    saved: List<SavedPlace>,
    surahs: List<Surah>,
    onOpen: (SavedPlace) -> Unit,
    onBackToReading: () -> Unit,
    modifier: Modifier = Modifier,
    now: Long = System.currentTimeMillis(),
) {
    if (saved.isEmpty()) {
        NothingSaved(onBackToReading, modifier)
        return
    }
    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
        itemsIndexed(saved, key = { _, place -> "${place.kind}-${place.verse}" }) { index, place ->
            SavedRow(
                place = place,
                surah = surahs[place.verse.surah - 1],
                now = now,
                index = index,
                count = saved.size,
                onClick = { onOpen(place) },
            )
        }
    }
}

@Composable
private fun SavedRow(
    place: SavedPlace,
    surah: Surah,
    now: Long,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = surahName(surah)
    val verse = stringResource(R.string.contentssearch_verse, name, localizedNumber(place.verse.ayah))
    val page = place.kind == BookmarkKind.Page
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = currentColors(false),
        modifier = modifier,
        leadingContent = {
            Icon(
                painter = painterResource(
                    if (page) R.drawable.contentssearch_ic_auto_stories else R.drawable.contentssearch_ic_bookmark,
                ),
                contentDescription = null,
            )
        },
        supportingContent = {
            Text(
                if (page) {
                    stringResource(R.string.contentssearch_saved_page_details, verse)
                } else {
                    stringResource(
                        R.string.contentssearch_saved_verse_details,
                        localizedNumber(place.page),
                        localizedNumber(place.juz),
                    )
                },
            )
        },
        trailingContent = {
            Text(
                text = localizedDigits(
                    DateUtils.getRelativeTimeSpanString(
                        place.created.toEpochMilli(),
                        now,
                        DateUtils.DAY_IN_MILLIS,
                        DateUtils.FORMAT_ABBREV_RELATIVE,
                    ).toString(),
                ),
                style = MaterialTheme.typography.labelMedium,
            )
        },
    ) {
        Text(if (page) stringResource(R.string.contentssearch_page_title, localizedNumber(place.page)) else verse)
    }
}

@Composable
private fun NothingSaved(onBackToReading: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(
            horizontal = dimensionResource(R.dimen.contentssearch_empty_padding),
            vertical = dimensionResource(R.dimen.contentssearch_empty_top),
        ),
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
            Icon(
                painter = painterResource(R.drawable.contentssearch_ic_bookmarks),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(dimensionResource(R.dimen.contentssearch_empty_icon_padding))
                    .size(dimensionResource(R.dimen.contentssearch_empty_icon_size)),
            )
        }
        Text(
            text = stringResource(R.string.contentssearch_saved_empty_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = dimensionResource(R.dimen.contentssearch_empty_title_top))
                .semantics { heading() },
        )
        Text(
            text = stringResource(R.string.contentssearch_saved_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = dimensionResource(R.dimen.contentssearch_empty_body_top)),
        )
        FilledTonalButton(
            onClick = onBackToReading,
            modifier = Modifier.padding(top = dimensionResource(R.dimen.contentssearch_empty_button_top)),
        ) {
            Text(stringResource(R.string.contentssearch_back_to_reading))
        }
    }
}
