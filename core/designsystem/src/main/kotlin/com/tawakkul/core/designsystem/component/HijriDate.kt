package com.tawakkul.core.designsystem.component

import android.icu.text.SimpleDateFormat
import android.icu.util.TimeZone
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Date
import java.util.Locale

@Composable
fun hijriDate(date: LocalDate, pattern: String = LONG_DATE): String =
    formatHijriDate(date, LocalConfiguration.current.locales[0], pattern)

fun formatHijriDate(date: LocalDate, locale: Locale, pattern: String): String {
    val ummAlQura = Locale.Builder().setLocale(locale).setUnicodeLocaleKeyword("ca", "islamic-umalqura").build()
    val format = SimpleDateFormat(pattern, ummAlQura)
    format.timeZone = TimeZone.GMT_ZONE
    return formatDigits(format.format(Date.from(date.atStartOfDay(ZoneOffset.UTC).toInstant())), locale)
}

private const val LONG_DATE = "d MMMM y"
