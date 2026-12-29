package com.tawakkul.core.data

import com.tawakkul.core.database.dao.AdhkarProgressDao
import com.tawakkul.core.database.di.IoDispatcher
import com.tawakkul.core.database.model.AdhkarPlaceEntity
import com.tawakkul.core.database.model.AdhkarSaidEntity
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.DailyAdhkar
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.SetDhikr
import com.tawakkul.core.model.SetProgress
import com.tawakkul.core.prayertimes.AdhkarRound
import com.tawakkul.core.prayertimes.AdhkarRounds
import java.time.Clock
import java.time.Instant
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
import kotlinx.coroutines.withContext

internal class OfflineAdhkarProgressRepository @Inject constructor(
    private val adhkar: AdhkarRepository,
    private val dao: AdhkarProgressDao,
    private val timetables: TimetableRepository,
    private val clock: Clock,
    @IoDispatcher private val dispatcher: CoroutineDispatcher,
) : AdhkarProgressRepository {
    private val time: Flow<Instant> = flow {
        while (true) {
            emit(clock.instant())
            delay(TICK_MILLIS)
        }
    }

    override val daily: Flow<DailyAdhkar> = flow {
        val sets = AdhkarSet.entries.associateWith { adhkar.set(it) }
        val rounds = timetables.timetable.distinctUntilChanged()
        combine(rounds, dao.observeSaid(), dao.observePlaces(), time) { timetable, said, places, _ ->
            daily(sets, said, places, AdhkarRounds(timetable, clock.zone), clock.instant())
        }.collect(::emit)
    }.distinctUntilChanged().flowOn(dispatcher)

    override suspend fun say(set: AdhkarSet, dhikr: Dhikr) {
        val kept = dhikr.keptIn(set)
        save(kept) { now, round -> dao.say(kept.name, dhikr.id, now, round) }
    }

    override suspend fun moveTo(set: AdhkarSet, dhikr: Dhikr) =
        save(set) { now, round -> dao.changePlace(set.name, now, round) { it.copy(dhikr = dhikr.id) } }

    override suspend fun markDone(set: AdhkarSet, isDone: Boolean) =
        save(set) { now, round -> dao.changePlace(set.name, now, round) { it.copy(isDone = isDone) } }

    private suspend fun save(set: AdhkarSet, change: suspend (Long, LongRange) -> Unit) =
        withContext(NonCancellable + dispatcher) {
            val now = clock.instant()
            val round = AdhkarRounds(timetables.timetable.first(), clock.zone).round(set, now)
            saveIfPossible(TAG) {
                change(now.toEpochMilli(), round.start.toEpochMilli() until round.end.toEpochMilli())
            }
        }

    private fun daily(
        sets: Map<AdhkarSet, List<SetDhikr>>,
        said: List<AdhkarSaidEntity>,
        places: List<AdhkarPlaceEntity>,
        rounds: AdhkarRounds,
        now: Instant,
    ): DailyAdhkar {
        val current = AdhkarSet.entries.associateWith { rounds.round(it, now) }
        val times = said.filter { current.isCurrent(it.set, it.touchedAt) }
            .associate { (it.set to it.dhikr) to it.times }
        val progress = sets.map { (set, dhikr) ->
            val round = current.getValue(set)
            val place = places.find { it.set == set.name && current.isCurrent(it.set, it.touchedAt) }
            val listed = dhikr.filter { round.prayer == null || round.prayer in it.prayers }
            SetProgress(
                set = set,
                dhikr = listed,
                said = listed.mapNotNull { (dhikr) ->
                    times[dhikr.keptIn(set).name to dhikr.id]?.let { dhikr.id to it }
                }.toMap(),
                place = place?.dhikr,
                isMarkedDone = place?.isDone == true,
                prayer = round.prayer,
                round = round.start.takeUnless { round.slides },
            )
        }
        val offers = rounds.offers(now)
        val moment = offers.firstOrNull { offer -> progress.none { it.set == offer && it.isFinished } } ?: offers.last()
        return DailyAdhkar(progress, moment)
    }

    private fun Map<AdhkarSet, AdhkarRound>.isCurrent(set: String, touchedAt: Long) =
        entries.any { (key, round) -> key.name == set && Instant.ofEpochMilli(touchedAt) in round }

    private fun Dhikr.keptIn(set: AdhkarSet) = if (count?.isSharedForTheDay == true) AdhkarSet.Morning else set

    private companion object {
        const val TAG = "AdhkarProgress"
        const val TICK_MILLIS = 30_000L
    }
}
