package com.tawakkul.feature.calendar

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.designsystem.component.hijriDate
import com.tawakkul.core.designsystem.component.localizedDigits
import java.time.LocalDate
import java.time.format.DateTimeFormatter

internal val CalendarSystem.other: CalendarSystem
    get() = when (this) {
        CalendarSystem.Gregorian -> CalendarSystem.Hijri
        CalendarSystem.Hijri -> CalendarSystem.Gregorian
    }

@Composable
internal fun monthTitle(month: CalendarMonth, system: CalendarSystem): String {
    val text: @Composable (LocalDate, String) -> String = { date, pattern ->
        when (system) {
            CalendarSystem.Gregorian -> gregorianDate(date, pattern)
            CalendarSystem.Hijri -> hijriDate(date.plusDays(month.hijriDays.toLong()), pattern)
        }
    }
    val first = text(month.first, MONTH_AND_YEAR)
    val last = text(month.last, MONTH_AND_YEAR)
    val isOneYear = text(month.first, YEAR) == text(month.last, YEAR)
    return when {
        first == last -> first
        isOneYear -> stringResource(R.string.calendar_range, text(month.first, MONTH), last)
        else -> stringResource(R.string.calendar_range, first, last)
    }
}

@Composable
internal fun gregorianDate(date: LocalDate, pattern: String): String {
    val locale = LocalConfiguration.current.locales[0]
    return localizedDigits(DateTimeFormatter.ofPattern(pattern, locale).format(date))
}

@Composable
internal fun dayTitle(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    return gregorianDate(date, DateFormat.getBestDateTimePattern(locale, DAY_SKELETON))
}

private const val MONTH = "LLLL"
private const val YEAR = "y"
private const val MONTH_AND_YEAR = "LLLL y"
private const val DAY_SKELETON = "EEEEdMMMM"
