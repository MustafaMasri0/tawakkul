package com.tawakkul.feature.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.component.PlaceholderScreen
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.navigation.ContentsRoute
import com.tawakkul.core.navigation.HubRoute
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.ReaderRoute

fun EntryProviderScope<NavKey>.readerEntry(navigator: Navigator) {
    entry<ReaderRoute> { route ->
        val readingPosition = VerseKey(1, 1)
        ReaderScreen(
            onOpenHub = { navigator.navigate(HubRoute) },
            onOpenContents = { navigator.navigate(ContentsRoute(route.verse ?: readingPosition, readingPosition)) },
        )
    }
}

@Composable
internal fun ReaderScreen(onOpenHub: () -> Unit, onOpenContents: () -> Unit, modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = stringResource(R.string.reader_title),
        modifier = modifier,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.reader_action_spacing))) {
            FilledTonalButton(onClick = onOpenContents) {
                Text(stringResource(R.string.reader_open_contents))
            }
            Button(onClick = onOpenHub) {
                Text(stringResource(R.string.reader_open_hub))
            }
        }
    }
}
