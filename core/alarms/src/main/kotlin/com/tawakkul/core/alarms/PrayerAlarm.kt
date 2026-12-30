package com.tawakkul.core.alarms

import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.ExpectedAlert
import com.tawakkul.core.model.Prayer
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

enum class AlarmKind(internal val prayers: List<Prayer> = Prayer.entries) {
    Reminder,
    Adhan,
    Iqama,
    Adhkar,
    EveningUnfinished(listOf(Prayer.Maghrib)),
    Sleep(listOf(Prayer.Isha)),
    ;

    val isAdhkar: Boolean get() = this == Adhkar || this == EveningUnfinished || this == Sleep
}

data class PrayerAlarm(
    val kind: AlarmKind,
    val prayer: Prayer,
    val date: LocalDate,
    val at: Instant,
    val prayerTime: Instant,
    val reminders: Set<AdhkarReminder> = emptySet(),
) {
    internal val expected: ExpectedAlert get() = ExpectedAlert(kind.name, prayer, at)

    val isJumuah: Boolean get() = prayer == Prayer.Dhuhr && date.dayOfWeek == DayOfWeek.FRIDAY
}

data class AdhkarNotice(val alarm: PrayerAlarm, val sets: List<AdhkarSet>)
