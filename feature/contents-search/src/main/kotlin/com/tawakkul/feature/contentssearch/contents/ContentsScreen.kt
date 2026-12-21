package com.tawakkul.feature.contentssearch.contents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.navigation.ContentsRoute
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.SearchRoute
import com.tawakkul.feature.contentssearch.R

fun EntryProviderScope<NavKey>.contentsEntry(navigator: Navigator, onBack: () -> Unit) {
    entry<ContentsRoute> { route ->
        val viewModel = hiltViewModel<ContentsViewModel, ContentsViewModel.Factory>(
            creationCallback = { factory -> factory.create(route) },
        )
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

@OptIn(ExperimentalMaterial3Api::class)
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
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.contentssearch_contents_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(DesignR.drawable.designsystem_ic_arrow_back),
                            contentDescription = stringResource(DesignR.string.designsystem_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        val reading = uiState.reading
        if (!uiState.loaded || reading == null) return@Scaffold
        val margin = dimensionResource(R.dimen.contentssearch_screen_margin)
        val sectionSpacing = dimensionResource(R.dimen.contentssearch_section_spacing)
        Column(Modifier.fillMaxSize().padding(padding)) {
            ContentsSearchBar(onClick = { onJump(SearchRoute) }, modifier = Modifier.padding(horizontal = margin))
            uiState.continueReading?.let { place ->
                ContinueCard(
                    place = place,
                    surahName = surahName(uiState.surahs[place.verse.surah - 1]),
                    onClick = { onJump(continueReading()) },
                    modifier = Modifier.padding(horizontal = margin).padding(top = sectionSpacing),
                )
            }
            TabChips(
                selected = uiState.tab,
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
            onBackToReading = onBack,
            modifier = modifier,
        )
    }
}

@Composable
private fun TabChips(selected: ContentsTab, onSelect: (ContentsTab) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.contentssearch_chip_spacing)),
    ) {
        ContentsTab.entries.forEach { tab ->
            val isSelected = tab == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(tab) },
                label = { Text(stringResource(tab.label)) },
                leadingIcon = if (isSelected) {
                    {
                        Icon(
                            painter = painterResource(R.drawable.contentssearch_ic_check),
                            contentDescription = null,
                        )
                    }
                } else {
                    null
                },
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                ),
                border = null,
            )
        }
    }
}

private val ContentsTab.label: Int
    get() = when (this) {
        ContentsTab.Surahs -> R.string.contentssearch_tab_surahs
        ContentsTab.Juz -> R.string.contentssearch_tab_juz
        ContentsTab.Page -> R.string.contentssearch_tab_page
        ContentsTab.Saved -> R.string.contentssearch_tab_saved
    }

@Composable
private fun ContinueCard(place: ContinuePlace, surahName: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.largeIncreased,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        ListItem(
            leadingContent = {
                Icon(painter = painterResource(R.drawable.contentssearch_ic_auto_stories), contentDescription = null)
            },
            trailingContent = {
                Icon(painter = painterResource(R.drawable.contentssearch_ic_chevron_right), contentDescription = null)
            },
            supportingContent = {
                Text(stringResource(R.string.contentssearch_page_and_juz, place.page, place.juz))
            },
            colors = ListItemDefaults.colors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                leadingContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                trailingContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                supportingContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
        ) {
            Text(
                text = stringResource(R.string.contentssearch_continue, surahName, place.verse.ayah),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
