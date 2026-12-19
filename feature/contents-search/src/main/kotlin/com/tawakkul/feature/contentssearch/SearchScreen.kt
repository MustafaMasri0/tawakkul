package com.tawakkul.feature.contentssearch

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.component.PlaceholderScreen
import com.tawakkul.core.navigation.SearchRoute

fun EntryProviderScope<NavKey>.searchEntry(onBack: () -> Unit) {
    entry<SearchRoute> {
        SearchScreen(onBack = onBack)
    }
}

@Composable
internal fun SearchScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = stringResource(R.string.contentssearch_search_title),
        onBack = onBack,
        modifier = modifier,
    )
}
