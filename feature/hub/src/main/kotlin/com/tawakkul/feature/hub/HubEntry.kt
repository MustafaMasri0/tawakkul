package com.tawakkul.feature.hub

import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.component.rememberLocationRequest
import com.tawakkul.core.designsystem.component.rememberNotificationRequest
import com.tawakkul.core.designsystem.component.rememberPhoneSettings
import com.tawakkul.core.designsystem.component.setting
import com.tawakkul.core.model.AlertProblem
import com.tawakkul.core.navigation.AdhkarRoute
import com.tawakkul.core.navigation.AlertHealthRoute
import com.tawakkul.core.navigation.CalendarRoute
import com.tawakkul.core.navigation.CityRoute
import com.tawakkul.core.navigation.HubRoute
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.PrayerRoute
import com.tawakkul.core.navigation.QiblaRoute
import com.tawakkul.core.navigation.SettingsRoute
import com.tawakkul.core.navigation.panelEntry

fun EntryProviderScope<NavKey>.hubEntry(navigator: Navigator, onBack: () -> Unit, onContinueReading: () -> Unit) {
    panelEntry<HubRoute> {
        val viewModel = hiltViewModel<HubViewModel>()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val askForLocation = rememberLocationRequest(viewModel::onLocationAnswer)
        val askForNotifications = rememberNotificationRequest()
        val openPhoneSettings = rememberPhoneSettings()
        LifecycleResumeEffect(viewModel) {
            viewModel.onShown()
            onPauseOrDispose {}
        }
        HubScreen(
            state = state,
            actions = HubActions(
                onBack = onBack,
                onUseLocation = askForLocation,
                onChooseCity = { navigator.navigate(CityRoute) },
                onAnswerAdhan = { yes ->
                    if (yes) askForNotifications()
                    viewModel.onAdhanAnswer(yes)
                },
                onFixProblem = { problem ->
                    val setting = problem.setting
                    when {
                        problem == AlertProblem.Missed -> navigator.navigate(AlertHealthRoute)
                        setting == null -> navigator.navigate(CityRoute)
                        else -> openPhoneSettings(setting)
                    }
                },
                onHideProblem = viewModel::onHideProblem,
                onOpenAlerts = { navigator.navigate(PrayerRoute(it)) },
                onOpenQibla = { navigator.navigate(QiblaRoute) },
                onOpenMonth = { navigator.navigate(CalendarRoute) },
                onOpenAdhkar = { navigator.navigate(AdhkarRoute) },
                onContinueReading = onContinueReading,
                onOpenSettings = { navigator.navigate(SettingsRoute) },
            ),
        )
    }
}
