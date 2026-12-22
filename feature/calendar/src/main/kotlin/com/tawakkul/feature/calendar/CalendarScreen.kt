package com.tawakkul.feature.calendar

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.component.PlaceholderScreen
import com.tawakkul.core.navigation.CalendarRoute
import com.tawakkul.core.navigation.panelEntry

fun EntryProviderScope<NavKey>.calendarEntry(onBack: () -> Unit) {
    panelEntry<CalendarRoute> {
        CalendarScreen(onBack = onBack)
    }
}

@Composable
internal fun CalendarScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = stringResource(R.string.calendar_calendar_title),
        onBack = onBack,
        modifier = modifier,
    )
}
