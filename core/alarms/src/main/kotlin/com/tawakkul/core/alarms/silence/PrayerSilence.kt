package com.tawakkul.core.alarms.silence

import com.tawakkul.core.alarms.PhoneZone
import com.tawakkul.core.alarms.Ringer
import com.tawakkul.core.alarms.di.AlarmScope
import com.tawakkul.core.alarms.sharesTheClockWith
import com.tawakkul.core.data.AlertSettingsRepository
import com.tawakkul.core.data.TimetableRepository
import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.SilentMode
import com.tawakkul.core.prayertimes.Timetable
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
@Suppress("LongParameterList")
class PrayerSilence @Inject constructor(
    timetables: TimetableRepository,
    private val settings: AlertSettingsRepository,
    private val silencer: PhoneSilencer,
    private val ringer: Ringer,
    private val alarm: SilenceAlarm,
    private val phoneZone: PhoneZone,
    private val clock: Clock,
    @AlarmScope private val scope: CoroutineScope,
) {
    private val changes = combine(timetables.timetable, settings.settings, ::Pair)
    private val turn = Mutex()

    fun start() {
        scope.launch { changes.collect { update() } }
    }

    suspend fun update() = turn.withLock {
        val (timetable, settings) = changes.first()
        val now = clock.instant()
        val ended = settings.silentMode.endedBy(now)
        if (settings.silentMode.until != null && ended.until == null) silencer.restore()
        val mode = if (timetable == null) ended else ended.startedBy(now, timetable, settings)
        alarm.set(mode.nextChange(now, timetable, settings))
        if (mode != settings.silentMode) save(mode)
    }

    private fun SilentMode.endedBy(now: Instant): SilentMode {
        val end = until ?: return this
        val clockWentBack = lastStart?.let { now < it } == true
        return if (!isOn || now >= end || clockWentBack) copy(until = null) else this
    }

    private suspend fun SilentMode.startedBy(now: Instant, timetable: Timetable, settings: AlertSettings): SilentMode {
        if (!isOn || until != null) return this
        val last = lastStart?.takeIf { it <= now }
        val start = last?.let {
            timetable.silentStarts(now, settings).lastOrNull { it > last && it <= now && now < it + length }
        }
        return when {
            last == null -> copy(lastStart = now)

            start == null -> this

            !maySilence(timetable, now) -> copy(lastStart = start)

            else -> copy(lastStart = start, until = start + length).also {
                save(it)
                silencer.silence()
            }
        }
    }

    private fun maySilence(timetable: Timetable, now: Instant) =
        silencer.isAllowed && !ringer.isQuiet && phoneZone.sharesTheClockWith(timetable.place, now)

    private fun SilentMode.nextChange(now: Instant, timetable: Timetable?, settings: AlertSettings): Instant? =
        until ?: if (isOn) timetable?.silentStarts(now, settings)?.first { it > now } else null

    private suspend fun save(mode: SilentMode) = settings.update { latest ->
        latest.copy(silentMode = latest.silentMode.copy(lastStart = mode.lastStart, until = mode.until))
    }
}
