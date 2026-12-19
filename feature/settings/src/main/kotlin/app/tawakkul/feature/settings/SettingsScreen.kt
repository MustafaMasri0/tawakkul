package app.tawakkul.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.tawakkul.core.designsystem.component.PlaceholderScreen
import app.tawakkul.core.navigation.SettingsRoute

fun EntryProviderScope<NavKey>.settingsEntry(onBack: () -> Unit) {
    entry<SettingsRoute> {
        SettingsScreen(onBack = onBack)
    }
}

@Composable
internal fun SettingsScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = stringResource(R.string.settings_settings_title),
        onBack = onBack,
        modifier = modifier,
    )
}
