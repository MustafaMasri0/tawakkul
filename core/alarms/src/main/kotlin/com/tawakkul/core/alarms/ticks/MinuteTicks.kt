package com.tawakkul.core.alarms.ticks

import com.tawakkul.core.alarms.AlarmSink
import com.tawakkul.core.alarms.di.AlarmScope
import com.tawakkul.core.data.TimetableRepository
import com.tawakkul.core.prayertimes.Timetable
import java.time.Clock
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

interface MinuteWatcher {
    val isWatching: Flow<Boolean>

    suspend fun onMinute()
}

@Singleton
class MinuteTicks @Inject constructor(
    private val watchers: Set<@JvmSuppressWildcards MinuteWatcher>,
    private val alarm: TickAlarm,
    private val clock: Clock,
    timetables: TimetableRepository,
    sink: AlarmSink,
    @AlarmScope private val scope: CoroutineScope,
) {
    private val watching: Flow<List<MinuteWatcher>> = if (watchers.isEmpty()) {
        flowOf(emptyList())
    } else {
        combine(watchers.map { it.isWatching }) { on -> watchers.filterIndexed { index, _ -> on[index] } }
    }

    private val plans: Flow<Plan> = combine(watching, timetables.timetable, sink.exactAllowed, ::Plan)

    fun start() {
        scope.launch { plans.collect { tick(it) } }
    }

    suspend fun tick() = tick(plans.first())

    private suspend fun tick(plan: Plan) {
        alarm.set(plan.nextTick(clock.instant()))
        plan.watching.forEach { it.onMinute() }
    }

    private data class Plan(val watching: List<MinuteWatcher>, val timetable: Timetable?, val everyMinute: Boolean) {
        fun nextTick(now: Instant): Tick? = when {
            watching.isEmpty() || timetable == null -> null

            everyMinute -> Tick.Exact(
                now.truncatedTo(ChronoUnit.MINUTES).plus(1, ChronoUnit.MINUTES),
                timetable.turnAfter(now),
            )

            else -> Tick.Late(timetable.turnAfter(now))
        }

        private fun Timetable.turnAfter(now: Instant): Instant = minOf(at(now).next.time, midnightAfter(now))

        private fun Timetable.midnightAfter(now: Instant): Instant =
            now.atZone(place.zone).toLocalDate().plusDays(1).atStartOfDay(place.zone).toInstant()
    }
}
