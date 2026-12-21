package com.tawakkul.feature.contentssearch.recents

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.tawakkul.feature.contentssearch.R
import com.tawakkul.feature.contentssearch.contents.surahName

@Composable
internal fun RecentPlaceRow(
    places: List<RecentPlaceCard>,
    onOpen: (RecentPlaceCard) -> Unit,
    modifier: Modifier = Modifier,
    now: Long = System.currentTimeMillis(),
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = dimensionResource(R.dimen.contentssearch_screen_margin)),
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.contentssearch_chip_spacing)),
    ) {
        itemsIndexed(places, key = { _, place -> place.verse.toString() }) { index, place ->
            PlaceCard(
                place = place,
                latest = index == 0,
                now = now,
                onClick = { onOpen(place) },
                modifier = Modifier.fillParentMaxWidth(if (places.size == 1) 1f else PEEKING_CARD_WIDTH),
            )
        }
    }
}

@Composable
private fun PlaceCard(
    place: RecentPlaceCard,
    latest: Boolean,
    now: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container = with(MaterialTheme.colorScheme) { if (latest) primaryContainer else surfaceContainer }
    val content = contentColorFor(container)
    val left = DateUtils.getRelativeTimeSpanString(
        place.left.toEpochMilli(),
        now,
        DateUtils.MINUTE_IN_MILLIS,
        DateUtils.FORMAT_ABBREV_RELATIVE,
    ).toString()
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.largeIncreased,
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
    ) {
        ListItem(
            leadingContent = {
                Icon(
                    painter = painterResource(
                        if (latest) R.drawable.contentssearch_ic_auto_stories else R.drawable.contentssearch_ic_history,
                    ),
                    contentDescription = null,
                )
            },
            trailingContent = {
                Icon(painter = painterResource(R.drawable.contentssearch_ic_chevron_right), contentDescription = null)
            },
            supportingContent = {
                Text(
                    stringResource(R.string.contentssearch_page_and_juz, place.page, place.juz) +
                        stringResource(R.string.contentssearch_separator) + left,
                )
            },
            colors = ListItemDefaults.colors(
                containerColor = container,
                contentColor = content,
                leadingContentColor = content,
                trailingContentColor = content,
                supportingContentColor = content,
            ),
        ) {
            Text(
                text = stringResource(
                    if (latest) R.string.contentssearch_continue else R.string.contentssearch_verse,
                    surahName(place.surah),
                    place.verse.ayah,
                ),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

private const val PEEKING_CARD_WIDTH = 0.85f
