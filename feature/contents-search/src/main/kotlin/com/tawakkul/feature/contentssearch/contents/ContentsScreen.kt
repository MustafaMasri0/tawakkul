package com.tawakkul.feature.contentssearch.contents

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.component.ChoiceChips
import com.tawakkul.core.designsystem.component.LocalPanelBar
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.navigation.ContentsRoute
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.SearchRoute
import com.tawakkul.core.navigation.panelEntry
import com.tawakkul.feature.contentssearch.R
import com.tawakkul.feature.contentssearch.recents.RecentPlaceRow
import com.tawakkul.feature.contentssearch.recents.jump

fun EntryProviderScope<NavKey>.contentsEntry(navigator: Navigator, onBack: () -> Unit) {
    panelEntry<ContentsRoute>(contentKey = { "contents" }) { route ->
        val viewModel = hiltViewModel<ContentsViewModel, ContentsViewModel.Factory>(
            creationCallback = { factory -> factory.create(route) },
        )
        LaunchedEffect(viewModel, route) { viewModel.onRouteChange(route) }
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        ContentsScreen(
            uiState = uiState,
            onBack = onBack,
            onSelectTab = viewModel::selectTab,
            onToggleJuz = viewModel::toggleJuz,
            onPickPage = viewModel::pickPage,
            onJump = navigator::navigate,
        )
    }
}

@Composable
internal fun ContentsScreen(
    uiState: ContentsUiState,
    onBack: () -> Unit,
    onSelectTab: (ContentsTab) -> Unit,
    onToggleJuz: (Int) -> Unit,
    onPickPage: (Int) -> Unit,
    onJump: (NavKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { ScreenTopBar(title = stringResource(R.string.contentssearch_contents_title), onBack = onBack) },
    ) { padding ->
        val reading = uiState.reading
        if (!uiState.loaded || reading == null) return@Scaffold
        val margin = dimensionResource(R.dimen.contentssearch_screen_margin)
        val sectionSpacing = dimensionResource(R.dimen.contentssearch_section_spacing)
        Column(Modifier.fillMaxSize().padding(padding)) {
            ContentsSearchBar(onClick = { onJump(SearchRoute()) }, modifier = Modifier.padding(horizontal = margin))
            AnimatedVisibility(visible = uiState.recentPlaces.isNotEmpty()) {
                RecentPlaceRow(
                    places = uiState.recentPlaces,
                    onOpen = { onJump(it.jump()) },
                    modifier = Modifier.padding(top = sectionSpacing),
                )
            }
            ChoiceChips(
                choices = ContentsTab.entries,
                selected = uiState.tab,
                label = ContentsTab::label,
                onSelect = onSelectTab,
                modifier = Modifier.padding(
                    horizontal = margin,
                    vertical = dimensionResource(R.dimen.contentssearch_section_spacing),
                ),
            )
            TabContent(
                uiState = uiState,
                reading = reading,
                onToggleJuz = onToggleJuz,
                onPickPage = onPickPage,
                onJump = onJump,
                onBack = onBack,
                modifier = Modifier.fillMaxSize().padding(horizontal = margin),
            )
        }
    }
}

@Composable
private fun TabContent(
    uiState: ContentsUiState,
    reading: ReadingPlace,
    onToggleJuz: (Int) -> Unit,
    onPickPage: (Int) -> Unit,
    onJump: (NavKey) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState.tab) {
        ContentsTab.Surahs -> SurahList(
            surahs = uiState.surahs,
            reading = reading,
            onOpen = { onJump(it.jump()) },
            modifier = modifier,
        )

        ContentsTab.Juz -> JuzList(
            juzs = uiState.juzs,
            surahs = uiState.surahs,
            currentJuz = reading.juz,
            expanded = uiState.expandedJuz,
            onToggle = onToggleJuz,
            onOpenJuz = { onJump(it.jump()) },
            onOpenQuarter = { onJump(it.jump()) },
            modifier = modifier,
        )

        ContentsTab.Page -> PagePicker(
            page = uiState.pickedPage,
            pageCount = uiState.pageCount,
            summary = uiState.pickedPageSummary?.takeIf { it.page == uiState.pickedPage },
            surahs = uiState.surahs,
            onPick = onPickPage,
            onGo = { onJump(it.jump()) },
            modifier = modifier,
        )

        ContentsTab.Saved -> SavedList(
            saved = uiState.saved,
            surahs = uiState.surahs,
            onOpen = { onJump(it.jump()) },
            onBackToReading = LocalPanelBar.current?.onClose ?: onBack,
            modifier = modifier,
        )
    }
}

private val ContentsTab.label: Int
    get() = when (this) {
        ContentsTab.Surahs -> R.string.contentssearch_tab_surahs
        ContentsTab.Juz -> R.string.contentssearch_tab_juz
        ContentsTab.Page -> R.string.contentssearch_tab_page
        ContentsTab.Saved -> R.string.contentssearch_tab_saved
    }
