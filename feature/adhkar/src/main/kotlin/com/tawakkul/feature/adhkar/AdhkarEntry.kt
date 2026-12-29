package com.tawakkul.feature.adhkar

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.model.VerseRange
import com.tawakkul.core.navigation.AdhkarRoute
import com.tawakkul.core.navigation.AdhkarSetRoute
import com.tawakkul.core.navigation.DuaCollectionRoute
import com.tawakkul.core.navigation.DuaCollectionsRoute
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.core.navigation.panelEntry

fun EntryProviderScope<NavKey>.adhkarEntry(navigator: Navigator, onBack: () -> Unit) {
    panelEntry<AdhkarRoute> {
        val viewModel = hiltViewModel<AdhkarViewModel>()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        AdhkarScreen(
            state = state,
            onOpenSet = { navigator.navigate(AdhkarSetRoute(it)) },
            onOpenDuas = { navigator.navigate(DuaCollectionsRoute) },
            onBack = onBack,
        )
    }
    panelEntry<AdhkarSetRoute> { route ->
        val language = LocalConfiguration.current.locales[0].language
        val viewModel = hiltViewModel<AdhkarSetViewModel, AdhkarSetViewModel.Factory> { it.create(route.set, language) }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(language) { viewModel.onLanguageChange(language) }
        AdhkarSetScreen(
            state = state,
            actions = AdhkarSetActions(
                onBack = onBack,
                onCount = viewModel::onCount,
                onMoveTo = viewModel::onMoveTo,
                onMarkDone = viewModel::onMarkDone,
                passages = PassageActions(onPlay = viewModel::onPlay, onOpen = navigator::openInTheMushaf),
                onSettingsChange = viewModel::onSettingsChange,
            ),
        )
    }
    panelEntry<DuaCollectionsRoute> {
        DuaCollectionsScreen(onOpen = { navigator.navigate(DuaCollectionRoute(it)) }, onBack = onBack)
    }
    panelEntry<DuaCollectionRoute> { route ->
        val language = LocalConfiguration.current.locales[0].language
        val viewModel = hiltViewModel<DuaCollectionViewModel, DuaCollectionViewModel.Factory> {
            it.create(route.collection, language)
        }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(language) { viewModel.onLanguageChange(language) }
        DuaCollectionScreen(
            state = state,
            onBack = onBack,
            onSettingsChange = viewModel::onSettingsChange,
            passageActions = PassageActions(onPlay = viewModel::onPlay, onOpen = navigator::openInTheMushaf),
        )
    }
}

private fun Navigator.openInTheMushaf(range: VerseRange) = navigate(ReaderRoute(range.first, highlight = true))
