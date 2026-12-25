package com.tawakkul.feature.prayer

import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.navigation.CalculationChoiceRoute
import com.tawakkul.core.navigation.CalculationRoute
import com.tawakkul.core.navigation.CityRoute
import com.tawakkul.core.navigation.IqamaRoute
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.panelEntry

fun EntryProviderScope<NavKey>.calculationEntries(navigator: Navigator, onBack: () -> Unit) {
    val openCity = { navigator.navigate(CityRoute) }
    panelEntry<CalculationRoute> {
        val viewModel = hiltViewModel<CalculationViewModel>()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        CalculationScreen(
            state = state,
            actions = CalculationActions(
                onBack = onBack,
                onOpenCity = openCity,
                onOpenChoice = { navigator.navigate(CalculationChoiceRoute(it)) },
                onMoveAdhan = viewModel::onMoveAdhan,
                onMoveHijri = viewModel::onMoveHijri,
            ),
        )
    }
    panelEntry<CalculationChoiceRoute> { route ->
        val viewModel = hiltViewModel<CalculationViewModel>()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        CalculationChoiceScreen(
            choice = route.choice,
            state = state,
            actions = ChoiceActions(
                onBack = onBack,
                onChooseMethod = viewModel::onChooseMethod,
                onChooseAsr = viewModel::onChooseAsr,
                onChooseFarNorth = viewModel::onChooseFarNorth,
            ),
        )
    }
    panelEntry<IqamaRoute> {
        val viewModel = hiltViewModel<IqamaViewModel>()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        IqamaScreen(
            state = state,
            actions = IqamaActions(
                onBack = onBack,
                onOpenCity = openCity,
                onUseMosque = viewModel::onUseMosque,
                onMinutesChange = viewModel::onMinutesChange,
                onKhutbahChange = viewModel::onKhutbahChange,
            ),
        )
    }
}
