package com.tawakkul.core.alarms

import com.tawakkul.core.model.Prayer
import java.time.Instant

enum class AlarmKind { Reminder, Adhan, Iqama }

data class PrayerAlarm(
    val kind: AlarmKind,
    val prayer: Prayer,
    val isJumuah: Boolean,
    val at: Instant,
    val prayerTime: Instant,
)
