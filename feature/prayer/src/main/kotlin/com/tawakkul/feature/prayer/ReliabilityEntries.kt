package com.tawakkul.feature.prayer

import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.component.PhoneSetting
import com.tawakkul.core.designsystem.component.rememberPhoneSettings
import com.tawakkul.core.designsystem.component.setting
import com.tawakkul.core.model.AlertProblem
import com.tawakkul.core.navigation.AlertHealthRoute
import com.tawakkul.core.navigation.CityRoute
import com.tawakkul.core.navigation.HubRoute
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.SilentModeRoute
import com.tawakkul.core.navigation.panelEntry

fun EntryProviderScope<NavKey>.reliabilityEntries(navigator: Navigator, onBack: () -> Unit) {
    panelEntry<SilentModeRoute> {
        val viewModel = hiltViewModel<SilentModeViewModel>()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val openPhoneSettings = rememberPhoneSettings()
        val allow = { openPhoneSettings(PhoneSetting.DoNotDisturbAccess) }
        SilentModeScreen(
            state = state,
            actions = SilentModeActions(
                onBack = onBack,
                onOpenCity = { navigator.navigate(CityRoute) },
                onTurn = {
                    viewModel.onTurn(it)
                    if (it && viewModel.needsPermission()) allow()
                },
                onAllow = allow,
                onAllowExact = { openPhoneSettings(PhoneSetting.ExactAlarms) },
                onMinutesChange = viewModel::onMinutesChange,
            ),
        )
    }
    panelEntry<AlertHealthRoute> {
        val viewModel = hiltViewModel<AlertHealthViewModel>()
        val report by viewModel.uiState.collectAsStateWithLifecycle()
        val openPhoneSettings = rememberPhoneSettings()
        LifecycleResumeEffect(viewModel) {
            viewModel.onShown()
            onPauseOrDispose {}
        }
        AlertHealthScreen(
            report = report,
            actions = AlertHealthActions(
                onBack = onBack,
                onFix = { problem ->
                    val setting = problem.setting
                    when {
                        problem == AlertProblem.NoneOn -> navigator.navigate(HubRoute)
                        setting == null -> navigator.navigate(CityRoute)
                        else -> openPhoneSettings(setting)
                    }
                },
                onOpenApp = { openPhoneSettings(PhoneSetting.App) },
            ),
        )
    }
}
