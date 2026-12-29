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
import com.tawakkul.core.navigation.AdhkarRoute
import com.tawakkul.core.navigation.AdhkarSetRoute
import com.tawakkul.core.navigation.AdhkarSettingsRoute
import com.tawakkul.core.navigation.CityRoute
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.panelEntry

fun EntryProviderScope<NavKey>.adhkarEntry(navigator: Navigator, onBack: () -> Unit) {
    panelEntry<AdhkarRoute> {
        val viewModel = hiltViewModel<AdhkarViewModel>()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        AdhkarScreen(state = state, onOpenSet = { navigator.navigate(AdhkarSetRoute(it)) }, onBack = onBack)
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
                onSettingsChange = viewModel::onSettingsChange,
            ),
        )
    }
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
