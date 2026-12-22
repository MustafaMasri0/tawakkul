package com.tawakkul.feature.contentssearch.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.tawakkul.feature.contentssearch.R
import com.tawakkul.feature.contentssearch.recents.RecentPlaceCard
import com.tawakkul.feature.contentssearch.recents.RecentPlaceRow

@Composable
internal fun RecentsList(
    searches: List<String>,
    places: List<RecentPlaceCard>,
    onSearch: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
    onOpenPlace: (RecentPlaceCard) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val margin = dimensionResource(R.dimen.contentssearch_screen_margin)
    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        if (places.isNotEmpty()) {
            item(key = PLACES_HEADER_KEY) {
                SectionHeader(
                    text = stringResource(R.string.contentssearch_recent_places),
                    modifier = Modifier.padding(horizontal = margin),
                )
            }
            item(key = PLACES_KEY) { RecentPlaceRow(places = places, onOpen = onOpenPlace) }
        }
        if (searches.isNotEmpty()) {
            item(key = SEARCHES_HEADER_KEY) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = margin),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SectionHeader(
                        text = stringResource(R.string.contentssearch_recent_searches),
                        modifier = Modifier.alignByBaseline(),
                    )
                    TextButton(onClick = onClear, modifier = Modifier.alignByBaseline()) {
                        Text(stringResource(R.string.contentssearch_clear_all))
                    }
                }
            }
            itemsIndexed(searches, key = { _, query -> "$SEARCHES_KEY$query" }) { index, query ->
                RecentSearchItem(
                    query = query,
                    index = index,
                    count = searches.size,
                    onClick = { onSearch(query) },
                    onRemove = { onRemove(query) },
                    modifier = Modifier.animateItem().padding(horizontal = margin),
                )
            }
        }
    }
}

@Composable
private fun RecentSearchItem(
    query: String,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        modifier = modifier,
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = {
            Icon(painter = painterResource(R.drawable.contentssearch_ic_history), contentDescription = null)
        },
        trailingContent = {
            IconButton(onClick = onRemove) {
                Icon(
                    painter = painterResource(R.drawable.contentssearch_ic_close),
                    contentDescription = stringResource(R.string.contentssearch_remove_recent_search, query),
                )
            }
        },
    ) {
        Text(text = query, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private const val PLACES_HEADER_KEY = "places-header"
private const val PLACES_KEY = "places"
private const val SEARCHES_HEADER_KEY = "searches-header"
private const val SEARCHES_KEY = "search-"
