package com.tawakkul.feature.adhkar

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.component.PhoneSetting
import com.tawakkul.core.designsystem.component.rememberNotificationRequest
import com.tawakkul.core.designsystem.component.rememberNotificationsAllowed
import com.tawakkul.core.designsystem.component.rememberPhoneSettings
import com.tawakkul.core.model.VerseRange
import com.tawakkul.core.navigation.AdhkarRoute
import com.tawakkul.core.navigation.AdhkarSetRoute
import com.tawakkul.core.navigation.AdhkarSettingsRoute
import com.tawakkul.core.navigation.ChapterRoute
import com.tawakkul.core.navigation.CityRoute
import com.tawakkul.core.navigation.DuaCollectionRoute
import com.tawakkul.core.navigation.DuaCollectionsRoute
import com.tawakkul.core.navigation.FavoriteDhikrRoute
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.OccasionsRoute
import com.tawakkul.core.navigation.OwnDhikrFormRoute
import com.tawakkul.core.navigation.OwnDhikrListRoute
import com.tawakkul.core.navigation.OwnDhikrRoute
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.core.navigation.panelEntry

fun EntryProviderScope<NavKey>.adhkarEntry(navigator: Navigator, onBack: () -> Unit) {
    panelEntry<AdhkarRoute> {
        val viewModel = hiltViewModel<AdhkarViewModel>()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        AdhkarScreen(state = state, onOpen = navigator::navigate, onBack = onBack)
    }
    panelEntry<AdhkarSetRoute> { route ->
        val language = LocalConfiguration.current.locales[0].language
        val viewModel = hiltViewModel<AdhkarSetViewModel, AdhkarSetViewModel.Factory> { it.create(route.set, language) }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(language) { viewModel.onLanguageChange(language) }
        val askForNotifications = rememberNotificationRequest()
        val notificationsAllowed = rememberNotificationsAllowed()
        LaunchedEffect(notificationsAllowed) { viewModel.onNotificationsAllowed(notificationsAllowed) }
        AdhkarSetScreen(
            state = state,
            actions = AdhkarSetActions(
                onBack = onBack,
                onCount = viewModel::onCount,
                onMoveTo = viewModel::onMoveTo,
                onMarkDone = viewModel::onMarkDone,
                onClose = {
                    viewModel.onClose()
                    onBack()
                },
                onContinue = { navigator.navigate(AdhkarSetRoute(it)) },
                onQuestionShown = viewModel::onQuestionShown,
                onReminderAnswer = { yes ->
                    if (yes) askForNotifications()
                    viewModel.onReminderAnswer(yes)
                },
                onSleepOfferShown = viewModel::onSleepOfferShown,
                onSleepAnswer = { yes ->
                    if (yes) askForNotifications()
                    viewModel.onSleepAnswer(yes)
                },
                onSleepOfferClosed = viewModel::onSleepOfferClosed,
                passages = PassageActions(onPlay = viewModel::onPlay, onOpen = navigator::openInTheMushaf),
                onSettingsChange = viewModel::onSettingsChange,
                onFavorite = viewModel::onFavorite,
            ),
        )
    }
    occasionEntries(navigator, onBack)
    duaEntries(navigator, onBack)
    ownDhikrEntries(navigator, onBack)
    adhkarSettingsEntry(navigator, onBack)
}

private fun EntryProviderScope<NavKey>.adhkarSettingsEntry(navigator: Navigator, onBack: () -> Unit) {
    panelEntry<AdhkarSettingsRoute> {
        val viewModel = hiltViewModel<AdhkarSettingsViewModel>()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val askForNotifications = rememberNotificationRequest()
        val openPhoneSettings = rememberPhoneSettings()
        val notificationsAllowed = rememberNotificationsAllowed()
        LaunchedEffect(notificationsAllowed) { viewModel.onNotificationsAllowed(notificationsAllowed) }
        AdhkarSettingsScreen(
            state = state,
            actions = AdhkarSettingsActions(
                onBack = onBack,
                onReminderChange = { reminder, isOn ->
                    if (isOn) askForNotifications()
                    viewModel.onReminderChange(reminder, isOn)
                },
                onSettingsChange = viewModel::onSettingsChange,
                onAllowNotifications = { openPhoneSettings(PhoneSetting.Notifications) },
                onChooseCity = { navigator.navigate(CityRoute) },
            ),
        )
    }
}

private fun EntryProviderScope<NavKey>.duaEntries(navigator: Navigator, onBack: () -> Unit) {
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

private fun EntryProviderScope<NavKey>.occasionEntries(navigator: Navigator, onBack: () -> Unit) {
    panelEntry<OccasionsRoute> { route ->
        val viewModel = hiltViewModel<OccasionsViewModel>()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        OccasionsScreen(
            state = state,
            onQueryChange = viewModel::onQueryChange,
            onOpen = navigator::navigate,
            onBack = onBack,
            opensSearch = route.searching,
        )
    }
    panelEntry<ChapterRoute> { route ->
        val language = LocalConfiguration.current.locales[0].language
        val viewModel = hiltViewModel<ChapterViewModel, ChapterViewModel.Factory> {
            it.create(route.chapter, route.dhikr, language)
        }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(language) { viewModel.onLanguageChange(language) }
        ChapterScreen(
            state = state,
            actions = AdhkarSetActions(
                onBack = onBack,
                onCount = viewModel::onCount,
                onMoveTo = viewModel::onMoveTo,
                passages = PassageActions(onPlay = viewModel::onPlay, onOpen = navigator::openInTheMushaf),
                onSettingsChange = viewModel::onSettingsChange,
                onFavorite = viewModel::onFavorite,
            ),
        )
    }
    panelEntry<FavoriteDhikrRoute> {
        val viewModel = hiltViewModel<FavoritesViewModel>()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        FavoritesScreen(state = state, onOpen = navigator::navigate, onBack = onBack)
    }
}

private fun EntryProviderScope<NavKey>.ownDhikrEntries(navigator: Navigator, onBack: () -> Unit) {
    panelEntry<OwnDhikrListRoute> {
        val viewModel = hiltViewModel<OwnDhikrListViewModel>()
        val dhikr by viewModel.dhikr.collectAsStateWithLifecycle()
        OwnDhikrListScreen(
            dhikr = dhikr,
            onOpen = { navigator.navigate(OwnDhikrRoute(it.id)) },
            onAdd = { navigator.navigate(OwnDhikrFormRoute()) },
            onBack = onBack,
        )
    }
    panelEntry<OwnDhikrRoute> { route ->
        val viewModel = hiltViewModel<OwnDhikrViewModel, OwnDhikrViewModel.Factory> { it.create(route.id) }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        OwnDhikrScreen(
            state = state,
            actions = OwnDhikrActions(
                onBack = onBack,
                onCount = viewModel::onCount,
                onSetTimes = viewModel::onSetTimes,
                onEdit = { navigator.navigate(OwnDhikrFormRoute(route.id)) },
                onDelete = {
                    viewModel.onDelete()
                    onBack()
                },
                onSettingsChange = viewModel::onSettingsChange,
            ),
        )
    }
    panelEntry<OwnDhikrFormRoute> { route ->
        val viewModel = hiltViewModel<OwnDhikrFormViewModel, OwnDhikrFormViewModel.Factory> { it.create(route.id) }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        OwnDhikrFormScreen(
            state = state,
            onSave = viewModel::onSave,
            onBack = onBack,
        )
    }
}

private fun Navigator.openInTheMushaf(range: VerseRange) = navigate(ReaderRoute(range.first, highlight = true))
