package com.tawakkul.core.prayertimes

import com.tawakkul.core.model.Prayer
import java.time.Instant
import java.time.LocalDate

data class DayTimes(
    val date: LocalDate,
    val adhan: Map<Prayer, Instant>,
    val sunrise: Instant,
    val imsak: Instant,
    val duha: Instant,
    val midnight: Instant,
    val lastThird: Instant,
)
