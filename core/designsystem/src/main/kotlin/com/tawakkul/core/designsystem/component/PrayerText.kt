package com.tawakkul.core.designsystem.component

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.designsystem.R
import com.tawakkul.core.model.Prayer
import java.time.Duration
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun prayerName(prayer: Prayer, isJumuah: Boolean = false): String = stringResource(
    when (prayer) {
        Prayer.Fajr -> R.string.designsystem_prayer_fajr
        Prayer.Dhuhr -> if (isJumuah) R.string.designsystem_prayer_jumuah else R.string.designsystem_prayer_dhuhr
        Prayer.Asr -> R.string.designsystem_prayer_asr
        Prayer.Maghrib -> R.string.designsystem_prayer_maghrib
        Prayer.Isha -> R.string.designsystem_prayer_isha
    },
)

@Composable
fun clockTime(time: LocalTime): String {
    val locale = LocalConfiguration.current.locales[0]
    val skeleton = if (DateFormat.is24HourFormat(LocalContext.current)) "Hm" else "hm"
    val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
    return localizedDigits(DateTimeFormatter.ofPattern(pattern, locale).format(time))
}

@Composable
fun countdownTo(event: String, left: Duration): String =
    stringResource(R.string.designsystem_time_left, event, timeLeft(left))

@Composable
private fun timeLeft(left: Duration): String {
    val hours = localizedNumber(left.toHours().toInt())
    val minutes = (left.toMinutes() % MINUTES_PER_HOUR).toInt()
    return when {
        left <= Duration.ofMinutes(1) -> {
            stringResource(R.string.designsystem_seconds, localizedNumber(left.seconds.toInt()))
        }

        left < Duration.ofHours(1) -> stringResource(R.string.designsystem_minutes, localizedNumber(minutes))

        minutes == 0 -> stringResource(R.string.designsystem_hours, hours)

        else -> stringResource(R.string.designsystem_hours_minutes, hours, localizedNumber(minutes))
    }
}

private const val MINUTES_PER_HOUR = 60
