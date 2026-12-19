package app.tawakkul.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import app.tawakkul.core.navigation.Navigator
import app.tawakkul.core.navigation.ReaderRoute
import app.tawakkul.feature.adhkar.adhkarEntry
import app.tawakkul.feature.calendar.calendarEntry
import app.tawakkul.feature.contentssearch.contentsEntry
import app.tawakkul.feature.contentssearch.searchEntry
import app.tawakkul.feature.hub.hubEntry
import app.tawakkul.feature.names.namesEntry
import app.tawakkul.feature.onboarding.onboardingEntry
import app.tawakkul.feature.prayer.prayerEntry
import app.tawakkul.feature.prayer.qiblaEntry
import app.tawakkul.feature.reader.readerEntry
import app.tawakkul.feature.settings.settingsEntry

@Composable
fun TawakkulNavDisplay(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(ReaderRoute())
    val navigator = Navigator { route -> backStack.add(route) }
    val onBack: () -> Unit = { backStack.removeLastOrNull() }
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = onBack,
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        entryProvider =
            entryProvider {
                readerEntry(navigator)
                hubEntry(navigator, onBack)
                contentsEntry(onBack)
                searchEntry(onBack)
                prayerEntry(onBack)
                qiblaEntry(onBack)
                adhkarEntry(onBack)
                namesEntry(onBack)
                calendarEntry(onBack)
                settingsEntry(onBack)
                onboardingEntry(onBack)
            },
    )
}
