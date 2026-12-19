package app.tawakkul.feature.prayer

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.tawakkul.core.designsystem.component.PlaceholderScreen
import app.tawakkul.core.navigation.QiblaRoute

fun EntryProviderScope<NavKey>.qiblaEntry(onBack: () -> Unit) {
    entry<QiblaRoute> {
        QiblaScreen(onBack = onBack)
    }
}

@Composable
internal fun QiblaScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = stringResource(R.string.prayer_qibla_title),
        onBack = onBack,
        modifier = modifier,
    )
}
