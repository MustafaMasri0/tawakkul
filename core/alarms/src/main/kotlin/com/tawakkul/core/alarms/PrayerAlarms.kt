package com.tawakkul.core.alarms

import com.tawakkul.core.alarms.adhan.AdhanDownloads
import com.tawakkul.core.alarms.adhan.AdhanRecording
import com.tawakkul.core.alarms.di.AlarmScope
import com.tawakkul.core.data.AdhkarProgressRepository
import com.tawakkul.core.data.AdhkarSettingsRepository
import com.tawakkul.core.data.AlertArrivalsRepository
import com.tawakkul.core.data.AlertSettingsRepository
import com.tawakkul.core.data.PlaceRepository
import com.tawakkul.core.data.TimetableRepository
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.PrayerSound
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.prayertimes.Timetable
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

fun interface PhoneStart {
    fun at(): Instant
}

fun interface PhoneZone {
    fun current(): ZoneId
}

internal fun PhoneZone.sharesTheClockWith(place: Place, at: Instant) =
    place.zone.rules.getOffset(at) == current().rules.getOffset(at)

@Singleton
@Suppress("LongParameterList")
class PrayerAlarms @Inject constructor(
    timetables: TimetableRepository,
    places: PlaceRepository,
    private val settings: AlertSettingsRepository,
    private val adhkarSettings: AdhkarSettingsRepository,
    private val adhkar: AdhkarProgressRepository,
    private val sink: AlarmSink,
    private val ringer: Ringer,
    private val announcer: Announcer,
    private val downloads: AdhanDownloads,
    private val arrivals: AlertArrivalsRepository,
    private val phoneZone: PhoneZone,
    private val phoneStart: PhoneStart,
    private val clock: Clock,
    @AlarmScope private val scope: CoroutineScope,
) {
    private val plans: Flow<Plan> = combine(
        timetables.timetable,
        places.place,
        settings.settings,
        adhkarSettings.settings,
        sink.exactAllowed,
    ) { timetable, place, settings, adhkar, _ -> Plan(timetable, place, settings, adhkar) }

    fun start() {
        scope.launch { plans.collect { schedule(it) } }
        scope.launch { downloads.keepReady() }
    }

    suspend fun schedule() = schedule(plans.first())

    suspend fun onAlarm(alarm: PrayerAlarm) {
        val plan = withTimeoutOrNull(LongestRead) { plans.first() }
        val late = Duration.between(alarm.at, clock.instant())
        if (plan == null) {
            if (late <= LatestNotification) announceWithoutSettings(alarm)
        } else if (late <= LatestNotification) {
            announce(alarm, plan, late)
        }
        arrivals.update { if (late <= LatestNotification) it.arrived(alarm.expected) else it.lost(alarm.expected) }
        if (plan != null) schedule()
    }

    suspend fun onTimeZoneChanged() {
        val plan = plans.first()
        val followsTheCity = plan.settings.isOn || plan.adhkar.reminders.any { it.isTiedToAPrayer }
        if (plan.place != null && followsTheCity && !phoneZone.sharesTheClockWith(plan.place, clock.instant())) {
            announcer.askToUpdateTimes(plan.place.city)
        }
        schedule(plan)
    }

    private suspend fun schedule(plan: Plan) {
        val (timetable, place, settings, adhkar) = plan
        val now = clock.instant()
        val alarms = planAlarms(settings, adhkar, timetable, phoneZone.current(), now)
        sink.replaceAll(alarms.next, stillDue = alarms.due)
        arrivals.update { it.settledAt(now, phoneStart.at()).expecting(alarms.next.map(PrayerAlarm::expected), now) }
        if (place == null || phoneZone.sharesTheClockWith(place, now)) announcer.forgetUpdateQuestion()
    }

    private fun announceWithoutSettings(alarm: PrayerAlarm) {
        if (alarm.kind.isAdhkar) {
            announcer.remind(AdhkarNotice(alarm, alarm.reminders.sets()), withSound = true)
        } else {
            announcer.notify(alarm, withSound = ringer.state == RingerState.Normal)
        }
    }

    private suspend fun remind(alarm: PrayerAlarm, settings: AdhkarSettings, withSound: Boolean) {
        val finished = withTimeoutOrNull(LongestLook) { adhkar.daily.first() }?.sets.orEmpty()
            .filter { it.isFinished }
            .map { it.set }
        val due = (alarm.reminders intersect settings.reminders).sets() - finished
        val isTooLate = alarm.kind == AlarmKind.EveningUnfinished && clock.instant() >= alarm.prayerTime
        if (due.isEmpty() || isTooLate) return
        val before = listOf(AdhkarSet.AfterPrayer).filter { alarm.kind == AlarmKind.Adhkar && it !in finished + due }
        announcer.remind(AdhkarNotice(alarm, before + due), withSound)
    }

    private suspend fun announce(alarm: PrayerAlarm, plan: Plan, late: Duration) {
        val alerts = plan.settings.alerts(alarm.prayer)
        val here = plan.place != null && phoneZone.sharesTheClockWith(plan.place, alarm.at)
        when (alarm.kind) {
            AlarmKind.Reminder -> if (alerts.reminderMinutes != null && clock.instant() < alarm.prayerTime) {
                announcer.notify(alarm, withSound = here)
            }

            AlarmKind.Iqama -> if (alerts.iqamaReminder) announcer.notify(alarm, withSound = here)

            AlarmKind.Adhan -> if (alerts.sound != PrayerSound.Off) announceAdhan(alarm, plan.settings, here, late)

            AlarmKind.Adhkar, AlarmKind.EveningUnfinished -> remind(alarm, plan.adhkar, withSound = here)

            AlarmKind.Sleep -> remind(alarm, plan.adhkar, withSound = true)
        }
    }

    private fun announceAdhan(alarm: PrayerAlarm, settings: AlertSettings, here: Boolean, late: Duration) {
        val alerts = settings.alerts(alarm.prayer)
        val audible = alerts.isAudible && here && when (ringer.state) {
            RingerState.Normal -> true
            RingerState.Quiet -> alerts.playsOnSilent
            RingerState.InCall -> false
        }
        val recording = AdhanRecording.of(settings.muezzin(alarm.prayer), alarm.prayer)
        val request = AdhanRequest(alarm, recording, alerts.sound == PrayerSound.Short, settings.volume)
        val canPlay = audible && late <= LatestAdhan && downloads.isSaved(recording)
        if (!canPlay || !announcer.play(request)) announcer.notify(alarm, withSound = audible)
    }

    private fun Set<AdhkarReminder>.sets() = map {
        it.set
    }.distinct().sortedByDescending { it == AdhkarSet.AfterPrayer }

    private data class Plan(
        val timetable: Timetable?,
        val place: Place?,
        val settings: AlertSettings,
        val adhkar: AdhkarSettings,
    )

    private companion object {
        val LatestAdhan: Duration = Duration.ofMinutes(5)
        val LongestRead = 5.seconds
        val LongestLook = 2.seconds
    }
}
