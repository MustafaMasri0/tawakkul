package com.tawakkul.core.designsystem.component

import android.content.Context
import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.designsystem.R
import com.tawakkul.core.model.Prayer
import java.time.Duration
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@StringRes
fun prayerNameResource(prayer: Prayer, isJumuah: Boolean = false): Int = when (prayer) {
    Prayer.Fajr -> R.string.designsystem_prayer_fajr
    Prayer.Dhuhr -> if (isJumuah) R.string.designsystem_prayer_jumuah else R.string.designsystem_prayer_dhuhr
    Prayer.Asr -> R.string.designsystem_prayer_asr
    Prayer.Maghrib -> R.string.designsystem_prayer_maghrib
    Prayer.Isha -> R.string.designsystem_prayer_isha
}

@Composable
fun prayerName(prayer: Prayer, isJumuah: Boolean = false): String = stringResource(prayerNameResource(prayer, isJumuah))

@Composable
fun clockTime(time: LocalTime): String = formatClock(time, LocalContext.current, LocalConfiguration.current.locales[0])

fun formatClock(
    time: LocalTime,
    context: Context,
    locale: Locale = context.resources.configuration.locales[0],
): String {
    val skeleton = if (DateFormat.is24HourFormat(context)) "Hm" else "hm"
    val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
    return formatDigits(DateTimeFormatter.ofPattern(pattern, locale).format(time), locale)
}

@Composable
fun countdownTo(event: String, left: Duration): String = formatCountdown(event, left, LocalContext.current)

fun formatCountdown(event: String, left: Duration, context: Context): String =
    context.getString(R.string.designsystem_time_left, event, formatTimeLeft(left, context))

fun formatTimeLeft(left: Duration, context: Context): String {
    val locale = context.resources.configuration.locales[0]
    val hours = formatNumber(left.toHours().toInt(), locale)
    val minutes = (left.toMinutes() % MINUTES_PER_HOUR).toInt()
    return when {
        left <= Duration.ofMinutes(1) ->
            context.getString(R.string.designsystem_seconds, formatNumber(left.seconds.toInt(), locale))

        left < Duration.ofHours(1) ->
            context.getString(R.string.designsystem_minutes, formatNumber(minutes, locale))

        minutes == 0 -> context.getString(R.string.designsystem_hours, hours)

        else -> context.getString(R.string.designsystem_hours_minutes, hours, formatNumber(minutes, locale))
    }
}

private const val MINUTES_PER_HOUR = 60
