package com.tawakkul.feature.adhkar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.navigation.ChapterRoute

@Composable
internal fun FavoritesScreen(
    state: FavoritesUiState,
    onOpen: (ChapterRoute) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { ScreenTopBar(title = stringResource(R.string.adhkar_favorites), onBack = onBack) },
    ) { padding ->
        if (state !is FavoritesUiState.Ready) return@Scaffold
        LazyColumn(
            contentPadding = PaddingValues(dimensionResource(R.dimen.adhkar_margin)),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            if (state.favorites.isEmpty()) {
                item {
                    EmptyMessage(
                        icon = R.drawable.adhkar_ic_favorite,
                        title = stringResource(R.string.adhkar_no_favorites),
                        body = stringResource(R.string.adhkar_no_favorites_hint),
                    )
                }
            }
            itemsIndexed(state.favorites, key = { _, favorite -> favorite.dhikr.id }) { index, favorite ->
                DhikrRow(
                    text = plain(opening(favorite.dhikr, state.surahs)),
                    detail = favorite.chapter.inUiLanguage(),
                    index = index,
                    count = state.favorites.size,
                    onClick = { onOpen(ChapterRoute(favorite.dhikr.chapter, favorite.dhikr.id)) },
                )
            }
        }
    }
}
