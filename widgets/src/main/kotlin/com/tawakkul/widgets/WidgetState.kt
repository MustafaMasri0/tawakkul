package com.tawakkul.widgets

import android.content.Context
import android.text.format.DateFormat
import com.tawakkul.core.designsystem.component.formatDigits
import com.tawakkul.core.designsystem.component.formatHijriDate
import com.tawakkul.core.designsystem.component.formatTimeLeft
import com.tawakkul.core.designsystem.component.isArabic
import com.tawakkul.core.designsystem.component.prayerNameResource
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.prayertimes.NextPrayer
import com.tawakkul.core.prayertimes.Timetable
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.format.DateTimeFormatter

internal sealed interface WidgetState {
    data object NoCity : WidgetState

    data class Ready(
        val city: String,
        val hijriDate: String,
        val isTomorrow: Boolean,
        val prayers: List<WidgetPrayer>,
        val sunrise: WidgetPrayer,
        val countdown: Countdown?,
    ) : WidgetState {
        val next: WidgetPrayer get() = prayers.first { it.stage == Stage.Next }

        val showsIqama: Boolean get() = prayers.any { it.iqama != null || it.khutbah != null }
    }
}

internal enum class Stage { Passed, Next, Coming }

internal data class WidgetPrayer(
    val name: String,
    val time: String,
    val stage: Stage,
    val iqama: String? = null,
    val khutbah: String? = null,
)

internal sealed interface Countdown {
    data class Minutes(val text: String) : Countdown

    data class Seconds(val left: Duration) : Countdown
}

internal fun widgetState(timetable: Timetable?, now: Instant, countsDown: Boolean, context: Context): WidgetState {
    if (timetable == null) return WidgetState.NoCity
    val locale = context.resources.configuration.locales[0]
    val zone = timetable.place.zone
    val next = timetable.at(now).next
    val day = timetable.day(next.date)
    val iqama = timetable.iqama(day).orEmpty()
    val clock = DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm", locale)
    fun LocalTime.shown() = formatDigits(clock.format(this), locale)
    fun Instant.shown() = atZone(zone).toLocalTime().shown()
    return WidgetState.Ready(
        city = timetable.place.city.name(locale.isArabic),
        hijriDate = formatHijriDate(next.date.plusDays(timetable.settings.hijriDays.toLong()), locale, "d MMMM"),
        isTomorrow = next.date > now.atZone(zone).toLocalDate(),
        prayers = Prayer.entries.map { prayer ->
            val isJumuah = prayer == Prayer.Dhuhr && next.date.dayOfWeek == DayOfWeek.FRIDAY
            WidgetPrayer(
                name = context.getString(prayerNameResource(prayer, isJumuah)),
                time = day.adhan.getValue(prayer).shown(),
                iqama = iqama[prayer]?.shown(),
                khutbah = if (isJumuah) timetable.khutbah(next.date)?.shown() else null,
                stage = prayer.stage(next),
            )
        },
        sunrise = WidgetPrayer(
            name = context.getString(R.string.widget_sunrise),
            time = day.sunrise.shown(),
            stage = if (day.sunrise <= now) Stage.Passed else Stage.Coming,
        ),
        countdown = if (countsDown) countdown(Duration.between(now, next.time), context) else null,
    )
}

private fun Prayer.stage(next: NextPrayer) = when {
    this == next.prayer -> Stage.Next
    this < next.prayer -> Stage.Passed
    else -> Stage.Coming
}

private fun countdown(left: Duration, context: Context): Countdown {
    if (left <= Duration.ofMinutes(1)) return Countdown.Seconds(left)
    val minutes = left.plusMinutes(1).minusNanos(1).toMinutes()
    return Countdown.Minutes(
        context.getString(R.string.widget_in, formatTimeLeft(Duration.ofMinutes(minutes), context)),
    )
}

internal fun WidgetState.Ready.place(kit: WidgetKit): String =
    if (isTomorrow) kit.context.getString(R.string.widget_tomorrow) else city

internal fun WidgetState.spoken(kind: WidgetKind, context: Context): String = when (this) {
    WidgetState.NoCity -> context.getString(R.string.widget_no_city)
    is WidgetState.Ready -> if (kind == WidgetKind.NextPrayer) spokenNext(context) else spokenDay(context)
}

private fun WidgetState.Ready.spokenNext(context: Context): String {
    val left = (countdown as? Countdown.Minutes)?.text
    return context.getString(R.string.widget_spoken_next, context.spokenList(listOfNotNull(next.name, next.time, left)))
}

private fun WidgetState.Ready.spokenDay(context: Context): String {
    val day = context.getString(R.string.widget_tomorrow).takeIf { isTomorrow }
    return context.spokenList(listOfNotNull(spokenNext(context), day) + prayers.flatMap { listOf(it.name, it.time) })
}

private fun Context.spokenList(parts: List<String>): String =
    parts.reduce { first, second -> getString(R.string.widget_spoken_pair, first, second) }
