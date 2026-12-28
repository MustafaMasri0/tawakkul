package com.tawakkul.core.alarms

import com.tawakkul.core.model.ExpectedAlert
import com.tawakkul.core.model.Prayer
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

enum class AlarmKind { Reminder, Adhan, Iqama }

data class PrayerAlarm(
    val kind: AlarmKind,
    val prayer: Prayer,
    val date: LocalDate,
    val at: Instant,
    val prayerTime: Instant,
) {
    internal val expected: ExpectedAlert get() = ExpectedAlert(kind.name, prayer, at)

    val isJumuah: Boolean get() = prayer == Prayer.Dhuhr && date.dayOfWeek == DayOfWeek.FRIDAY
}
