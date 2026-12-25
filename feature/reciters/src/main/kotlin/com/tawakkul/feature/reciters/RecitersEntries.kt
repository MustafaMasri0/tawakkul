package com.tawakkul.feature.reciters

import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.designsystem.component.rememberNotificationRequest
import com.tawakkul.core.navigation.DownloadsRoute
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.RecitersRoute
import com.tawakkul.core.navigation.SurahDownloadsRoute
import com.tawakkul.core.navigation.panelEntry

fun EntryProviderScope<NavKey>.recitersEntry(navigator: Navigator, onBack: () -> Unit) {
    panelEntry<RecitersRoute> {
        val viewModel = hiltViewModel<RecitersViewModel>()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        LifecycleStartEffect(viewModel) {
            onStopOrDispose { viewModel.onHidden() }
        }
        RecitersScreen(state, onBack, onChoose = viewModel::onChoose, onToggleSample = viewModel::onToggleSample)
    }
    panelEntry<DownloadsRoute> {
        val viewModel = hiltViewModel<DownloadsViewModel>()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        DownloadsScreen(
            state = state,
            onBack = onBack,
            onChangeReciter = { navigator.navigate(RecitersRoute) },
            onOpen = { navigator.navigate(SurahDownloadsRoute(it.name)) },
            onWordHighlightChange = viewModel::onWordHighlightChange,
            onMobileDataChange = viewModel::onMobileDataChange,
        )
    }
    panelEntry<SurahDownloadsRoute> { route ->
        val viewModel = hiltViewModel<SurahDownloadsViewModel, SurahDownloadsViewModel.Factory> {
            it.create(Recitation.valueOf(route.recitation))
        }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val askForNotifications = rememberNotificationRequest()
        SurahDownloadsScreen(
            state = state,
            actions = SurahDownloadsActions(
                onBack = onBack,
                onDownload = {
                    askForNotifications()
                    viewModel.onDownload(it)
                },
                onDownloadAll = {
                    askForNotifications()
                    viewModel.onDownloadAll()
                },
                onDownloadNow = viewModel::onDownloadNow,
                onRetry = viewModel::onRetry,
                onRemove = viewModel::onRemove,
                onCancelAll = viewModel::onCancelAll,
                onDeleteAll = viewModel::onDeleteAll,
            ),
        )
    }
}
