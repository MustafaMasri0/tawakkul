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
import java.time.Duration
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
    private val changes = combine(timetables.timetable, settings.settings, silencer.allowed) { timetable, settings, _ ->
        timetable to settings
    }
    private val turn = Mutex()

    fun start() {
        scope.launch { changes.collect { update() } }
    }

    suspend fun update() = turn.withLock {
        val (timetable, settings) = changes.first()
        val now = clock.instant()
        val ended = settings.silentMode.endedBy(now).restoredFrom(settings.silentMode)
        val mode = if (timetable == null) ended else ended.startedBy(now, timetable, settings)
        alarm.set(mode.nextChange(now, timetable, settings))
        if (mode != settings.silentMode) save(mode)
    }

    private fun SilentMode.endedBy(now: Instant): SilentMode {
        val end = until ?: return this
        val clockWentBack = lastStart?.let { now < it } == true
        return if (!isOn || now >= end || clockWentBack) copy(until = null) else this
    }

    private fun SilentMode.restoredFrom(silent: SilentMode): SilentMode {
        val endsNow = silent.until != null && until == null
        return if (endsNow && !silencer.restore() && !silencer.isAllowed) silent else this
    }

    private suspend fun SilentMode.startedBy(now: Instant, timetable: Timetable, settings: AlertSettings): SilentMode {
        if (!isOn || until != null) return this
        val hasStarted = lastStart?.let { it <= now } == true
        val starts = timetable.silentStarts(now, settings).filter { it.at <= now }
        val start = starts.lastOrNull { isNew(it) && now < it.at + length }
        return when {
            !hasStarted -> copy(lastStart = now, lastPrayer = starts.last().prayer)

            start == null -> this

            !maySilence(timetable, now) -> copy(lastStart = start.at, lastPrayer = start.prayer)

            else -> {
                val silent = copy(lastStart = start.at, lastPrayer = start.prayer, until = start.at + length)
                if (save(silent)) silent.also { silencer.silence() } else this
            }
        }
    }

    private fun SilentMode.isNew(start: SilentStart): Boolean {
        val last = lastStart ?: return true
        return start.at > last && (start.prayer != lastPrayer || start.at > last + SamePrayer)
    }

    private fun maySilence(timetable: Timetable, now: Instant) =
        silencer.isAllowed && !ringer.isQuiet && phoneZone.sharesTheClockWith(timetable.place, now)

    private fun SilentMode.nextChange(now: Instant, timetable: Timetable?, settings: AlertSettings): Instant? {
        val end = until?.takeIf { it > now }
        return end ?: if (isOn) timetable?.silentStarts(now, settings)?.first { it.at > now && isNew(it) }?.at else null
    }

    private suspend fun save(mode: SilentMode) = settings.update { latest ->
        latest.copy(
            silentMode = latest.silentMode.copy(
                lastStart = mode.lastStart,
                lastPrayer = mode.lastPrayer,
                until = mode.until,
            ),
        )
    }

    private companion object {
        val SamePrayer: Duration = Duration.ofHours(3)
    }
}
