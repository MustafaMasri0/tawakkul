package com.tawakkul.feature.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.tawakkul.core.designsystem.component.hijriDate
import com.tawakkul.core.designsystem.component.localizedNumber
import java.time.DayOfWeek
import java.time.LocalDate

@Composable
internal fun MonthGrid(state: CalendarUiState.Ready, onChooseDay: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    val days = state.month.days
    val cells = List(days.first().date.placeInWeek) { null } + days
    Surface(
        shape = MaterialTheme.shapes.largeIncreased,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.calendar_week_gap)),
            modifier = Modifier.padding(dimensionResource(R.dimen.calendar_card_padding)).selectableGroup(),
        ) {
            WeekdayNames()
            cells.chunked(DaysInWeek).forEach { week ->
                Row {
                    week.forEach { day -> if (day == null) NoDay() else DayCell(day, state, onChooseDay) }
                    repeat(DaysInWeek - week.size) { NoDay() }
                }
            }
        }
    }
}

@Composable
private fun WeekdayNames() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.heightIn(min = dimensionResource(R.dimen.calendar_names_height)).clearAndSetSemantics {},
    ) {
        stringArrayResource(R.array.calendar_weekdays).forEach {
            FittedText(
                text = it,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(horizontal = dimensionResource(R.dimen.calendar_name_padding)),
            )
        }
    }
}

@Composable
private fun RowScope.NoDay() = Box(Modifier.weight(1f))

@Composable
private fun RowScope.DayCell(day: CalendarDay, state: CalendarUiState.Ready, onChoose: (LocalDate) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val isSelected = day.date == state.selected.date
    val isToday = day.date == state.today
    val spoken = spokenDay(day, state.month.hijriDays, isToday)
    Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f)) {
        Surface(
            selected = isSelected,
            onClick = { onChoose(day.date) },
            shape = MaterialTheme.shapes.large,
            color = if (isSelected) colors.primary else Color.Transparent,
            contentColor = if (isSelected) colors.onPrimary else colors.onSurface,
            border = if (isToday && !isSelected) {
                BorderStroke(dimensionResource(R.dimen.calendar_today_ring), colors.primary)
            } else {
                null
            },
            modifier = Modifier
                .widthIn(max = dimensionResource(R.dimen.calendar_day_width))
                .fillMaxWidth()
                .semantics { contentDescription = spoken },
        ) {
            DayNumbers(day, state, isStrong = isSelected || isToday, isSelected = isSelected)
        }
    }
}

@Composable
private fun DayNumbers(day: CalendarDay, state: CalendarUiState.Ready, isStrong: Boolean, isSelected: Boolean) {
    val gregorianDay = day.date.dayOfMonth
    val isHijri = state.system == CalendarSystem.Hijri
    val number = MaterialTheme.typography.bodyLarge
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .heightIn(min = dimensionResource(R.dimen.calendar_day_height))
            .padding(dimensionResource(R.dimen.calendar_day_padding))
            .clearAndSetSemantics {},
    ) {
        FittedText(
            text = localizedNumber(if (isHijri) day.hijriDay else gregorianDay),
            style = if (isStrong) number.copy(fontWeight = FontWeight.Medium) else number,
            color = LocalContentColor.current,
        )
        FittedText(
            text = when {
                isHijri && gregorianDay == 1 -> gregorianDate(day.date, SHORT_MONTH)
                isHijri -> localizedNumber(gregorianDay)
                day.hijriDay == 1 -> hijriDate(day.date.plusDays(state.month.hijriDays.toLong()), SHORT_MONTH)
                else -> localizedNumber(day.hijriDay)
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) LocalContentColor.current else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun FittedText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center,
) {
    Text(
        text = text,
        autoSize = TextAutoSize.StepBased(
            minFontSize = MaterialTheme.typography.labelSmall.fontSize * SMALLEST,
            maxFontSize = style.fontSize,
        ),
        maxLines = 1,
        style = style.copy(fontFeatureSettings = TABULAR_NUMBERS),
        color = color,
        textAlign = textAlign,
        modifier = modifier,
    )
}

@Composable
private fun spokenDay(day: CalendarDay, hijriDays: Int, isToday: Boolean): String {
    val date = stringResource(
        R.string.calendar_spoken,
        dayTitle(day.date),
        hijriDate(day.date.plusDays(hijriDays.toLong())),
    )
    return if (isToday) stringResource(R.string.calendar_spoken_today, date) else date
}

private val DaysInWeek = DayOfWeek.entries.size
private const val SHORT_MONTH = "LLL"
private const val SMALLEST = 0.6f
private const val TABULAR_NUMBERS = "tnum"
