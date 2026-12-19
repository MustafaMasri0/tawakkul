package app.tawakkul.feature.calendar

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.tawakkul.core.designsystem.component.PlaceholderScreen
import app.tawakkul.core.navigation.CalendarRoute

fun EntryProviderScope<NavKey>.calendarEntry(onBack: () -> Unit) {
    entry<CalendarRoute> {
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
