package com.tawakkul.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.feature.adhkar.adhkarEntry
import com.tawakkul.feature.calendar.calendarEntry
import com.tawakkul.feature.contentssearch.contents.contentsEntry
import com.tawakkul.feature.contentssearch.searchEntry
import com.tawakkul.feature.hub.hubEntry
import com.tawakkul.feature.names.namesEntry
import com.tawakkul.feature.onboarding.onboardingEntry
import com.tawakkul.feature.prayer.prayerEntry
import com.tawakkul.feature.prayer.qiblaEntry
import com.tawakkul.feature.reader.readerEntry
import com.tawakkul.feature.settings.settingsEntry

@Composable
fun TawakkulNavDisplay(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(ReaderRoute())
    val navigator = Navigator { route ->
        if (route is ReaderRoute) backStack.clear()
        backStack.add(route)
    }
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
                contentsEntry(navigator, onBack)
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
