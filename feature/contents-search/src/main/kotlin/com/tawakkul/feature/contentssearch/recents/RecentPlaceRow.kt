package com.tawakkul.feature.contentssearch.recents

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.localizedDigits
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.quran.surahName
import com.tawakkul.feature.contentssearch.R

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
        items(places, key = { it.verse.toString() }) { place ->
            PlaceCard(
                place = place,
                now = now,
                onClick = { onOpen(place) },
                modifier = Modifier.fillParentMaxWidth(if (places.size == 1) 1f else PEEKING_CARD_WIDTH),
            )
        }
    }
}

@Composable
private fun PlaceCard(place: RecentPlaceCard, now: Long, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val continues = place.isReadingPosition
    val colors = MaterialTheme.colorScheme
    val container = if (continues) colors.primaryContainer else colors.surfaceContainer
    val content = contentColorFor(container)
    val icon = if (continues) R.drawable.contentssearch_ic_auto_stories else R.drawable.contentssearch_ic_history
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.largeIncreased,
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
    ) {
        ListItem(
            leadingContent = {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                )
            },
            trailingContent = {
                Icon(
                    painter = painterResource(DesignR.drawable.designsystem_ic_chevron_right),
                    contentDescription = null,
                )
            },
            supportingContent = {
                Text(
                    stringResource(
                        R.string.contentssearch_page_and_juz,
                        localizedNumber(place.page),
                        localizedNumber(place.juz),
                    ) +
                        stringResource(R.string.contentssearch_separator) + timeSince(place.left.toEpochMilli(), now),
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
                    if (continues) R.string.contentssearch_continue else R.string.contentssearch_verse,
                    surahName(place.surah),
                    localizedNumber(place.verse.ayah),
                ),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
@ReadOnlyComposable
private fun timeSince(left: Long, now: Long): String = if (now - left < DateUtils.MINUTE_IN_MILLIS) {
    stringResource(R.string.contentssearch_just_now)
} else {
    localizedDigits(
        DateUtils.getRelativeTimeSpanString(
            left,
            now,
            DateUtils.MINUTE_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE,
        ).toString(),
    )
}

private const val PEEKING_CARD_WIDTH = 0.85f
