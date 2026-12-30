package com.tawakkul.core.data

import com.tawakkul.core.database.dao.AdhkarProgressDao
import com.tawakkul.core.database.di.IoDispatcher
import com.tawakkul.core.database.model.AdhkarPlaceEntity
import com.tawakkul.core.database.model.AdhkarSaidEntity
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.DailyAdhkar
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.SetDhikr
import com.tawakkul.core.model.SetProgress
import com.tawakkul.core.prayertimes.AdhkarRound
import com.tawakkul.core.prayertimes.AdhkarRounds
import java.time.Clock
import java.time.Instant
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal class OfflineAdhkarProgressRepository @Inject constructor(
    private val adhkar: AdhkarRepository,
    private val dao: AdhkarProgressDao,
    private val timetables: TimetableRepository,
    private val settings: AdhkarSettingsRepository,
    private val clock: Clock,
    @IoDispatcher private val dispatcher: CoroutineDispatcher,
) : AdhkarProgressRepository {
    private val time: Flow<Instant> = flow {
        while (true) {
            emit(clock.instant())
            delay(TICK_MILLIS)
        }
    }

    private val sleepReminder: Flow<LocalTime?> = settings.settings
        .map { settings -> settings.sleepTime.takeIf { AdhkarReminder.Sleep in settings.reminders } }
        .distinctUntilChanged()

    override val daily: Flow<DailyAdhkar> = flow {
        val sets = AdhkarSet.entries.associateWith { adhkar.set(it) }
        val rounds = combine(timetables.timetable.distinctUntilChanged(), sleepReminder) { timetable, sleepReminder ->
            AdhkarRounds(timetable, clock.zone, sleepReminder)
        }
        combine(rounds, dao.observeSaid(), dao.observePlaces(), time) { rounds, said, places, _ ->
            daily(sets, said, places, rounds, clock.instant())
        }.collect(::emit)
    }.distinctUntilChanged().flowOn(dispatcher)

    override suspend fun say(set: AdhkarSet, dhikr: Dhikr) = save(set) { now, rounds ->
        val kept = dhikr.keptIn(set, rounds)
        dao.say(kept.name, dhikr.id, now, rounds.getValue(kept).millis())
    }

    override suspend fun moveTo(set: AdhkarSet, dhikr: Dhikr) = save(set) { now, rounds ->
        dao.changePlace(set.name, now, rounds.getValue(set).millis()) { it.copy(dhikr = dhikr.id) }
    }

    override suspend fun markDone(set: AdhkarSet, isDone: Boolean) = save(set) { now, rounds ->
        dao.changePlace(set.name, now, rounds.getValue(set).millis()) { it.copy(isDone = isDone) }
    }

    private suspend fun save(set: AdhkarSet, change: suspend (Long, Map<AdhkarSet, AdhkarRound>) -> Unit) =
        withContext(NonCancellable + dispatcher) {
            val now = clock.instant()
            val rounds = AdhkarRounds(timetables.timetable.first(), clock.zone, sleepReminder.first()).at(now)
            saveIfPossible(TAG) {
                change(now.toEpochMilli(), rounds)
                if (set in SHARING && rounds.shareTheDay()) keepTheDaysCounts(now, rounds)
            }
        }

    private suspend fun keepTheDaysCounts(now: Instant, rounds: Map<AdhkarSet, AdhkarRound>) {
        val shared = adhkar.set(AdhkarSet.Evening).map(SetDhikr::dhikr).filter { it.isShared }.map(Dhikr::id)
        val day = rounds.getValue(AdhkarSet.Morning).millis()
        dao.copy(AdhkarSet.Morning.name, AdhkarSet.Evening.name, shared, now.toEpochMilli(), day.first, day.last)
    }

    private fun daily(
        sets: Map<AdhkarSet, List<SetDhikr>>,
        said: List<AdhkarSaidEntity>,
        places: List<AdhkarPlaceEntity>,
        rounds: AdhkarRounds,
        now: Instant,
    ): DailyAdhkar {
        val current = rounds.at(now)
        val counted = said.filter { current.isCurrent(it.set, it.touchedAt) }
        val times = counted.associate { (it.set to it.dhikr) to it.times }
        val progress = sets.map { (set, dhikr) ->
            val round = current.getValue(set)
            val place = places.find { it.set == set.name && current.isCurrent(it.set, it.touchedAt) }
            val listed = dhikr.filter { round.prayer == null || round.prayer in it.prayers }
            val own = listed.map(SetDhikr::dhikr).filterNot { it.isShared }.map(Dhikr::id).toSet()
            SetProgress(
                set = set,
                dhikr = listed,
                said = listed.mapNotNull { (dhikr) ->
                    times[dhikr.keptIn(set, current).name to dhikr.id]?.let { dhikr.id to it }
                }.toMap(),
                place = place?.dhikr,
                isMarkedDone = place?.isDone == true,
                prayer = round.prayer,
                round = round.start.takeUnless { round.slides },
                touchedAt = counted.filter { it.set == set.name && it.dhikr in own }
                    .maxOfOrNull { Instant.ofEpochMilli(it.touchedAt) },
            )
        }
        val offers = rounds.offers(now)
        val moment = offers.firstOrNull { offer -> progress.none { it.set == offer && it.isFinished } } ?: offers.last()
        return DailyAdhkar(progress, moment, rounds.offersOnceItStands(now), rounds.dailyTimes(now))
    }

    private fun Map<AdhkarSet, AdhkarRound>.isCurrent(set: String, touchedAt: Long) =
        entries.any { (key, round) -> key.name == set && Instant.ofEpochMilli(touchedAt) in round }

    private fun Dhikr.keptIn(set: AdhkarSet, rounds: Map<AdhkarSet, AdhkarRound>) =
        if (set == AdhkarSet.Evening && isShared && rounds.shareTheDay()) AdhkarSet.Morning else set

    private val Dhikr.isShared: Boolean get() = count?.isSharedForTheDay == true

    private fun Map<AdhkarSet, AdhkarRound>.shareTheDay() =
        getValue(AdhkarSet.Morning).start <= getValue(AdhkarSet.Evening).start

    private fun AdhkarRounds.at(now: Instant) = AdhkarSet.entries.associateWith { round(it, now) }

    private fun AdhkarRound.millis() = start.toEpochMilli() until end.toEpochMilli()

    private companion object {
        const val TAG = "AdhkarProgress"
        const val TICK_MILLIS = 30_000L
        val SHARING = setOf(AdhkarSet.Morning, AdhkarSet.Evening)
    }
}
