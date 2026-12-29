package com.tawakkul.feature.prayer

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.component.rememberNotificationRequest
import com.tawakkul.core.designsystem.component.rememberNotificationsAllowed
import com.tawakkul.core.model.PrayerSound
import com.tawakkul.core.navigation.AdhanVoiceRoute
import com.tawakkul.core.navigation.CalculationRoute
import com.tawakkul.core.navigation.IqamaRoute
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.PrayerRoute
import com.tawakkul.core.navigation.panelEntry

fun EntryProviderScope<NavKey>.prayerEntry(navigator: Navigator, onBack: () -> Unit) {
    panelEntry<PrayerRoute> { route ->
        val viewModel = hiltViewModel<PrayerAlertsViewModel, PrayerAlertsViewModel.Factory> {
            it.create(route.prayer)
        }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val askForNotifications = rememberNotificationRequest()
        val notificationsAllowed = rememberNotificationsAllowed()
        LaunchedEffect(notificationsAllowed) { viewModel.onNotificationsAllowed(notificationsAllowed) }
        LifecycleStartEffect(viewModel) {
            onStopOrDispose { viewModel.onHidden() }
        }
        PrayerAlertsScreen(
            state = state,
            actions = PrayerAlertsActions(
                onBack = onBack,
                onSoundChange = {
                    if (it != PrayerSound.Off) askForNotifications()
                    viewModel.onSoundChange(it)
                },
                onOpenVoices = { navigator.navigate(AdhanVoiceRoute(route.prayer)) },
                onToggleSample = viewModel::onToggleSample,
                onPlayOnSilentChange = viewModel::onPlayOnSilentChange,
                onReminderChange = {
                    if (it) askForNotifications()
                    viewModel.onReminderChange(it)
                },
                onReminderMinutesChange = viewModel::onReminderMinutesChange,
                onIqamaReminderChange = {
                    if (it) askForNotifications()
                    viewModel.onIqamaReminderChange(it)
                },
                onAdhkarReminderChange = {
                    if (it) askForNotifications()
                    viewModel.onAdhkarReminderChange(it)
                },
                onOpenIqama = { navigator.navigate(IqamaRoute) },
                onOpenCalculation = { navigator.navigate(CalculationRoute) },
            ),
        )
    }
    panelEntry<AdhanVoiceRoute> { route ->
        val viewModel = hiltViewModel<AdhanVoiceViewModel, AdhanVoiceViewModel.Factory> { it.create(route.prayer) }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        LifecycleStartEffect(viewModel) {
            onStopOrDispose { viewModel.onHidden() }
        }
        AdhanVoiceScreen(
            state = state,
            onBack = onBack,
            onChoose = viewModel::onChoose,
            onToggleSample = viewModel::onToggleSample,
            onVolumeChange = viewModel::onVolumeChange,
        )
    }
}
