package app.tawakkul.feature.hub

import androidx.annotation.StringRes
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.tawakkul.core.designsystem.component.PlaceholderScreen
import app.tawakkul.core.navigation.AdhkarRoute
import app.tawakkul.core.navigation.CalendarRoute
import app.tawakkul.core.navigation.HubRoute
import app.tawakkul.core.navigation.NamesRoute
import app.tawakkul.core.navigation.Navigator
import app.tawakkul.core.navigation.PrayerRoute
import app.tawakkul.core.navigation.QiblaRoute
import app.tawakkul.core.navigation.SettingsRoute

fun EntryProviderScope<NavKey>.hubEntry(navigator: Navigator, onBack: () -> Unit) {
    entry<HubRoute> {
        HubScreen(onOpen = navigator::navigate, onBack = onBack)
    }
}

internal enum class HubDestination(@param:StringRes val label: Int, val route: NavKey) {
    Prayer(R.string.hub_prayer, PrayerRoute),
    Adhkar(R.string.hub_adhkar, AdhkarRoute),
    Qibla(R.string.hub_qibla, QiblaRoute),
    Names(R.string.hub_names, NamesRoute),
    Calendar(R.string.hub_calendar, CalendarRoute),
    Settings(R.string.hub_settings, SettingsRoute),
}

@Composable
internal fun HubScreen(onOpen: (NavKey) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = stringResource(R.string.hub_title),
        onBack = onBack,
        modifier = modifier,
    ) {
        LazyColumn {
            items(HubDestination.entries) { destination ->
                ListItem(onClick = { onOpen(destination.route) }) {
                    Text(stringResource(destination.label))
                }
            }
        }
    }
}
