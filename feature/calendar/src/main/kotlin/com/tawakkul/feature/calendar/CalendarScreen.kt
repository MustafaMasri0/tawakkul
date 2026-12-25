package com.tawakkul.feature.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.ConnectedGroup
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.navigation.CalendarRoute
import com.tawakkul.core.navigation.panelEntry
import java.time.LocalDate

fun EntryProviderScope<NavKey>.calendarEntry(onBack: () -> Unit) {
    panelEntry<CalendarRoute> {
        val viewModel = hiltViewModel<CalendarViewModel>()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        CalendarScreen(
            state = state,
            actions = CalendarActions(
                onBack = onBack,
                onPreviousMonth = viewModel::onPreviousMonth,
                onNextMonth = viewModel::onNextMonth,
                onChooseSystem = viewModel::onChooseSystem,
                onChooseDay = viewModel::onChooseDay,
            ),
        )
    }
}

@Immutable
internal data class CalendarActions(
    val onBack: () -> Unit = {},
    val onPreviousMonth: () -> Unit = {},
    val onNextMonth: () -> Unit = {},
    val onChooseSystem: (CalendarSystem) -> Unit = {},
    val onChooseDay: (LocalDate) -> Unit = {},
)

@Composable
internal fun CalendarScreen(state: CalendarUiState, actions: CalendarActions, modifier: Modifier = Modifier) {
    val ready = state as? CalendarUiState.Ready
    Scaffold(
        modifier = modifier,
        topBar = {
            ScreenTopBar(
                title = ready?.let { monthTitle(it.month, it.system) } ?: stringResource(R.string.calendar_title),
                subtitle = ready?.let { monthTitle(it.month, it.system.other) },
                onBack = actions.onBack,
                actions = { if (ready != null) MonthButtons(actions) },
            )
        },
    ) { padding ->
        if (ready != null) {
            val margin = dimensionResource(R.dimen.calendar_margin)
            Column(
                verticalArrangement = Arrangement.spacedBy(margin),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(padding)
                    .padding(
                        start = margin,
                        top = dimensionResource(R.dimen.calendar_top),
                        end = margin,
                        bottom = dimensionResource(R.dimen.calendar_bottom),
                    ),
            ) {
                SystemGroup(ready.system, actions.onChooseSystem)
                MonthGrid(ready, actions.onChooseDay)
                DayTimes(ready.selected, ready.month.hijriDays)
            }
        }
    }
}

@Composable
private fun MonthButtons(actions: CalendarActions) {
    val chevron = painterResource(DesignR.drawable.designsystem_ic_chevron_right)
    Row {
        IconButton(onClick = actions.onPreviousMonth) {
            Icon(chevron, stringResource(R.string.calendar_previous_month), Modifier.rotate(HALF_TURN))
        }
        IconButton(onClick = actions.onNextMonth) {
            Icon(chevron, stringResource(R.string.calendar_next_month))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SystemGroup(selected: CalendarSystem, onChoose: (CalendarSystem) -> Unit) {
    ConnectedGroup(
        options = CalendarSystem.entries,
        selected = selected,
        onSelect = onChoose,
        colors = ToggleButtonDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) { Text(stringResource(it.label), textAlign = TextAlign.Center) }
}

private val CalendarSystem.label: Int
    get() = when (this) {
        CalendarSystem.Gregorian -> R.string.calendar_gregorian
        CalendarSystem.Hijri -> R.string.calendar_hijri
    }

private const val HALF_TURN = 180f
