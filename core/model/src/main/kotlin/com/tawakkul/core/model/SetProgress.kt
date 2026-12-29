package com.tawakkul.core.model

import java.time.Instant

data class SetProgress(
    val set: AdhkarSet,
    val dhikr: List<SetDhikr> = emptyList(),
    val said: Map<Int, Int> = emptyMap(),
    val place: Int? = null,
    val isMarkedDone: Boolean = false,
    val prayer: Prayer? = null,
    val round: Instant? = null,
) {
    val missed: List<SetDhikr> get() = dhikr.filterNot { isSaid(it) || isOptional(it) }

    val saidCount: Int get() = dhikr.count(::isSaid)

    val isFinished: Boolean get() = isMarkedDone || (dhikr.isNotEmpty() && missed.isEmpty())

    val isStarted: Boolean get() = isFinished ||
        dhikr.any { timesSaid(it) > 0 && it.dhikr.count?.isSharedForTheDay != true }

    fun timesSaid(dhikr: SetDhikr): Int = said[dhikr.dhikr.id] ?: 0

    fun isSaid(dhikr: SetDhikr): Boolean = timesSaid(dhikr) >= (dhikr.dhikr.count?.enough ?: 0)

    private fun isOptional(dhikr: SetDhikr) = prayer == null && dhikr.prayers.size < Prayer.entries.size
}

data class DailyAdhkar(val sets: List<SetProgress>, val moment: AdhkarSet)
