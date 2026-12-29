package com.tawakkul.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.tawakkul.core.designsystem.layout.WindowLayout
import com.tawakkul.core.designsystem.layout.windowLayout
import com.tawakkul.core.navigation.HubRoute
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.core.navigation.SidePanel
import com.tawakkul.core.navigation.continueReading
import com.tawakkul.core.navigation.open
import com.tawakkul.core.navigation.returnToReader
import com.tawakkul.feature.adhkar.adhkarEntry
import com.tawakkul.feature.calendar.calendarEntry
import com.tawakkul.feature.contentssearch.contents.contentsEntry
import com.tawakkul.feature.contentssearch.search.searchEntry
import com.tawakkul.feature.hub.hubEntry
import com.tawakkul.feature.names.namesEntry
import com.tawakkul.feature.onboarding.onboardingEntry
import com.tawakkul.feature.player.playerEntry
import com.tawakkul.feature.prayer.calculationEntries
import com.tawakkul.feature.prayer.cityEntry
import com.tawakkul.feature.prayer.prayerEntry
import com.tawakkul.feature.prayer.qiblaEntry
import com.tawakkul.feature.prayer.reliabilityEntries
import com.tawakkul.feature.reader.readerEntry
import com.tawakkul.feature.reciters.recitersEntry
import com.tawakkul.feature.settings.settingsEntry
import kotlinx.coroutines.flow.Flow

@Composable
fun TawakkulNavDisplay(openings: Flow<Opening>, modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(ReaderRoute())
    val onBack: () -> Unit = { backStack.removeLastOrNull() }
    val panel = remember(backStack) { SidePanel(backStack) }
    val layout = windowLayout()
    val navigator = Navigator { route -> backStack.open(route, besidePanel = layout == WindowLayout.SidePanel) }
    val readerScenes = remember(layout, panel) { ReaderSceneStrategy(layout, panel) }
    LaunchedEffect(openings, backStack) {
        openings.collect {
            backStack.returnToReader()
            if (it == Opening.PrayerTimes) backStack.open(HubRoute)
        }
    }
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = onBack,
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        sceneStrategies = listOf(readerScenes, SinglePaneSceneStrategy()),
        entryProvider =
            entryProvider {
                readerEntry(navigator, panel)
                hubEntry(navigator, onBack, onContinueReading = { backStack.continueReading() })
                contentsEntry(navigator, onBack)
                searchEntry(navigator, onBack)
                playerEntry(navigator, onBack, onReadAlong = { backStack.returnToReader() })
                prayerEntry(navigator, onBack)
                qiblaEntry(onBack)
                cityEntry(onBack)
                calculationEntries(navigator, onBack)
                reliabilityEntries(navigator, onBack)
                adhkarEntry(navigator, onBack)
                namesEntry(onBack)
                calendarEntry(onBack)
                settingsEntry(navigator, onBack)
                recitersEntry(navigator, onBack)
                onboardingEntry(onBack)
            },
    )
}
