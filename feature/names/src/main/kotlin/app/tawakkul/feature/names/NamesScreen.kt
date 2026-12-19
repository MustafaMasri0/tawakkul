package app.tawakkul.feature.names

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.tawakkul.core.designsystem.component.PlaceholderScreen
import app.tawakkul.core.navigation.NamesRoute

fun EntryProviderScope<NavKey>.namesEntry(onBack: () -> Unit) {
    entry<NamesRoute> {
        NamesScreen(onBack = onBack)
    }
}

@Composable
internal fun NamesScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = stringResource(R.string.names_names_title),
        onBack = onBack,
        modifier = modifier,
    )
}
